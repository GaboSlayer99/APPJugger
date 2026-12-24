package com.jugger.app.ui

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.jugger.app.ui.screens.HomeScreen
import com.jugger.app.ui.screens.MatchScreen
import com.jugger.app.ui.screens.MatchSetupScreen
import com.jugger.app.ui.screens.MatchSummaryScreen
import com.jugger.app.ui.screens.TeamsScreen

@Composable
fun JuggerNavGraph(viewModel: JuggerViewModel) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = "home") {
        composable("home") {
            HomeScreen(
                viewModel = viewModel,
                onNewMatch = { navController.navigate("setup") },
                onManageTeams = { navController.navigate("teams") },
                onOpenMatch = { id -> navController.navigate("match/$id") },
                onOpenSummary = { id -> navController.navigate("summary/$id") }
            )
        }

        composable("teams") {
            TeamsScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable("setup") {
            MatchSetupScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onManageTeams = { navController.navigate("teams") },
                onMatchCreated = { matchId ->
                    navController.navigate("match/$matchId") {
                        popUpTo("home")
                    }
                }
            )
        }

        composable(
            route = "match/{matchId}",
            arguments = listOf(navArgument("matchId") { type = NavType.LongType })
        ) { backStackEntry ->
            val matchId = backStackEntry.arguments?.getLong("matchId") ?: return@composable
            MatchScreen(
                matchId = matchId,
                viewModel = viewModel,
                onMatchFinished = { finishedId ->
                    navController.navigate("summary/$finishedId") {
                        popUpTo("home")
                    }
                }
            )
        }

        composable(
            route = "summary/{matchId}",
            arguments = listOf(navArgument("matchId") { type = NavType.LongType })
        ) { backStackEntry ->
            val matchId = backStackEntry.arguments?.getLong("matchId") ?: return@composable
            MatchSummaryScreen(
                matchId = matchId,
                viewModel = viewModel,
                onBackHome = {
                    navController.navigate("home") {
                        popUpTo("home") { inclusive = true }
                    }
                }
            )
        }
    }
}
