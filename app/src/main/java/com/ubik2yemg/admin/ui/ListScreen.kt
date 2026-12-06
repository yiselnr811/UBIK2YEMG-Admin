package com.ubik2yemg.admin.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ubik2yemg.admin.data.Producto

@Composable
fun ListScreen(vm: ProductoViewModel) {
    val productos by vm.productos.collectAsState()
    var confirm by remember { mutableStateOf<Producto?>(null) }
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Productos", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            Button(onClick = { vm.load() }) { Text("Actualizar") }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(productos) { p ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(p.nombre, style = MaterialTheme.typography.titleMedium)
                            Text("${p.precio} · ${p.categoria}")
                            Text(if (p.disponible) "Disponible" else "No disponible")
                        }
                        TextButton(onClick = { confirm = p }) { Text("Eliminar") }
                    }
                }
            }
        }
    }
    confirm?.let { p ->
        AlertDialog(onDismissRequest = { confirm = null }, title = { Text("Eliminar producto") },
            text = { Text("¿Eliminar ${p.nombre}?") },
            confirmButton = { TextButton(onClick = { vm.delete(p); confirm = null }) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Cancelar") } })
    }
}
