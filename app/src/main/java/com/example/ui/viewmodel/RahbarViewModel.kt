package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiAssistantEngine
import com.example.data.device.DeviceActionResult
import com.example.data.device.DeviceControlManager
import com.example.data.device.UrduSpeechManager
import com.example.data.github.GitHubReleaseService
import com.example.data.local.ActionLogEntity
import com.example.data.local.RahbarDatabase
import com.example.data.local.RahbarRepository
import com.example.data.model.ActionStatus
import com.example.data.model.AppCategory
import com.example.data.model.AppTab
import com.example.data.model.AssistantActionType
import com.example.data.model.ChatMessageUi
import com.example.data.model.GithubApkAsset
import com.example.data.model.GithubApkReleaseInfo
import com.example.data.model.GithubFetchState
import com.example.data.model.InstalledAppInfo
import com.example.data.model.MessagePlatform
import com.example.data.model.MessageRole
import com.example.data.model.PendingAction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private const val TAG = "RahbarViewModel"

class RahbarViewModel(application: Application) : AndroidViewModel(application) {

    private val database = RahbarDatabase.getInstance(application)
    private val repository = RahbarRepository(database.chatDao(), database.actionLogDao())
    private val aiEngine = AiAssistantEngine()
    private val deviceManager = DeviceControlManager(application)
    private val githubService = GitHubReleaseService()
    private val speechManager = UrduSpeechManager(application)

    private val _selectedTab = MutableStateFlow(AppTab.CHAT)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _composerText = MutableStateFlow("")
    val composerText: StateFlow<String> = _composerText.asStateFlow()

    private val _isThinking = MutableStateFlow(false)
    val isThinking: StateFlow<Boolean> = _isThinking.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _appSearchQuery = MutableStateFlow("")
    val appSearchQuery: StateFlow<String> = _appSearchQuery.asStateFlow()

    private val _selectedAppCategory = MutableStateFlow(AppCategory.ALL)
    val selectedAppCategory: StateFlow<AppCategory> = _selectedAppCategory.asStateFlow()

    private val _githubInput = MutableStateFlow("")
    val githubInput: StateFlow<String> = _githubInput.asStateFlow()

    private val _githubFetchState = MutableStateFlow<GithubFetchState>(GithubFetchState.Idle)
    val githubFetchState: StateFlow<GithubFetchState> = _githubFetchState.asStateFlow()

    private val _downloadProgressByMsgId = MutableStateFlow<Map<Long, Int>>(emptyMap())

    private val _toastEvent = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvent: SharedFlow<String> = _toastEvent.asSharedFlow()

    val speakingMessageId: StateFlow<Long?> = speechManager.speakingMessageId

    val messages: StateFlow<List<ChatMessageUi>> = combine(
        repository.messages,
        _downloadProgressByMsgId
    ) { list, progressMap ->
        list.map { msg ->
            val progress = progressMap[msg.id]
            if (progress != null) msg.copy(downloadProgress = progress) else msg
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val actionLogs: StateFlow<List<ActionLogEntity>> = repository.actionLogs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val filteredApps: StateFlow<List<InstalledAppInfo>> = combine(
        _installedApps,
        _appSearchQuery,
        _selectedAppCategory
    ) { apps, query, category ->
        apps.filter { app ->
            val matchesCategory = category == AppCategory.ALL || app.category == category
            val q = query.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                app.label.lowercase().contains(q) ||
                app.packageName.lowercase().contains(q)
            matchesCategory && matchesQuery
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    init {
        refreshInstalledApps()
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
        if (tab == AppTab.APPS) {
            refreshInstalledApps()
        }
    }

    fun onComposerTextChange(value: String) {
        _composerText.value = value
    }

    fun onAppSearchChange(value: String) {
        _appSearchQuery.value = value
    }

    fun onAppCategoryChange(category: AppCategory) {
        _selectedAppCategory.value = category
    }

    fun onGithubInputChange(value: String) {
        _githubInput.value = value
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                deviceManager.getLaunchableApps()
            }
            _installedApps.value = loaded
        }
    }

    fun sendMessage(overrideText: String? = null) {
        val text = (overrideText ?: _composerText.value).trim()
        if (text.isBlank() || _isThinking.value) return

        if (overrideText == null) {
            _composerText.value = ""
        }
        _selectedTab.value = AppTab.CHAT
        speechManager.stop()

        viewModelScope.launch {
            val historySnapshot = messages.value
            repository.addMessage(role = MessageRole.USER, text = text)
            _isThinking.value = true

            try {
                val appLabels = _installedApps.value.map { it.label }
                val structured = aiEngine.sendUrduMessage(
                    userPrompt = text,
                    recentMessages = historySnapshot,
                    installedAppNames = appLabels
                )

                var pendingAction: PendingAction? = null
                var initialStatus: ActionStatus? = null
                var statusNote: String? = null

                when (structured.actionType) {
                    AssistantActionType.SEND_SMS -> {
                        pendingAction = PendingAction.SendMessage(
                            platform = MessagePlatform.SMS,
                            recipientName = structured.recipientName,
                            recipientPhone = structured.recipientPhone,
                            messageBody = structured.messageBody
                        )
                        initialStatus = ActionStatus.PENDING_CONFIRMATION
                    }

                    AssistantActionType.SEND_WHATSAPP -> {
                        pendingAction = PendingAction.SendMessage(
                            platform = MessagePlatform.WHATSAPP,
                            recipientName = structured.recipientName,
                            recipientPhone = structured.recipientPhone,
                            messageBody = structured.messageBody
                        )
                        initialStatus = ActionStatus.PENDING_CONFIRMATION
                    }

                    AssistantActionType.OPEN_APP -> {
                        val match = deviceManager.findMatchingApp(
                            structured.appName,
                            _installedApps.value
                        )
                        if (match != null) {
                            val result = deviceManager.launchApp(match.packageName, match.label)
                            pendingAction = PendingAction.OpenApp(
                                requestedName = structured.appName,
                                resolvedLabel = match.label,
                                packageName = match.packageName
                            )
                            when (result) {
                                is DeviceActionResult.Success -> {
                                    initialStatus = ActionStatus.COMPLETED
                                    statusNote = result.messageUrdu
                                    repository.recordAuditLog(
                                        actionType = "OPEN_APP",
                                        titleUrdu = "ایپ کھولی گئی",
                                        target = match.label,
                                        sourceOrPlatform = match.packageName,
                                        outcome = "مکمل",
                                        detailNote = result.messageUrdu
                                    )
                                }

                                is DeviceActionResult.Error -> {
                                    initialStatus = ActionStatus.FAILED
                                    statusNote = result.messageUrdu
                                    repository.recordAuditLog(
                                        actionType = "OPEN_APP",
                                        titleUrdu = "ایپ کھولنا ناکام",
                                        target = match.label,
                                        sourceOrPlatform = match.packageName,
                                        outcome = "ناکام",
                                        detailNote = result.messageUrdu
                                    )
                                }
                            }
                        } else {
                            pendingAction = PendingAction.OpenApp(
                                requestedName = structured.appName.ifBlank { "نامعلوم ایپ" },
                                resolvedLabel = null,
                                packageName = null
                            )
                            initialStatus = ActionStatus.FAILED
                            statusNote = "'${structured.appName}' اس فون پر انسٹال شدہ ایپس میں نہیں ملی۔"
                        }
                    }

                    AssistantActionType.FETCH_GITHUB_APK -> {
                        val owner = structured.githubOwner
                        val repo = structured.githubRepo
                        if (owner.isNotBlank() && repo.isNotBlank()) {
                            try {
                                val release = githubService.fetchReleaseApks(
                                    owner = owner,
                                    repo = repo,
                                    tag = structured.githubTag.ifBlank { null }
                                )
                                val primaryApk = release.apkAssets.firstOrNull()
                                pendingAction = PendingAction.FetchGithubApk(
                                    owner = release.owner,
                                    repo = release.repo,
                                    tag = release.tagName,
                                    releaseName = release.releaseName,
                                    assetName = primaryApk?.name,
                                    downloadUrl = primaryApk?.downloadUrl,
                                    releaseHtmlUrl = release.releaseHtmlUrl,
                                    sizeBytes = primaryApk?.sizeBytes,
                                    expectedSha256 = primaryApk?.digestSha256,
                                    releaseNotes = release.releaseNotes.ifBlank { null }
                                )
                                initialStatus = if (primaryApk != null) {
                                    ActionStatus.PENDING_CONFIRMATION
                                } else {
                                    ActionStatus.FAILED
                                }
                                statusNote = if (primaryApk == null) {
                                    "اس ریلیز (${release.tagName}) میں کوئی APK فائل موجود نہیں ملی۔"
                                } else {
                                    null
                                }
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                Log.e(TAG, "GitHub release lookup failed", e)
                                pendingAction = PendingAction.FetchGithubApk(
                                    owner = owner,
                                    repo = repo,
                                    tag = structured.githubTag.ifBlank { null },
                                    releaseName = null,
                                    assetName = null,
                                    downloadUrl = null,
                                    releaseHtmlUrl = "https://github.com/$owner/$repo/releases",
                                    sizeBytes = null,
                                    expectedSha256 = null,
                                    releaseNotes = null
                                )
                                initialStatus = ActionStatus.FAILED
                                statusNote = e.localizedMessage ?: "GitHub سے معلومات حاصل نہیں ہو سکیں۔"
                            }
                        } else {
                            statusNote = "براہ کرم ریپوزٹری کا درست نام (owner/repo) بتائیں۔"
                        }
                    }

                    AssistantActionType.LIST_INSTALLED_APPS -> {
                        val preview = _installedApps.value.take(10).joinToString("، ") { it.label }
                        statusNote = if (preview.isNotBlank()) {
                            "کچھ دستیاب ایپس: $preview — مکمل فہرست 'ایپس' ٹیب میں دیکھیں۔"
                        } else {
                            "انسٹال شدہ ایپس کی فہرست کے لیے 'ایپس' ٹیب کھولیں۔"
                        }
                    }

                    AssistantActionType.NONE -> Unit
                }

                repository.addMessage(
                    role = MessageRole.ASSISTANT,
                    text = structured.replyUrdu,
                    pendingAction = pendingAction,
                    actionStatus = initialStatus,
                    statusNote = statusNote,
                    suggestedReplies = structured.suggestedReplies
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI generation timed out", e)
                repository.addMessage(
                    role = MessageRole.SYSTEM_ERROR,
                    text = "معذرت، جواب حاصل کرنے میں مقررہ وقت ختم ہو گیا۔ براہ کرم انٹرنیٹ کنکشن چیک کر کے دوبارہ کوشش کریں۔"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI generation failed", e)
                val detail = e.localizedMessage.orEmpty()
                val friendly = if (detail.isNotBlank()) {
                    "معذرت، اے آئی رابطے میں خرابی پیش آئی: $detail"
                } else {
                    "معذرت، اس وقت جواب تیار نہیں کیا جا سکا۔ براہ کرم دوبارہ کوشش کریں۔"
                }
                repository.addMessage(
                    role = MessageRole.SYSTEM_ERROR,
                    text = friendly
                )
            } finally {
                _isThinking.value = false
            }
        }
    }

    fun confirmSendMessage(
        messageId: Long,
        original: PendingAction.SendMessage,
        recipientName: String,
        recipientPhone: String,
        messageBody: String
    ) {
        viewModelScope.launch {
            val updatedAction = original.copy(
                recipientName = recipientName.trim(),
                recipientPhone = recipientPhone.trim(),
                messageBody = messageBody.trim()
            )
            val result = deviceManager.sendConfirmedMessage(
                platform = updatedAction.platform,
                phone = updatedAction.recipientPhone,
                messageBody = updatedAction.messageBody
            )

            val targetLabel = updatedAction.recipientName.ifBlank {
                updatedAction.recipientPhone.ifBlank { "وصول کنندہ" }
            }
            when (result) {
                is DeviceActionResult.Success -> {
                    repository.updateMessageAction(
                        messageId = messageId,
                        status = ActionStatus.COMPLETED,
                        statusNote = result.messageUrdu,
                        updatedAction = updatedAction
                    )
                    repository.recordAuditLog(
                        actionType = updatedAction.platform.code,
                        titleUrdu = "پیغام تصدیق کے بعد بھیجا گیا",
                        target = targetLabel,
                        sourceOrPlatform = updatedAction.platform.displayNameUrdu,
                        outcome = "تصدیق شدہ",
                        detailNote = updatedAction.messageBody.take(120)
                    )
                    _toastEvent.tryEmit(result.messageUrdu)
                }

                is DeviceActionResult.Error -> {
                    repository.updateMessageAction(
                        messageId = messageId,
                        status = ActionStatus.FAILED,
                        statusNote = result.messageUrdu,
                        updatedAction = updatedAction
                    )
                    repository.recordAuditLog(
                        actionType = updatedAction.platform.code,
                        titleUrdu = "پیغام بھیجنا ناکام",
                        target = targetLabel,
                        sourceOrPlatform = updatedAction.platform.displayNameUrdu,
                        outcome = "ناکام",
                        detailNote = result.messageUrdu
                    )
                    _toastEvent.tryEmit(result.messageUrdu)
                }
            }
        }
    }

    fun cancelPendingAction(messageId: Long, action: PendingAction) {
        viewModelScope.launch {
            val (type, title, target, source) = when (action) {
                is PendingAction.SendMessage -> ActionAuditMeta(
                    actionType = action.platform.code,
                    title = "پیغام منسوخ کر دیا گیا",
                    target = action.recipientName.ifBlank { action.recipientPhone.ifBlank { "وصول کنندہ" } },
                    source = action.platform.displayNameUrdu
                )

                is PendingAction.FetchGithubApk -> ActionAuditMeta(
                    actionType = "GITHUB_APK",
                    title = "APK ڈاؤن لوڈ منسوخ",
                    target = action.assetName ?: action.repo,
                    source = "github.com/${action.owner}/${action.repo}"
                )

                is PendingAction.OpenApp -> ActionAuditMeta(
                    actionType = "OPEN_APP",
                    title = "ایپ کھولنا منسوخ",
                    target = action.resolvedLabel ?: action.requestedName,
                    source = action.packageName ?: "Android"
                )
            }
            repository.updateMessageAction(
                messageId = messageId,
                status = ActionStatus.CANCELLED,
                statusNote = "صارف نے یہ عمل منسوخ کر دیا ہے۔"
            )
            repository.recordAuditLog(
                actionType = type,
                titleUrdu = title,
                target = target,
                sourceOrPlatform = source,
                outcome = "منسوخ",
                detailNote = "صارف نے حفاظتی تصدیق مسترد کی۔"
            )
        }
    }

    fun confirmDownloadApkFromChat(
        messageId: Long,
        action: PendingAction.FetchGithubApk
    ) {
        val url = action.downloadUrl
        val assetName = action.assetName
        if (url.isNullOrBlank() || assetName.isNullOrBlank()) {
            _toastEvent.tryEmit("اس ریلیز کے لیے ڈاؤن لوڈ لنک دستیاب نہیں ہے۔")
            return
        }

        viewModelScope.launch {
            repository.updateMessageAction(
                messageId = messageId,
                status = ActionStatus.IN_PROGRESS,
                statusNote = "GitHub سے محفوظ ڈاؤن لوڈ جاری ہے…"
            )
            try {
                val downloaded = githubService.downloadApkWithVerification(
                    context = getApplication(),
                    owner = action.owner,
                    repo = action.repo,
                    assetName = assetName,
                    downloadUrl = url,
                    expectedSha256 = action.expectedSha256,
                    onProgress = { pct ->
                        _downloadProgressByMsgId.value =
                            _downloadProgressByMsgId.value + (messageId to pct)
                    }
                )
                val verificationNote = when (downloaded.checksumMatched) {
                    true -> "SHA-256 تصدیق کامیاب! فائل محفوظ طور پر ڈاؤن لوڈ ہو گئی ہے۔"
                    null -> "فائل ڈاؤن لوڈ ہو گئی اور SHA-256 ہیش تیار ہے۔ انسٹال کے لیے بٹن دبائیں۔"
                    false -> "ہیش مطابقت نہیں رکھتا۔"
                }
                repository.updateMessageAction(
                    messageId = messageId,
                    status = ActionStatus.COMPLETED,
                    statusNote = verificationNote,
                    localApkPath = downloaded.file.absolutePath,
                    verifiedSha256 = downloaded.sha256Hex
                )
                repository.recordAuditLog(
                    actionType = "GITHUB_APK",
                    titleUrdu = "APK ڈاؤن لوڈ اور تصدیق مکمل",
                    target = assetName,
                    sourceOrPlatform = "github.com/${action.owner}/${action.repo}",
                    outcome = "تصدیق شدہ",
                    detailNote = verificationNote,
                    sha256Preview = downloaded.sha256Hex.take(16)
                )
                _toastEvent.tryEmit("فائل ڈاؤن لوڈ ہو گئی — اب انسٹالر کھول سکتے ہیں۔")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "APK download failed", e)
                val errMsg = e.localizedMessage ?: "APK ڈاؤن لوڈ میں خرابی پیش آئی۔"
                repository.updateMessageAction(
                    messageId = messageId,
                    status = ActionStatus.FAILED,
                    statusNote = errMsg
                )
                repository.recordAuditLog(
                    actionType = "GITHUB_APK",
                    titleUrdu = "APK ڈاؤن لوڈ ناکام",
                    target = assetName,
                    sourceOrPlatform = "github.com/${action.owner}/${action.repo}",
                    outcome = "ناکام",
                    detailNote = errMsg
                )
                _toastEvent.tryEmit(errMsg)
            } finally {
                _downloadProgressByMsgId.value = _downloadProgressByMsgId.value - messageId
            }
        }
    }

    fun launchDownloadedApk(localPath: String, label: String) {
        val result = deviceManager.openVerifiedApkInstaller(File(localPath))
        when (result) {
            is DeviceActionResult.Success -> {
                viewModelScope.launch {
                    repository.recordAuditLog(
                        actionType = "APK_INSTALL_HANDOFF",
                        titleUrdu = "اینڈرائیڈ انسٹالر کھولا گیا",
                        target = label,
                        sourceOrPlatform = "FileProvider",
                        outcome = "مکمل",
                        detailNote = result.messageUrdu
                    )
                }
                _toastEvent.tryEmit(result.messageUrdu)
            }

            is DeviceActionResult.Error -> _toastEvent.tryEmit(result.messageUrdu)
        }
    }

    fun openExternalUrl(url: String) {
        val result = deviceManager.openExternalUrl(url)
        if (result is DeviceActionResult.Error) {
            _toastEvent.tryEmit(result.messageUrdu)
        }
    }

    fun launchAppDirectly(app: InstalledAppInfo) {
        val result = deviceManager.launchApp(app.packageName, app.label)
        viewModelScope.launch {
            val outcome = if (result is DeviceActionResult.Success) "مکمل" else "ناکام"
            val msg = when (result) {
                is DeviceActionResult.Success -> result.messageUrdu
                is DeviceActionResult.Error -> result.messageUrdu
            }
            repository.recordAuditLog(
                actionType = "OPEN_APP",
                titleUrdu = if (result is DeviceActionResult.Success) "ایپ کھولی گئی" else "ایپ کھولنا ناکام",
                target = app.label,
                sourceOrPlatform = app.packageName,
                outcome = outcome,
                detailNote = msg
            )
            _toastEvent.tryEmit(msg)
        }
    }

    fun fetchGithubReleaseDirect(rawInput: String? = null) {
        val source = rawInput ?: _githubInput.value
        val parsed = githubService.parseRepoInput(source)
        if (parsed == null) {
            _githubFetchState.value = GithubFetchState.Error(
                "براہ کرم درست GitHub ریپوزٹری لکھیں، جیسے TeamNewPipe/NewPipe یا مکمل https://github.com/... لنک۔"
            )
            return
        }
        if (rawInput != null) {
            _githubInput.value = "${parsed.first}/${parsed.second}"
        }
        viewModelScope.launch {
            _githubFetchState.value = GithubFetchState.Loading
            try {
                val release = githubService.fetchReleaseApks(parsed.first, parsed.second)
                _githubFetchState.value = GithubFetchState.ReleaseReady(release)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Direct GitHub release fetch failed", e)
                _githubFetchState.value = GithubFetchState.Error(
                    e.localizedMessage ?: "GitHub ریلیز حاصل کرنے میں خرابی پیش آئی۔"
                )
            }
        }
    }

    fun downloadApkFromSecurityTab(
        release: GithubApkReleaseInfo,
        asset: GithubApkAsset
    ) {
        viewModelScope.launch {
            _githubFetchState.value = GithubFetchState.Downloading(release, asset, 0)
            try {
                val downloaded = githubService.downloadApkWithVerification(
                    context = getApplication(),
                    owner = release.owner,
                    repo = release.repo,
                    assetName = asset.name,
                    downloadUrl = asset.downloadUrl,
                    expectedSha256 = asset.digestSha256,
                    onProgress = { pct ->
                        _githubFetchState.value = GithubFetchState.Downloading(release, asset, pct)
                    }
                )
                _githubFetchState.value = GithubFetchState.ReadyToInstall(
                    release = release,
                    asset = asset,
                    localFilePath = downloaded.file.absolutePath,
                    computedSha256 = downloaded.sha256Hex,
                    checksumMatched = downloaded.checksumMatched
                )
                repository.recordAuditLog(
                    actionType = "GITHUB_APK",
                    titleUrdu = "APK ڈاؤن لوڈ اور تصدیق مکمل",
                    target = asset.name,
                    sourceOrPlatform = "github.com/${release.owner}/${release.repo}",
                    outcome = "تصدیق شدہ",
                    detailNote = "ورژن ${release.tagName} کامیابی سے تصدیق ہو گیا۔",
                    sha256Preview = downloaded.sha256Hex.take(16)
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Direct APK download failed", e)
                val err = e.localizedMessage ?: "ڈاؤن لوڈ ناکام رہا۔"
                _githubFetchState.value = GithubFetchState.Error(err)
                repository.recordAuditLog(
                    actionType = "GITHUB_APK",
                    titleUrdu = "APK ڈاؤن لوڈ ناکام",
                    target = asset.name,
                    sourceOrPlatform = "github.com/${release.owner}/${release.repo}",
                    outcome = "ناکام",
                    detailNote = err
                )
            }
        }
    }

    fun resetGithubState() {
        _githubFetchState.value = GithubFetchState.Idle
    }

    fun speakMessage(messageId: Long, text: String) {
        val started = speechManager.speak(messageId, text)
        if (!started) {
            _toastEvent.tryEmit("اس ڈیوائس پر اردو آواز (TTS) دستیاب نہیں ہے۔")
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            speechManager.stop()
            repository.clearChat()
            _toastEvent.tryEmit("نئی گفتگو شروع ہو گئی ہے۔")
        }
    }

    fun clearAuditLogs() {
        viewModelScope.launch {
            repository.clearAuditLogs()
            _toastEvent.tryEmit("حفاظتی ریکارڈ صاف کر دیا گیا ہے۔")
        }
    }

    fun showToast(message: String) {
        _toastEvent.tryEmit(message)
    }

    override fun onCleared() {
        super.onCleared()
        speechManager.shutdown()
    }

    private data class ActionAuditMeta(
        val actionType: String,
        val title: String,
        val target: String,
        val source: String
    )
}
