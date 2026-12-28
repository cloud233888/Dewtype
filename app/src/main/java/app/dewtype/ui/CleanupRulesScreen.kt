package app.dewtype.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.dewtype.data.CleanupOptions
import app.dewtype.ui.components.Card
import app.dewtype.ui.components.GlassScreen
import app.dewtype.ui.components.Switch
import app.dewtype.ui.theme.Hd

/** A title, one explanatory line and a switch. */
@Composable
fun SwitchRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Hd.colors.textSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/** Which languages AI cleanup runs for, and which extra rules it applies. Stateless. */
@Composable
fun CleanupRulesScreen(options: CleanupOptions, onChange: (CleanupOptions) -> Unit, onBack: () -> Unit) {
    GlassScreen(title = "润色规则", onBack = onBack) {
        Text(
            "仅对开启「AI 文本润色」的配置生效，会将识别文本发送到你配置的语言模型进行整理。",
            style = MaterialTheme.typography.bodyMedium,
            color = Hd.colors.textSecondary,
        )
        Text("适用语言", style = MaterialTheme.typography.titleLarge, color = Hd.colors.accent)
        Card(Modifier.fillMaxWidth()) {
            SwitchRow("English", "Clean up English dictation.", "en" in options.languages) {
                onChange(options.withLanguage("en", it))
            }
            HorizontalDivider(color = Hd.colors.divider, modifier = Modifier.padding(horizontal = 16.dp))
            SwitchRow(
                "Persian (فارسی)",
                "Off by default: small local models can change the meaning of Persian text. Turn on if your model handles it well.",
                "fa" in options.languages,
            ) { onChange(options.withLanguage("fa", it)) }
        }
        Text("整理规则", style = MaterialTheme.typography.titleLarge, color = Hd.colors.accent)
        Card(Modifier.fillMaxWidth()) {
            SwitchRow(
                "口误自动修正",
                "\"Meet at five, actually six\" becomes \"Meet at six\". Also \"scratch that\" and \"never mind\".",
                options.selfCorrection,
            ) { onChange(options.copy(selfCorrection = it)) }
            HorizontalDivider(color = Hd.colors.divider, modifier = Modifier.padding(horizontal = 16.dp))
            SwitchRow(
                "口语标点转换",
                "Say \"comma\", \"new line\" or \"open parenthesis\" and get the symbol.",
                options.spokenPunctuation,
            ) { onChange(options.copy(spokenPunctuation = it)) }
            HorizontalDivider(color = Hd.colors.divider, modifier = Modifier.padding(horizontal = 16.dp))
            SwitchRow(
                "自动编号列表",
                "\"First eggs, second milk\" becomes a numbered list.",
                options.numberedLists,
            ) { onChange(options.copy(numberedLists = it)) }
        }
    }
}
