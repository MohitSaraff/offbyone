package com.example.offbyone.core.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppIconsTest {

    @Test
    fun `all AppIcons vector paths parse and build cleanly`() {
        val icons = listOf(
            AppIcons.Home,
            AppIcons.HomeFilled,
            AppIcons.AccountTree,
            AppIcons.AccountTreeFilled,
            AppIcons.Code,
            AppIcons.Person,
            AppIcons.PersonFilled,
            AppIcons.ArrowBack,
            AppIcons.ArrowForward,
            AppIcons.ArrowUpward,
            AppIcons.ArrowDownward,
            AppIcons.Add,
            AppIcons.Remove,
            AppIcons.Clear,
            AppIcons.Search,
            AppIcons.Refresh,
            AppIcons.CheckCircle,
            AppIcons.RadioButtonChecked,
            AppIcons.Info,
            AppIcons.ErrorOutline,
            AppIcons.WarningAmber,
            AppIcons.Verified,
            AppIcons.Lock,
            AppIcons.CloudOff,
            AppIcons.Bookmark,
            AppIcons.BookmarkBorder,
            AppIcons.PlayArrow,
            AppIcons.Publish,
            AppIcons.ContentCopy,
            AppIcons.Lightbulb,
            AppIcons.Visibility,
            AppIcons.VisibilityOff,
            AppIcons.Undo,
            AppIcons.Redo,
            AppIcons.ExpandMore,
            AppIcons.ExpandLess,
            AppIcons.FilterList,
            AppIcons.Category,
            AppIcons.Casino,
            AppIcons.Bolt,
            AppIcons.Extension,
            AppIcons.Timer,
            AppIcons.Schedule,
            AppIcons.AutoAwesome,
            AppIcons.LocalFireDepartment,
            AppIcons.Whatshot,
            AppIcons.MenuBook,
            AppIcons.EmojiEvents,
            AppIcons.Flag,
            AppIcons.DragIndicator,
            AppIcons.FormatIndentDecrease,
            AppIcons.FormatIndentIncrease,
            AppIcons.Download,
            AppIcons.Upload,
            AppIcons.EditNote,
            AppIcons.SwapVert
        )

        assertEquals(56, icons.size)
        icons.forEach { vector ->
            assertTrue("Expected non-empty path group for ${vector.name}", vector.root.size > 0)
            assertEquals(24f, vector.viewportWidth, 0.01f)
            assertEquals(24f, vector.viewportHeight, 0.01f)
        }
    }
}
