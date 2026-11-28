package ai.antigem.ui.browser

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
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
 * Launches official chat websites in an external handler. Never loads account
 * sessions in AntiGem's agent-controlled WebView or reads authentication data.
 */
@Composable
internal fun AiWebHub() {
    val context = LocalContext.current
    var launchFailed by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("AI Web Hub", style = MaterialTheme.typography.titleMedium)
        Text(
            "Official chats · Sign in with your existing account. Opens outside the agent browser.",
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
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(provider.url))
                                .addCategory(Intent.CATEGORY_BROWSABLE)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            try {
                                context.startActivity(intent)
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
                "No compatible browser or app could open this link. Install or enable a browser.",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}
