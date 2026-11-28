#!/usr/bin/env python3
"""Generate a separately labelled Spanish draft using a pinned local MT model.

Never alter the human-reviewed pack, protected approval texts or placeholder syntax.
The model runs on the CI runner; no chat API or credentials are used.
"""
import argparse
import json
import os
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
I18N = ROOT / "app/src/main/assets/i18n"
PROTECTED = ROOT / "app/src/main/java/ai/antigem/i18n/ProtectedTexts.kt"
MODEL = "Helsinki-NLP/opus-mt-en-es"
REVISION = "f10bb6c27d33d69a18eddb2371b9a4cc0963b6c0"
PLACEHOLDER = re.compile(r"\{[A-Za-z_][A-Za-z0-9_]*\}")
LITERAL = re.compile(
    r"(\{[A-Za-z_][A-Za-z0-9_]*\}|https?://[^\s<>]+|"
    r"~?/[A-Za-z0-9_./@*?~+-]+|[A-Za-z]:\\[^\s]+|"
    r"\x60[^\x60\n]*\x60|<[^<>\n]+>|"
    r"\b(?:AntiGem|Antigravity|ChatGPT|Claude Code|OpenCode|Codex|Gemini|DeepSeek|Qwen|Grok|"
    r"Termux|Shizuku|GitHub|Android|Jarvis|Gemmy|MCP|APK|API|CLI|ADB|REA|SSH|JSON|Kotlin|Gradle|"
    r"Flutter|React Native|Ubuntu|Linux|JavaScript|Python|WebView|OAuth|SSL|TLS|ARM64)\b|"
    r"\r?\n)"
)
LETTERS = re.compile(r"[A-Za-z]")


def pieces(value):
    """Return literal and translatable chunks, preserving exact protected spans."""
    result = []
    for index, part in enumerate(LITERAL.split(value)):
        if not part:
            continue
        if index % 2 or not LETTERS.search(part):
            result.append((False, part))
            continue
        # Model inputs stay comfortably under the token limit; split on whitespace.
        remaining = part
        while len(remaining) > 300:
            cut = remaining.rfind(" ", 0, 300)
            if cut <= 0:
                break
            result.extend(chunk(remaining[:cut]))
            result.append((False, " "))
            remaining = remaining[cut + 1:]
        result.extend(chunk(remaining))
    return result


def chunk(value):
    if not value:
        return []
    if not LETTERS.search(value):
        return [(False, value)]
    match = re.fullmatch(r"(\s*)(.*?)(\s*)", value, re.DOTALL)
    if not match:
        raise ValueError("Cannot split translation chunk")
    lead, text, tail = match.groups()
    return [(False, lead), (True, text), (False, tail)]


def flatten(value):
    return [value] if isinstance(value, str) else list(value.values())


def placeholders(value):
    return set(PLACEHOLDER.findall(" ".join(flatten(value))))


def reconstruct(value, translations):
    if isinstance(value, dict):
        return {key: reconstruct(text, translations) for key, text in value.items()}
    return "".join(translations[text] if should_translate else text
                   for should_translate, text in pieces(value))


def test_split():
    original = "Open {name} in ChatGPT.\nSee https://chatgpt.com/ and ~/files."
    tokens = pieces(original)
    assert "".join(text for _, text in tokens) == original
    assert (False, "{name}") in tokens
    assert (False, "ChatGPT") in tokens
    assert (False, "https://chatgpt.com/") in tokens
    assert (False, "\n") in tokens


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--output", type=Path)
    parser.add_argument("--report", type=Path)
    parser.add_argument("--self-test", action="store_true")
    args = parser.parse_args()
    test_split()
    if args.self_test:
        print("Translation segmentation self-test passed")
        return
    if not args.output or not args.report:
        parser.error("--output and --report are required")

    import torch
    from transformers import MarianMTModel, MarianTokenizer

    source = json.loads((I18N / "en.json").read_text(encoding="utf-8"))["strings"]
    human = json.loads((I18N / "es.json").read_text(encoding="utf-8"))
    protected = set(re.findall(r'"([A-Za-z0-9.]+)"', PROTECTED.read_text(encoding="utf-8")))
    translated = {k: v for k, v in human["strings"].items() if k not in protected}
    expected = set(source) - protected

    # Reuse reviewed exact-text matches across sections before invoking the model.
    reviewed = {}
    for key, value in translated.items():
        if isinstance(value, str) and isinstance(source[key], str):
            reviewed.setdefault(source[key], value)
    for key in sorted(expected - set(translated)):
        original = source[key]
        if isinstance(original, str) and original in reviewed:
            translated[key] = reviewed[original]

    pending = sorted(expected - set(translated))
    parts = sorted(
        {part for key in pending for text in flatten(source[key])
         for should_translate, part in pieces(text) if should_translate},
        key=lambda x: (len(x), x)
    )
    torch.set_num_threads(max(1, min(4, os.cpu_count() or 1)))
    tokenizer = MarianTokenizer.from_pretrained(MODEL, revision=REVISION)
    model = MarianMTModel.from_pretrained(
        MODEL, revision=REVISION, use_safetensors=False, weights_only=True
    ).eval()
    cache = {}
    batch_size = 24
    with torch.inference_mode():
        for start in range(0, len(parts), batch_size):
            batch = parts[start:start + batch_size]
            encoded = tokenizer(batch, return_tensors="pt", padding=True, truncation=False)
            if encoded["input_ids"].shape[1] > 512:
                raise ValueError("Model input exceeds 512 tokens")
            output = model.generate(**encoded, num_beams=1, max_new_tokens=512)
            decoded = tokenizer.batch_decode(output, skip_special_tokens=True)
            for original, target in zip(batch, decoded, strict=True):
                target = target.strip()
                if not target:
                    raise ValueError("Empty model output")
                cache[original] = target
            if start % (batch_size * 50) == 0:
                print(f"Translated chunks {min(start + batch_size, len(parts))}/{len(parts)}", flush=True)

    for key in pending:
        translated[key] = reconstruct(source[key], cache)

    invalid = []
    for key in sorted(expected):
        old, new = source[key], translated[key]
        if type(old) is not type(new) or placeholders(old) != placeholders(new):
            invalid.append(key)
        elif isinstance(new, dict) and (set(old) != set(new) or "other" not in new):
            invalid.append(key)
        elif any(not isinstance(text, str) or not text.strip() for text in flatten(new)):
            invalid.append(key)
    report = {
        "source_keys": len(source),
        "protected_english_keys": sorted(set(source) & protected),
        "human_keys": len(human["strings"]),
        "candidate_keys": len(translated),
        "model_generated_keys": len(pending),
        "unchanged_model_keys": [k for k in pending if translated[k] == source[k]],
        "invalid_keys": invalid,
        "missing_keys": sorted(expected - set(translated)),
        "model": MODEL,
        "revision": REVISION,
        "human_review_required": True,
    }
    args.report.parent.mkdir(parents=True, exist_ok=True)
    args.report.write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    if invalid or set(translated) != expected:
        raise ValueError("Translation candidate did not pass coverage/placeholder validation")
    candidate = dict(human)
    candidate.update({
        "id": "es-auto",
        "name": "Spanish (automatic draft)",
        "native_name": "Español (automático)",
        "variant": "Latinoamérica · revisión pendiente",
        "description": "Borrador de traducción automática. Las cadenas de seguridad permanecen en inglés; requiere revisión humana.",
        "strings": {key: translated[key] for key in source if key in translated},
    })
    candidate.pop("sources", None)
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(candidate, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(f"Candidate coverage: {len(translated)}/{len(expected)} non-protected keys")


if __name__ == "__main__":
    main()
