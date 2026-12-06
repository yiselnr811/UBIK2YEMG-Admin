package com.ubik2yemg.admin.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

@Composable
fun ConfigScreen(vm: ProductoViewModel) {
    var url by remember { mutableStateOf(vm.preferences.baseUrl) }
    var key by remember { mutableStateOf(vm.preferences.apiKey) }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Configuración API", style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(url, { url = it }, label = { Text("URL base API") }, placeholder = { Text("https://ubik2yemg.qzz.io/") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(key, { key = it }, label = { Text("API Key") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
        Button(onClick = { vm.config(url, key) }, enabled = url.startsWith("https://") && key.isNotBlank()) { Text("Guardar configuración") }
        Text("Usa la URL HTTPS de tu backend. La clave se envía en x-api-key.")
    }
}
