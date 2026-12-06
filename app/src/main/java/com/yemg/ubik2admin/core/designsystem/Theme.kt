package com.yemg.ubik2admin.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Light = lightColorScheme(primary = Color(0xFF00A86B), secondary = Color(0xFF1565C0), onPrimary = Color.White)
private val Dark = darkColorScheme(primary = Color(0xFF4DD9A0), secondary = Color(0xFF90CAF9), onPrimary = Color(0xFF00382A))

@Composable
fun UbikTheme(mode: Int, content: @Composable () -> Unit) {
    val dark = when (mode) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }
    MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)
}

fun formatTime(ts: Long?): String =
    ts?.let { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(it)) } ?: "nunca"

fun money(price: Double?, currency: String): String = if (price == null) "Sin precio" else "%.2f %s".format(price, currency)

@Composable
fun SyncBanner(online: Boolean, pending: Int, lastSync: Long?) {
    val text = buildString {
        append(if (online) "En línea" else "Sin conexión")
        append(" · Última sincronización: ${formatTime(lastSync)}")
        if (pending > 0) append(" · $pending pendiente(s)")
    }
    Surface(
        color = if (online) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth(),
    ) { Text(text, Modifier.padding(horizontal = 12.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall) }
}

@Composable
fun Notice(fromCache: Boolean, lastSync: Long?, error: String?) {
    Column(Modifier.padding(horizontal = 16.dp)) {
        if (fromCache) Text("Datos en caché · ${formatTime(lastSync)}", style = MaterialTheme.typography.labelSmall)
        if (error != null) Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(Modifier.padding(14.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterRow(options: List<String>, selected: Int, onSelect: (Int) -> Unit, onRefresh: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        LazyRow(Modifier.weight(1f)) {
            itemsIndexed(options) { i, o ->
                FilterChip(selected = i == selected, onClick = { onSelect(i) }, label = { Text(o) }, modifier = Modifier.padding(end = 6.dp))
            }
        }
        IconButton(onClick = onRefresh) { Icon(Icons.Filled.Refresh, contentDescription = "Actualizar") }
    }
}
