package app.dewtype.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.dewtype.service.DewtypeAccessibilityService
import app.dewtype.ui.components.Button
import app.dewtype.ui.components.Card
import app.dewtype.ui.components.GlassScreen
import app.dewtype.ui.components.OutlinedButton
import app.dewtype.ui.components.TextButton
import app.dewtype.ui.theme.Hd
import app.dewtype.ui.theme.HdMotion
import app.dewtype.ui.theme.HdRadius
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip

data class PermissionStatus(
    val overlayGranted: Boolean,
    val accessibilityGranted: Boolean,
    val microphoneGranted: Boolean,
    val batteryOptimizedExempt: Boolean
)

fun checkPermissionStatus(context: Context, a11yConnected: Boolean = false): PermissionStatus {
    // System-level enabled list wins; the in-process connected flag is only a live hint.
    val overlay = Settings.canDrawOverlays(context)
    val mic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED
    val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    val batteryExempt = pm?.isIgnoringBatteryOptimizations(context.packageName) ?: false
    return PermissionStatus(
        overlayGranted = overlay,
        accessibilityGranted = a11yConnected || app.dewtype.service.AccessibilityStatus.isEnabled(context),
        microphoneGranted = mic,
        batteryOptimizedExempt = batteryExempt
    )
}

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    profiles: List<app.dewtype.data.ServerProfile> = emptyList(),
    packStatus: Map<String, app.dewtype.engine.PackStatus> = emptyMap(),
    onDownloadLanguages: (Set<String>) -> Unit = {},
    initialLanguages: Set<String> = emptySet(),
    checkPermissions: Boolean = true,
) {
    var chosenLanguages by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(initialLanguages.sorted().joinToString(",")) }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val a11yConnected by DewtypeAccessibilityService.isConnected.collectAsStateWithLifecycle()

    var status by remember(a11yConnected) {
        mutableStateOf(
            if (checkPermissions) checkPermissionStatus(context, a11yConnected)
            else PermissionStatus(false, false, false, false)
        )
    }
    var showRestrictedHelpDialog by remember { mutableStateOf(false) }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        status = checkPermissionStatus(context, a11yConnected)
    }

    DisposableEffect(lifecycleOwner, a11yConnected) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                status = checkPermissionStatus(context, a11yConnected)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (showRestrictedHelpDialog) {
        AlertDialog(
            onDismissRequest = { showRestrictedHelpDialog = false },
            title = { Text("Android 13+ 受限设置解锁说明") },
            text = {
                Text(
                    "Because Dewtype is sideloaded (not from Play Store), Android blocks " +
                        "Accessibility permission until you unlock restricted settings:\n\n" +
                        "1. Tap \"Open App Info\" below.\n" +
                        "2. Tap the three-dot menu (⋮) in the top-right corner.\n" +
                        "3. Tap \"Allow restricted settings\" and confirm with your PIN/fingerprint.\n" +
                        "4. Return here and tap \"Open Accessibility\" to enable Dewtype Text Insertion."
                )
            },
            confirmButton = {
                Button(onClick = {
                    showRestrictedHelpDialog = false
                    val intent = Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:${context.packageName}")
                    )
                    context.startActivity(intent)
                }) {
                    Text("打开应用详情")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestrictedHelpDialog = false }) {
                    Text("关闭")
                }
            }
        )
    }

    GlassScreen(title = "配置 Dewtype") {
            Text(
                text = "Dewtype 会在你常用键盘上方显示一个悬浮球，直接在本机完成离线语音转文字。" +
                    "也可按需接入你自己的语音服务器。",
                style = MaterialTheme.typography.bodyMedium
            )

            val chosenSet = chosenLanguages.split(',').filter { it.isNotEmpty() }.toSet()
            LanguageSetupCard(
                profiles = profiles,
                status = packStatus,
                chosen = chosenSet,
                onChosenChange = { chosenLanguages = it.sorted().joinToString(",") },
                onDownload = onDownloadLanguages,
            )

            PermissionStepCard(
                stepNumber = 1,
                title = "悬浮窗权限",
                description = "允许语音悬浮球与实时字幕条显示在其他应用上方。",
                granted = status.overlayGranted,
                buttonLabel = "授予悬浮窗",
                onAction = {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:${context.packageName}")
                    )
                    context.startActivity(intent)
                }
            )

            PermissionStepCard(
                stepNumber = 2,
                title = "无障碍文本输入",
                description = "将识别文字填入当前输入框。绝不读取、保存或上传其他屏幕内容。",
                granted = status.accessibilityGranted,
                buttonLabel = "打开无障碍",
                secondaryLabel = "Android 13+ 无法开启？",
                onSecondaryAction = { showRestrictedHelpDialog = true },
                onAction = {
                    context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                }
            )

            PermissionStepCard(
                stepNumber = 3,
                title = "麦克风（与通知权限）",
                description = "仅在你点击或按住悬浮球时录制 16 kHz 音频。",
                granted = status.microphoneGranted,
                buttonLabel = "授予麦克风",
                onAction = {
                    val perms = buildList {
                        add(Manifest.permission.RECORD_AUDIO)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            add(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                    micLauncher.launch(perms.toTypedArray())
                }
            )

            PermissionStepCard(
                stepNumber = 4,
                title = "忽略电池优化",
                description = "建议开启，防止系统在后台清理悬浮球服务。",
                granted = status.batteryOptimizedExempt,
                buttonLabel = "关闭优化",
                onAction = {
                    val intent = Intent(
                        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.parse("package:${context.packageName}")
                    )
                    runCatching { context.startActivity(intent) }.onFailure {
                        context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                    }
                }
            )

            Spacer(modifier = Modifier.height(8.dp))

            val coreReady = status.overlayGranted && status.accessibilityGranted && status.microphoneGranted
            Button(
                onClick = onFinished,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (coreReady) "进入设置" else "先进入设置（稍后配置）")
            }
    }
}

@Composable
internal fun PermissionStepCard(
    stepNumber: Int,
    title: String,
    description: String,
    granted: Boolean,
    buttonLabel: String,
    secondaryLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    onAction: () -> Unit
) {
    val hd = Hd.colors
    val accentColor by animateColorAsState(
        if (granted) hd.success else hd.danger,
        HdMotion.gentle(),
        label = "stepStatus"
    )
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$stepNumber. $title",
                    style = MaterialTheme.typography.titleMedium
                )
                Row(
                    modifier = Modifier
                        .clip(HdRadius.Pill)
                        .background(accentColor.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AnimatedContent(targetState = granted, label = "stepIcon") { ok ->
                        Icon(
                            imageVector = if (ok) Icons.Filled.Check else Icons.Filled.Close,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = if (granted) "已授权" else "待授权",
                        style = MaterialTheme.typography.labelMedium,
                        color = accentColor
                    )
                }
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = hd.textSecondary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!granted) {
                    Button(onClick = onAction) {
                        Text(buttonLabel)
                    }
                } else {
                    OutlinedButton(onClick = onAction) {
                        Text("前往设置")
                    }
                }
                if (secondaryLabel != null && onSecondaryAction != null) {
                    TextButton(onClick = onSecondaryAction) {
                        Text(secondaryLabel)
                    }
                }
            }
        }
    }
}
