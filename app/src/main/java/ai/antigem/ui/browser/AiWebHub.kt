package ai.antigem.ui.browser

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.browser.customtabs.CustomTabsClient
import androidx.browser.customtabs.CustomTabsIntent
import ai.antigem.i18n.L
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/**
 * Opens official chats in browser-owned Custom Tabs in this app's navigation flow.
 * Browser credentials remain in the browser, outside the agent-controlled WebView.
 */
@Composable
internal fun AiWebHub(showTitle: Boolean = true) {
    val context = LocalContext.current
    var launchFailed by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (showTitle) Text(L.aiWebHub.title, style = MaterialTheme.typography.titleMedium)
        Text(
            L.aiWebHub.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        AiWebProviders.all.chunked(2).forEach { providers ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                providers.forEach { provider ->
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            launchFailed = false
                            try {
                                val browserPackage = CustomTabsClient.getPackageName(context, null)
                                if (browserPackage == null) {
                                    launchFailed = true
                                } else {
                                    val tab = CustomTabsIntent.Builder()
                                        .setShowTitle(true)
                                        .build()
                                    // Explicit package avoids launching a provider's native app through an app link.
                                    // No NEW_TASK flag: Back / close returns to AntiGem.
                                    tab.intent.setPackage(browserPackage)
                                    tab.launchUrl(context, Uri.parse(provider.url))
                                }
                            } catch (_: ActivityNotFoundException) {
                                launchFailed = true
                            } catch (_: SecurityException) {
                                launchFailed = true
                            }
                        }
                    ) {
                        Text(provider.name)
                    }
                }
            }
        }
        if (launchFailed) {
            Text(
                L.aiWebHub.noBrowser,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}
