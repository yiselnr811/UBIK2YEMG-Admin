package com.ubik2yemg.admin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ubik2yemg.admin.ui.*
import com.ubik2yemg.admin.ui.theme.UbikAdminTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            UbikAdminTheme {
                val vm: ProductoViewModel = viewModel()
                val message by vm.message.collectAsState()
                val snackbar = remember { SnackbarHostState() }
                val scope = rememberCoroutineScope()
                LaunchedEffect(message) {
                    message?.let { snackbar.showSnackbar(it); vm.clearMessage() }
                }
                var selected by remember { mutableIntStateOf(0) }
                Scaffold(snackbarHost = { SnackbarHost(snackbar) }, bottomBar = {
                    NavigationBar {
                        listOf("Productos", "Nuevo", "Config").forEachIndexed { index, label ->
                            NavigationBarItem(selected == index, { selected = index }, label = { Text(label) },
                                icon = { Text(listOf("▤", "+", "⚙")[index]) })
                        }
                    }
                }) { padding ->
                    Box(Modifier.padding(padding)) {
                        when (selected) {
                            0 -> ListScreen(vm)
                            1 -> FormScreen(vm)
                            else -> ConfigScreen(vm)
                        }
                    }
                }
            }
        }
    }
}
