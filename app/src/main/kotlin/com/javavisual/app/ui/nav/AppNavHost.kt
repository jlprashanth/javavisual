package com.javavisual.app.ui.nav

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.javavisual.app.R

@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val destination = backStack?.destination

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = destination?.hasRoute<LearnRoute>() == true,
                    onClick = { navController.navigateTab(LearnRoute) },
                    icon = {},
                    label = { Text(stringResource(R.string.tab_learn)) },
                    alwaysShowLabel = true,
                )
                NavigationBarItem(
                    selected = destination?.hasRoute<LabRoute>() == true,
                    onClick = { navController.navigateTab(LabRoute) },
                    icon = {},
                    label = { Text(stringResource(R.string.tab_lab)) },
                    alwaysShowLabel = true,
                )
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = LearnRoute,
            modifier = Modifier.padding(padding),
        ) {
            composable<LearnRoute> { Centered(stringResource(R.string.learn_empty)) }
            composable<LabRoute> { Centered(stringResource(R.string.lab_title)) }
        }
    }
}

private fun NavController.navigateTab(route: Any) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun Centered(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text)
    }
}
