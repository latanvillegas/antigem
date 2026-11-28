package ai.antigem.ui.browser

import java.net.URI
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiWebProvidersTest {
    @Test fun officialDestinationsAreUniqueAndUseHttps() {
        val expected = mapOf(
            "ChatGPT" to "chatgpt.com",
            "Gemini" to "gemini.google.com",
            "Claude" to "claude.ai",
            "DeepSeek" to "chat.deepseek.com",
            "Grok" to "grok.com",
            "Qwen" to "chat.qwen.ai"
        )
        assertEquals(expected.keys, AiWebProviders.all.map { it.name }.toSet())
        assertEquals(expected.size, AiWebProviders.all.size)
        AiWebProviders.all.forEach { provider ->
            val uri = URI(provider.url)
            assertEquals("https", uri.scheme)
            assertEquals(expected[provider.name], uri.host)
            assertEquals("/", uri.path)
            assertNull(uri.userInfo)
            assertNull(uri.query)
            assertNull(uri.fragment)
            assertTrue(uri.port == -1)
        }
    }
}
