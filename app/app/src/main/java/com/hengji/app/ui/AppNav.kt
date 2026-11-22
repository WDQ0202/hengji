package com.hengji.app.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.hengji.app.data.prettyDistance
import com.hengji.app.ui.components.StreakBadge
import com.hengji.app.ui.screens.HabitEditScreen
import com.hengji.app.ui.screens.HabitsScreen
import com.hengji.app.ui.screens.MapPickerScreen
import com.hengji.app.ui.screens.MeScreen
import com.hengji.app.ui.screens.StatsScreen
import com.hengji.app.ui.screens.TodayScreen
import com.hengji.app.ui.theme.Moss
import com.hengji.app.viewmodel.AppViewModel
import com.hengji.app.viewmodel.PickedPlace

private data class Tab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val activeIcon: ImageVector
)

private val TABS = listOf(
    Tab("today", "今日", Icons.Outlined.Today, Icons.Filled.Today),
    Tab("habits", "习惯", Icons.Outlined.Checklist, Icons.Filled.Checklist),
    Tab("stats", "数据", Icons.Outlined.Insights, Icons.Filled.Insights),
    Tab("me", "我的", Icons.Outlined.Person, Icons.Filled.Person)
)

private fun notificationAllowed(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRoot(vm: AppViewModel) {
    val nav = rememberNavController()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val isTab = route in TABS.map { it.route }

    var locationGranted by remember { mutableStateOf(vm.tracker.hasPermission()) }
    var notificationGranted by remember { mutableStateOf(notificationAllowed(context)) }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        locationGranted = result.values.any { it } || vm.tracker.hasPermission()
        vm.tracker.start()
        if (!locationGranted) vm.notifyText("未授权定位，打卡将无法判定是否到场")
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationGranted = granted
        if (!granted) vm.notifyText("通知权限被拒绝，提醒无法送达")
    }

    LaunchedEffect(Unit) {
        vm.onEnter()
        if (!locationGranted) {
            locationLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    DisposableEffect(Unit) {
        onDispose { vm.onLeave() }
    }

    val snackbar = remember { SnackbarHostState() }
    val message by vm.message.collectAsStateWithLifecycle()
    val celebration by vm.celebration.collectAsStateWithLifecycle()

    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            vm.clearMessage()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (isTab) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    TABS.forEach { tab ->
                        val selected = route == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (!selected) {
                                    nav.navigate(tab.route) {
                                        popUpTo("today") { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = {
                                Icon(
                                    if (selected) tab.activeIcon else tab.icon,
                                    contentDescription = tab.label,
                                    modifier = Modifier.size(22.dp)
                                )
                            },
                            label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Moss,
                                selectedTextColor = Moss,
                                indicatorColor = Moss.copy(alpha = 0.12f)
                            )
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (route == "today" || route == "habits") {
                ExtendedFloatingActionButton(
                    onClick = { nav.navigate("edit?habitId=0") },
                    containerColor = Moss,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("新建", fontWeight = FontWeight.SemiBold) }
                )
            }
        }
    ) { inner ->
        NavHost(
            navController = nav,
            startDestination = "today",
            modifier = Modifier.padding(inner)
        ) {
            composable("today") {
                TodayScreen(
                    vm = vm,
                    onEditHabit = { id -> nav.navigate("edit?habitId=$id") },
                    onAddHabit = { nav.navigate("edit?habitId=0") }
                )
            }
            composable("habits") {
                HabitsScreen(vm = vm) { id -> nav.navigate("edit?habitId=$id") }
            }
            composable("stats") { StatsScreen(vm) }
            composable("me") {
                MeScreen(
                    vm = vm,
                    locationGranted = locationGranted,
                    notificationGranted = notificationGranted,
                    onRequestLocation = {
                        locationLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    },
                    onRequestNotification = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            vm.notifyText("当前系统无需单独授权通知")
                        }
                    }
                )
            }
            composable(
                route = "edit?habitId={habitId}",
                arguments = listOf(
                    navArgument("habitId") {
                        type = NavType.LongType
                        defaultValue = 0L
                    }
                )
            ) { entry ->
                val id = entry.arguments?.getLong("habitId") ?: 0L
                HabitEditScreen(
                    vm = vm,
                    habitId = id,
                    onBack = { nav.popBackStack() },
                    onPickLocation = { nav.navigate("map") }
                )
            }
            composable("map") {
                val req by vm.pickRequest.collectAsStateWithLifecycle()
                val current by vm.location.collectAsStateWithLifecycle()
                val startLat = if (req.lat != 0.0) req.lat else (current?.lat ?: 39.9087)
                val startLon = if (req.lon != 0.0) req.lon else (current?.lon ?: 116.3975)
                MapPickerScreen(
                    vm = vm,
                    initialName = req.name,
                    initialLat = startLat,
                    initialLon = startLon,
                    initialRadius = req.radius,
                    onBack = { nav.popBackStack() },
                    onConfirm = { name, lat, lon, radius ->
                        vm.setPendingPlace(PickedPlace(name, lat, lon, radius))
                        nav.popBackStack()
                    }
                )
            }
        }
    }

    celebration?.let { c ->
        ModalBottomSheet(
            onDismissRequest = { vm.clearCelebration() },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(c.emoji, fontSize = 52.sp)
                Spacer(Modifier.height(10.dp))
                Text("打卡成功", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(6.dp))
                Text(
                    c.habitName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StreakBadge(c.streak)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "累计 ${c.total} 次 · 距场景 ${prettyDistance(c.distance)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    if (c.streak >= 7) "连续 ${c.streak} 天，惯性已经形成，别断在这里。" else "在「${c.placeName}」留下了今天的第一道痕迹。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = { vm.clearCelebration() },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Moss)
                ) {
                    Text("继续", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
