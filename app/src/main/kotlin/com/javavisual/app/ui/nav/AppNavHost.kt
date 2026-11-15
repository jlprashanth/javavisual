package com.javavisual.app.ui.nav

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.javavisual.app.R
import com.javavisual.app.ui.lab.LabScreen
import com.javavisual.app.ui.learn.LearnScreen
import com.javavisual.app.ui.lesson.LessonScreen
import com.javavisual.app.ui.settings.SettingsScreen

@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val destination = backStack?.destination

    Scaffold(
        bottomBar = {
            // A lesson has the whole screen, and so has Settings.
            if (destination?.hasRoute<LessonRoute>() != true && destination?.hasRoute<SettingsRoute>() != true) NavigationBar {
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
            // Consumed here so the Lab can add only what the keyboard still covers.
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
        ) {
            composable<LearnRoute> {
                LearnScreen(
                    onOpenLesson = { id -> navController.navigate(LessonRoute(id)) { launchSingleTop = true } },
                    onOpenSettings = { navController.navigate(SettingsRoute) { launchSingleTop = true } },
                )
            }
            composable<LessonRoute> { entry ->
                LessonScreen(
                    entry.toRoute<LessonRoute>().lessonId,
                    onBack = { navController.popBackStack<LearnRoute>(inclusive = false) },
                    // The next lesson takes the place of the passed one: Back still leads to the list.
                    onOpenLesson = { id ->
                        navController.navigate(LessonRoute(id)) {
                            popUpTo(LearnRoute)
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable<LabRoute> { LabScreen() }
            composable<SettingsRoute> { SettingsScreen(onBack = { navController.popBackStack<LearnRoute>(inclusive = false) }) }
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
