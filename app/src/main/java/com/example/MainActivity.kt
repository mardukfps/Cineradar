package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DoramaDetailScreen
import com.example.ui.screens.MyListScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.DoramaViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: DoramaViewModel by viewModels()

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                var currentTab by remember { mutableStateOf(0) } // 0 = Home, 1 = Lists, 2 = Notifications, 3 = Settings
                
                val selectedDorama by viewModel.selectedDorama.collectAsState()
                val isOfflineMode by viewModel.isOfflineMode.collectAsState()
                
                // Read notification logs to show a dynamic unread badge dot count
                val notifications by viewModel.notifications.collectAsState()
                val unreadCount = notifications.count { !it.isRead }

                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("main_scaffold"),
                    topBar = {
                        if (selectedDorama == null) {
                            CenterAlignedTopAppBar(
                                title = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "Dorama Tracker",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 20.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(text = "🌸", fontSize = 18.sp)
                                    }
                                },
                                actions = {
                                    // Quick Toggle Offline status
                                    IconButton(
                                        onClick = { viewModel.toggleOfflineMode() },
                                        modifier = Modifier.testTag("offline_toggle_btn")
                                    ) {
                                        Icon(
                                            imageVector = if (isOfflineMode) Icons.Default.CloudOff else Icons.Default.CloudQueue,
                                            contentDescription = "Modo Offline",
                                            tint = if (isOfflineMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                },
                                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.background
                                )
                            )
                        }
                    },
                    bottomBar = {
                        if (selectedDorama == null) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.background,
                                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                            ) {
                                // Tab 0: Home Catalogue & Search
                                NavigationBarItem(
                                    selected = currentTab == 0,
                                    onClick = { currentTab = 0 },
                                    icon = {
                                        Icon(
                                            imageVector = if (currentTab == 0) Icons.Filled.Movie else Icons.Outlined.Movie,
                                            contentDescription = "Catálogo"
                                        )
                                    },
                                    label = { Text("Catálogo", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                    modifier = Modifier.testTag("nav_catalog")
                                )

                                // Tab 1: Saved Lists & Favorites
                                NavigationBarItem(
                                    selected = currentTab == 1,
                                    onClick = { currentTab = 1 },
                                    icon = {
                                        Icon(
                                            imageVector = if (currentTab == 1) Icons.Filled.FormatListBulleted else Icons.Outlined.FormatListBulleted,
                                            contentDescription = "Minhas Listas"
                                        )
                                    },
                                    label = { Text("Minhas Listas", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                    modifier = Modifier.testTag("nav_mylists")
                                )

                                // Tab 2: Notifications Center
                                NavigationBarItem(
                                    selected = currentTab == 2,
                                    onClick = { currentTab = 2 },
                                    icon = {
                                        BadgedBox(
                                            badge = {
                                                if (unreadCount > 0) {
                                                    Badge(containerColor = MaterialTheme.colorScheme.primary) {
                                                        Text(unreadCount.toString())
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (currentTab == 2) Icons.Filled.Notifications else Icons.Outlined.Notifications,
                                                contentDescription = "Notificações"
                                            )
                                        }
                                    },
                                    label = { Text("Avisos", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                    modifier = Modifier.testTag("nav_alerts")
                                )

                                // Tab 3: Settings sync & Emulators
                                NavigationBarItem(
                                    selected = currentTab == 3,
                                    onClick = { currentTab = 3 },
                                    icon = {
                                        Icon(
                                            imageVector = if (currentTab == 3) Icons.Filled.Settings else Icons.Outlined.Settings,
                                            contentDescription = "Ajustes"
                                        )
                                    },
                                    label = { Text("Ajustes", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                    modifier = Modifier.testTag("nav_settings")
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                            .padding(innerPadding)
                    ) {
                        if (selectedDorama != null) {
                            // Full Overlay of detail page
                            DoramaDetailScreen(
                                dorama = selectedDorama!!,
                                viewModel = viewModel,
                                onClose = { viewModel.selectDorama(null) }
                            )
                        } else {
                            // Bottom Bar switcher
                            when (currentTab) {
                                0 -> DashboardScreen(
                                    viewModel = viewModel,
                                    onDoramaSelected = { id -> viewModel.selectDorama(id) }
                                )
                                1 -> MyListScreen(
                                    viewModel = viewModel,
                                    onDoramaSelected = { id -> viewModel.selectDorama(id) }
                                )
                                2 -> NotificationsScreen(viewModel = viewModel)
                                3 -> SettingsScreen(viewModel = viewModel)
                            }
                        }
                    }
                }
            }
        }
    }
}
