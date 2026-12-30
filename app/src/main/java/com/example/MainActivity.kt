package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.AppTab
import com.example.ui.components.RahbarBottomNavBar
import com.example.ui.components.RahbarNavigationRail
import com.example.ui.components.RahbarTopBar
import com.example.ui.screens.AppsScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.SecurityApkScreen
import com.example.ui.theme.RahbarTheme
import com.example.ui.viewmodel.RahbarViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or ViewModel creation.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            RahbarTheme {
                // Urdu is an RTL language; wrap app layout natively in Right-to-Left direction.
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    RahbarApp()
                }
            }
        }
    }
}

@Composable
private fun RahbarApp(
    viewModel: RahbarViewModel = viewModel()
) {
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val composerText by viewModel.composerText.collectAsStateWithLifecycle()
    val isThinking by viewModel.isThinking.collectAsStateWithLifecycle()
    val speakingMessageId by viewModel.speakingMessageId.collectAsStateWithLifecycle()
    val filteredApps by viewModel.filteredApps.collectAsStateWithLifecycle()
    val appSearchQuery by viewModel.appSearchQuery.collectAsStateWithLifecycle()
    val selectedAppCategory by viewModel.selectedAppCategory.collectAsStateWithLifecycle()
    val githubInput by viewModel.githubInput.collectAsStateWithLifecycle()
    val githubFetchState by viewModel.githubFetchState.collectAsStateWithLifecycle()
    val auditLogs by viewModel.actionLogs.collectAsStateWithLifecycle()

    var showClearChatDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val voiceUnavailableText = stringResource(R.string.voice_unavailable)

    LaunchedEffect(Unit) {
        viewModel.toastEvent.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = if (!useRail) {
                        Modifier
                    } else {
                        Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    RahbarBottomNavBar(
                        selectedTab = selectedTab,
                        onTabSelected = viewModel::selectTab
                    )
                }
            },
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    RahbarNavigationRail(
                        selectedTab = selectedTab,
                        onTabSelected = viewModel::selectTab
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    RahbarTopBar(
                        selectedTab = selectedTab,
                        showClearChat = messages.isNotEmpty(),
                        onClearChatClick = { showClearChatDialog = true }
                    )

                    Box(modifier = Modifier.weight(1f)) {
                        when (selectedTab) {
                            AppTab.CHAT -> ChatScreen(
                                messages = messages,
                                composerText = composerText,
                                isThinking = isThinking,
                                speakingMessageId = speakingMessageId,
                                showClearDialog = showClearChatDialog,
                                onDismissClearDialog = { showClearChatDialog = false },
                                onConfirmClearChat = {
                                    showClearChatDialog = false
                                    viewModel.clearChatHistory()
                                },
                                onComposerTextChange = viewModel::onComposerTextChange,
                                onSendMessage = viewModel::sendMessage,
                                onVoiceUnavailable = { viewModel.showToast(voiceUnavailableText) },
                                onSpeakToggle = viewModel::speakMessage,
                                onConfirmSendMessage = viewModel::confirmSendMessage,
                                onCancelPendingAction = viewModel::cancelPendingAction,
                                onConfirmDownloadApk = viewModel::confirmDownloadApkFromChat,
                                onLaunchDownloadedApk = viewModel::launchDownloadedApk,
                                onOpenExternalUrl = viewModel::openExternalUrl
                            )

                            AppTab.APPS -> AppsScreen(
                                apps = filteredApps,
                                searchQuery = appSearchQuery,
                                selectedCategory = selectedAppCategory,
                                onSearchChange = viewModel::onAppSearchChange,
                                onCategoryChange = viewModel::onAppCategoryChange,
                                onRefresh = viewModel::refreshInstalledApps,
                                onLaunchApp = viewModel::launchAppDirectly,
                                onBackToChat = { viewModel.selectTab(AppTab.CHAT) }
                            )

                            AppTab.SECURITY -> SecurityApkScreen(
                                githubInput = githubInput,
                                fetchState = githubFetchState,
                                auditLogs = auditLogs,
                                onGithubInputChange = viewModel::onGithubInputChange,
                                onFetchRelease = viewModel::fetchGithubReleaseDirect,
                                onDownloadAsset = viewModel::downloadApkFromSecurityTab,
                                onInstallApk = viewModel::launchDownloadedApk,
                                onOpenUrl = viewModel::openExternalUrl,
                                onResetFetch = viewModel::resetGithubState,
                                onClearLogs = viewModel::clearAuditLogs,
                                onBackToChat = { viewModel.selectTab(AppTab.CHAT) }
                            )
                        }
                    }
                }
            }
        }
    }
}
