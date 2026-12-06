package com.ubik2yemg.admin.ui

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.ubik2yemg.admin.data.Producto
import java.util.Locale

@Composable
fun CatalogScreen(vm: ProductoViewModel) {
    val productos by vm.productos.collectAsState()
    val context = LocalContext.current

    var mensaje by remember { mutableStateOf("") }

    LaunchedEffect(productos) {
        mensaje = generarCatalogo(productos)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "Catálogo comercial",
            style = MaterialTheme.typography.headlineSmall
        )

        Text(
            "Genera un mensaje de productos y compártelo " +
                "con tus grupos de WhatsApp o Telegram."
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { vm.load() },
                modifier = Modifier.weight(1f)
            ) {
                Text("Actualizar")
            }

            OutlinedButton(
                onClick = { mensaje = generarCatalogo(productos) },
                modifier = Modifier.weight(1f)
            ) {
                Text("Generar")
            }
        }

        Text(
            "Mensaje editable",
            style = MaterialTheme.typography.titleMedium
        )

        OutlinedTextField(
            value = mensaje,
            onValueChange = { mensaje = it },
            modifier = Modifier
                .fillMaxWidth()
                .height(360.dp),
            label = { Text("Texto del catálogo") },
            placeholder = { Text("Tu catálogo aparecerá aquí") }
        )

        Button(
            onClick = {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, mensaje)
                }

                context.startActivity(
                    Intent.createChooser(intent, "Compartir catálogo")
                )
            },
            enabled = mensaje.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Compartir con WhatsApp o Telegram")
        }

        Text(
            "Productos incluidos: ${productos.size}",
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

private fun generarCatalogo(productos: List<Producto>): String {
    return buildString {
        appendLine("🛍️ *CATÁLOGO COMERCIAL UBIK2YEMG*")
        appendLine()
        appendLine("¡Bienvenido a nuestro catálogo!")
        appendLine("Consulta nuestros productos y ofertas.")
        appendLine()

        if (productos.isEmpty()) {
            appendLine("No hay productos disponibles en este momento.")
        } else {
            productos.forEach { producto ->
                appendLine("━━━━━━━━━━━━━━━━━━")
                appendLine("📦 *${producto.nombre}*")
                appendLine("🏷️ Categoría: ${producto.categoria}")
                appendLine(
                    "💰 Precio: ${
                        String.format(Locale.getDefault(), "%.2f", producto.precio)
                    } CUP"
                )

                producto.tipo_medicamento
                    ?.takeIf { it.isNotBlank() }
                    ?.let { appendLine("💊 Tipo: $it") }

                if (producto.en_oferta) {
                    appendLine("🔥 ¡PRODUCTO EN OFERTA!")
                }

                appendLine(
                    if (producto.disponible) {
                        "✅ Disponible"
                    } else {
                        "❌ Agotado temporalmente"
                    }
                )
                appendLine()
            }
        }

        appendLine("📲 Escríbenos para realizar tu pedido.")
        appendLine("🛒 ¡Gracias por elegir UBIK2YEMG!")
    }
}
