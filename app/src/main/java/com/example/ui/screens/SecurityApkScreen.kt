package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ActionLogEntity
import com.example.data.model.CuratedOpenSourceRepos
import com.example.data.model.GithubApkAsset
import com.example.data.model.GithubApkReleaseInfo
import com.example.data.model.GithubFetchState
import com.example.ui.components.formatDateTimeCompact
import com.example.ui.components.formatFileSize
import com.example.ui.theme.LatinSansFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.RahbarTheme

@Composable
fun SecurityApkScreen(
    githubInput: String,
    fetchState: GithubFetchState,
    auditLogs: List<ActionLogEntity>,
    onGithubInputChange: (String) -> Unit,
    onFetchRelease: (String?) -> Unit,
    onDownloadAsset: (GithubApkReleaseInfo, GithubApkAsset) -> Unit,
    onInstallApk: (String, String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onResetFetch: () -> Unit,
    onClearLogs: () -> Unit,
    onBackToChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackToChat)

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SecurityHeaderBanner()
            }

            item {
                GithubLookupCard(
                    input = githubInput,
                    isLoading = fetchState is GithubFetchState.Loading,
                    onInputChange = onGithubInputChange,
                    onFetch = { onFetchRelease(null) }
                )
            }

            item {
                GithubFetchResultSection(
                    state = fetchState,
                    onDownloadAsset = onDownloadAsset,
                    onInstallApk = onInstallApk,
                    onOpenUrl = onOpenUrl,
                    onReset = onResetFetch
                )
            }

            item {
                Text(
                    text = "معروف اوپن سورس GitHub ریپوزٹریز (لائیو تلاش)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CuratedOpenSourceRepos.chunked(2).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row.forEach { repo ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        1.dp,
                                        RahbarTheme.colors.subtleBorder.copy(alpha = 0.7f)
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            onFetchRelease("${repo.owner}/${repo.repo}")
                                        }
                                        .testTag("curated_repo_${repo.repo.lowercase()}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        CompositionLocalProvider(
                                            LocalLayoutDirection provides LayoutDirection.Ltr
                                        ) {
                                            Text(
                                                text = repo.titleUrdu,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontFamily = LatinSansFontFamily
                                                ),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "${repo.owner}/${repo.repo}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = MonoFontFamily
                                                ),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = repo.descriptionUrdu,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.audit_log_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (auditLogs.isNotEmpty()) {
                        IconButton(
                            onClick = onClearLogs,
                            modifier = Modifier.testTag("clear_audit_logs_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "ریکارڈ صاف کریں",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (auditLogs.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            RahbarTheme.colors.subtleBorder.copy(alpha = 0.6f)
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = stringResource(R.string.audit_log_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(
                    items = auditLogs,
                    key = { it.id }
                ) { log ->
                    AuditLogRow(log = log)
                }
            }
        }
    }
}

@Composable
private fun SecurityHeaderBanner() {
    Surface(
        color = RahbarTheme.colors.securityContainer,
        border = BorderStroke(1.dp, RahbarTheme.colors.securityBorder),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Security,
                contentDescription = stringResource(R.string.cd_security_shield),
                tint = RahbarTheme.colors.securityAccent,
                modifier = Modifier.size(26.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "تصدیق شدہ ماخذ اور محفوظ انسٹالیشن",
                    style = MaterialTheme.typography.titleSmall,
                    color = RahbarTheme.colors.onSecurityContainer
                )
                Text(
                    text = stringResource(R.string.security_notice_apk),
                    style = MaterialTheme.typography.bodySmall,
                    color = RahbarTheme.colors.onSecurityContainer.copy(alpha = 0.9f)
                )
            }
        }
    }
}

@Composable
private fun GithubLookupCard(
    input: String,
    isLoading: Boolean,
    onInputChange: (String) -> Unit,
    onFetch: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, RahbarTheme.colors.subtleBorder.copy(alpha = 0.7f)),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                OutlinedTextField(
                    value = input,
                    onValueChange = onInputChange,
                    label = { Text("owner/repo یا GitHub URL") },
                    placeholder = { Text("TeamNewPipe/NewPipe") },
                    leadingIcon = {
                        Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = MonoFontFamily
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { if (!isLoading) onFetch() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("github_repo_input")
                )
            }

            Button(
                onClick = onFetch,
                enabled = input.isNotBlank() && !isLoading,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("fetch_github_release_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("تلاش جاری ہے…")
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Android,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.github_fetch_button))
                }
            }
        }
    }
}

@Composable
private fun GithubFetchResultSection(
    state: GithubFetchState,
    onDownloadAsset: (GithubApkReleaseInfo, GithubApkAsset) -> Unit,
    onInstallApk: (String, String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onReset: () -> Unit
) {
    when (state) {
        GithubFetchState.Idle, GithubFetchState.Loading -> Unit

        is GithubFetchState.Error -> {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = state.messageUrdu,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        is GithubFetchState.ReleaseReady -> {
            val release = state.release
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.2.dp, RahbarTheme.colors.securityBorder),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = "${release.owner}/${release.repo} · ${release.tagName}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = MonoFontFamily
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (release.publishedAt.isNotBlank()) {
                        Text(
                            text = "اشاعت کی تاریخ: ${release.publishedAt}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (release.apkAssets.isEmpty()) {
                        Text(
                            text = "اس ریلیز میں کوئی APK فائل موجود نہیں ملی۔",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        release.apkAssets.forEach { asset ->
                            Surface(
                                color = RahbarTheme.colors.securityContainer,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CompositionLocalProvider(
                                        LocalLayoutDirection provides LayoutDirection.Ltr
                                    ) {
                                        Text(
                                            text = asset.name,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontFamily = MonoFontFamily
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Size: ${formatFileSize(asset.sizeBytes)}" +
                                                if (!asset.digestSha256.isNullOrBlank()) {
                                                    " · SHA-256: ${asset.digestSha256.take(12)}…"
                                                } else "",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = LatinSansFontFamily
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Button(
                                        onClick = { onDownloadAsset(release, asset) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("download_asset_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Download,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(stringResource(R.string.action_confirm_download))
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = onReset) {
                            Text(stringResource(R.string.action_cancel))
                        }
                        TextButton(onClick = { onOpenUrl(release.releaseHtmlUrl) }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.action_open_github))
                        }
                    }
                }
            }
        }

        is GithubFetchState.Downloading -> {
            Surface(
                color = RahbarTheme.colors.securityContainer,
                border = BorderStroke(1.dp, RahbarTheme.colors.securityBorder),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "GitHub سے محفوظ ڈاؤن لوڈ جاری ہے… (${state.progressPercent}%)",
                        style = MaterialTheme.typography.titleSmall,
                        color = RahbarTheme.colors.onSecurityContainer
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = state.asset.name,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = MonoFontFamily
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LinearProgressIndicator(
                        progress = { state.progressPercent / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        is GithubFetchState.ReadyToInstall -> {
            Surface(
                color = RahbarTheme.colors.verifiedContainer,
                border = BorderStroke(1.2.dp, RahbarTheme.colors.onVerified.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = RahbarTheme.colors.onVerified
                        )
                        Text(
                            text = if (state.checksumMatched == true) {
                                "SHA-256 تصدیق مکمل — APK تیار ہے"
                            } else {
                                "APK ڈاؤن لوڈ اور ہیش تیار ہے"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = RahbarTheme.colors.onVerified
                        )
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = "${state.asset.name}\nSHA-256: ${state.computedSha256.take(28)}…",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = MonoFontFamily
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onOpenUrl(state.release.releaseHtmlUrl) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("گٹ ہب دیکھیں", maxLines = 1)
                        }
                        Button(
                            onClick = { onInstallApk(state.localFilePath, state.asset.name) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .weight(1.3f)
                                .height(48.dp)
                                .testTag("security_install_apk_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.InstallMobile,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_open_installer), maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuditLogRow(log: ActionLogEntity) {
    val badgeColor = when (log.outcome) {
        "تصدیق شدہ", "مکمل" -> RahbarTheme.colors.onVerified
        "منسوخ" -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.error
    }
    val badgeBg = when (log.outcome) {
        "تصدیق شدہ", "مکمل" -> RahbarTheme.colors.verifiedContainer
        "منسوخ" -> MaterialTheme.colorScheme.surfaceVariant
        else -> MaterialTheme.colorScheme.errorContainer
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, RahbarTheme.colors.subtleBorder.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = log.titleUrdu,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = badgeBg,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = log.outcome,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = "ہدف: ${log.target}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (log.detailNote.isNotBlank()) {
                Text(
                    text = log.detailNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = log.sourceOrPlatform +
                            (log.sha256Preview?.let { " · #$it" } ?: ""),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = MonoFontFamily
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = formatDateTimeCompact(log.timestamp),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = LatinSansFontFamily
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
