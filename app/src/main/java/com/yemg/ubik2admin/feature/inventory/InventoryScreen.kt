package com.yemg.ubik2admin.feature.inventory

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yemg.ubik2admin.core.designsystem.FilterRow
import com.yemg.ubik2admin.core.designsystem.Notice
import com.yemg.ubik2admin.domain.Product
import com.yemg.ubik2admin.domain.StockState
import com.yemg.ubik2admin.feature.products.PFilter
import com.yemg.ubik2admin.feature.products.ProductsViewModel
import com.yemg.ubik2admin.feature.products.StockMode

@Composable
fun InventoryScreen(vm: ProductsViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val ops by vm.ops.collectAsStateWithLifecycle()
    val snack = remember { SnackbarHostState() }
    LaunchedEffect(ui.message) { ui.message?.let { snack.showSnackbar(it); vm.clearMessage() } }
    var filter by remember { mutableIntStateOf(0) }
    var target by remember { mutableStateOf<Pair<Product, StockMode>?>(null) }
    val filters = listOf(PFilter.ALL, PFilter.OUT, PFilter.LOW, PFilter.UNKNOWN)

    Scaffold(contentWindowInsets = WindowInsets(0, 0, 0, 0), snackbarHost = { SnackbarHost(snack) }) { pad ->
        Column(Modifier.padding(pad)) {
            FilterRow(filters.map { it.label }, filter, { filter = it }, vm::refresh)
            Notice(ui.fromCache, ui.lastSync, ui.error)
            LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (ops.isNotEmpty()) item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Text("Operaciones sin confirmar", fontWeight = FontWeight.Bold)
                            ops.forEach {
                                val st = when (it.status) {
                                    "PENDING" -> "Pendiente de confirmación"
                                    "CONFLICT" -> "Conflicto: ${it.lastError}"
                                    else -> "Rechazada: ${it.lastError}"
                                }
                                Text("${it.label} — $st", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                items(ui.visible(filters[filter]), key = { it.id }) { p ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Text(p.name, fontWeight = FontWeight.Bold)
                            Text(
                                if (p.stock == null) "Existencia pendiente de confirmación"
                                else "Físico: ${p.stock} · Reservado: ${p.reserved ?: 0} · Disponible: ${p.available}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Text(
                                p.stockState.label, style = MaterialTheme.typography.labelMedium,
                                color = if (p.stockState == StockState.OK) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedButton({ target = p to StockMode.IN }) { Text("Entrada") }
                                OutlinedButton({ target = p to StockMode.OUT }) { Text("Salida") }
                                OutlinedButton({ target = p to StockMode.SET }) { Text("Ajustar") }
                            }
                        }
                    }
                }
            }
        }
    }

    target?.let { (p, mode) ->
        var q by remember { mutableStateOf("") }
        val n = q.toIntOrNull()
        val tooMuch = mode == StockMode.OUT && n != null && p.available != null && n > p.available!!
        val valid = n != null && (if (mode == StockMode.SET) n >= 0 else n > 0) && !tooMuch
        AlertDialog(
            onDismissRequest = { target = null },
            title = { Text(when (mode) { StockMode.IN -> "Registrar entrada"; StockMode.OUT -> "Registrar salida"; StockMode.SET -> "Ajustar existencia" }) },
            text = {
                Column {
                    Text(p.name)
                    OutlinedTextField(q, { q = it.filter(Char::isDigit) }, label = { Text("Cantidad") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    if (tooMuch) Text("Excede la disponibilidad conocida", color = MaterialTheme.colorScheme.error)
                    Text("El servidor validará y confirmará la operación.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton({ vm.stock(p, mode, n!!); target = null }, enabled = valid) { Text("Enviar") } },
            dismissButton = { TextButton({ target = null }) { Text("Cancelar") } },
        )
    }
}
