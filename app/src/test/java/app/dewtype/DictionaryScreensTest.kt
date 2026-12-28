package app.dewtype

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import app.dewtype.data.Snippet
import app.dewtype.ui.DictionaryScreen
import app.dewtype.ui.SnippetsScreen
import app.dewtype.ui.theme.DewtypeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class DictionaryScreensTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun emptyDictionaryShowsEmptyStateAndNoSearchField() {
        rule.setContent { DewtypeTheme(true) { DictionaryScreen(emptyList(), {}, {}) } }
        rule.onNodeWithText("暂无词汇").assertIsDisplayed()
        rule.onNodeWithText("搜索词汇").assertDoesNotExistCompat()
        rule.onNodeWithContentDescription("Add word").assertIsDisplayed()
    }

    @Test fun searchFiltersTheList() {
        rule.setContent { DewtypeTheme(false) { DictionaryScreen(listOf("Alpha", "Beta"), {}, {}) } }
        rule.onNodeWithText("Alpha").assertIsDisplayed()
        rule.onNode(hasSetTextAction()).performTextInput("bet")
        rule.onNodeWithText("Beta").assertIsDisplayed()
        rule.onNodeWithText("Alpha").assertDoesNotExistCompat()
        rule.onNode(hasSetTextAction()).performTextInput("zzz")
        rule.onNodeWithText("无匹配结果").assertIsDisplayed()
    }

    @Test fun fabOpensCompactDialogAndAddAppendsWord() {
        var result: List<String>? = null
        rule.setContent { DewtypeTheme(true) { DictionaryScreen(listOf("Alpha"), { result = it }, {}) } }
        rule.onNodeWithContentDescription("Add word").performClick()
        rule.onNodeWithText("添加词汇").assertIsDisplayed()
        rule.onNodeWithText("添加").assertIsNotEnabled()
        rule.onNodeWithText("词汇或名称").performTextInput("Gamma")
        rule.onNodeWithText("添加").assertIsEnabled().performClick()
        assertEquals(listOf("Alpha", "Gamma"), result)
    }

    @Test fun duplicateWordIsRejectedWithMessage() {
        rule.setContent { DewtypeTheme(true) { DictionaryScreen(listOf("Alpha"), {}, {}, initialShowAdd = true) } }
        rule.onNodeWithText("词汇或名称").performTextInput("alpha")
        rule.onNodeWithText("\"alpha\" is already in your dictionary.").assertIsDisplayed()
        rule.onNodeWithText("添加").assertIsNotEnabled()
    }

    @Test fun cancelClosesDialogWithoutChange() {
        var called = false
        rule.setContent { DewtypeTheme(true) { DictionaryScreen(listOf("Alpha"), { called = true }, {}, initialShowAdd = true) } }
        rule.onNodeWithText("取消").performClick()
        rule.onNodeWithText("词汇或名称").assertDoesNotExistCompat()
        assertEquals(false, called)
    }

    @Test fun snippetsEmptyStateAndAddFlow() {
        var result: List<Snippet>? = null
        rule.setContent { DewtypeTheme(false) { SnippetsScreen(emptyList(), { result = it }, {}) } }
        rule.onNodeWithText("暂无短语").assertIsDisplayed()
        rule.onNodeWithContentDescription("Add snippet").performClick()
        rule.onNodeWithText("触发短语").performTextInput("sig")
        rule.onNodeWithText("展开内容").performTextInput("Thanks")
        rule.onNodeWithText("添加").performClick()
        assertEquals(listOf(Snippet("sig", "Thanks")), result)
    }

    @Test fun tappingASnippetEditsIt() {
        var result: List<Snippet>? = null
        rule.setContent { DewtypeTheme(false) { SnippetsScreen(listOf(Snippet("sig", "Thanks")), { result = it }, {}) } }
        rule.onNodeWithText("sig").performClick()
        rule.onNodeWithText("编辑短语").assertIsDisplayed()
        rule.onNodeWithText("展开内容").performTextInput("Many ")
        rule.onNodeWithText("保存").performClick()
        assertEquals(listOf(Snippet("sig", "Many Thanks")), result)
    }
}

private fun androidx.compose.ui.test.SemanticsNodeInteraction.assertDoesNotExistCompat() =
    this.assertDoesNotExist()
