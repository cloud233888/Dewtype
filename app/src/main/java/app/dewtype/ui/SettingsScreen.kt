package app.dewtype.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.Lifecycle
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.dewtype.BuildConfig
import app.dewtype.data.AppSettings
import app.dewtype.version.AppVersion
import app.dewtype.data.LastDictationDebugStore
import app.dewtype.data.AuthType
import app.dewtype.data.LanguageOption
import app.dewtype.data.Languages
import app.dewtype.data.ProfileRouting
import app.dewtype.data.ProfilePreset
import app.dewtype.data.ProfileSecrets
import app.dewtype.data.ServerProfile
import app.dewtype.audio.AudioTuning
import app.dewtype.audio.SessionLimit
import app.dewtype.data.SettingsRepository
import app.dewtype.network.ConnectionTestResult
import app.dewtype.network.CleanupClient
import app.dewtype.network.SttClient
import app.dewtype.network.UrlPolicy
import app.dewtype.service.FloatingBubbleService
import app.dewtype.ui.components.Button
import app.dewtype.ui.components.Card
import app.dewtype.ui.components.FilterChip
import app.dewtype.ui.components.GlassScreen
import app.dewtype.ui.components.IconButton
import app.dewtype.ui.components.NavRow
import app.dewtype.ui.theme.Hd
import app.dewtype.ui.components.OutlinedButton
import app.dewtype.ui.components.Switch
import app.dewtype.ui.components.TextButton
import app.dewtype.service.AccessibilityStatus
import app.dewtype.service.DewtypeAccessibilityService
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    repository: SettingsRepository,
    onOpenOnboarding: () -> Unit,
    onNavigate: (Route) -> Unit = {},
    onEditLanguages: (profileId: String) -> Unit = { onNavigate(Route.LANGUAGES) },
    /** Opens the language packs screen; with a profile id it picks that profile's pack. */
    onOpenPacks: (profileId: String?) -> Unit = {}
) {
    val context = LocalContext.current
    val packStatus by ((context.applicationContext as? app.dewtype.DewtypeApp)?.packStore?.status
        ?: kotlinx.coroutines.flow.MutableStateFlow(emptyMap())).collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val settings by repository.settingsFlow.collectAsStateWithLifecycle(initialValue = AppSettings())
    val bubbleRunning by FloatingBubbleService.isRunning.collectAsStateWithLifecycle()
    val a11yLive by DewtypeAccessibilityService.isConnected.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    var a11yEnabled by remember { mutableStateOf(AccessibilityStatus.isEnabled(context) || a11yLive) }
    DisposableEffect(lifecycleOwner, a11yLive) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                a11yEnabled = AccessibilityStatus.isEnabled(context) || DewtypeAccessibilityService.isConnected.value
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        a11yEnabled = AccessibilityStatus.isEnabled(context) || a11yLive
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val a11yConnected = a11yEnabled
    val lastDebug by LastDictationDebugStore.lastDebug.collectAsStateWithLifecycle()

    var showPresetDialog by remember { mutableStateOf(false) }

    // Editable fields bound to the currently selected profile
    var editingProfileId by remember { mutableStateOf<String?>(null) }
    var profileName by remember { mutableStateOf("") }
    var profilePreset by remember { mutableStateOf(ProfilePreset.TAILSCALE_HTTP) }
    var baseUrl by remember { mutableStateOf("") }
    var authType by remember { mutableStateOf(AuthType.BEARER) }
    var bearerToken by remember { mutableStateOf("") }
    var basicUsername by remember { mutableStateOf("") }
    var basicPassword by remember { mutableStateOf("") }
    var customHeaderName by remember { mutableStateOf("") }
    var customHeaderValue by remember { mutableStateOf("") }
    var showSecret by remember { mutableStateOf(false) }
    var sttModel by remember { mutableStateOf(AppSettings.DEFAULT_STT_MODEL) }
    var trustUserCa by remember { mutableStateOf(false) }

    var cleanupEnabled by remember { mutableStateOf(false) }
    var llmUrl by remember { mutableStateOf("") }
    var llmApiKey by remember { mutableStateOf("") }
    var showLlmKey by remember { mutableStateOf(false) }
    var llmModel by remember { mutableStateOf("") }
    var llmPrompt by remember { mutableStateOf(AppSettings.DEFAULT_CLEANUP_PROMPT) }


    var testingConnection by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<ConnectionTestResult?>(null) }
    var testingCleanup by remember { mutableStateOf(false) }
    var cleanupTestResult by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    // Expand a profile after it is created, or if the one being edited was deleted.
    LaunchedEffect(settings.profiles.map { it.id }, settings.activeProfileId) {
        if (editingProfileId == null || settings.profiles.none { it.id == editingProfileId }) {
            editingProfileId = settings.activeProfile?.id
        }
    }

    // Sync form state whenever the expanded profile changes.
    LaunchedEffect(editingProfileId) {
        val active = settings.profiles.firstOrNull { it.id == editingProfileId }
        if (active != null) {
            profileName = active.name
            profilePreset = active.preset
            baseUrl = active.baseUrl
            authType = active.authType
            customHeaderName = active.customHeaderName
            sttModel = active.sttModel
            trustUserCa = active.trustUserCa
            cleanupEnabled = active.cleanupEnabled
            llmUrl = active.llmUrl
            llmModel = active.llmModel
            llmPrompt = active.llmPrompt

            val secrets = repository.loadSecrets(active.id)
            bearerToken = secrets.bearerToken
            basicUsername = secrets.basicUsername
            basicPassword = secrets.basicPassword
            customHeaderValue = secrets.customHeaderValue
            llmApiKey = secrets.llmApiKey
            testResult = null
            cleanupTestResult = null
            statusBanner = null
        }
    }

    val sttClient = remember { SttClient() }

    val editingOnDevice = settings.profiles.firstOrNull { it.id == editingProfileId }?.isOnDevice == true
    val urlValidationError = remember(baseUrl, editingOnDevice) {
        when {
            editingOnDevice -> null
            baseUrl.isBlank() -> "请输入你的服务器地址。"
            else -> runCatching { UrlPolicy.validateUrl(baseUrl) }.exceptionOrNull()?.message
        }
    }

    val llmUrlValidationError = remember(llmUrl, cleanupEnabled) {
        if (!cleanupEnabled || llmUrl.isBlank()) null
        else runCatching { UrlPolicy.validateUrl(llmUrl) }.exceptionOrNull()?.message
    }

    fun buildDraftProfile(): Pair<ServerProfile, ProfileSecrets> {
        val profile = ServerProfile(
            id = editingProfileId ?: ServerProfile.fromPreset(profilePreset).id,
            name = profileName.trim().ifEmpty { profilePreset.label },
            preset = profilePreset,
            baseUrl = baseUrl.trim(),
            authType = authType,
            customHeaderName = customHeaderName.trim(),
            sttModel = sttModel.trim().ifEmpty { AppSettings.DEFAULT_STT_MODEL },
            cleanupEnabled = cleanupEnabled,
            llmUrl = llmUrl.trim(),
            llmModel = llmModel.trim(),
            llmPrompt = llmPrompt.trim().ifEmpty { AppSettings.DEFAULT_CLEANUP_PROMPT },
            trustUserCa = trustUserCa,
            languages = settings.profiles.firstOrNull { it.id == editingProfileId }?.languages ?: emptyList(),
            enabled = settings.profiles.firstOrNull { it.id == editingProfileId }?.enabled ?: true,
            engine = settings.profiles.firstOrNull { it.id == editingProfileId }?.engine ?: app.dewtype.data.SpeechEngine.SERVER,
            packId = settings.profiles.firstOrNull { it.id == editingProfileId }?.packId ?: ""
        )
        val secrets = ProfileSecrets(
            bearerToken = bearerToken.trim(),
            basicUsername = basicUsername.trim(),
            basicPassword = basicPassword,
            customHeaderValue = customHeaderValue.trim(),
            llmApiKey = llmApiKey.trim()
        )
        return profile to secrets
    }

    if (showPresetDialog) {
        AlertDialog(
            onDismissRequest = { showPresetDialog = false },
            title = { Text("新建配置") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            showPresetDialog = false
                            val created = ServerProfile.onDevice(packId = "")
                            scope.launch {
                                repository.saveProfile(created, ProfileSecrets(), setActive = true)
                                onOpenPacks(created.id)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text("本机离线识别", style = MaterialTheme.typography.titleSmall)
                            Text("下载语言包，无需联网即可离线识别。", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Text(
                        "或使用自建服务器：",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    ProfilePreset.entries.forEach { preset ->
                        OutlinedButton(
                            onClick = {
                                showPresetDialog = false
                                val created = ServerProfile.fromPreset(preset)
                                scope.launch {
                                    repository.saveProfile(created, ProfileSecrets(), setActive = true)
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(preset.label, style = MaterialTheme.typography.titleSmall)
                                Text(preset.urlPlaceholder, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showPresetDialog = false }) {
                    Text("取消")
                }
            }
        )
    }

    GlassScreen(
        title = "Dewtype",
        actions = {
            TextButton(onClick = onOpenOnboarding) {
                Text("权限设置")
            }
        }
    ) {
            SectionHeader("语音配置", "每个配置可选择本机离线或自建服务器，并独立设置语言和文本整理。")

            if (settings.profiles.none { it.isOnDevice }) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("下载语言包", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "无需服务器，在本机离线语音转文字。下载对应语言包即可直接使用。",
                            style = MaterialTheme.typography.bodySmall,
                            color = Hd.colors.textSecondary,
                        )
                        Button(onClick = { onOpenPacks(null) }, modifier = Modifier.fillMaxWidth()) {
                            Text("下载语言包")
                        }
                        TextButton(onClick = onOpenOnboarding) {
                            Text("重新查看引导")
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (settings.profiles.isNotEmpty()) {
                        TextButton(onClick = {
                            val exported = repository.exportProfilesWithoutSecrets(settings.profiles)
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clipboard?.setPrimaryClip(ClipData.newPlainText("Dewtype profiles", exported))
                            Toast.makeText(context, "已导出配置 JSON（不含密钥）到剪贴板。", Toast.LENGTH_SHORT).show()
                        }) {
                            Text("导出")
                        }
                    }
                    Button(onClick = { showPresetDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(" 新建")
                    }
                }
            }

            if (settings.profiles.isEmpty()) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("暂无配置", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "下载本机离线语言包，或添加你自己的语音服务器。",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Button(onClick = { showPresetDialog = true }) {
                            Text("创建首个配置")
                        }
                    }
                }
            } else {
                ProfilesSection(
                    profiles = settings.profiles,
                    activeId = settings.activeProfile?.id,
                    expandedId = editingProfileId,
                    autoSummary = ProfileRouting.autoSummary(settings),
                    onToggleExpanded = { id ->
                        if (editingProfileId == id) {
                            editingProfileId = null
                        } else {
                            editingProfileId = id
                            val p = settings.profiles.firstOrNull { it.id == id }
                            if (p?.enabled == true) {
                                scope.launch { repository.setActiveProfile(id) }
                            }
                        }
                    },
                    onEnabledChange = { id, enabled ->
                        scope.launch {
                            val ok = repository.setProfileEnabled(id, enabled)
                            if (!ok) {
                                Toast.makeText(context, "请至少保留一个已启用的配置。", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                ) { profile ->
                val onDevice = profile.isOnDevice
                EngineChooser(profile.engine) { engine ->
                    scope.launch { repository.setProfileEngine(profile.id, engine) }
                }
                if (onDevice) {
                    ProfilePackRow(profile.packId, packStatus[profile.packId]) { onOpenPacks(profile.id) }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onEditLanguages(profile.id) },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("识别语言", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "锁定单一语言可获得最高准确率，或保持自动检测。",
                            style = MaterialTheme.typography.bodySmall,
                            color = Hd.colors.textSecondary
                        )
                    }
                    Text(
                        Languages.summary(profile.languageCodes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Hd.colors.accent
                    )
                }

                OutlinedTextField(
                    value = profileName,
                    onValueChange = { profileName = it },
                    label = { Text("配置名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (!onDevice) {
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    label = { Text("服务器地址 (${profilePreset.urlPlaceholder})") },
                    singleLine = true,
                    isError = urlValidationError != null,
                    supportingText = urlValidationError?.let { err -> { Text(err) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("身份验证", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val allowedAuthTypes = if (profilePreset == ProfilePreset.PUBLIC_HTTPS) {
                        AuthType.entries
                    } else {
                        listOf(AuthType.NONE, AuthType.BEARER, AuthType.BASIC, AuthType.CUSTOM_HEADER)
                    }
                    allowedAuthTypes.forEach { type ->
                        FilterChip(
                            selected = authType == type,
                            onClick = { authType = type },
                            label = { Text(type.label) }
                        )
                    }
                }

                when (authType) {
                    AuthType.NONE -> Unit
                    AuthType.BEARER -> {
                        OutlinedTextField(
                            value = bearerToken,
                            onValueChange = { bearerToken = it },
                            label = { Text("Bearer API 密钥（加密存储）") },
                            singleLine = true,
                            visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showSecret = !showSecret }) {
                                    Icon(
                                        imageVector = if (showSecret) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Toggle secret visibility"
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    AuthType.BASIC -> {
                        OutlinedTextField(
                            value = basicUsername,
                            onValueChange = { basicUsername = it },
                            label = { Text("HTTP Basic 用户名") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = basicPassword,
                            onValueChange = { basicPassword = it },
                            label = { Text("HTTP Basic 密码（加密存储）") },
                            singleLine = true,
                            visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showSecret = !showSecret }) {
                                    Icon(
                                        imageVector = if (showSecret) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Toggle password visibility"
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    AuthType.CUSTOM_HEADER -> {
                        OutlinedTextField(
                            value = customHeaderName,
                            onValueChange = { customHeaderName = it },
                            label = { Text("请求头名称（如 X-API-Key）") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = customHeaderValue,
                            onValueChange = { customHeaderValue = it },
                            label = { Text("请求头值（加密存储）") },
                            singleLine = true,
                            visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showSecret = !showSecret }) {
                                    Icon(
                                        imageVector = if (showSecret) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Toggle header value visibility"
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                OutlinedTextField(
                    value = sttModel,
                    onValueChange = { sttModel = it },
                    label = { Text("语音识别模型（如 whisper-large-v3-turbo）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("信任自定义 CA 证书", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "默认关闭。仅在使用自签证书的私有 HTTPS 服务器时开启。",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Switch(
                        checked = trustUserCa,
                        onCheckedChange = { trustUserCa = it }
                    )
                }
                }

                // --- Per-Profile Optional AI Cleanup ---
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("AI 文本润色（可选）", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "调用 /v1/chat/completions 优化标点与口语；出错或超时 12 秒自动回退为原始识别结果。",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Switch(
                        checked = cleanupEnabled,
                        onCheckedChange = { cleanupEnabled = it }
                    )
                }

                if (cleanupEnabled) {
                    OutlinedTextField(
                        value = llmUrl,
                        onValueChange = { llmUrl = it },
                        label = { Text("LLM 服务器地址（如 http://100.x.y.z:11434）") },
                        singleLine = true,
                        isError = llmUrlValidationError != null,
                        supportingText = llmUrlValidationError?.let { err -> { Text(err) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = llmApiKey,
                        onValueChange = { llmApiKey = it },
                        label = { Text("LLM API 密钥（可选，加密存储）") },
                        singleLine = true,
                        visualTransformation = if (showLlmKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showLlmKey = !showLlmKey }) {
                                Icon(
                                    imageVector = if (showLlmKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Toggle LLM key visibility"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = llmModel,
                        onValueChange = { llmModel = it },
                        label = { Text("LLM 模型（如 qwen2.5:7b）") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = llmPrompt,
                        onValueChange = { llmPrompt = it },
                        label = { Text("润色系统提示词") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            enabled = !testingCleanup && llmUrl.isNotBlank() && llmModel.isNotBlank() && llmUrlValidationError == null,
                            onClick = {
                                scope.launch {
                                    testingCleanup = true
                                    cleanupTestResult = null
                                    val started = System.currentTimeMillis()
                                    val sample = "嗯那个，今天下午三点，不对，四点开会，记得带电脑啊。"
                                    val res = CleanupClient().cleanup(
                                        rawText = sample,
                                        llmBaseUrl = llmUrl.trim(),
                                        model = llmModel.trim(),
                                        systemPrompt = llmPrompt.ifBlank { AppSettings.DEFAULT_CLEANUP_PROMPT },
                                        dictionaryTerms = settings.dictionaryTerms,
                                        apiKey = llmApiKey.trim(),
                                        trustUserCa = trustUserCa
                                    )
                                    val elapsed = System.currentTimeMillis() - started
                                    cleanupTestResult = if (!res.usedFallback) {
                                        true to "✓ 润色成功（${elapsed} ms）：${res.text}"
                                    } else {
                                        false to "✕ 润色失败（${elapsed} ms）：${res.errorReason ?: "未知错误"}"
                                    }
                                    testingCleanup = false
                                }
                            }
                        ) {
                            if (testingCleanup) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.size(6.dp))
                                Text("测试中…")
                            } else {
                                Text("测试润色")
                            }
                        }

                        TextButton(onClick = { llmPrompt = AppSettings.DEFAULT_CLEANUP_PROMPT }) {
                            Text("恢复默认提示词")
                        }
                    }

                    cleanupTestResult?.let { (ok, msg) ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (ok) Hd.colors.accent else Hd.colors.danger
                        )
                    }
                }

                // --- Save / Test Connection / Delete Profile ---
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        enabled = (onDevice || urlValidationError == null) && llmUrlValidationError == null,
                        onClick = {
                            val (draftProfile, draftSecrets) = buildDraftProfile()
                            scope.launch {
                                repository.saveProfile(draftProfile, draftSecrets, setActive = true)
                                statusBanner = "已保存配置「${draftProfile.name}」。"
                            }
                        }
                    ) {
                        Text("保存配置")
                    }

                    if (!onDevice) OutlinedButton(
                        enabled = !testingConnection,
                        onClick = {
                            val (draftProfile, draftSecrets) = buildDraftProfile()
                            scope.launch {
                                testingConnection = true
                                testResult = null
                                if (urlValidationError == null && llmUrlValidationError == null) {
                                    repository.saveProfile(draftProfile, draftSecrets, setActive = true)
                                }
                                testResult = sttClient.testConnection(
                                    profile = draftProfile,
                                    secrets = draftSecrets,
                                    language = Languages.optionFor(
                                        settings.profiles.firstOrNull { it.id == editingProfileId }?.languageCodes
                                            ?: emptySet()
                                    )
                                )
                                testingConnection = false
                            }
                        }
                    ) {
                        if (testingConnection) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Text("测试连接")
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    editingProfileId?.let { idToDelete ->
                        IconButton(onClick = {
                            scope.launch {
                                repository.deleteProfile(idToDelete)
                                testResult = null
                                statusBanner = "已删除配置。"
                            }
                        }) {
                            Icon(Icons.Default.Delete, contentDescription = "删除配置")
                        }
                    }
                }

                testResult?.let { res ->
                    val statusPart = res.httpStatus?.let { "HTTP $it · " } ?: ""
                    Text(
                        text = "${statusPart}${res.latencyMs} ms — ${res.reason}",
                        color = if (res.success) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                statusBanner?.let { msg ->
                    Text(msg, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
                }
                }
            }


            SectionHeader("常规设置", "悬浮球、悬浮字幕、应用内录、历史记录与词库设置。")

            // --- Floating Bubble Control Card ---
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("语音悬浮球", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (a11yConnected) {
                                    "轻点悬浮球开始/停止录音；长按切换配置。"
                                } else {
                                    "无障碍服务未开启 — 请点击右上角「权限设置」配置。"
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Switch(
                            checked = bubbleRunning,
                            onCheckedChange = { enable ->
                                if (enable) FloatingBubbleService.start(context)
                                else FloatingBubbleService.stop(context)
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "仅在弹出输入法键盘时显示悬浮球",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = settings.autoHideBubble,
                            onCheckedChange = { scope.launch { repository.setAutoHideBubble(it) } }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "静音自动停止录音（VAD）",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = settings.vadAutoStopEnabled,
                            onCheckedChange = { scope.launch { repository.setVadAutoStopEnabled(it) } }
                        )
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("按住说话", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (settings.holdToTalk) "长按悬浮球录音，松手即识别输入；轻点仍可自由开关。可通过通知栏或快捷磁贴切换配置。"
                            else "默认轻点悬浮球开始/停止。开启后同时支持按住说话、松手发送。",
                            style = MaterialTheme.typography.bodySmall,
                            color = Hd.colors.textSecondary
                        )
                    }
                    Switch(
                        checked = settings.holdToTalk,
                        onCheckedChange = { scope.launch { repository.setHoldToTalk(it) } }
                    )
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                SwitchRow(
                    title = "录音确认与取消按钮",
                    subtitle = "轻点录音时在悬浮球旁显示「✓ 确认」与「✕ 取消」按钮（按住说话模式下不显示）。",
                    checked = settings.bubbleControls,
                    onCheckedChange = { scope.launch { repository.setBubbleControls(it) } }
                )
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                SwitchRow(
                    title = "悬浮字幕（实时预览）",
                    subtitle = "录音或内录时在屏幕下方显示可拖动实时字幕条，识别完成后自动淡出。",
                    checked = settings.floatingSubtitle,
                    onCheckedChange = { scope.launch { repository.setFloatingSubtitle(it) } }
                )
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                SwitchRow(
                    title = "应用内录模式（Android 10+）",
                    subtitle = "捕获其他应用播放的声音进行语音转文字（需授予系统内录权限；部分禁止内录的应用会静音）。关闭则使用麦克风。",
                    checked = settings.internalAudioCapture,
                    onCheckedChange = { scope.launch { repository.setInternalAudioCapture(it) } }
                )
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                QuietSpeechRows(settings.audio) { scope.launch { repository.setAudioTuning(it) } }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                SessionLimitRow(
                    seconds = settings.sessionLimitSeconds,
                    onCommit = { scope.launch { repository.setSessionLimitSeconds(it) } }
                )
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                NavRow(
                    title = "离线语言包",
                    subtitle = "下载或管理本机离线语音识别语言包。",
                    trailing = packStatus.values.count { it is app.dewtype.engine.PackStatus.Installed }.let { if (it == 0) "未安装" else "${it} 个" },
                    onClick = { onOpenPacks(null) }
                )
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                NavRow(
                    title = "导出与导入",
                    subtitle = "备份或迁移词典、快捷短语、配置与设置。",
                    onClick = { onNavigate(Route.BACKUP) }
                )
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                NavRow(
                    title = "听写历史",
                    subtitle = "仅保存在本机的听写历史记录与字数统计。",
                    trailing = if (settings.historyEnabled) "已开启" else "已关闭",
                    onClick = { onNavigate(Route.HISTORY) }
                )
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                NavRow(
                    title = "写作风格",
                    subtitle = "按聊天、办公、邮件等应用类型自动调整语气与标点。",
                    onClick = { onNavigate(Route.STYLES) }
                )
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                NavRow(
                    title = "润色规则",
                    subtitle = "按语言配置口误修正、口语标点与编号列表。",
                    trailing = settings.cleanup.languages.sorted().joinToString(" ") { it.uppercase() }.ifEmpty { "关闭" },
                    onClick = { onNavigate(Route.CLEANUP) }
                )
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                NavRow(
                    title = "悬浮球外观",
                    subtitle = "调整悬浮球大小、透明度及空闲缩小为圆点。",
                    trailing = "${settings.bubble.sizePercent}%",
                    onClick = { onNavigate(Route.BUBBLE) }
                )
            }

            // --- Dictionary and snippets live on their own screens ---
            Card(modifier = Modifier.fillMaxWidth()) {
                NavRow(
                    title = "自定义词典",
                    subtitle = "添加人名、专业术语以提升识别准确率。",
                    trailing = settings.dictionaryTerms.size.toString(),
                    onClick = { onNavigate(Route.DICTIONARY) }
                )
                HorizontalDivider(color = Hd.colors.divider, modifier = Modifier.padding(horizontal = 16.dp))
                NavRow(
                    title = "快捷短语",
                    subtitle = "说出简短触发词即可自动展开为完整文本。",
                    trailing = settings.snippets.size.toString(),
                    onClick = { onNavigate(Route.SNIPPETS) }
                )
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("过滤异常识别结果", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Collapse runaway repeats (\"that that that\", looping syllables) and drop words in a script outside your selected languages. Short repeats like \"very very\" are kept.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Hd.colors.textSecondary
                        )
                    }
                    Switch(
                        checked = settings.transcriptGuard,
                        onCheckedChange = { scope.launch { repository.setTranscriptGuard(it) } }
                    )
                }
            }

            SectionHeader("隐私保护", "Dewtype 无云端账号、无统计追踪。离线模式音频全程留在本机；自建模式仅发往你自己的服务器。")

            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("保护密码与敏感输入框", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "在密码、银行卡、PIN 与验证码输入框中自动隐藏悬浮球且禁止录音/读取（需无障碍权限）。",
                            style = MaterialTheme.typography.bodySmall,
                            color = Hd.colors.textSecondary
                        )
                    }
                    Switch(
                        checked = settings.protectSensitiveFields,
                        onCheckedChange = { scope.launch { repository.setProtectSensitiveFields(it) } }
                    )
                }
            }

            // --- Last Dictation Debug (in-memory only) ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("最近一次听写（调试信息）", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "仅存于内存，重启即清除，不会写入磁盘。",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (lastDebug != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clipboard?.setPrimaryClip(
                                ClipData.newPlainText("Dewtype debug", lastDebug!!.formatForClipboard())
                            )
                            Toast.makeText(context, "已复制调试信息到剪贴板。", Toast.LENGTH_SHORT).show()
                        }) {
                            Text("复制")
                        }
                        TextButton(onClick = { LastDictationDebugStore.clear() }) {
                            Text("清除")
                        }
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val dbg = lastDebug
                    if (dbg == null) {
                        Text(
                            "本次会话尚无听写记录。",
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        Text(
                            text = dbg.formatForClipboard(),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "${AppVersion(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE).footerPrefix()} — Pipeline design inspired by cjpais/Handy (MIT). No cloud SDKs, no analytics.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = Hd.colors.accent)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Hd.colors.textSecondary)
    }
}

/** Slider for the longest dictation session. Commits when the finger lifts. */
@Composable
fun SessionLimitRow(seconds: Int, onCommit: (Int) -> Unit) {
    var draft by remember(seconds) { mutableStateOf(seconds.toFloat()) }
    val steps = (SessionLimit.MAX_SECONDS - SessionLimit.MIN_SECONDS) / SessionLimit.STEP_SECONDS - 1
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("单次录音时长上限", style = MaterialTheme.typography.titleMedium)
            Text(SessionLimit.format(draft.toInt()), style = MaterialTheme.typography.bodyMedium, color = Hd.colors.accent)
        }
        Text(
            "到达上限前 1 分钟会发出提醒，超时自动停止并转录已录内容。",
            style = MaterialTheme.typography.bodySmall,
            color = Hd.colors.textSecondary
        )
        app.dewtype.ui.components.Slider(
            value = draft,
            onValueChange = { draft = it },
            valueRange = SessionLimit.MIN_SECONDS.toFloat()..SessionLimit.MAX_SECONDS.toFloat(),
            steps = steps,
            onValueChangeFinished = { onCommit(draft.toInt()) }
        )
    }
}

/** Input gain and speech-detection sensitivity for quiet speakers. Commits when the finger lifts. */
@Composable
fun QuietSpeechRows(tuning: AudioTuning, onCommit: (AudioTuning) -> Unit) {
    var gain by remember(tuning.gainPercent) { mutableStateOf(tuning.gainPercent.toFloat()) }
    var sens by remember(tuning.sensitivityPercent) { mutableStateOf(tuning.sensitivityPercent.toFloat()) }
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("低音量与灵敏度调节", style = MaterialTheme.typography.titleMedium)
        Text(
            "如果轻声说话容易被截断或漏识别，可适当调高输入增益与灵敏度。",
            style = MaterialTheme.typography.bodySmall,
            color = Hd.colors.textSecondary
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("输入增益", style = MaterialTheme.typography.bodyMedium)
            Text("${gain.toInt()}%", style = MaterialTheme.typography.bodyMedium, color = Hd.colors.accent)
        }
        app.dewtype.ui.components.Slider(
            value = gain, onValueChange = { gain = it },
            valueRange = AudioTuning.MIN_GAIN.toFloat()..AudioTuning.MAX_GAIN.toFloat(),
            onValueChangeFinished = { onCommit(AudioTuning(gain.toInt(), sens.toInt())) }
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("语音灵敏度", style = MaterialTheme.typography.bodyMedium)
            Text("${sens.toInt()}%", style = MaterialTheme.typography.bodyMedium, color = Hd.colors.accent)
        }
        app.dewtype.ui.components.Slider(
            value = sens, onValueChange = { sens = it },
            valueRange = 0f..100f,
            onValueChangeFinished = { onCommit(AudioTuning(gain.toInt(), sens.toInt())) }
        )
    }
}
