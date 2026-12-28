package app.dewtype.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.dewtype.data.EditResult
import app.dewtype.data.ListEditing
import app.dewtype.data.Snippet
import app.dewtype.ui.components.AddFab
import app.dewtype.ui.components.Card
import app.dewtype.ui.components.CompactDialog
import app.dewtype.ui.components.EmptyState
import app.dewtype.ui.components.GlassScreen
import app.dewtype.ui.components.IconButton
import app.dewtype.ui.components.SearchField
import app.dewtype.ui.components.themedFieldColors
import app.dewtype.ui.theme.Hd

/** Custom dictionary: names and jargon sent as the speech-to-text prompt and cleanup hint. */
@Composable
fun DictionaryScreen(
    terms: List<String>,
    onTermsChange: (List<String>) -> Unit,
    onBack: () -> Unit,
    initialQuery: String = "",
    initialShowAdd: Boolean = false,
) {
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    var showAdd by rememberSaveable { mutableStateOf(initialShowAdd) }
    val shown = ListEditing.filterTerms(terms, query)

    Box(Modifier.fillMaxSize()) {
    GlassScreen(
        title = "自定义词典",
        onBack = onBack,
        floatingAction = { AddFab(onClick = { showAdd = true }, contentDescription = "添加词汇") },
    ) {
        Text(
            "添加人名、产品名或专业术语，帮助语音识别准确拼写。",
            style = MaterialTheme.typography.bodyMedium,
            color = Hd.colors.textSecondary,
        )
        if (terms.isNotEmpty()) SearchField(query, { query = it }, "搜索词汇")
        when {
            terms.isEmpty() -> EmptyState(
                "暂无词汇",
                "添加常用专有名词或术语，让识别结果更贴合你的写法。",
            )
            shown.isEmpty() -> EmptyState("无匹配结果", "Nothing in your dictionary matches \"${query.trim()}\".")
            else -> Card(Modifier.fillMaxWidth()) {
                shown.forEachIndexed { index, term ->
                    if (index > 0) HorizontalDivider(color = Hd.colors.divider, modifier = Modifier.padding(horizontal = 16.dp))
                    Row(
                        Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(term, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onTermsChange(ListEditing.removeTerm(terms, term)) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove $term", tint = Hd.colors.textSecondary)
                        }
                    }
                }
            }
        }
    }

    if (showAdd) AddWordDialog(
        existing = terms,
        onAdd = { onTermsChange(it); showAdd = false },
        onDismiss = { showAdd = false },
    )
    }
}

@Composable
fun AddWordDialog(existing: List<String>, onAdd: (List<String>) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf("") }
    val result = ListEditing.addTerm(existing, text)
    val error = (result as? EditResult.Rejected)?.reason?.takeIf { text.isNotBlank() }
    CompactDialog(
        title = "添加词汇",
        confirmLabel = "添加",
        confirmEnabled = result is EditResult.Ok,
        onConfirm = { (result as? EditResult.Ok)?.let { onAdd(it.list) } },
        onDismiss = onDismiss,
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text("词汇或名称") },
            singleLine = true,
            isError = error != null,
            supportingText = error?.let { { Text(it) } },
            modifier = Modifier.fillMaxWidth(),
            colors = themedFieldColors(),
        )
    }
}

/** Snippets: a short trigger phrase that expands to saved text when you say it. */
@Composable
fun SnippetsScreen(
    snippets: List<Snippet>,
    onSnippetsChange: (List<Snippet>) -> Unit,
    onBack: () -> Unit,
    initialQuery: String = "",
) {
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    var dialogOpen by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Snippet?>(null) }
    val shown = ListEditing.filterSnippets(snippets, query)

    Box(Modifier.fillMaxSize()) {
    GlassScreen(
        title = "快捷短语",
        onBack = onBack,
        floatingAction = { AddFab(onClick = { editing = null; dialogOpen = true }, contentDescription = "添加短语") },
    ) {
        Text(
            "说出简短的触发词，Dewtype 会自动替换输入完整的预设文本。",
            style = MaterialTheme.typography.bodyMedium,
            color = Hd.colors.textSecondary,
        )
        if (snippets.isNotEmpty()) SearchField(query, { query = it }, "搜索短语")
        when {
            snippets.isEmpty() -> EmptyState(
                "暂无短语",
                "保存常用文本（如邮箱、地址、落款），通过语音触发快速输入。",
            )
            shown.isEmpty() -> EmptyState("无匹配结果", "No snippet matches \"${query.trim()}\".")
            else -> Card(Modifier.fillMaxWidth()) {
                shown.forEachIndexed { index, snippet ->
                    if (index > 0) HorizontalDivider(color = Hd.colors.divider, modifier = Modifier.padding(horizontal = 16.dp))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { editing = snippet; dialogOpen = true }
                            .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(snippet.trigger, style = MaterialTheme.typography.titleMedium, color = Hd.colors.accent)
                            Text(
                                snippet.expansion,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Hd.colors.textSecondary,
                                maxLines = 2,
                            )
                        }
                        IconButton(onClick = { onSnippetsChange(ListEditing.removeSnippet(snippets, snippet)) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove ${snippet.trigger}", tint = Hd.colors.textSecondary)
                        }
                    }
                }
            }
        }
    }

    if (dialogOpen) SnippetDialog(
        snippets = snippets,
        editing = editing,
        onSave = { onSnippetsChange(it); dialogOpen = false },
        onDismiss = { dialogOpen = false },
    )
    }
}

@Composable
fun SnippetDialog(
    snippets: List<Snippet>,
    editing: Snippet?,
    onSave: (List<Snippet>) -> Unit,
    onDismiss: () -> Unit,
) {
    var trigger by remember { mutableStateOf(editing?.trigger.orEmpty()) }
    var expansion by remember { mutableStateOf(editing?.expansion.orEmpty()) }
    val result = ListEditing.saveSnippet(snippets, trigger, expansion, editing)
    val error = (result as? EditResult.Rejected)?.reason?.takeIf { trigger.isNotBlank() && expansion.isNotBlank() }
    CompactDialog(
        title = if (editing == null) "添加短语" else "编辑短语",
        confirmLabel = if (editing == null) "添加" else "保存",
        confirmEnabled = result is EditResult.Ok,
        onConfirm = { (result as? EditResult.Ok)?.let { onSave(it.list) } },
        onDismiss = onDismiss,
    ) {
        OutlinedTextField(
            value = trigger,
            onValueChange = { trigger = it },
            label = { Text("触发短语") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = themedFieldColors(),
        )
        OutlinedTextField(
            value = expansion,
            onValueChange = { expansion = it },
            label = { Text("展开内容") },
            isError = error != null,
            supportingText = error?.let { { Text(it) } },
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
            colors = themedFieldColors(),
        )
    }
}
