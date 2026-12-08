package com.ultracode.app.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ultracode.app.core.Settings
import com.ultracode.app.ui.components.UltraBackground
import com.ultracode.app.ui.components.pressable
import com.ultracode.app.ui.screens.AgentsScreen
import com.ultracode.app.ui.screens.ChatScreen
import com.ultracode.app.ui.screens.ErrorLogScreen
import com.ultracode.app.ui.screens.HomeScreen
import com.ultracode.app.ui.screens.SettingsScreen
import com.ultracode.app.ui.screens.TerminalScreen
import com.ultracode.app.ui.theme.Ultra

object Routes {
    const val HOME = "home"
    const val AGENTS = "agents"
    const val CHAT = "chat?agentId={agentId}"
    const val LOGS = "logs"
    const val SETTINGS = "settings"
    const val TERMINAL = "terminal"

    fun chat(agentId: String) = "chat?agentId=$agentId"
}

private data class BarItem(val route: String, val label: String, val icon: ImageVector)

private val barItems = listOf(
    BarItem(Routes.HOME, "Ana", Icons.Filled.Home),
    BarItem(Routes.AGENTS, "Agentlər", Icons.Filled.Build),
    BarItem("chat", "Çat", Icons.Filled.Send),
    BarItem(Routes.LOGS, "Log", Icons.Filled.List),
    BarItem(Routes.SETTINGS, "Ayarlar", Icons.Filled.Settings)
)

@Composable
fun UltraApp() {
    val navController = rememberNavController()
    val settings by Settings.state.collectAsState()
    val animations = settings.animations

    Box(Modifier.fillMaxSize()) {
        UltraBackground(animations)
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 88.dp)
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    onOpenAgents = { navController.navigate(Routes.AGENTS) },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    onOpenLogs = { navController.navigate(Routes.LOGS) },
                    onOpenTerminal = { navController.navigate(Routes.TERMINAL) }
                )
            }
            composable(Routes.AGENTS) {
                AgentsScreen(
                    onOpenChat = { agentId -> navController.navigate(Routes.chat(agentId)) }
                )
            }
            composable(
                route = Routes.CHAT,
                arguments = listOf(navArgument("agentId") {
                    type = NavType.StringType
                    defaultValue = "opencode"
                })
            ) { entry ->
                ChatScreen(
                    agentId = entry.arguments?.getString("agentId") ?: "opencode",
                    onBack = { navController.popBackStack() },
                    onOpenTerminal = { navController.navigate(Routes.TERMINAL) }
                )
            }
            composable(Routes.LOGS) {
                ErrorLogScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.TERMINAL) {
                TerminalScreen(onBack = { navController.popBackStack() })
            }
        }
        UltraBottomBar(
            navController = navController,
            animations = animations,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun UltraBottomBar(
    navController: NavHostController,
    animations: Boolean,
    modifier: Modifier = Modifier
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route ?: Routes.HOME

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Ultra.card)
            .border(1.dp, Ultra.line, RoundedCornerShape(26.dp))
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        barItems.forEach { item ->
            val selected = when (item.route) {
                Routes.HOME -> route == Routes.HOME
                Routes.AGENTS -> route == Routes.AGENTS
                "chat" -> route.startsWith("chat")
                Routes.LOGS -> route == Routes.LOGS
                else -> route == Routes.SETTINGS
            }
            BottomBarItem(
                item = item,
                selected = selected,
                animations = animations,
                onClick = {
                    if (!selected) {
                        navController.navigate(item.route) {
                            popUpTo(Routes.HOME) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun BottomBarItem(
    item: BarItem,
    selected: Boolean,
    animations: Boolean,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.94f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "barScale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (selected) 1f else 0.55f,
        label = "barAlpha"
    )

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .pressable(onClick = onClick)
            .graphicsLayer {
                scaleX = if (animations) scale else 1f
                scaleY = if (animations) scale else 1f
            }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (selected) {
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Ultra.gradientSoft)
                )
            }
            Icon(
                imageVector = item.icon,
                contentDescription = item.label,
                tint = if (selected) Ultra.violetSoft else Ultra.dim.copy(alpha = alpha),
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = item.label,
            fontSize = 9.5.sp,
            color = if (selected) Ultra.text else Ultra.dim.copy(alpha = alpha),
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            style = MaterialTheme.typography.labelSmall
        )
    }
}

@Composable
fun ScreenScaffold(
    background: @Composable () -> Unit = {},
    content: @Composable () -> Unit
) {
    Box(Modifier.fillMaxSize()) {
        background()
        content()
    }
}

@Composable
fun SpacerHeight(height: Int) = Spacer(Modifier.height(height.dp))

@Composable
fun ColorAlpha(color: Color, alpha: Float) = color.copy(alpha = alpha)
