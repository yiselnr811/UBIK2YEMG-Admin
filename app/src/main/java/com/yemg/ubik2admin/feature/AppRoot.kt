package com.yemg.ubik2admin.feature

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.yemg.ubik2admin.core.AppContainer
import com.yemg.ubik2admin.core.designsystem.SyncBanner
import com.yemg.ubik2admin.core.designsystem.UbikTheme
import com.yemg.ubik2admin.core.network.ApiRoutes
import com.yemg.ubik2admin.domain.Session
import com.yemg.ubik2admin.feature.analytics.AnalyticsScreen
import com.yemg.ubik2admin.feature.auth.LoginScreen
import com.yemg.ubik2admin.feature.campaigns.CampaignsScreen
import com.yemg.ubik2admin.feature.catalog.CatalogScreen
import com.yemg.ubik2admin.feature.dashboard.HomeScreen
import com.yemg.ubik2admin.feature.inventory.InventoryScreen
import com.yemg.ubik2admin.feature.orders.OrdersScreen
import com.yemg.ubik2admin.feature.products.ProductsScreen
import com.yemg.ubik2admin.feature.products.ProductsViewModel
import com.yemg.ubik2admin.feature.settings.SettingsScreen

@Composable
fun AppRoot(c: AppContainer) {
    val mode by c.prefs.themeMode.collectAsStateWithLifecycle(0)
    val session by c.session.session.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { c.repo.validateSession() }
    UbikTheme(mode) {
        Surface(Modifier.fillMaxSize()) {
            val s = session
            if (s == null) LoginScreen(c) else MainScaffold(c, s)
        }
    }
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("home", "Resumen", Icons.Filled.Dashboard),
    Tab("products", "Productos", Icons.Filled.Category),
    Tab("inventory", "Inventario", Icons.Filled.Inventory2),
    Tab("orders", "Pedidos", Icons.Filled.ShoppingCart),
    Tab("more", "Más", Icons.Filled.MoreHoriz),
)
private val moreRoutes = listOf(
    Tab("catalog", "Mi catálogo", Icons.Filled.Storefront),
    Tab("campaigns", "Difusión", Icons.Filled.Campaign),
    Tab("analytics", "Estadísticas", Icons.Filled.BarChart),
    Tab("settings", "Configuración", Icons.Filled.Settings),
)

@Composable
private fun resVm(c: AppContainer, token: String, path: String, key: String): ResourceViewModel =
    viewModel(key = "$key-$token", factory = viewModelFactory { initializer { ResourceViewModel(c.repo, path, key) } })

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainScaffold(c: AppContainer, session: Session) {
    val nav = rememberNavController()
    val tok = session.token
    val online by remember { c.connectivity.observe() }.collectAsStateWithLifecycle(true)
    val last by c.prefs.lastSync.collectAsStateWithLifecycle(null)
    val productsVm: ProductsViewModel = viewModel(key = "products-$tok", factory = viewModelFactory { initializer { ProductsViewModel(c.repo, c.db.dao()) } })
    val ops by productsVm.ops.collectAsStateWithLifecycle()
    val pending = ops.count { it.status == "PENDING" }
    val route by nav.currentBackStackEntryAsState()
    val current = route?.destination?.route
    val sub = moreRoutes.firstOrNull { it.route == current }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(sub?.label ?: "UBIK2YEMG Admin") },
                    navigationIcon = { if (sub != null) IconButton({ nav.popBackStack() }) { Icon(Icons.Filled.ArrowBack, "Volver") } },
                )
                SyncBanner(online, pending, last)
            }
        },
        bottomBar = {
            NavigationBar {
                tabs.forEach { t ->
                    NavigationBarItem(
                        selected = current == t.route || (t.route == "more" && sub != null),
                        onClick = { nav.goTab(t.route) },
                        icon = { Icon(t.icon, t.label) }, label = { Text(t.label) },
                    )
                }
            }
        },
    ) { pad ->
        NavHost(nav, "home", Modifier.padding(pad)) {
            composable("home") { HomeScreen(resVm(c, tok, ApiRoutes.STATS, "stats"), productsVm, session) }
            composable("products") { ProductsScreen(productsVm, session) }
            composable("inventory") { InventoryScreen(productsVm) }
            composable("orders") { OrdersScreen(resVm(c, tok, ApiRoutes.ORDERS, "orders")) }
            composable("more") {
                Column { moreRoutes.forEach { m -> ListItem(headlineContent = { Text(m.label) }, leadingContent = { Icon(m.icon, null) }, modifier = Modifier.clickable { nav.navigate(m.route) }) } }
            }
            composable("catalog") { CatalogScreen(productsVm) }
            composable("campaigns") { CampaignsScreen(resVm(c, tok, ApiRoutes.CHANNELS, "channels"), resVm(c, tok, ApiRoutes.CAMPAIGNS, "campaigns")) }
            composable("analytics") { AnalyticsScreen(resVm(c, tok, ApiRoutes.ANALYTICS, "analytics")) }
            composable("settings") { SettingsScreen(c, session, pending) }
        }
    }
}

private fun NavHostController.goTab(route: String) = navigate(route) {
    popUpTo("home") { saveState = true }
    launchSingleTop = true
    restoreState = true
}
