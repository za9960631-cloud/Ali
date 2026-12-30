package com.example.data.model

import androidx.compose.runtime.Immutable

enum class AppTab(val labelResName: String) {
    CHAT("nav_chat"),
    APPS("nav_apps"),
    SECURITY("nav_security")
}

enum class MessageRole {
    USER,
    ASSISTANT,
    SYSTEM_ERROR
}

enum class ActionStatus {
    PENDING_CONFIRMATION,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED,
    FAILED
}

enum class MessagePlatform(val displayNameUrdu: String, val code: String) {
    SMS("ایس ایم ایس (SMS)", "SMS"),
    WHATSAPP("واٹس ایپ (WhatsApp)", "WHATSAPP")
}

enum class AssistantActionType(val wireName: String) {
    NONE("NONE"),
    SEND_SMS("SEND_SMS"),
    SEND_WHATSAPP("SEND_WHATSAPP"),
    OPEN_APP("OPEN_APP"),
    FETCH_GITHUB_APK("FETCH_GITHUB_APK"),
    LIST_INSTALLED_APPS("LIST_INSTALLED_APPS");

    companion object {
        fun fromWireName(value: String?): AssistantActionType {
            return entries.firstOrNull { it.wireName.equals(value?.trim(), ignoreCase = true) }
                ?: NONE
        }
    }
}

sealed interface PendingAction {
    data class SendMessage(
        val platform: MessagePlatform,
        val recipientName: String,
        val recipientPhone: String,
        val messageBody: String
    ) : PendingAction

    data class OpenApp(
        val requestedName: String,
        val resolvedLabel: String?,
        val packageName: String?
    ) : PendingAction

    data class FetchGithubApk(
        val owner: String,
        val repo: String,
        val tag: String?,
        val releaseName: String?,
        val assetName: String?,
        val downloadUrl: String?,
        val releaseHtmlUrl: String?,
        val sizeBytes: Long?,
        val expectedSha256: String?,
        val releaseNotes: String?
    ) : PendingAction
}

@Immutable
data class ChatMessageUi(
    val id: Long,
    val role: MessageRole,
    val text: String,
    val timestamp: Long,
    val pendingAction: PendingAction? = null,
    val actionStatus: ActionStatus? = null,
    val statusNote: String? = null,
    val suggestedReplies: List<String> = emptyList(),
    val localApkPath: String? = null,
    val verifiedSha256: String? = null,
    val downloadProgress: Int? = null
)

@Immutable
data class AssistantStructuredReply(
    val replyUrdu: String,
    val actionType: AssistantActionType,
    val recipientName: String = "",
    val recipientPhone: String = "",
    val messageBody: String = "",
    val appName: String = "",
    val githubOwner: String = "",
    val githubRepo: String = "",
    val githubTag: String = "",
    val suggestedReplies: List<String> = emptyList()
)

@Immutable
data class InstalledAppInfo(
    val label: String,
    val packageName: String,
    val category: AppCategory
)

enum class AppCategory(val labelUrdu: String) {
    ALL("تمام"),
    MESSAGING("پیغام رسانی"),
    MEDIA("میڈیا"),
    UTILITY("افادیت")
}

@Immutable
data class GithubApkReleaseInfo(
    val owner: String,
    val repo: String,
    val tagName: String,
    val releaseName: String,
    val publishedAt: String,
    val releaseHtmlUrl: String,
    val releaseNotes: String,
    val apkAssets: List<GithubApkAsset>
)

@Immutable
data class GithubApkAsset(
    val name: String,
    val sizeBytes: Long,
    val downloadUrl: String,
    val downloadCount: Int,
    val digestSha256: String?
)

@Immutable
data class CuratedRepo(
    val owner: String,
    val repo: String,
    val titleUrdu: String,
    val descriptionUrdu: String
)

val CuratedOpenSourceRepos = listOf(
    CuratedRepo(
        owner = "TeamNewPipe",
        repo = "NewPipe",
        titleUrdu = "NewPipe",
        descriptionUrdu = "ہلکا پھلکا اوپن سورس ویڈیو پلیئر"
    ),
    CuratedRepo(
        owner = "termux",
        repo = "termux-app",
        titleUrdu = "Termux",
        descriptionUrdu = "اینڈرائیڈ ٹرمینل اور لینکس ماحول"
    ),
    CuratedRepo(
        owner = "AntennaPod",
        repo = "AntennaPod",
        titleUrdu = "AntennaPod",
        descriptionUrdu = "پوڈکاسٹ مینیجر اور آڈیو پلیئر"
    ),
    CuratedRepo(
        owner = "localsend",
        repo = "localsend",
        titleUrdu = "LocalSend",
        descriptionUrdu = "مقامی وائی فائی پر محفوظ فائل شیئرنگ"
    )
)

sealed interface GithubFetchState {
    data object Idle : GithubFetchState
    data object Loading : GithubFetchState
    data class ReleaseReady(val release: GithubApkReleaseInfo) : GithubFetchState
    data class Downloading(
        val release: GithubApkReleaseInfo,
        val asset: GithubApkAsset,
        val progressPercent: Int
    ) : GithubFetchState
    data class ReadyToInstall(
        val release: GithubApkReleaseInfo,
        val asset: GithubApkAsset,
        val localFilePath: String,
        val computedSha256: String,
        val checksumMatched: Boolean?
    ) : GithubFetchState
    data class Error(val messageUrdu: String) : GithubFetchState
}
