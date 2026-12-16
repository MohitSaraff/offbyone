package com.example.offbyone.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.offbyone.core.ui.theme.LocalCodeFontSize
import com.example.offbyone.core.ui.theme.LocalSemanticColors
import com.mikepenz.markdown.compose.components.markdownComponents
import com.mikepenz.markdown.compose.elements.MarkdownHighlightedCodeBlock
import com.mikepenz.markdown.compose.elements.MarkdownHighlightedCodeFence
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.m3.markdownColor
import com.mikepenz.markdown.m3.markdownTypography
import com.mikepenz.markdown.model.rememberMarkdownState
import dev.snipme.highlights.Highlights
import dev.snipme.highlights.model.SyntaxThemes

@Composable
fun AsyncMarkdown(
    content: String,
    modifier: Modifier = Modifier
) {
    if (content.isBlank()) return

    val semanticColors = LocalSemanticColors.current
    val codeFontSizeSp = LocalCodeFontSize.current
    val markdownState = rememberMarkdownState(content = content, retainState = true)

    val highlightsBuilder = remember(semanticColors.isDark) {
        Highlights.Builder().theme(SyntaxThemes.atom(darkMode = semanticColors.isDark))
    }

    val components = remember(highlightsBuilder) {
        markdownComponents(
            codeBlock = {
                MarkdownHighlightedCodeBlock(
                    content = it.content,
                    node = it.node,
                    style = it.typography.code,
                    highlightsBuilder = highlightsBuilder
                )
            },
            codeFence = {
                MarkdownHighlightedCodeFence(
                    content = it.content,
                    node = it.node,
                    style = it.typography.code,
                    highlightsBuilder = highlightsBuilder
                )
            }
        )
    }

    val colors = markdownColor(
        text = MaterialTheme.colorScheme.onBackground,
        codeBackground = MaterialTheme.colorScheme.surfaceContainer,
        inlineCodeBackground = MaterialTheme.colorScheme.surfaceContainerHigh,
        dividerColor = MaterialTheme.colorScheme.outlineVariant,
        tableBackground = MaterialTheme.colorScheme.surface
    )

    val typography = markdownTypography(
        h1 = MaterialTheme.typography.headlineMedium,
        h2 = MaterialTheme.typography.titleLarge,
        h3 = MaterialTheme.typography.titleMedium,
        h4 = MaterialTheme.typography.titleSmall,
        text = MaterialTheme.typography.bodyLarge,
        paragraph = MaterialTheme.typography.bodyLarge,
        ordered = MaterialTheme.typography.bodyLarge,
        bullet = MaterialTheme.typography.bodyLarge,
        code = MaterialTheme.typography.bodyMedium.copy(
            fontFamily = FontFamily.Monospace,
            fontSize = codeFontSizeSp.sp,
            lineHeight = (codeFontSizeSp + 6).sp
        ),
        inlineCode = MaterialTheme.typography.bodyMedium.copy(
            fontFamily = FontFamily.Monospace,
            fontSize = (codeFontSizeSp - 1).coerceAtLeast(11).sp
        )
    )

    Markdown(
        markdownState = markdownState,
        colors = colors,
        typography = typography,
        components = components,
        modifier = modifier.fillMaxWidth(),
        loading = { loadingModifier ->
            Box(
                modifier = loadingModifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                )
            }
        },
        error = { errorModifier ->
            Column(modifier = errorModifier.fillMaxWidth()) {
                Text(
                    text = content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    )
}
