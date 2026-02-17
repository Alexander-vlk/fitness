package com.example.fitness

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.fitness.data.DatabaseProvider
import com.example.fitness.screens.ClientScreen
import com.example.fitness.screens.MembershipScreen
import com.example.fitness.screens.VisitScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    FitnessApp()
                }
            }
        }
    }
}

@Composable
fun FitnessApp() {
    val context = LocalContext.current
    val database = remember { DatabaseProvider.getDatabase(context) }
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "clients"
    ) {
        composable("clients") {
            ClientScreen(
                db = database,
                onNavigateToMembership = { client ->
                    navController.navigate("membership/${client.id}")
                }
            )
        }

        composable(
            route = "membership/{clientId}",
            arguments = listOf(navArgument("clientId") { type = NavType.IntType })
        ) { backStackEntry ->
            val clientId = backStackEntry.arguments?.getInt("clientId") ?: return@composable

            var client by remember { mutableStateOf<com.example.fitness.data.Client?>(null) }

            LaunchedEffect(clientId) {
                client = withContext(Dispatchers.IO) {
                    database.dao().getClientById(clientId)
                }
            }

            client?.let {
                MembershipScreen(
                    db = database,
                    client = it,
                    onNavigateToVisits = { membership ->
                        navController.navigate("visits/${membership.id}")
                    },
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable(
            route = "visits/{membershipId}",
            arguments = listOf(navArgument("membershipId") { type = NavType.IntType })
        ) { backStackEntry ->
            val membershipId = backStackEntry.arguments?.getInt("membershipId") ?: return@composable

            var membership by remember { mutableStateOf<com.example.fitness.data.Membership?>(null) }

            LaunchedEffect(membershipId) {
                membership = withContext(Dispatchers.IO) {
                    database.dao().getMembershipById(membershipId)
                }
            }

            membership?.let {
                VisitScreen(
                    db = database,
                    membership = it,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}