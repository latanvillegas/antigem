# AI Web Hub

Open the Browser screen and return to its home/new-tab page. AI Web Hub provides shortcuts to the official ChatGPT, Gemini, Claude, DeepSeek, Grok and Qwen chat websites.

Each shortcut launches Android's external HTTPS handler (a browser or compatible app). Sign in there using your existing provider account. The hub does not request an API key, copy session cookies, import chat history, or expose the page to AntiGem's Browser MCP.

Use the existing Agents settings for Codex, Antigravity, Claude Code and OpenCode. Those remain independent from the web chats and have their own provider limits. A web subscription does not grant unlimited CLI usage.

To transfer context, copy the selected instructions or results manually. Do not paste credentials or automatically execute unreviewed chat output. Automatic chat-to-terminal execution is outside this initial change.

## Validation checklist

- Open the Browser home page and verify all six buttons.
- Open ChatGPT and Gemini with a trusted browser or official app; verify existing account and history access.
- Return to AntiGem and verify existing speed dial shortcuts, local previews and agent screens remain functional.
- Verify provider pages are not added to AntiGem's Browser MCP tabs.
- Verify graceful handling when no compatible handler is installed.
- On the feature branch, run **Build & Publish Release** with `build_release=false` to validate the SDK, signing certificate and release task graph without compiling. After preflight succeeds, manually run with `build_release=true` to generate the signed ARM64 APK. Both repository signing secrets are required; the certificate is pinned to the fork owner's registered key. No debug APK is built. Host unit tests and device tests remain separate validations. GitHub Releases publication occurs only on `standalone`.
