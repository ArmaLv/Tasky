package com.tasky.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.tasky.app.ui.edit.TaskEditScreen
import com.tasky.app.ui.lists.ListsScreen
import com.tasky.app.ui.search.SearchScreen
import com.tasky.app.ui.settings.SettingsScreen
import com.tasky.app.ui.tasks.TasksScreen

@Composable
fun TaskyNavHost() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Destinations.LISTS) {

        composable(Destinations.LISTS) {
            ListsScreen(
                onOpenList = { listId -> navController.navigate(Destinations.tasks(listId)) },
                onOpenSearch = { navController.navigate(Destinations.SEARCH) },
                onOpenSettings = { navController.navigate(Destinations.SETTINGS) },
            )
        }

        composable(Destinations.SETTINGS) {
            SettingsScreen(onBack = { navController.popBackStack() })
        }

        composable(Destinations.SEARCH) {
            SearchScreen(
                onBack = { navController.popBackStack() },
                onOpenTask = { listId, taskId ->
                    navController.navigate(Destinations.edit(listId, taskId))
                },
            )
        }

        composable(
            route = "${Destinations.TASKS}/{${Destinations.ARG_LIST_ID}}",
            arguments = listOf(
                navArgument(Destinations.ARG_LIST_ID) { type = NavType.StringType },
            ),
        ) { backStackEntry ->
            val listId = backStackEntry.arguments
                ?.getString(Destinations.ARG_LIST_ID)?.toLongOrNull() ?: 0L
            TasksScreen(
                onBack = { navController.popBackStack() },
                onAddTask = { navController.navigate(Destinations.edit(listId, 0L)) },
                onOpenTask = { taskId -> navController.navigate(Destinations.edit(listId, taskId)) },
            )
        }

        composable(
            route = "${Destinations.EDIT}/{${Destinations.ARG_LIST_ID}}/{${Destinations.ARG_TASK_ID}}",
            arguments = listOf(
                navArgument(Destinations.ARG_LIST_ID) { type = NavType.StringType },
                navArgument(Destinations.ARG_TASK_ID) { type = NavType.StringType },
            ),
        ) {
            TaskEditScreen(onDone = { navController.popBackStack() })
        }
    }
}
