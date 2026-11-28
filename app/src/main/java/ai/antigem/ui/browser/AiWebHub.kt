package ai.antigem.ui.browser

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.browser.customtabs.CustomTabsClient
import androidx.browser.customtabs.CustomTabsIntent
import ai.antigem.i18n.L
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/** Browser-owned sessions, kept outside the app and its agent shell. */
internal fun openOfficialBrowserTab(context: Context, provider: AiWebProvider): Boolean {
    return try {
        val browser = CustomTabsClient.getPackageName(context, null) ?: return false
        val tab = CustomTabsIntent.Builder().setShowTitle(true).build()
        tab.intent.setPackage(browser)
        tab.launchUrl(context, Uri.parse(provider.url))
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}

@Composable
internal fun AiWebHub(showTitle: Boolean = true) {
    val context = LocalContext.current
    var launchFailed by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<AiWebProvider?>(null) }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (showTitle) Text(L.aiWebHub.title, style = MaterialTheme.typography.titleMedium)
        Text(L.aiWebHub.description, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        AiWebProviders.all.chunked(2).forEach { providers ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                providers.forEach { provider ->
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        onClick = { launchFailed = false; selected = provider }
                    ) { Text(provider.name) }
                }
            }
        }
        if (launchFailed) {
            Text(L.aiWebHub.noBrowser, color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
        }
    }
    selected?.let { provider ->
        val canEmbed = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && provider.name != "Gemini"
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(provider.name) },
            text = { Text(if (canEmbed) L.aiWebHub.modeDescription else L.aiWebHub.browserRequired) },
            confirmButton = {
                TextButton(onClick = {
                    selected = null
                    launchFailed = !openOfficialBrowserTab(context, provider)
                }) { Text(L.aiWebHub.secureBrowser) }
            },
            dismissButton = {
                if (canEmbed) TextButton(onClick = {
                    selected = null
                    try {
                        context.startActivity(Intent(context, OfficialWebChatActivity::class.java)
                            .putExtra(OfficialWebChatActivity.EXTRA_PROVIDER, provider.name))
                    } catch (_: ActivityNotFoundException) {
                        launchFailed = true
                    } catch (_: SecurityException) {
                        launchFailed = true
                    }
                }) { Text(L.aiWebHub.embeddedMode) }
            }
        )
    }
}
