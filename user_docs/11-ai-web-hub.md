# AI Web Hub and Spanish

Open the globe icon in the Chat header (works when the agent engine is stopped), or Browser → AI Web Hub. The six official chat websites now open in Android Custom Tabs, pinned to a compatible browser rather than a provider's standalone app. Close the tab or press Back to return to AntiGem. A browser owns the page and its authenticated session; cookies are shared with that browser, not copied into the agent WebView or CLI. A provider may still open an external authentication activity or restrict third-party access. No API key is required by this hub.

This is an in-app browsing experience, not a native chat client or embedded WebView. It requires a compatible browser (e.g. Chrome). Do not enter provider credentials in the agent browser or attempt to migrate browser cookies.

Settings → Language → Spanish (Español, Latinoamérica) selects the bundled initial translation. 833 of 8316 keys have Spanish entries; remaining strings and security-protected texts fall back to English. Settings → Language → AI replies → App language changes agent reply-language preferences independently.

Validation: verify a chat opens as a Custom Tab and returns to AntiGem; sign in normally, close and reopen to check browser session persistence. Check all six providers, Spanish selection and English fallback. Real provider login and device checks are still required. Codex and other CLI agents retain their existing authentication paths.

CI preflight runs without creating an APK. Run Build & Publish Release with build_release=true only after preflight succeeds. The signed release uses the existing owner-held certificate and is uploaded as an artifact on the feature branch.

The CI preflight also checks the bundled Spanish keys and placeholder compatibility. The web chats use browser-owned Custom Tabs, not a native API or an embedded agent WebView.
