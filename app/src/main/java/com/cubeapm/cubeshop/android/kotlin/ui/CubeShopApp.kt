package com.cubeapm.cubeshop.android.kotlin.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.cubeapm.cubeshop.android.kotlin.Scenario
import com.cubeapm.cubeshop.android.kotlin.ScenarioRunner
import kotlinx.coroutines.launch

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("products", "Shop", Icons.Filled.Home),
    Tab("cart", "Cart", Icons.Filled.ShoppingCart),
    Tab("account", "Account", Icons.Filled.AccountCircle),
    Tab("scenarios", "Scenarios", Icons.Filled.Build),
)

@Composable
fun CubeShopApp(pendingScenario: Scenario?, onScenarioHandled: () -> Unit) {
    val navController = rememberNavController()
    val snackbar = remember { SnackbarHostState() }
    val backStack by navController.currentBackStackEntryAsState()
    val route = backStack?.destination?.route

    // Deep links run their scenario and show the outcome. Each runs in its own
    // coroutine so a new deep link does not cancel one still running.
    val scope = rememberCoroutineScope()
    LaunchedEffect(pendingScenario) {
        val scenario = pendingScenario ?: return@LaunchedEffect
        onScenarioHandled()
        scope.launch {
            val outcome = ScenarioRunner.run(scenario)
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar("${scenario.title}: $outcome")
        }
    }

    MaterialTheme {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                NavigationBar {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            modifier = Modifier.testTag("tab-${tab.route}"),
                            selected = route == tab.route,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo("products") { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            },
        ) { padding ->
            NavHost(navController, startDestination = "products", Modifier.padding(padding)) {
                composable("products") {
                    ProductsScreen(onOpen = { navController.navigate("product/${it.id}") })
                }
                composable(
                    "product/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.IntType }),
                ) { entry ->
                    ProductScreen(id = entry.arguments!!.getInt("id"))
                }
                composable("cart") { CartScreen() }
                composable("account") { AccountScreen() }
                composable("scenarios") { ScenariosScreen() }
            }
        }
    }
}
