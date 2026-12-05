package com.example

import android.content.Context
import android.hardware.input.InputManager
import android.os.Bundle
import android.view.InputDevice
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.AimArenaScreen
import com.example.ui.screens.CurveLabScreen
import com.example.ui.screens.ProfilesScreen
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MintContainer
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PhosphorMint
import com.example.ui.theme.RawAccelTheme
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.RawAccelUiState
import com.example.viewmodel.RawAccelViewModel

private sealed class AppDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    data object Lab : AppDestination("lab", R.string.nav_lab, Icons.Filled.ShowChart, Icons.Outlined.ShowChart)
    data object Arena : AppDestination("arena", R.string.nav_arena, Icons.Filled.GpsFixed, Icons.Outlined.GpsFixed)
    data object Profiles : AppDestination("profiles", R.string.nav_profiles, Icons.Filled.FolderSpecial, Icons.Outlined.FolderSpecial)
}

private val destinations = listOf(AppDestination.Lab, AppDestination.Arena, AppDestination.Profiles)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            RawAccelTheme {
                RawAccelAppRoot()
            }
        }
    }
}

@Composable
private fun RawAccelAppRoot(
    viewModel: RawAccelViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    // Monitor connected physical USB/Bluetooth mice via InputManager
    DisposableEffect(context) {
        val inputManager = context.getSystemService(Context.INPUT_SERVICE) as InputManager
        fun refreshMouseState() {
            val mouseDevice = inputManager.inputDeviceIds
                .toList()
                .mapNotNull { id -> inputManager.getInputDevice(id) }
                .firstOrNull { dev ->
                    val nonVirtual = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                        !dev.isVirtual
                    } else {
                        true
                    }
                    (dev.sources and InputDevice.SOURCE_MOUSE) == InputDevice.SOURCE_MOUSE && nonVirtual
                }
            viewModel.setHardwareMouseInfo(
                detected = mouseDevice != null,
                deviceName = mouseDevice?.name
            )
        }
        refreshMouseState()
        val listener = object : InputManager.InputDeviceListener {
            override fun onInputDeviceAdded(deviceId: Int) = refreshMouseState()
            override fun onInputDeviceRemoved(deviceId: Int) = refreshMouseState()
            override fun onInputDeviceChanged(deviceId: Int) = refreshMouseState()
        }
        inputManager.registerInputDeviceListener(listener, null)
        onDispose {
            inputManager.unregisterInputDeviceListener(listener)
        }
    }

    LaunchedEffect(uiState.statusBanner) {
        val msg = uiState.statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        val useNavRail = maxWidth >= 680.dp

        Scaffold(
            containerColor = ObsidianVoid,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                RawAccelTopHeader(
                    uiState = uiState,
                    onToggleBypass = viewModel::toggleBypass
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = CarbonSurface,
                        windowInsets = WindowInsets.navigationBars,
                        tonalElevation = 0.dp
                    ) {
                        destinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            val label = stringResource(dest.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = CyanContainer,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = CarbonSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        destinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            val label = stringResource(dest.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = CyanContainer,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = AppDestination.Lab.route,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                ) {
                    composable(AppDestination.Lab.route) {
                        CurveLabScreen(
                            uiState = uiState,
                            telemetry = telemetry,
                            onSelectMode = viewModel::selectAccelMode,
                            onUpdateProfile = viewModel::updateActiveProfile,
                            onResetMode = viewModel::resetModeToDefaults,
                            onSetMaxGraphSpeed = viewModel::setMaxGraphSpeed,
                            onToggleInchesPerSec = viewModel::toggleInchesPerSec,
                            onToggleGainOverlay = viewModel::toggleGainOverlay,
                            onAddLutPoint = viewModel::addLutPoint,
                            onUpdateLutPoint = viewModel::updateLutPoint,
                            onRemoveLutPoint = viewModel::removeLutPoint,
                            onMotionInput = { dx, dy, dt, src ->
                                viewModel.onMotionInput(dx, dy, dt, src)
                            },
                            onIdle = viewModel::clearTelemetryIdle
                        )
                    }
                    composable(AppDestination.Arena.route) {
                        AimArenaScreen(
                            uiState = uiState,
                            telemetry = telemetry,
                            onMotionInput = viewModel::onMotionInput,
                            onToggleBypass = viewModel::toggleBypass,
                            onIdle = viewModel::clearTelemetryIdle
                        )
                    }
                    composable(AppDestination.Profiles.route) {
                        ProfilesScreen(
                            uiState = uiState,
                            onLoadProfile = { profile ->
                                viewModel.loadProfile(profile)
                                navigateTo(AppDestination.Lab.route)
                            },
                            onSaveProfileAs = viewModel::saveCurrentProfileAs,
                            onDeleteProfile = viewModel::deleteSavedProfile,
                            onExportJsonText = viewModel::exportActiveProfileJson,
                            onImportJsonText = { jsonText ->
                                val ok = viewModel.importSettingsJson(jsonText)
                                if (ok) navigateTo(AppDestination.Lab.route)
                                ok
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RawAccelTopHeader(
    uiState: RawAccelUiState,
    onToggleBypass: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(CarbonSurface)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "RAW ACCEL",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (uiState.hardwareMouseDetected) MintContainer else ObsidianVoid,
                    modifier = Modifier.border(
                        1.dp,
                        if (uiState.hardwareMouseDetected) PhosphorMint else HairlineBorder,
                        RoundedCornerShape(6.dp)
                    )
                ) {
                    Text(
                        text = if (uiState.hardwareMouseDetected) "MOUSE READY" else "TOUCH / LAB",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (uiState.hardwareMouseDetected) PhosphorMint else TextMuted,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = "${uiState.activeProfile.name} • ${uiState.activeProfile.mode.shortLabel}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (uiState.bypassEnabled) AmberContainer else MintContainer,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .border(
                    1.dp,
                    if (uiState.bypassEnabled) SignalAmber else PhosphorMint,
                    RoundedCornerShape(10.dp)
                )
                .clickable(onClick = onToggleBypass)
                .minimumInteractiveComponentSize()
                .testTag("top_engine_bypass_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (uiState.bypassEnabled) SignalAmber else PhosphorMint)
                )
                Text(
                    text = if (uiState.bypassEnabled) {
                        stringResource(R.string.engine_bypass)
                    } else {
                        stringResource(R.string.engine_active)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (uiState.bypassEnabled) SignalAmber else PhosphorMint
                )
            }
        }
    }
}
