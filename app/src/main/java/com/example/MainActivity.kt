package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.ui.AiAnalystScreen
import com.example.ui.AppTab
import com.example.ui.ChromaPulseViewModel
import com.example.ui.ChromaUiState
import com.example.ui.HistoryScreen
import com.example.ui.MatrixScreen
import com.example.ui.PanelScreen
import com.example.ui.theme.ChromaPulseTheme
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SignalRed
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceObsidian
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    configureAppCheck(this, intent)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(ObsidianBg.toArgb()),
      navigationBarStyle = SystemBarStyle.dark(SurfaceObsidian.toArgb()),
    )
    setContent {
      ChromaPulseTheme {
        val viewModel: ChromaPulseViewModel = viewModel()
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        ChromaPulseApp(
          state = state,
          viewModel = viewModel,
        )
      }
    }
  }
}

@Composable
fun ChromaPulseApp(
  state: ChromaUiState,
  viewModel: ChromaPulseViewModel,
) {
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(state.statusBannerMessage) {
    val msg = state.statusBannerMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearStatusBanner()
    }
  }

  if (state.selectedTab != AppTab.PANEL) {
    BackHandler {
      viewModel.selectTab(AppTab.PANEL)
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    Scaffold(
      modifier = Modifier.fillMaxSize(),
      containerColor = ObsidianBg,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      bottomBar = {
        if (!useRail) {
          ChromaBottomBar(
            selectedTab = state.selectedTab,
            onSelectTab = viewModel::selectTab,
          )
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (useRail) {
          ChromaNavigationRail(
            selectedTab = state.selectedTab,
            onSelectTab = viewModel::selectTab,
          )
        }
        Box(modifier = Modifier.weight(1f)) {
          when (state.selectedTab) {
            AppTab.PANEL -> PanelScreen(
              state = state,
              onSelectStrategy = viewModel::selectStrategy,
              onSelectStake = viewModel::selectVirtualStake,
              onSimulateOne = viewModel::simulateSingleRound,
              onSimulateTen = { viewModel.simulateBatch(10) },
              onLogDigit = viewModel::logManualDigit,
              onShowInfo = { viewModel.setShowInfoDialog(true) },
              onAskGemini = viewModel::openAiAnalystAndAnalyze,
            )
            AppTab.MATRIX -> MatrixScreen(state = state)
            AppTab.AI -> AiAnalystScreen(
              state = state,
              onAnalyzeSequence = viewModel::requestAiPatternBrief,
              onSendMessage = viewModel::sendAiChatMessage,
              onClearChat = viewModel::clearAiChat,
            )
            AppTab.HISTORY -> HistoryScreen(
              state = state,
              onSelectInterval = viewModel::selectInterval,
              onToggleAutoSim = viewModel::toggleAutoSimulate,
              onOpenImportDialog = { viewModel.setShowImportDialog(true) },
              onOpenClearDialog = { viewModel.setShowClearDialog(true) },
              onSelectFilter = viewModel::setHistoryFilter,
              onDeleteRound = viewModel::deleteRound,
            )
          }
        }
      }
    }
  }

  if (state.showInfoDialog) {
    AlertDialog(
      onDismissRequest = { viewModel.setShowInfoDialog(false) },
      containerColor = SurfaceCard,
      title = {
        Text(
          text = stringResource(R.string.simulator_info_title),
          style = MaterialTheme.typography.titleLarge,
          color = TextPrimary,
        )
      },
      text = {
        Text(
          text = stringResource(R.string.simulator_info_body),
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
        )
      },
      confirmButton = {
        Button(
          onClick = { viewModel.setShowInfoDialog(false) },
          modifier = Modifier.testTag("info_dialog_confirm"),
        ) {
          Text(stringResource(R.string.action_got_it))
        }
      },
    )
  }

  if (state.showImportDialog) {
    ImportSequenceDialog(
      onDismiss = { viewModel.setShowImportDialog(false) },
      onAnalyze = { raw -> viewModel.importDigitSequence(raw) },
    )
  }

  if (state.showClearDialog) {
    AlertDialog(
      onDismissRequest = { viewModel.setShowClearDialog(false) },
      containerColor = SurfaceCard,
      title = {
        Text(
          text = stringResource(R.string.clear_dialog_title),
          style = MaterialTheme.typography.titleLarge,
          color = TextPrimary,
        )
      },
      text = {
        Text(
          text = stringResource(R.string.clear_dialog_body),
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
        )
      },
      dismissButton = {
        TextButton(onClick = { viewModel.setShowClearDialog(false) }) {
          Text(stringResource(R.string.action_cancel))
        }
      },
      confirmButton = {
        Button(
          onClick = viewModel::clearHistory,
          colors = ButtonDefaults.buttonColors(containerColor = SignalRed),
          modifier = Modifier.testTag("confirm_clear_button"),
        ) {
          Text(stringResource(R.string.action_confirm_reset))
        }
      },
    )
  }
}

@Composable
private fun ImportSequenceDialog(
  onDismiss: () -> Unit,
  onAnalyze: (String) -> Unit,
) {
  var rawInput by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = SurfaceCard,
    title = {
      Text(
        text = stringResource(R.string.import_dialog_title),
        style = MaterialTheme.typography.titleLarge,
        color = TextPrimary,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = stringResource(R.string.import_dialog_hint),
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
        )
        OutlinedTextField(
          value = rawInput,
          onValueChange = { rawInput = it },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("import_sequence_input"),
          placeholder = { Text("1 4 7 0 2 5 9") },
          singleLine = true,
        )
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(stringResource(R.string.action_cancel))
      }
    },
    confirmButton = {
      Button(
        onClick = { onAnalyze(rawInput) },
        modifier = Modifier.testTag("analyze_sequence_confirm"),
      ) {
        Text(stringResource(R.string.action_analyze))
      }
    },
  )
}

@Composable
private fun ChromaBottomBar(
  selectedTab: AppTab,
  onSelectTab: (AppTab) -> Unit,
) {
  NavigationBar(
    containerColor = SurfaceObsidian,
    tonalElevation = 0.dp,
  ) {
    AppTab.entries.forEach { tab ->
      val selected = tab == selectedTab
      val (labelRes, selectedIcon, unselectedIcon) = when (tab) {
        AppTab.PANEL -> Triple(R.string.nav_panel, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard)
        AppTab.MATRIX -> Triple(R.string.nav_matrix, Icons.Rounded.Analytics, Icons.Outlined.Analytics)
        AppTab.AI -> Triple(R.string.nav_ai, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome)
        AppTab.HISTORY -> Triple(R.string.nav_history, Icons.Rounded.History, Icons.Outlined.History)
      }
      NavigationBarItem(
        selected = selected,
        onClick = { onSelectTab(tab) },
        modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
        icon = {
          Icon(
            imageVector = if (selected) selectedIcon else unselectedIcon,
            contentDescription = stringResource(labelRes),
          )
        },
        label = {
          Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelSmall,
          )
        },
        colors = NavigationBarItemDefaults.colors(
          selectedIconColor = CyberCyan,
          selectedTextColor = CyberCyan,
          indicatorColor = CyberCyan.copy(alpha = 0.16f),
          unselectedIconColor = TextSecondary,
          unselectedTextColor = TextSecondary,
        ),
      )
    }
  }
}

@Composable
private fun ChromaNavigationRail(
  selectedTab: AppTab,
  onSelectTab: (AppTab) -> Unit,
) {
  NavigationRail(
    modifier = Modifier.fillMaxHeight(),
    containerColor = SurfaceObsidian,
  ) {
    AppTab.entries.forEach { tab ->
      val selected = tab == selectedTab
      val (labelRes, selectedIcon, unselectedIcon) = when (tab) {
        AppTab.PANEL -> Triple(R.string.nav_panel, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard)
        AppTab.MATRIX -> Triple(R.string.nav_matrix, Icons.Rounded.Analytics, Icons.Outlined.Analytics)
        AppTab.AI -> Triple(R.string.nav_ai, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome)
        AppTab.HISTORY -> Triple(R.string.nav_history, Icons.Rounded.History, Icons.Outlined.History)
      }
      NavigationRailItem(
        selected = selected,
        onClick = { onSelectTab(tab) },
        modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}"),
        icon = {
          Icon(
            imageVector = if (selected) selectedIcon else unselectedIcon,
            contentDescription = stringResource(labelRes),
          )
        },
        label = {
          Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelSmall,
          )
        },
        colors = NavigationRailItemDefaults.colors(
          selectedIconColor = CyberCyan,
          selectedTextColor = CyberCyan,
          indicatorColor = CyberCyan.copy(alpha = 0.16f),
          unselectedIconColor = TextSecondary,
          unselectedTextColor = TextSecondary,
        ),
      )
    }
  }
}
