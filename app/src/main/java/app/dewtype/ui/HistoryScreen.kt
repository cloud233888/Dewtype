package app.dewtype.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.dewtype.data.HistoryEntry
import app.dewtype.ui.components.Card
import app.dewtype.ui.components.EmptyState
import app.dewtype.ui.components.GlassScreen
import app.dewtype.ui.components.IconButton
import app.dewtype.ui.components.TextButton
import app.dewtype.ui.theme.Hd
import java.text.DateFormat
import java.util.Date

/** Opt-in local history with a word count. Stateless. */
@Composable
fun HistoryScreen(
    enabled: Boolean,
    entries: List<HistoryEntry>,
    onEnabledChange: (Boolean) -> Unit,
    onCopy: (HistoryEntry) -> Unit,
    onDelete: (HistoryEntry) -> Unit,
    onClear: () -> Unit,
    onBack: () -> Unit,
) {
    val totalWords = entries.sumOf { it.words }
    GlassScreen(
        title = "听写历史",
        onBack = onBack,
        actions = { if (entries.isNotEmpty()) TextButton(onClick = onClear) { Text("清空全部") } },
    ) {
        Card(Modifier.fillMaxWidth()) {
            SwitchRow(
                "保存本地听写历史",
                "默认关闭。仅保存在本机且不同步；关闭后已存记录仍会保留直至手动清空。",
                enabled,
                onEnabledChange,
            )
        }
        if (entries.isNotEmpty()) {
            Text(
                "共 ${entries.size} 条听写，累计 $totalWords 词",
                style = MaterialTheme.typography.titleMedium,
                color = Hd.colors.accent,
            )
        }
        if (entries.isEmpty()) {
            EmptyState(
                if (enabled) "暂无记录" else "历史记录已关闭",
                if (enabled) "之后的语音听写结果会显示在这里。" else "开启后将自动保存听写文本与字数统计。",
            )
        } else {
            Card(Modifier.fillMaxWidth()) {
                val fmt = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                entries.forEachIndexed { i, e ->
                    if (i > 0) HorizontalDivider(color = Hd.colors.divider, modifier = Modifier.padding(horizontal = 16.dp))
                    Row(
                        Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(e.text, style = MaterialTheme.typography.bodyMedium, maxLines = 4)
                            Text(
                                "${fmt.format(Date(e.timeMillis))} · ${e.words} words",
                                style = MaterialTheme.typography.labelSmall,
                                color = Hd.colors.textSecondary,
                            )
                        }
                        IconButton(onClick = { onCopy(e) }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "复制", tint = Hd.colors.textSecondary)
                        }
                        IconButton(onClick = { onDelete(e) }) {
                            Icon(Icons.Default.Delete, contentDescription = "删除", tint = Hd.colors.textSecondary)
                        }
                    }
                }
            }
        }
    }
}
