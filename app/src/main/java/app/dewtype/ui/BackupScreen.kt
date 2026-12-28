package app.dewtype.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.dewtype.ui.components.Button
import app.dewtype.ui.components.Card
import app.dewtype.ui.components.GlassScreen
import app.dewtype.ui.components.OutlinedButton
import app.dewtype.ui.theme.Hd

/** Export and import of dictionary, snippets, profiles and settings as one JSON file. Stateless. */
@Composable
fun BackupScreen(
    message: String?,
    onExport: (includeSecrets: Boolean) -> Unit,
    onImport: (restoreSecrets: Boolean) -> Unit,
    onBack: () -> Unit,
    initialSecrets: Boolean = false,
) {
    var secrets by rememberSaveable { mutableStateOf(initialSecrets) }
    GlassScreen(title = "导出与导入", onBack = onBack) {
        Text(
            "通过 JSON 文件备份或迁移词典、短语、配置与设置。Dewtype 不提供云端同步。",
            style = MaterialTheme.typography.bodyMedium,
            color = Hd.colors.textSecondary,
        )
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("导出", style = MaterialTheme.typography.titleMedium)
                SwitchRow(
                    "包含 API 密钥和密码",
                    "默认关闭。开启后导出文件将以明文包含密钥，请妥善保管并在导入后及时删除。",
                    secrets,
                ) { secrets = it }
                HorizontalDivider(color = Hd.colors.divider)
                Button(onClick = { onExport(secrets) }, modifier = Modifier.fillMaxWidth()) { Text("导出到文件") }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("导入", style = MaterialTheme.typography.titleMedium)
                Text(
                    "词典和短语将与现有内容合并，同名配置会更新，其他设置将按文件覆盖。",
                    style = MaterialTheme.typography.bodySmall,
                    color = Hd.colors.textSecondary,
                )
                OutlinedButton(onClick = { onImport(true) }, modifier = Modifier.fillMaxWidth()) { Text("选择备份文件导入") }
            }
        }
        if (message != null) {
            Text(message, style = MaterialTheme.typography.bodyMedium, color = Hd.colors.accent)
        }
    }
}
