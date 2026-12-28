package app.dewtype.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.dewtype.data.Languages
import app.dewtype.ui.components.Button
import app.dewtype.ui.components.Card
import app.dewtype.ui.components.GlassScreen
import app.dewtype.ui.components.OutlinedButton
import app.dewtype.ui.components.SearchField
import app.dewtype.ui.theme.Hd

/** Multi-select list of dictation languages. Nothing changes until Save; back discards. */
@Composable
fun LanguagesScreen(
    selected: Set<String>,
    onSave: (Set<String>) -> Unit,
    onBack: () -> Unit,
    initialQuery: String = "",
    /** Languages to offer; an on-device profile offers only its pack's. */
    options: List<app.dewtype.data.DictationLanguage> = app.dewtype.data.Languages.all,
    onDevice: Boolean = false,
) {
    var draft by rememberSaveable { mutableStateOf(selected.sorted().joinToString(",")) }
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    val chosen = draft.split(',').filter { it.isNotEmpty() }.toSet()
    val shown = Languages.filter(query, options)
    val changed = chosen != selected

    GlassScreen(title = "识别语言", onBack = onBack) {
        Text(
            if (onDevice) {
                if (chosen.isEmpty()) "自动检测：由离线语言包在每次听写时自动判断语言。"
                else if (chosen.size == 1) "仅识别此单一语言，准确率最高。"
                else "在所选的几种语言之间自动切换识别。"
            } else if (chosen.isEmpty()) "自动检测：由服务器在每次听写时自动判断语言。"
            else if (chosen.size == 1) "指定单一语言给服务器，准确率最高。"
            else "选择多种语言时，由服务器自动判断。",
            style = MaterialTheme.typography.bodyMedium,
            color = Hd.colors.textSecondary,
        )
        SearchField(query, { query = it }, "搜索语言")
        Card(Modifier.fillMaxWidth()) {
            if (shown.isEmpty()) {
                Text("无匹配语言。", Modifier.padding(16.dp), color = Hd.colors.textSecondary)
            }
            shown.forEachIndexed { i, lang ->
                if (i > 0) HorizontalDivider(color = Hd.colors.divider, modifier = Modifier.padding(horizontal = 16.dp))
                val on = lang.code in chosen
                Row(
                    Modifier
                        .fillMaxWidth()
                        .toggleable(value = on, role = Role.Checkbox, onValueChange = {
                            draft = (if (it) chosen + lang.code else chosen - lang.code).sorted().joinToString(",")
                        })
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(lang.name, style = MaterialTheme.typography.titleMedium)
                        Text(lang.native, style = MaterialTheme.typography.bodySmall, color = Hd.colors.textSecondary)
                    }
                    Checkbox(
                        checked = on,
                        onCheckedChange = null,
                        colors = CheckboxDefaults.colors(checkedColor = Hd.colors.accent, checkmarkColor = Hd.colors.onAccent, uncheckedColor = Hd.colors.textTertiary),
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { draft = "" }, enabled = chosen.isNotEmpty(), modifier = Modifier.weight(1f)) { Text("自动检测") }
            Button(onClick = { onSave(chosen) }, enabled = changed, modifier = Modifier.weight(1f)) { Text("保存") }
        }
    }
}
