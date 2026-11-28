#!/usr/bin/env python3
"""Validate the bundled Spanish pack against the generated English catalog."""
import json
import re
from pathlib import Path

root = Path(__file__).resolve().parents[1] / "app/src/main/assets/i18n"
en = json.loads((root / "en.json").read_text(encoding="utf-8"))["strings"]
es = json.loads((root / "es.json").read_text(encoding="utf-8"))
assert es["format"] == "antigem-language" and es["code"] == "es-419"
forms = {"zero", "one", "two", "few", "many", "other"}


def placeholders(value):
    values = [value] if isinstance(value, str) else value.values()
    return set(re.findall(r"\{[A-Za-z_][A-Za-z0-9_]*\}", " ".join(values)))


for key, translated in es["strings"].items():
    assert key in en, f"Unknown key: {key}"
    original = en[key]
    assert type(original) is type(translated), f"Type mismatch: {key}"
    assert placeholders(original) == placeholders(translated), f"Placeholder mismatch: {key}"
    if isinstance(translated, dict):
        assert set(translated) <= forms and "other" in translated, f"Invalid plural: {key}"
        assert all(isinstance(v, str) and v for v in translated.values()), f"Empty plural: {key}"
    else:
        assert translated.strip(), f"Empty translation: {key}"
assert all(key in es["strings"] for key in en if key.startswith("aiWebHub.")), "Missing Web Hub translation"
print(f"Spanish pack: {len(es['strings'])}/{len(en)} keys validated")
