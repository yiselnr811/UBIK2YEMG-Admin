package com.yemg.ubik2admin.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yemg.ubik2admin.BuildConfig
import com.yemg.ubik2admin.core.AppContainer
import com.yemg.ubik2admin.core.designsystem.formatTime
import com.yemg.ubik2admin.domain.Session
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(c: AppContainer, session: Session, pending: Int) {
    val scope = rememberCoroutineScope()
    val theme by c.prefs.themeMode.collectAsStateWithLifecycle(0)
    val last by c.prefs.lastSync.collectAsStateWithLifecycle(null)
    Column(Modifier.padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(session.userName, style = MaterialTheme.typography.titleLarge)
        Text("${session.roleLabel}${session.businessName?.let { " · $it" } ?: ""}")
        Text("Servidor: ${BuildConfig.BASE_URL}", style = MaterialTheme.typography.bodySmall)
        Text("Versión ${BuildConfig.VERSION_NAME} · Última sincronización: ${formatTime(last)}", style = MaterialTheme.typography.bodySmall)
        Text("Tema", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Sistema", "Claro", "Oscuro").forEachIndexed { i, l ->
                FilterChip(theme == i, { scope.launch { c.prefs.setTheme(i) } }, { Text(l) })
            }
        }
        OutlinedButton({ c.sync.schedule() }, Modifier.fillMaxWidth()) { Text("Sincronizar ahora ($pending pendiente(s))") }
        if (pending > 0) Text("Cerrar sesión descarta las operaciones pendientes de este dispositivo.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        Button({ scope.launch { c.repo.logout() } }, Modifier.fillMaxWidth()) { Text("Cerrar sesión") }
    }
}
