package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.SoundEngine
import com.example.auth.signOut
import com.example.data.GameCatalog
import com.example.game.ArenaScreen
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.VoidSurface
import com.example.ui.theme.VoidSurfaceElevated

enum class HubTab(
  val label: String,
  val activeIcon: ImageVector,
  val inactiveIcon: ImageVector,
) {
  COMMAND("Command", Icons.Filled.RocketLaunch, Icons.Outlined.RocketLaunch),
  HANGAR("Hangar", Icons.Filled.Build, Icons.Outlined.Build),
  RECORDS("Records", Icons.Filled.Leaderboard, Icons.Outlined.Leaderboard),
  PILOT("Pilot", Icons.Filled.Person, Icons.Outlined.Person),
}

@Composable
fun MainCommandHub(
  viewModel: MainViewModel,
  userEmail: String?,
  defaultCallsign: String?,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val soundEngine = remember { SoundEngine() }

  val profileState by viewModel.profileState.collectAsStateWithLifecycle()
  val runsState by viewModel.runsState.collectAsStateWithLifecycle()
  val selectedSectorId by viewModel.selectedSector.collectAsStateWithLifecycle()
  val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()
  val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()

  var currentTab by remember { mutableStateOf(HubTab.COMMAND) }
  var inCombat by remember { mutableStateOf(false) }
  var sortieNonce by remember { mutableIntStateOf(0) }
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(feedbackMessage) {
    val msg = feedbackMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearFeedback()
    }
  }

  when (val state = profileState) {
    is UiState.Loading -> {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          CircularProgressIndicator(color = ElectricCyan)
          Text(
            text = "SYNCING PILOT TELEMETRY...",
            style = MaterialTheme.typography.labelLarge,
            color = TextSecondary,
          )
        }
      }
    }
    is UiState.Error -> {
      Box(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Text(
            text = "TELEMETRY SYNC FAILED",
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary,
          )
          Text(
            text = state.message,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
          )
          Button(
            onClick = { viewModel.retryProfileInit(defaultCallsign) },
            colors =
              ButtonDefaults.buttonColors(
                containerColor = ElectricCyan,
                contentColor = VoidBlack,
              ),
          ) {
            Text("RETRY SYNC", style = MaterialTheme.typography.labelLarge)
          }
        }
      }
    }
    is UiState.Success -> {
      val profile = state.data
      if (inCombat) {
        val ship = GameCatalog.shipFor(profile.selectedShipId)
        val sector = GameCatalog.sectorFor(selectedSectorId.id)
        androidx.compose.runtime.key(sortieNonce) {
          ArenaScreen(
            ship = ship,
            sector = sector,
            profile = profile,
            soundEngine = soundEngine,
            onRunFinished = { summary -> viewModel.recordRun(summary) },
            onExitToCommand = { inCombat = false },
            onRestartSortie = { sortieNonce++ },
          )
        }
      } else {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
          val useRail = maxWidth >= 680.dp

          Scaffold(
            containerColor = VoidBlack,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.statusBars,
            bottomBar = {
              if (!useRail) {
                NavigationBar(
                  containerColor = VoidSurface,
                  windowInsets = WindowInsets.navigationBars,
                ) {
                  HubTab.entries.forEach { tab ->
                    val selected = tab == currentTab
                    NavigationBarItem(
                      selected = selected,
                      onClick = { currentTab = tab },
                      icon = {
                        Icon(
                          imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                          contentDescription = tab.label,
                        )
                      },
                      label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                      colors =
                        NavigationBarItemDefaults.colors(
                          selectedIconColor = VoidBlack,
                          selectedTextColor = ElectricCyan,
                          indicatorColor = ElectricCyan,
                          unselectedIconColor = TextSecondary,
                          unselectedTextColor = TextSecondary,
                        ),
                      modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                    )
                  }
                }
              }
            },
          ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
              if (useRail) {
                NavigationRail(
                  containerColor = VoidSurface,
                  modifier = Modifier.fillMaxHeight().windowInsetsPadding(WindowInsets.navigationBars),
                ) {
                  HubTab.entries.forEach { tab ->
                    val selected = tab == currentTab
                    NavigationRailItem(
                      selected = selected,
                      onClick = { currentTab = tab },
                      icon = {
                        Icon(
                          imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                          contentDescription = tab.label,
                        )
                      },
                      label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                      colors =
                        NavigationRailItemDefaults.colors(
                          selectedIconColor = VoidBlack,
                          selectedTextColor = ElectricCyan,
                          indicatorColor = ElectricCyan,
                          unselectedIconColor = TextSecondary,
                          unselectedTextColor = TextSecondary,
                        ),
                      modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}"),
                    )
                  }
                }
              }

              Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                when (currentTab) {
                  HubTab.COMMAND ->
                    CommandScreen(
                      profile = profile,
                      selectedSectorId = selectedSectorId,
                      onSelectSector = viewModel::selectSector,
                      onLaunchSortie = {
                        sortieNonce++
                        inCombat = true
                      },
                      onOpenHangar = { currentTab = HubTab.HANGAR },
                    )
                  HubTab.HANGAR ->
                    HangarScreen(
                      profile = profile,
                      isMutating = isMutating,
                      onSelectOrUnlockShip = viewModel::selectOrUnlockShip,
                      onUpgradeModule = viewModel::upgradeModule,
                    )
                  HubTab.RECORDS ->
                    RecordsScreen(
                      profile = profile,
                      runsState = runsState,
                      onDeleteRun = viewModel::deleteRun,
                    )
                  HubTab.PILOT ->
                    PilotTab(
                      profile = profile,
                      userEmail = userEmail,
                      isMutating = isMutating,
                      onSavePreferences = viewModel::updatePreferences,
                      onSignOut = {
                        signOut(
                          credentialManager = credentialManager,
                          scope = scope,
                        )
                      },
                    )
                }
              }
            }
          }
        }
      }
    }
  }
}
