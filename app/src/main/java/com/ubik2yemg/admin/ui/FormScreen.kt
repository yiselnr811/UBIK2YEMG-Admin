package com.ubik2yemg.admin.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ubik2yemg.admin.data.Producto

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormScreen(vm: ProductoViewModel) {
    var nombre by remember { mutableStateOf("") }
    var precio by remember { mutableStateOf("") }
    var categoria by remember { mutableStateOf("Alimentos") }
    var tipoMed by remember { mutableStateOf("") }
    var oferta by remember { mutableStateOf(false) }
    var disponible by remember { mutableStateOf(true) }
    var expanded by remember { mutableStateOf(false) }
    val categorias = listOf("Alimentos", "Bebidas", "Higiene", "Medicamentos", "Hogar", "Otros")
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Nuevo producto", style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(nombre, { nombre = it }, label = { Text("Nombre") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(precio, { precio = it }, label = { Text("Precio") }, modifier = Modifier.fillMaxWidth())
        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
            OutlinedTextField(categoria, {}, readOnly = true, label = { Text("Categoría") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                modifier = Modifier.menuAnchor().fillMaxWidth())
            ExposedDropdownMenu(expanded, { expanded = false }) {
                categorias.forEach { item -> DropdownMenuItem(text = { Text(item) }, onClick = { categoria = item; expanded = false }) }
            }
        }
        OutlinedTextField(tipoMed, { tipoMed = it }, label = { Text("Tipo de medicamento (si aplica)") }, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) { Text("En oferta"); Spacer(Modifier.weight(1f)); Switch(oferta, { oferta = it }) }
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) { Text("Disponible"); Spacer(Modifier.weight(1f)); Switch(disponible, { disponible = it }) }
        Button(onClick = {
            vm.save(Producto(nombre = nombre.trim(), precio = precio.toDouble(), categoria = categoria,
                tipo_medicamento = tipoMed.trim().ifBlank { null }, en_oferta = oferta, disponible = disponible))
            nombre = ""; precio = ""; tipoMed = ""; oferta = false; disponible = true
        }, enabled = nombre.isNotBlank() && precio.toDoubleOrNull()?.let { it >= 0.0 } == true, modifier = Modifier.fillMaxWidth()) {
            Text("Guardar producto")
        }
    }
}
