package app.dewtype.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.dewtype.ui.components.Button
import app.dewtype.ui.components.Card
import app.dewtype.ui.components.DropletMark
import app.dewtype.ui.components.GlassScreen
import app.dewtype.ui.theme.Hd

/** Shown once after the permissions are granted: how to actually dictate. */
@Composable
fun TipScreen(onDone: () -> Unit) {
    GlassScreen(title = "准备就绪") {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            DropletMark(scale = 1.5f)
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                TipStep("1", "点击输入框", "打开任意应用并点击要输入文字的文本框。")
                TipStep("2", "轻点悬浮球", "点击悬浮球开始语音识别（或应用内录）。")
                TipStep("3", "开始说话", "说完后再次轻点悬浮球，文字将自动填入输入框。")
            }
        }
        Button(onClick = onDone, modifier = Modifier.fillMaxWidth()) { Text("知道了") }
    }
}

@Composable
private fun TipStep(number: String, title: String, body: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Top) {
        Text(number, style = MaterialTheme.typography.titleLarge, color = Hd.colors.accent)
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = Hd.colors.textSecondary)
        }
    }
}
