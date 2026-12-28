// SPDX-License-Identifier: GPL-3.0-or-later
package app.dewtype.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.dewtype.data.Languages
import app.dewtype.data.ServerProfile
import app.dewtype.engine.ModelPacks
import app.dewtype.files.FileJob
import app.dewtype.files.JobStatus
import app.dewtype.files.TranscriptExport
import app.dewtype.ui.components.Button
import app.dewtype.ui.components.Card
import app.dewtype.ui.components.CompactDialog
import app.dewtype.ui.components.EmptyState
import app.dewtype.ui.components.FilterChip
import app.dewtype.ui.components.GlassScreen
import app.dewtype.ui.components.chromeGlass
import app.dewtype.ui.components.pressable
import app.dewtype.ui.theme.Hd
import java.text.DateFormat
import java.util.Date

/** The two top-level tabs. */
enum class HomeTab { DICTATION, FILES }

/** Bottom tab bar under the home screens. */
@Composable
fun HomeTabsBar(tab: HomeTab, onTab: (HomeTab) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth()
            .chromeGlass(androidx.compose.ui.graphics.RectangleShape, elevation = 6.dp)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .height(64.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TabItem("语音听写", Icons.Default.Mic, tab == HomeTab.DICTATION, Modifier.weight(1f)) { onTab(HomeTab.DICTATION) }
        TabItem("文件转录", Icons.Default.AudioFile, tab == HomeTab.FILES, Modifier.weight(1f)) { onTab(HomeTab.FILES) }
    }
}

@Composable
private fun TabItem(label: String, icon: ImageVector, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val interaction = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Column(
        modifier.fillMaxSize().pressable(interaction).clickable(interaction, null, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        val tint = if (selected) Hd.colors.accent else Hd.colors.textSecondary
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = tint)
    }
}

/** What the "new transcription" dialog is set to. */
data class NewJobDraft(
    val fileNames: List<String>,
    val profileId: String?,
    val language: String? = null,
    val cleanup: Boolean = false,
)

/** Files tab: transcribe recordings (meetings, lectures, voice notes) and keep the results. Stateless. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FilesScreen(
    jobs: List<FileJob>,
    profiles: List<ServerProfile>,
    draft: NewJobDraft?,
    onAdd: () -> Unit,
    onOpen: (FileJob) -> Unit,
    onDraftChange: (NewJobDraft) -> Unit,
    onDraftConfirm: () -> Unit,
    onDraftDismiss: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        GlassScreen(title = "文件转录") {
            Text(
                "将会议、课程或语音备忘录等音视频文件转为文字。可在此选择文件，或直接分享到 Dewtype。",
                style = MaterialTheme.typography.bodyMedium,
                color = Hd.colors.textSecondary,
            )
            Button(onClick = onAdd, enabled = profiles.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.GraphicEq, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("选择录音/视频文件")
            }
            if (profiles.isEmpty()) {
                Text(
                    "请先在「语音听写」页下载离线语言包或添加服务器配置。",
                    style = MaterialTheme.typography.bodySmall,
                    color = Hd.colors.danger,
                )
            }
            if (jobs.isEmpty()) {
                EmptyState("暂无转录记录", "支持 m4a、aac、mp3、ogg、opus、wav、flac、amr、3gp、webm 及带音轨的视频。")
            } else {
                Card(Modifier.fillMaxWidth()) {
                    jobs.forEachIndexed { i, job ->
                        if (i > 0) HorizontalDivider(color = Hd.colors.divider, modifier = Modifier.padding(horizontal = 16.dp))
                        JobRow(job) { onOpen(job) }
                    }
                }
            }
        }
        if (draft != null) {
            NewJobDialog(draft, profiles, onDraftChange, onDraftConfirm, onDraftDismiss)
        }
    }
}

@Composable
private fun JobRow(job: FileJob, onClick: () -> Unit) {
    val fmt = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
    Column(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(job.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            listOfNotNull(
                fmt.format(Date(job.createdAt)),
                job.durationMs.takeIf { it > 0 }?.let { TranscriptExport.stamp(it) },
                statusLabel(job),
            ).joinToString(" · "),
            style = MaterialTheme.typography.labelSmall,
            color = if (job.status == JobStatus.FAILED) Hd.colors.danger else Hd.colors.textSecondary,
        )
        if (job.status.isActive) {
            LinearProgressIndicator(
                progress = { job.progress },
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                color = Hd.colors.accent,
                trackColor = Hd.colors.surfaceHigh,
            )
        } else if (job.status == JobStatus.DONE) {
            val preview = job.paragraphs.firstOrNull()?.text.orEmpty()
            if (preview.isNotEmpty()) Text(preview, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis, color = Hd.colors.textSecondary)
        }
    }
}

fun statusLabel(job: FileJob): String = when (job.status) {
    JobStatus.QUEUED -> "等待中"
    JobStatus.DECODING -> "正在解码音频 ${(job.decodeProgress * 100).toInt()}%"
    JobStatus.TRANSCRIBING -> "正在转录 ${job.doneSegments}/${job.segments.size}"
    JobStatus.CLEANING -> "正在整理文本"
    JobStatus.DONE -> "${job.paragraphs.sumOf { p -> p.text.split(Regex("\\s+")).count { it.isNotBlank() } }} words"
    JobStatus.FAILED -> "失败"
    JobStatus.CANCELLED -> "已取消"
    JobStatus.INTERRUPTED -> "已中断"
}

/** Languages a profile can be locked to for one job. */
fun jobLanguageChoices(profile: ServerProfile?): List<String> = when {
    profile == null -> emptyList()
    profile.languageCodes.isNotEmpty() -> Languages.all.map { it.code }.filter { it in profile.languageCodes }
    profile.isOnDevice -> ModelPacks.find(profile.packId)?.languages?.map { it.code }.orEmpty()
    else -> emptyList()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewJobDialog(
    draft: NewJobDraft,
    profiles: List<ServerProfile>,
    onChange: (NewJobDraft) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val profile = profiles.firstOrNull { it.id == draft.profileId }
    CompactDialog(
        title = if (draft.fileNames.size == 1) "开始转录文件" else "批量转录 ${draft.fileNames.size} 个文件",
        confirmLabel = "开始",
        confirmEnabled = profile != null,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    ) {
        Text(draft.fileNames.joinToString("\n"), style = MaterialTheme.typography.bodyMedium, color = Hd.colors.textSecondary, maxLines = 3, overflow = TextOverflow.Ellipsis)
        Text("使用配置", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            profiles.forEach { p ->
                FilterChip(selected = p.id == draft.profileId, onClick = { onChange(draft.copy(profileId = p.id, language = null)) }, label = {
                    Text(p.name + if (p.isOnDevice) " · 本机离线" else " · 服务器")
                })
            }
        }
        val langs = jobLanguageChoices(profile)
        if (langs.size > 1) {
            Text("识别语言", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = draft.language == null, onClick = { onChange(draft.copy(language = null)) }, label = { Text("自动") })
                langs.forEach { code ->
                    FilterChip(selected = draft.language == code, onClick = { onChange(draft.copy(language = code)) }, label = { Text(Languages.chipLabel(code)) })
                }
            }
        }
        val canClean = profile != null && app.dewtype.files.ProfileParagraphCleaner.canClean(profile)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("AI 文本润色", style = MaterialTheme.typography.bodyLarge)
                Text(
                    if (canClean) "使用该配置的润色模型逐段优化，长录音耗时会增加。"
                    else "需先在此配置中设置润色模型。",
                    style = MaterialTheme.typography.bodySmall, color = Hd.colors.textSecondary,
                )
            }
            app.dewtype.ui.components.Switch(checked = draft.cleanup && canClean, onCheckedChange = { onChange(draft.copy(cleanup = it)) }, enabled = canClean)
        }
        if (profile?.isOnDevice == true) {
            Text("全程在本机离线运行，不上传文件。可切到后台，通知栏会显示进度。", style = MaterialTheme.typography.bodySmall, color = Hd.colors.textSecondary)
        }
    }
}
