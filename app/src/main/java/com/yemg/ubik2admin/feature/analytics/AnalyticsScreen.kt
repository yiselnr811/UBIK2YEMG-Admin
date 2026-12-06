package com.yemg.ubik2admin.feature.analytics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yemg.ubik2admin.core.common.statPairs
import com.yemg.ubik2admin.core.designsystem.Notice
import com.yemg.ubik2admin.core.designsystem.StatCard
import com.yemg.ubik2admin.feature.ResourceViewModel

@Composable
fun AnalyticsScreen(vm: ResourceViewModel) {
    val s by vm.ui.collectAsStateWithLifecycle()
    val pairs = s.root.statPairs()
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Notice(s.fromCache, s.lastSync, s.error) }
        if (pairs.isEmpty() && !s.loading) item { Text("Sin estadísticas disponibles en el servidor.") }
        items(pairs.chunked(2)) { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { StatCard(it.first, it.second, Modifier.weight(1f)) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}
