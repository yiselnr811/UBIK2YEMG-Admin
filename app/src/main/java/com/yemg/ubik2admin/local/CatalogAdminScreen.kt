@file:OptIn(ExperimentalMaterial3Api::class)

package com.yemg.ubik2admin.local

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/** Pantalla única de administración del catálogo, 100 % local. */
@Composable
fun CatalogAdminScreen(vm: CatalogViewModel = viewModel()) {
    val ctx = LocalContext.current
    val products by vm.products.collectAsStateWithLifecycle()
    val cats by vm.categories.collectAsStateWithLifecycle()
    val pending by vm.pending.collectAsStateWithLifecycle()
    val failed by vm.failed.collectAsStateWithLifecycle()
    val msg by vm.message.collectAsStateWithLifecycle()
    val snack = remember { SnackbarHostState() }
    LaunchedEffect(msg) { msg?.let { snack.showSnackbar(it); vm.clearMessage() } }

    var filter by remember { mutableStateOf("TODOS") }
    var editing by remember { mutableStateOf<LProduct?>(null) }
    var creating by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var showCats by remember { mutableStateOf(false) }
    var showConfig by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf(false) }

    val exportL = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { u -> u?.let(vm::exportBackup) }
    val importL = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> u?.let(vm::importBackup) }

    val cur = vm.prefs.currency
    val shown = products.filter {
        when (filter) {
            "TODOS" -> true
            "AGOTADOS" -> it.stock == 0
            "INACTIVOS" -> !it.active
            else -> it.category == filter
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snack) },
        topBar = {
            TopAppBar(title = { Text("Catálogo") }, actions = {
                TextButton({ menu = true }) { Text("Menú") }
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem({ Text("Vista previa (texto)") }, { menu = false; preview = true })
                    DropdownMenuItem({ Text("Compartir PDF") }, {
                        menu = false
                        CatalogExport.sharePdf(ctx, CatalogExport.pdf(ctx, vm.prefs.businessName, cur, products, pending > 0))
                    })
                    DropdownMenuItem({ Text("Categorías") }, { menu = false; showCats = true })
                    DropdownMenuItem({ Text("Guardar respaldo") }, { menu = false; exportL.launch("catalogo-respaldo.json") })
                    DropdownMenuItem({ Text("Importar respaldo") }, { menu = false; importL.launch(arrayOf("*/*")) })
                    DropdownMenuItem({ Text("Negocio y moneda") }, { menu = false; showConfig = true })
                }
            })
        },
        floatingActionButton = { FloatingActionButton({ creating = true }) { Text("+") } }
    ) { pad ->
        Column(Modifier.padding(pad).padding(horizontal = 12.dp)) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp)) {
                    Text("Modo local", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "$pending cambio(s) en cola, envío desactivado" + if (failed > 0) " · $failed con error" else "",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (listOf("TODOS", "AGOTADOS", "INACTIVOS") + cats).forEach {
                    FilterChip(filter == it, { filter = it }, { Text(it, maxLines = 1) })
                }
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(bottom = 80.dp)) {
                items(shown, key = { it.id }) { p ->
                    Card(Modifier.fillMaxWidth().clickable { editing = p }) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(p.name, style = MaterialTheme.typography.titleMedium)
                                Text("${CatalogExport.price(p.price, cur)} · Existencia: ${p.stock}" + (p.category?.let { " · $it" } ?: ""))
                                Text(
                                    when { !p.active -> "Desactivado"; p.stock == 0 -> "Agotado (oculto en catálogo)"; else -> "Visible en catálogo" },
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Switch(p.active, { vm.toggle(p) })
                        }
                    }
                }
            }
        }
    }

    if (creating || editing != null) ProductDialog(editing, cats, { creating = false; editing = null }, vm::save)
    if (preview) {
        val t = CatalogExport.text(vm.prefs.businessName, cur, products)
        AlertDialog({ preview = false }, title = { Text("Catálogo (texto)") },
            text = { Text(t, Modifier.heightIn(max = 360.dp).verticalScrollCompat()) },
            confirmButton = { TextButton({ CatalogExport.shareText(ctx, t) }) { Text("Compartir") } },
            dismissButton = { TextButton({ preview = false }) { Text("Cerrar") } })
    }
    if (showCats) CategoriesDialog(cats, { showCats = false }, vm::addCategory, vm::renameCategory)
    if (showConfig) ConfigDialog(vm.prefs.businessName, vm.prefs.currency, { showConfig = false }, vm::saveConfig)
}

@Composable
private fun Modifier.verticalScrollCompat(): Modifier = this.then(Modifier.verticalScroll(rememberScrollState()))

@Composable
private fun ProductDialog(
    p: LProduct?, cats: List<String>, onClose: () -> Unit,
    onSave: (String?, String, String, String, String?, Boolean, (String?) -> Unit) -> Unit
) {
    var name by remember { mutableStateOf(p?.name ?: "") }
    var price by remember { mutableStateOf(p?.price?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() } ?: "") }
    var stock by remember { mutableStateOf(p?.stock?.toString() ?: "0") }
    var cat by remember { mutableStateOf(p?.category ?: "") }
    var active by remember { mutableStateOf(p?.active ?: true) }
    var err by remember { mutableStateOf<String?>(null) }
    AlertDialog(onClose, title = { Text(if (p == null) "Nuevo producto" else "Editar producto") },
        text = {
            Column(Modifier.verticalScrollCompat(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Nombre") }, singleLine = true)
                OutlinedTextField(price, { price = it }, label = { Text("Precio") }, singleLine = true)
                OutlinedTextField(stock, { stock = it }, label = { Text("Existencia") }, singleLine = true)
                OutlinedTextField(cat, { cat = it }, label = { Text("Categoría") }, singleLine = true)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    cats.forEach { AssistChip({ cat = it }, { Text(it) }) }
                }
                Row(verticalAlignment = Alignment.CenterVertically) { Switch(active, { active = it }); Text("  Activo") }
                err?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton({ onSave(p?.id, name, price, stock, cat, active) { e -> if (e == null) onClose() else err = e } }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClose) { Text("Cancelar") } })
}

@Composable
private fun CategoriesDialog(cats: List<String>, onClose: () -> Unit, add: (String) -> Unit, rename: (String, String) -> Unit) {
    var text by remember { mutableStateOf("") }
    var target by remember { mutableStateOf<String?>(null) }
    AlertDialog(onClose, title = { Text("Categorías") },
        text = {
            Column {
                cats.forEach { c -> Text("• $c  (tocar para renombrar)", Modifier.clickable { target = c; text = c }.padding(4.dp)) }
                OutlinedTextField(text, { text = it }, singleLine = true,
                    label = { Text(target?.let { "Nuevo nombre para $it" } ?: "Nueva categoría") })
            }
        },
        confirmButton = { TextButton({ target?.let { rename(it, text) } ?: add(text); text = ""; target = null }) { Text("Aplicar") } },
        dismissButton = { TextButton(onClose) { Text("Cerrar") } })
}

@Composable
private fun ConfigDialog(business: String, currency: String, onClose: () -> Unit, onSave: (String, String) -> Unit) {
    var b by remember { mutableStateOf(business) }
    var c by remember { mutableStateOf(currency) }
    AlertDialog(onClose, title = { Text("Negocio y moneda") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(b, { b = it }, label = { Text("Nombre del negocio") }, singleLine = true)
                OutlinedTextField(c, { c = it }, label = { Text("Moneda (texto)") }, singleLine = true)
            }
        },
        confirmButton = { TextButton({ onSave(b, c); onClose() }) { Text("Guardar") } },
        dismissButton = { TextButton(onClose) { Text("Cancelar") } })
}
