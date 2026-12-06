package com.yemg.ubik2admin.feature.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yemg.ubik2admin.core.common.statPairs
import com.yemg.ubik2admin.core.designsystem.Notice
import com.yemg.ubik2admin.core.designsystem.StatCard
import com.yemg.ubik2admin.domain.Session
import com.yemg.ubik2admin.domain.StockState
import com.yemg.ubik2admin.feature.ResourceViewModel
import com.yemg.ubik2admin.feature.products.ProductsViewModel

/** Solo muestra datos reales: contadores derivados de productos del servidor + estadísticas devueltas por el servidor. */
@Composable
fun HomeScreen(stats: ResourceViewModel, products: ProductsViewModel, session: Session) {
    val s by stats.ui.collectAsStateWithLifecycle()
    val p by products.ui.collectAsStateWithLifecycle()
    val pairs = s.root.statPairs()
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Hola, ${session.userName}", style = MaterialTheme.typography.headlineSmall)
            Text(session.businessName ?: session.roleLabel, style = MaterialTheme.typography.bodyMedium)
        }
        item { Notice(s.fromCache, s.lastSync, s.error) }
        if (p.all.isNotEmpty()) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard("Productos", p.all.size.toString(), Modifier.weight(1f))
                    StatCard("Agotados", p.all.count { it.stockState == StockState.OUT }.toString(), Modifier.weight(1f))
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard("Existencia baja", p.all.count { it.stockState == StockState.LOW }.toString(), Modifier.weight(1f))
                    StatCard("Existencia pendiente", p.all.count { it.stockState == StockState.UNKNOWN }.toString(), Modifier.weight(1f))
                }
            }
        }
        if (pairs.isEmpty() && !s.loading) item { Text("El servidor no devolvió estadísticas.", style = MaterialTheme.typography.bodySmall) }
        items(pairs.chunked(2)) { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { StatCard(it.first, it.second, Modifier.weight(1f)) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}
