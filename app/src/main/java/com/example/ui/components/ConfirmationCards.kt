package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ActionStatus
import com.example.data.model.MessagePlatform
import com.example.data.model.PendingAction
import com.example.ui.theme.LatinSansFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.RahbarTheme

@Composable
fun MessageConfirmationCard(
    messageId: Long,
    action: PendingAction.SendMessage,
    status: ActionStatus?,
    statusNote: String?,
    onConfirm: (recipientName: String, recipientPhone: String, messageBody: String) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPending = status == ActionStatus.PENDING_CONFIRMATION || status == null
    var recipientName by remember(messageId, action.recipientName) {
        mutableStateOf(action.recipientName)
    }
    var recipientPhone by remember(messageId, action.recipientPhone) {
        mutableStateOf(action.recipientPhone)
    }
    var messageBody by remember(messageId, action.messageBody) {
        mutableStateOf(action.messageBody)
    }

    val containerColor = when (status) {
        ActionStatus.COMPLETED -> RahbarTheme.colors.verifiedContainer
        ActionStatus.CANCELLED -> MaterialTheme.colorScheme.surfaceVariant
        ActionStatus.FAILED -> MaterialTheme.colorScheme.errorContainer
        else -> RahbarTheme.colors.securityContainer
    }
    val borderColor = when (status) {
        ActionStatus.COMPLETED -> RahbarTheme.colors.onVerified.copy(alpha = 0.4f)
        ActionStatus.CANCELLED -> MaterialTheme.colorScheme.outline
        ActionStatus.FAILED -> MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
        else -> RahbarTheme.colors.securityBorder
    }
    val platformBadgeColor = if (action.platform == MessagePlatform.WHATSAPP) {
        RahbarTheme.colors.whatsAppBadge
    } else {
        RahbarTheme.colors.smsBadge
    }

    Surface(
        color = containerColor,
        border = BorderStroke(1.2.dp, borderColor),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header with shield & platform pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = when (status) {
                            ActionStatus.COMPLETED -> Icons.Rounded.CheckCircle
                            ActionStatus.CANCELLED -> Icons.Rounded.Cancel
                            ActionStatus.FAILED -> Icons.Rounded.WarningAmber
                            else -> Icons.Rounded.Security
                        },
                        contentDescription = stringResource(R.string.cd_security_shield),
                        tint = when (status) {
                            ActionStatus.COMPLETED -> RahbarTheme.colors.onVerified
                            ActionStatus.CANCELLED -> MaterialTheme.colorScheme.onSurfaceVariant
                            ActionStatus.FAILED -> MaterialTheme.colorScheme.error
                            else -> RahbarTheme.colors.securityAccent
                        },
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = when (status) {
                            ActionStatus.COMPLETED -> "پیغام تصدیق کے بعد بھیج دیا گیا"
                            ActionStatus.CANCELLED -> "پیغام منسوخ کر دیا گیا"
                            ActionStatus.FAILED -> "پیغام بھیجنے میں مسئلہ"
                            else -> "پیغام کی تصدیق ضروری ہے"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    color = platformBadgeColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (action.platform == MessagePlatform.WHATSAPP) {
                                Icons.Rounded.Message
                            } else {
                                Icons.Rounded.Sms
                            },
                            contentDescription = null,
                            tint = platformBadgeColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (action.platform == MessagePlatform.WHATSAPP) "WhatsApp" else "SMS",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = LatinSansFontFamily
                            ),
                            color = platformBadgeColor
                        )
                    }
                }
            }

            if (isPending) {
                Text(
                    text = stringResource(R.string.security_notice_msg),
                    style = MaterialTheme.typography.bodySmall,
                    color = RahbarTheme.colors.onSecurityContainer
                )

                val fieldColors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                    focusedBorderColor = RahbarTheme.colors.securityAccent,
                    unfocusedBorderColor = RahbarTheme.colors.securityBorder
                )

                OutlinedTextField(
                    value = recipientName,
                    onValueChange = { recipientName = it },
                    label = { Text("وصول کنندہ کا نام") },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirm_recipient_name_$messageId")
                )

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = recipientPhone,
                        onValueChange = { recipientPhone = it },
                        label = { Text("فون نمبر (+92…)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = LatinSansFontFamily
                        ),
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("confirm_recipient_phone_$messageId")
                    )
                }

                OutlinedTextField(
                    value = messageBody,
                    onValueChange = { messageBody = it },
                    label = { Text("پیغام کا متن") },
                    minLines = 2,
                    maxLines = 5,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirm_message_body_$messageId")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onCancel,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("cancel_msg_button_$messageId")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_cancel),
                            maxLines = 1
                        )
                    }

                    Button(
                        onClick = { onConfirm(recipientName, recipientPhone, messageBody) },
                        enabled = messageBody.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("confirm_msg_button_$messageId")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_confirm_send),
                            maxLines = 1
                        )
                    }
                }
            } else {
                // Summary after confirmation / cancellation / failure
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (action.recipientName.isNotBlank() || action.recipientPhone.isNotBlank()) {
                        Text(
                            text = "وصول کنندہ: ${listOf(action.recipientName, action.recipientPhone).filter { it.isNotBlank() }.joinToString(" · ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (action.messageBody.isNotBlank()) {
                        Text(
                            text = action.messageBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (!statusNote.isNullOrBlank()) {
                        Text(
                            text = statusNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GithubApkConfirmationCard(
    messageId: Long,
    action: PendingAction.FetchGithubApk,
    status: ActionStatus?,
    statusNote: String?,
    downloadProgress: Int?,
    localApkPath: String?,
    verifiedSha256: String?,
    onConfirmDownload: () -> Unit,
    onCancel: () -> Unit,
    onLaunchInstaller: (String) -> Unit,
    onOpenGithubUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = when (status) {
        ActionStatus.COMPLETED -> RahbarTheme.colors.verifiedContainer
        ActionStatus.CANCELLED -> MaterialTheme.colorScheme.surfaceVariant
        ActionStatus.FAILED -> MaterialTheme.colorScheme.errorContainer
        else -> RahbarTheme.colors.securityContainer
    }
    val borderColor = when (status) {
        ActionStatus.COMPLETED -> RahbarTheme.colors.onVerified.copy(alpha = 0.45f)
        ActionStatus.CANCELLED -> MaterialTheme.colorScheme.outline
        ActionStatus.FAILED -> MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
        else -> RahbarTheme.colors.securityBorder
    }

    Surface(
        color = containerColor,
        border = BorderStroke(1.2.dp, borderColor),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = when (status) {
                        ActionStatus.COMPLETED -> Icons.Rounded.VerifiedUser
                        ActionStatus.FAILED -> Icons.Rounded.WarningAmber
                        ActionStatus.CANCELLED -> Icons.Rounded.Cancel
                        else -> Icons.Rounded.Android
                    },
                    contentDescription = stringResource(R.string.cd_security_shield),
                    tint = when (status) {
                        ActionStatus.COMPLETED -> RahbarTheme.colors.onVerified
                        ActionStatus.FAILED -> MaterialTheme.colorScheme.error
                        ActionStatus.CANCELLED -> MaterialTheme.colorScheme.onSurfaceVariant
                        else -> RahbarTheme.colors.securityAccent
                    },
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = when (status) {
                            ActionStatus.COMPLETED -> "تصدیق شدہ APK تیار ہے"
                            ActionStatus.IN_PROGRESS -> "GitHub سے ڈاؤن لوڈ جاری ہے…"
                            ActionStatus.CANCELLED -> "ڈاؤن لوڈ منسوخ کر دیا گیا"
                            ActionStatus.FAILED -> "GitHub ریلیز میں مسئلہ"
                            else -> "بیرونی APK ماخذ کی تصدیق"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = "github.com/${action.owner}/${action.repo}" +
                                (action.tag?.let { " · $it" } ?: ""),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = MonoFontFamily
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (status == ActionStatus.PENDING_CONFIRMATION || status == null) {
                Text(
                    text = stringResource(R.string.security_notice_apk),
                    style = MaterialTheme.typography.bodySmall,
                    color = RahbarTheme.colors.onSecurityContainer
                )
            }

            if (!action.assetName.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = action.assetName,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = MonoFontFamily
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Size: ${formatFileSize(action.sizeBytes)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = LatinSansFontFamily
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val hashToShow = verifiedSha256 ?: action.expectedSha256
                            if (!hashToShow.isNullOrBlank()) {
                                Text(
                                    text = "SHA-256: ${hashToShow.take(20)}…",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = MonoFontFamily
                                    ),
                                    color = RahbarTheme.colors.onVerified
                                )
                            }
                        }
                    }
                }
            }

            if (status == ActionStatus.IN_PROGRESS) {
                val pct = (downloadProgress ?: 0).coerceIn(0, 100)
                LinearProgressIndicator(
                    progress = { pct / 100f },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "$pct% ڈاؤن لوڈ مکمل",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!statusNote.isNullOrBlank()) {
                Text(
                    text = statusNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            when (status) {
                ActionStatus.PENDING_CONFIRMATION, null -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onCancel,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("cancel_apk_button_$messageId")
                        ) {
                            Text(text = stringResource(R.string.action_cancel), maxLines = 1)
                        }
                        Button(
                            onClick = onConfirmDownload,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .weight(1.3f)
                                .height(48.dp)
                                .testTag("confirm_apk_button_$messageId")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.action_confirm_download),
                                maxLines = 1
                            )
                        }
                    }
                }

                ActionStatus.COMPLETED -> {
                    if (!localApkPath.isNullOrBlank()) {
                        Button(
                            onClick = { onLaunchInstaller(localApkPath) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("install_apk_button_$messageId")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.InstallMobile,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(R.string.action_open_installer))
                        }
                    }
                }

                else -> Unit
            }

            if (!action.releaseHtmlUrl.isNullOrBlank()) {
                TextButton(
                    onClick = { onOpenGithubUrl(action.releaseHtmlUrl) },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_open_github),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

@Composable
fun AppActionResultPill(
    action: PendingAction.OpenApp,
    status: ActionStatus?,
    statusNote: String?,
    modifier: Modifier = Modifier
) {
    val isSuccess = status == ActionStatus.COMPLETED
    Surface(
        color = if (isSuccess) {
            RahbarTheme.colors.verifiedContainer
        } else {
            MaterialTheme.colorScheme.errorContainer
        },
        border = BorderStroke(
            1.dp,
            if (isSuccess) {
                RahbarTheme.colors.onVerified.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
            }
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (isSuccess) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = if (isSuccess) RahbarTheme.colors.onVerified else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
            )
            Column {
                Text(
                    text = action.resolvedLabel ?: action.requestedName,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!statusNote.isNullOrBlank()) {
                    Text(
                        text = statusNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
