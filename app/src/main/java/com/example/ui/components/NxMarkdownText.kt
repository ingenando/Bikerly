package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp

private sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Bullet(val text: String, val indent: Int) : MdBlock
    data class Paragraph(val text: String) : MdBlock
}

/**
 * Renderizador ligero de Markdown para notas de versión de GitHub Releases.
 * Sin dependencias externas: convierte encabezados (`#`, `##`, `###`), listas con
 * viñetas/números y estilos en línea (`**negrita**`, `` `código` ``, `[enlace](url)`)
 * en tipografía Material 3 limpia sin mostrar caracteres crudos.
 */
@Composable
fun NxMarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
    textColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    headingColor: Color = MaterialTheme.colorScheme.onSurface,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    codeBgColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    maxBlocks: Int = Int.MAX_VALUE
) {
    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }
    val visibleBlocks = if (blocks.size > maxBlocks) blocks.take(maxBlocks) else blocks

    if (visibleBlocks.isEmpty()) {
        Text(
            text = "Sin notas detalladas para esta versión.",
            style = MaterialTheme.typography.bodyMedium,
            color = textColor,
            modifier = modifier
        )
        return
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        visibleBlocks.forEachIndexed { idx, block ->
            when (block) {
                is MdBlock.Heading -> {
                    if (idx > 0) Spacer(Modifier.height(4.dp))
                    Text(
                        text = formatInlineMarkdown(block.text, headingColor, accentColor, codeBgColor),
                        style = if (block.level <= 2) {
                            MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        } else {
                            MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        },
                        color = headingColor
                    )
                }

                is MdBlock.Bullet -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = (block.indent * 12).dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 7.dp)
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(accentColor)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = formatInlineMarkdown(block.text, headingColor, accentColor, codeBgColor),
                            style = MaterialTheme.typography.bodyMedium,
                            color = textColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is MdBlock.Paragraph -> {
                    Text(
                        text = formatInlineMarkdown(block.text, headingColor, accentColor, codeBgColor),
                        style = MaterialTheme.typography.bodyMedium,
                        color = textColor
                    )
                }
            }
        }
    }
}

private fun parseMarkdownBlocks(raw: String): List<MdBlock> {
    if (raw.isBlank()) return emptyList()
    val result = mutableListOf<MdBlock>()
    val lines = raw.replace("\r\n", "\n").split("\n")
    val paragraphBuf = StringBuilder()

    fun flushParagraph() {
        val text = paragraphBuf.toString().trim()
        if (text.isNotEmpty()) {
            result += MdBlock.Paragraph(text)
            paragraphBuf.clear()
        }
    }

    for (rawLine in lines) {
        val trimmed = rawLine.trim()
        if (trimmed.isEmpty() || trimmed == "---" || trimmed == "***" || trimmed == "___") {
            flushParagraph()
            continue
        }
        val headingMatch = Regex("^(#{1,4})\\s+(.+)$").matchEntire(trimmed)
        if (headingMatch != null) {
            flushParagraph()
            result += MdBlock.Heading(
                level = headingMatch.groupValues[1].length,
                text = headingMatch.groupValues[2].trim()
            )
            continue
        }
        val leadingSpaces = rawLine.takeWhile { it == ' ' || it == '\t' }.length
        val indent = (leadingSpaces / 2).coerceIn(0, 2)
        val bulletMatch = Regex("^(?:[-*•]|\\d+\\.)\\s+(.+)$").matchEntire(trimmed)
        if (bulletMatch != null) {
            flushParagraph()
            result += MdBlock.Bullet(
                text = bulletMatch.groupValues[1].trim(),
                indent = indent
            )
            continue
        }
        val cleanQuote = trimmed.removePrefix(">").trim()
        if (paragraphBuf.isNotEmpty()) paragraphBuf.append(' ')
        paragraphBuf.append(cleanQuote)
    }
    flushParagraph()
    return result
}

private fun formatInlineMarkdown(
    text: String,
    boldColor: Color,
    accentColor: Color,
    codeBgColor: Color
): AnnotatedString = buildAnnotatedString {
    val pattern = Regex("(\\*\\*([^*]+)\\*\\*|__([^_]+)__|`([^`]+)`|\\[([^\\]]+)]\\(([^)]+)\\)|\\*([^*]+)\\*)")
    var cursor = 0
    for (match in pattern.findAll(text)) {
        if (match.range.first > cursor) {
            append(text.substring(cursor, match.range.first))
        }
        val boldStars = match.groups[2]?.value
        val boldUnderscores = match.groups[3]?.value
        val code = match.groups[4]?.value
        val linkLabel = match.groups[5]?.value
        val italic = match.groups[7]?.value

        when {
            boldStars != null -> withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = boldColor)) {
                append(boldStars)
            }
            boldUnderscores != null -> withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = boldColor)) {
                append(boldUnderscores)
            }
            code != null -> withStyle(
                SpanStyle(
                    fontWeight = FontWeight.Medium,
                    color = accentColor,
                    background = codeBgColor
                )
            ) {
                append(" $code ")
            }
            linkLabel != null -> withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = accentColor)) {
                append(linkLabel)
            }
            italic != null -> withStyle(SpanStyle(fontWeight = FontWeight.Medium)) {
                append(italic)
            }
        }
        cursor = match.range.last + 1
    }
    if (cursor < text.length) {
        append(text.substring(cursor))
    }
}
