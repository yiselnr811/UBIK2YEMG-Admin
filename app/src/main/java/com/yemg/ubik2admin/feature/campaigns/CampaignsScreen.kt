package com.yemg.ubik2admin.feature.campaigns

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yemg.ubik2admin.core.common.bool
import com.yemg.ubik2admin.core.common.id
import com.yemg.ubik2admin.core.common.str
import com.yemg.ubik2admin.core.designsystem.Notice
import com.yemg.ubik2admin.core.network.ApiRoutes
import com.yemg.ubik2admin.feature.ResourceViewModel
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Canales oficiales (Telegram / WhatsApp Business) y campañas. La app nunca ve ni guarda tokens de canales. */
@Composable
fun CampaignsScreen(channels: ResourceViewModel, campaigns: ResourceViewModel) {
    val ch by channels.ui.collectAsStateWithLifecycle()
    val cp by campaigns.ui.collectAsStateWithLifecycle()
    val snack = remember { SnackbarHostState() }
    LaunchedEffect(ch.message) { ch.message?.let { snack.showSnackbar(it); channels.clearMessage() } }

    Scaffold(contentWindowInsets = WindowInsets(0, 0, 0, 0), snackbarHost = { SnackbarHost(snack) }) { pad ->
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { Text("Canales", style = MaterialTheme.typography.titleMedium); Notice(ch.fromCache, ch.lastSync, ch.error) }
            if (ch.items.isEmpty() && !ch.loading) item { Text("Sin canales configurados.", style = MaterialTheme.typography.bodySmall) }
            items(ch.items) { c ->
                val id = c.id() ?: return@items
                val enabled = c.bool("enabled", "active", "activo") ?: false
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(c.str("name", "nombre", "type", "channel") ?: id, Modifier.weight(1f), fontWeight = FontWeight.Bold)
                            Switch(enabled, { v -> channels.mutate("CHANNEL", "Canal $id: ${if (v) "activar" else "desactivar"}", "PATCH", ApiRoutes.channel(id), buildJsonObject { put("enabled", v) }) })
                        }
                        TextButton({ channels.mutate("CHANNEL", "Canal $id: revocar autorización", "PATCH", ApiRoutes.channel(id), buildJsonObject { put("authorized", false) }) }) { Text("Revocar autorización") }
                    }
                }
            }
            item { Text("Campañas y publicaciones", style = MaterialTheme.typography.titleMedium); Notice(cp.fromCache, cp.lastSync, cp.error) }
            if (cp.items.isEmpty() && !cp.loading) item { Text("Sin campañas.", style = MaterialTheme.typography.bodySmall) }
            items(cp.items) { c ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(c.str("name", "nombre", "title") ?: "Campaña", fontWeight = FontWeight.Bold)
                        Text("${c.str("channel", "canal") ?: "—"} · ${c.str("status", "estado") ?: "—"}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
