package ai.antigem.ui.browser

/** Official chat entry points, not API endpoints or agent credentials. */
internal data class AiWebProvider(val name: String, val url: String)

internal object AiWebProviders {
    val all: List<AiWebProvider> = listOf(
        AiWebProvider("ChatGPT", "https://chatgpt.com/"),
        AiWebProvider("Gemini", "https://gemini.google.com/"),
        AiWebProvider("Claude", "https://claude.ai/"),
        AiWebProvider("DeepSeek", "https://chat.deepseek.com/"),
        AiWebProvider("Grok", "https://grok.com/"),
        AiWebProvider("Qwen", "https://chat.qwen.ai/")
    )
}
