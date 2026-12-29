package com.fuerza.app.ui

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.fuerza.app.R
import com.fuerza.app.ui.chat.ChatRoute
import com.fuerza.app.ui.exercise.ExerciseRoute
import com.fuerza.app.ui.history.HistoryRoute
import com.fuerza.app.ui.home.HomeRoute
import com.fuerza.app.ui.workout.WorkoutRoute

private enum class Tab(val route: String, val label: String, val icon: Int) {
    HOME("home", "Hoy", R.drawable.ic_today),
    CHAT("chat", "Asistente", R.drawable.ic_chat),
    HISTORY("history", "Historial", R.drawable.ic_history),
}

@Composable
fun FuerzaNavigation() {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val current = entry?.destination?.route

    Scaffold(
        bottomBar = {
            if (Tab.entries.any { it.route == current }) {
                NavigationBar {
                    Tab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = tab.route == current,
                            onClick = {
                                nav.navigate(tab.route) {
                                    popUpTo(Tab.HOME.route) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(nav, startDestination = Tab.HOME.route, modifier = Modifier.padding(padding).consumeWindowInsets(padding)) {
            composable(Tab.HOME.route) {
                HomeRoute(onOpenSession = { nav.navigate("session/$it") { launchSingleTop = true } })
            }
            composable(Tab.CHAT.route) { ChatRoute() }
            composable(Tab.HISTORY.route) { HistoryRoute() }
            composable("session/{sessionId}", listOf(navArgument("sessionId") { type = NavType.LongType })) {
                WorkoutRoute(
                    onExercise = { nav.navigate("exercise/$it") },
                    onClose = { nav.popBackStack(Tab.HOME.route, inclusive = false) },
                )
            }
            composable("exercise/{exerciseId}") { ExerciseRoute() }
        }
    }
}
