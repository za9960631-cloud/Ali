package com.example.data.local

import com.example.data.model.ActionStatus
import com.example.data.model.ChatMessageUi
import com.example.data.model.MessagePlatform
import com.example.data.model.MessageRole
import com.example.data.model.PendingAction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

class RahbarRepository(
    private val chatDao: ChatDao,
    private val actionLogDao: ActionLogDao
) {
    val messages: Flow<List<ChatMessageUi>> = chatDao.observeMessages().map { rows ->
        rows.map { it.toUiModel() }
    }

    val actionLogs: Flow<List<ActionLogEntity>> = actionLogDao.observeLogs()

    suspend fun addMessage(
        role: MessageRole,
        text: String,
        pendingAction: PendingAction? = null,
        actionStatus: ActionStatus? = null,
        statusNote: String? = null,
        suggestedReplies: List<String> = emptyList()
    ): Long {
        val (actionType, actionJson) = pendingAction?.encode() ?: (null to null)
        val suggestionsJson = if (suggestedReplies.isNotEmpty()) {
            JSONArray(suggestedReplies).toString()
        } else {
            null
        }
        return chatDao.insertMessage(
            ChatMessageEntity(
                role = role.name,
                text = text,
                timestamp = System.currentTimeMillis(),
                pendingActionType = actionType,
                pendingActionJson = actionJson,
                actionStatus = actionStatus?.name,
                statusNote = statusNote,
                suggestedRepliesJson = suggestionsJson
            )
        )
    }

    suspend fun updateMessageAction(
        messageId: Long,
        status: ActionStatus,
        statusNote: String?,
        updatedAction: PendingAction? = null,
        localApkPath: String? = null,
        verifiedSha256: String? = null
    ) {
        chatDao.updateMessageActionState(
            messageId = messageId,
            status = status.name,
            statusNote = statusNote,
            updatedActionJson = updatedAction?.encode()?.second,
            localApkPath = localApkPath,
            verifiedSha256 = verifiedSha256
        )
    }

    suspend fun clearChat() {
        chatDao.clearAllMessages()
    }

    suspend fun recordAuditLog(
        actionType: String,
        titleUrdu: String,
        target: String,
        sourceOrPlatform: String,
        outcome: String,
        detailNote: String,
        sha256Preview: String? = null
    ) {
        actionLogDao.insertLog(
            ActionLogEntity(
                actionType = actionType,
                titleUrdu = titleUrdu,
                target = target,
                sourceOrPlatform = sourceOrPlatform,
                outcome = outcome,
                detailNote = detailNote,
                sha256Preview = sha256Preview,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    suspend fun clearAuditLogs() {
        actionLogDao.clearLogs()
    }

    private fun ChatMessageEntity.toUiModel(): ChatMessageUi {
        val decodedRole = runCatching { MessageRole.valueOf(role) }
            .getOrDefault(MessageRole.ASSISTANT)
        val decodedStatus = actionStatus?.let { raw ->
            runCatching { ActionStatus.valueOf(raw) }.getOrNull()
        }
        val decodedSuggestions = suggestedRepliesJson?.let { raw ->
            runCatching {
                val arr = JSONArray(raw)
                List(arr.length()) { idx -> arr.optString(idx) }.filter { it.isNotBlank() }
            }.getOrDefault(emptyList())
        } ?: emptyList()

        return ChatMessageUi(
            id = id,
            role = decodedRole,
            text = text,
            timestamp = timestamp,
            pendingAction = decodePendingAction(pendingActionType, pendingActionJson),
            actionStatus = decodedStatus,
            statusNote = statusNote,
            suggestedReplies = decodedSuggestions,
            localApkPath = localApkPath,
            verifiedSha256 = verifiedSha256
        )
    }

    private fun PendingAction.encode(): Pair<String, String> {
        val obj = JSONObject()
        return when (this) {
            is PendingAction.SendMessage -> {
                obj.put("platform", platform.name)
                obj.put("recipientName", recipientName)
                obj.put("recipientPhone", recipientPhone)
                obj.put("messageBody", messageBody)
                "SEND_MESSAGE" to obj.toString()
            }

            is PendingAction.OpenApp -> {
                obj.put("requestedName", requestedName)
                obj.put("resolvedLabel", resolvedLabel.orEmpty())
                obj.put("packageName", packageName.orEmpty())
                "OPEN_APP" to obj.toString()
            }

            is PendingAction.FetchGithubApk -> {
                obj.put("owner", owner)
                obj.put("repo", repo)
                obj.put("tag", tag.orEmpty())
                obj.put("releaseName", releaseName.orEmpty())
                obj.put("assetName", assetName.orEmpty())
                obj.put("downloadUrl", downloadUrl.orEmpty())
                obj.put("releaseHtmlUrl", releaseHtmlUrl.orEmpty())
                obj.put("sizeBytes", sizeBytes ?: -1L)
                obj.put("expectedSha256", expectedSha256.orEmpty())
                obj.put("releaseNotes", releaseNotes.orEmpty())
                "FETCH_GITHUB_APK" to obj.toString()
            }
        }
    }

    private fun decodePendingAction(type: String?, jsonStr: String?): PendingAction? {
        if (type.isNullOrBlank() || jsonStr.isNullOrBlank()) return null
        return runCatching {
            val obj = JSONObject(jsonStr)
            when (type) {
                "SEND_MESSAGE" -> PendingAction.SendMessage(
                    platform = runCatching {
                        MessagePlatform.valueOf(obj.optString("platform", "SMS"))
                    }.getOrDefault(MessagePlatform.SMS),
                    recipientName = obj.optString("recipientName"),
                    recipientPhone = obj.optString("recipientPhone"),
                    messageBody = obj.optString("messageBody")
                )

                "OPEN_APP" -> PendingAction.OpenApp(
                    requestedName = obj.optString("requestedName"),
                    resolvedLabel = obj.optString("resolvedLabel").ifBlank { null },
                    packageName = obj.optString("packageName").ifBlank { null }
                )

                "FETCH_GITHUB_APK" -> PendingAction.FetchGithubApk(
                    owner = obj.optString("owner"),
                    repo = obj.optString("repo"),
                    tag = obj.optString("tag").ifBlank { null },
                    releaseName = obj.optString("releaseName").ifBlank { null },
                    assetName = obj.optString("assetName").ifBlank { null },
                    downloadUrl = obj.optString("downloadUrl").ifBlank { null },
                    releaseHtmlUrl = obj.optString("releaseHtmlUrl").ifBlank { null },
                    sizeBytes = obj.optLong("sizeBytes", -1L).takeIf { it >= 0L },
                    expectedSha256 = obj.optString("expectedSha256").ifBlank { null },
                    releaseNotes = obj.optString("releaseNotes").ifBlank { null }
                )

                else -> null
            }
        }.getOrNull()
    }
}
