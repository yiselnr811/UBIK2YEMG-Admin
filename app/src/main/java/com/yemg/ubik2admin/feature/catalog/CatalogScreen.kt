package com.yemg.ubik2admin.feature.catalog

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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yemg.ubik2admin.core.designsystem.Notice
import com.yemg.ubik2admin.core.designsystem.money
import com.yemg.ubik2admin.feature.products.ProductsViewModel

/** Dos estados independientes: catálogo individual (active) y marketplace general (published, solo si es elegible). */
@Composable
fun CatalogScreen(vm: ProductsViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val snack = remember { SnackbarHostState() }
    LaunchedEffect(ui.message) { ui.message?.let { snack.showSnackbar(it); vm.clearMessage() } }

    Scaffold(contentWindowInsets = WindowInsets(0, 0, 0, 0), snackbarHost = { SnackbarHost(snack) }) { pad ->
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { Notice(ui.fromCache, ui.lastSync, ui.error) }
            items(ui.all, key = { it.id }) { p ->
                val why = p.publicExclusion()
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(p.name, fontWeight = FontWeight.Bold)
                        Text("${money(p.price, p.currency)} · ${p.stockState.label}", style = MaterialTheme.typography.bodySmall)
                        Text(
                            if (why == null) "Elegible para catálogos públicos" else "Excluido de catálogos públicos: $why",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (why == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        )
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("Mi catálogo", Modifier.weight(1f))
                            Switch(p.active, { vm.toggleActive(p) })
                        }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("Marketplace general", Modifier.weight(1f))
                            Switch(p.published && why == null, { vm.setPublished(p, it) }, enabled = why == null || p.published)
                        }
                    }
                }
            }
        }
    }
}
