package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.SignalViewModel
import com.example.ui.screens.*
import com.example.ui.theme.CrowdSenseNetTheme
import com.example.ui.theme.DeepBlue
import com.example.ui.theme.TealCyan

class MainActivity : ComponentActivity() {
    
    // Obtain reference to our shared ViewModel bound to the activity
    private val viewModel: SignalViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        setContent {
            CrowdSenseNetTheme {
                val currentScreen by viewModel.currentScreen.collectAsState()

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        // Display the navigation bar only when NOT on the splash screen
                        if (currentScreen != "splash") {
                            CrowdSenseNavigationBar(
                                currentScreen = currentScreen,
                                onTabSelected = { screenRoute ->
                                    viewModel.navigateTo(screenRoute)
                                }
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (currentScreen) {
                            "splash" -> SplashScreen(viewModel)
                            "home" -> HomeScreen(viewModel)
                            "map" -> MapScreen(viewModel)
                            "history" -> HistoryScreen(viewModel)
                            "settings" -> SettingsScreen(viewModel)
                            else -> HomeScreen(viewModel)
                        }
                    }
                }
            }
        }
    }
}

// Navigation structure (page 55 design spec aligned with user attachment)
sealed class AppTab(val route: String, val icon: ImageVector, val label: String) {
    object Home : AppTab("home", Icons.Default.Home, "Home")
    object Map : AppTab("map", Icons.Default.Map, "Stats")
    object History : AppTab("history", Icons.Default.History, "Uploads")
    object Settings : AppTab("settings", Icons.Default.Settings, "Settings")
}

@Composable
fun CrowdSenseNavigationBar(
    currentScreen: String,
    onTabSelected: (String) -> Unit
) {
    val tabs = listOf(AppTab.Home, AppTab.Map, AppTab.History, AppTab.Settings)

    // Deep Royal Blue background as specified on page 33: "The bar has a Deep Royal Blue background"
    NavigationBar(
        tonalElevation = 8.dp,
        containerColor = DeepBlue,
        modifier = Modifier.testTag("app_navigation_bar")
    ) {
        tabs.forEach { tab ->
            val isSelected = currentScreen == tab.route
            NavigationBarItem(
                selected = isSelected,
                onClick = { onTabSelected(tab.route) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color.White,
                    selectedTextColor = Color.White,
                    unselectedIconColor = Color.White.copy(alpha = 0.55f),
                    unselectedTextColor = Color.White.copy(alpha = 0.55f),
                    indicatorColor = TealCyan.copy(alpha = 0.35f) // Active tab shown with a teal highlight / underline shape
                ),
                icon = {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label
                    )
                },
                label = {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                alwaysShowLabel = true
            )
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(text = "Hello $name!", modifier = modifier)
}
