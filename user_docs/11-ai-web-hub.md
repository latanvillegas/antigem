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
- Run the existing **Build & Publish Release** workflow on the feature branch to build and verify a signed ARM64 release APK. It requires the fork owner's `RELEASE_KEYSTORE_BASE64` and `RELEASE_KEYSTORE_PASSWORD` Actions secrets. The workflow uploads the release APK as an artifact, and publishes to GitHub Releases only when run on `standalone`. No debug APK is built.
