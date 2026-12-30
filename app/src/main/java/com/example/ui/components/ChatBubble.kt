package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ChatMessageUi
import com.example.data.model.MessageRole
import com.example.data.model.PendingAction
import com.example.ui.theme.LatinSansFontFamily
import com.example.ui.theme.RahbarTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatMessageItem(
    message: ChatMessageUi,
    isSpeaking: Boolean,
    isLastAssistantMessage: Boolean,
    onSpeakToggle: () -> Unit,
    onSuggestionClick: (String) -> Unit,
    onConfirmSendMessage: (PendingAction.SendMessage, String, String, String) -> Unit,
    onCancelPendingAction: (PendingAction) -> Unit,
    onConfirmDownloadApk: (PendingAction.FetchGithubApk) -> Unit,
    onLaunchDownloadedApk: (String, String) -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    when (message.role) {
        MessageRole.USER -> {
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.Start
            ) {
                Surface(
                    color = RahbarTheme.colors.userBubble,
                    contentColor = RahbarTheme.colors.onUserBubble,
                    shape = RoundedCornerShape(
                        topStart = 20.dp,
                        topEnd = 6.dp,
                        bottomStart = 20.dp,
                        bottomEnd = 20.dp
                    ),
                    tonalElevation = 1.dp,
                    modifier = Modifier.widthIn(max = 310.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = formatTimeShort(message.timestamp),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = LatinSansFontFamily
                                ),
                                color = RahbarTheme.colors.onUserBubble.copy(alpha = 0.72f),
                                modifier = Modifier.align(Alignment.End)
                            )
                        }
                    }
                }
            }
        }

        MessageRole.SYSTEM_ERROR -> {
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }

        MessageRole.ASSISTANT -> {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    RahbarAvatar(
                        sizeDp = 32,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Surface(
                        color = RahbarTheme.colors.assistantBubble,
                        contentColor = RahbarTheme.colors.onAssistantBubble,
                        border = BorderStroke(1.dp, RahbarTheme.colors.subtleBorder.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(
                            topStart = 6.dp,
                            topEnd = 20.dp,
                            bottomStart = 20.dp,
                            bottomEnd = 20.dp
                        ),
                        shadowElevation = 1.dp,
                        modifier = Modifier.widthIn(max = 320.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(
                                start = 16.dp,
                                end = 12.dp,
                                top = 12.dp,
                                bottom = 6.dp
                            )
                        ) {
                            Text(
                                text = message.text,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            if (message.pendingAction == null && !message.statusNote.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    color = RahbarTheme.colors.verifiedContainer,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = RahbarTheme.colors.onVerified,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = message.statusNote,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = RahbarTheme.colors.onVerified
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = formatTimeShort(message.timestamp),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = LatinSansFontFamily
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = onSpeakToggle,
                                    modifier = Modifier.testTag("speak_button_${message.id}")
                                ) {
                                    AnimatedContent(
                                        targetState = isSpeaking,
                                        label = "tts_icon"
                                    ) { speaking ->
                                        Icon(
                                            imageVector = if (speaking) {
                                                Icons.Rounded.StopCircle
                                            } else {
                                                Icons.AutoMirrored.Rounded.VolumeUp
                                            },
                                            contentDescription = if (speaking) {
                                                stringResource(R.string.cd_stop_speaking)
                                            } else {
                                                stringResource(R.string.cd_speak_reply)
                                            },
                                            tint = if (speaking) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Inline Action / Confirmation Card
                when (val action = message.pendingAction) {
                    is PendingAction.SendMessage -> {
                        MessageConfirmationCard(
                            messageId = message.id,
                            action = action,
                            status = message.actionStatus,
                            statusNote = message.statusNote,
                            onConfirm = { name, phone, body ->
                                onConfirmSendMessage(action, name, phone, body)
                            },
                            onCancel = { onCancelPendingAction(action) },
                            modifier = Modifier.padding(start = 42.dp)
                        )
                    }

                    is PendingAction.FetchGithubApk -> {
                        GithubApkConfirmationCard(
                            messageId = message.id,
                            action = action,
                            status = message.actionStatus,
                            statusNote = message.statusNote,
                            downloadProgress = message.downloadProgress,
                            localApkPath = message.localApkPath,
                            verifiedSha256 = message.verifiedSha256,
                            onConfirmDownload = { onConfirmDownloadApk(action) },
                            onCancel = { onCancelPendingAction(action) },
                            onLaunchInstaller = { path ->
                                onLaunchDownloadedApk(path, action.assetName ?: action.repo)
                            },
                            onOpenGithubUrl = { url -> onOpenExternalUrl(url) },
                            modifier = Modifier.padding(start = 42.dp)
                        )
                    }

                    is PendingAction.OpenApp -> {
                        AppActionResultPill(
                            action = action,
                            status = message.actionStatus,
                            statusNote = message.statusNote,
                            modifier = Modifier.padding(start = 42.dp)
                        )
                    }

                    null -> Unit
                }

                // Contextual Follow-up Suggestions (only on latest assistant bubble)
                if (isLastAssistantMessage && message.suggestedReplies.isNotEmpty()) {
                    FlowRow(
                        modifier = Modifier.padding(start = 42.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        message.suggestedReplies.forEachIndexed { idx, suggestion ->
                            AssistChip(
                                onClick = { onSuggestionClick(suggestion) },
                                label = {
                                    Text(
                                        text = suggestion,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    labelColor = MaterialTheme.colorScheme.primary
                                ),
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                                ),
                                modifier = Modifier.testTag("suggestion_chip_$idx")
                            )
                        }
                    }
                }
            }
        }
    }
}
