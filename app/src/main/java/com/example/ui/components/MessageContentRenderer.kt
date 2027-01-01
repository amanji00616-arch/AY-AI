package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.MathFormatter
import com.example.ui.theme.CodeComment
import com.example.ui.theme.CodeHeaderDark
import com.example.ui.theme.CodeKeyword
import com.example.ui.theme.CodeNumber
import com.example.ui.theme.CodeString
import com.example.ui.theme.CodeSurfaceDark
import com.example.ui.theme.CodeType
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SuccessMint
import kotlinx.coroutines.delay

sealed interface ContentSegment {
    data class TextBlock(val text: String) : ContentSegment
    data class CodeBlock(val language: String, val code: String) : ContentSegment
    data class CopyableContentBlock(val label: String, val content: String) : ContentSegment
    data class TableBlock(val headers: List<String>, val rows: List<List<String>>) : ContentSegment
}

private val COPYABLE_BLOCK_LABELS = mapOf(
    "email" to "Email",
    "mail" to "Email",
    "prompt" to "AI Prompt",
    "prompts" to "AI Prompts",
    "script" to "Video Script",
    "caption" to "Social Caption",
    "captions" to "Social Captions",
    "youtube" to "YouTube Description",
    "description" to "Description",
    "template" to "Template",
    "message" to "Message",
    "msg" to "Message",
    "letter" to "Letter",
    "application" to "Application",
    "report" to "Report",
    "notes" to "Study Notes",
    "quiz" to "Quiz",
    "story" to "Story",
    "copy" to "Ready to Copy",
    "text" to "Copyable Text",
    "txt" to "Copyable Text",
    "markdown" to "Formatted Text",
    "md" to "Formatted Text"
)

fun parseMarkdownSegments(input: String): List<ContentSegment> {
    if (input.isBlank()) return emptyList()

    // Handle both closed fenced blocks and trailing unclosed blocks during live streaming
    val fencedRegex = Regex("```([a-zA-Z0-9_+#.-]*)[^\\n]*\\n([\\s\\S]*?)(?:```|$)")
    val segments = mutableListOf<ContentSegment>()
    var lastIndex = 0

    for (match in fencedRegex.findAll(input)) {
        if (match.range.first > lastIndex) {
            val before = input.substring(lastIndex, match.range.first).trim('\n')
            if (before.isNotBlank()) {
                segments.addAll(parseTextAndTables(before))
            }
        }
        val rawTag = match.groupValues[1].trim().lowercase()
        val body = match.groupValues[2].trimEnd()
        val copyLabel = COPYABLE_BLOCK_LABELS[rawTag]
        if (copyLabel != null) {
            segments.add(
                ContentSegment.CopyableContentBlock(
                    label = copyLabel,
                    content = MathFormatter.cleanLatexToReadable(body)
                )
            )
        } else {
            segments.add(
                ContentSegment.CodeBlock(
                    language = rawTag.ifBlank { "code" },
                    code = body
                )
            )
        }
        lastIndex = match.range.last + 1
    }

    if (lastIndex < input.length) {
        val tail = input.substring(lastIndex).trim('\n')
        if (tail.isNotBlank()) {
            segments.addAll(parseTextAndTables(tail))
        }
    }

    if (segments.isEmpty()) {
        segments.add(ContentSegment.TextBlock(MathFormatter.cleanLatexToReadable(input)))
    }
    return segments
}

private fun parseTextAndTables(rawBlock: String): List<ContentSegment> {
    val lines = rawBlock.split("\n")
    val out = mutableListOf<ContentSegment>()
    val textBuffer = mutableListOf<String>()

    fun flushText() {
        val joined = textBuffer.joinToString("\n").trim('\n')
        if (joined.isNotBlank()) {
            out.add(ContentSegment.TextBlock(MathFormatter.cleanLatexToReadable(joined)))
        }
        textBuffer.clear()
    }

    var i = 0
    while (i < lines.size) {
        val line = lines[i].trim()
        val next = lines.getOrNull(i + 1)?.trim().orEmpty()
        if (isTableRowLine(line) && isTableSeparatorLine(next)) {
            flushText()
            val headers = splitTableRow(line).map { MathFormatter.cleanLatexToReadable(it) }
            i += 2
            val rows = mutableListOf<List<String>>()
            while (i < lines.size && isTableRowLine(lines[i].trim())) {
                val cells = splitTableRow(lines[i].trim()).map { MathFormatter.cleanLatexToReadable(it) }
                if (cells.any { it.isNotBlank() }) {
                    val normalized = List(headers.size) { col -> cells.getOrNull(col).orEmpty() }
                    rows.add(normalized)
                }
                i++
            }
            if (headers.isNotEmpty()) {
                out.add(ContentSegment.TableBlock(headers = headers, rows = rows))
            }
        } else {
            textBuffer.add(lines[i])
            i++
        }
    }
    flushText()
    return out
}

private fun isTableRowLine(line: String): Boolean =
    line.contains('|') && line.count { it == '|' } >= 2 && !line.startsWith("```")

private fun isTableSeparatorLine(line: String): Boolean {
    if (!line.contains('|') || !line.contains('-')) return false
    val cells = splitTableRow(line)
    return cells.isNotEmpty() && cells.all { cell ->
        val c = cell.trim()
        c.isNotEmpty() && Regex("^:?-{2,}:?$").matches(c)
    }
}

private fun splitTableRow(line: String): List<String> =
    line.trim()
        .removePrefix("|")
        .removeSuffix("|")
        .split("|")
        .map { it.trim() }

@Composable
fun RichMessageBody(
    text: String,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    compact: Boolean = false,
    onCopyToast: (String) -> Unit
) {
    val segments = remember(text) { parseMarkdownSegments(text) }
    Column(verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 10.dp)) {
        segments.forEach { segment ->
            when (segment) {
                is ContentSegment.TextBlock -> MarkdownTextParagraphs(segment.text, textColor, compact = compact)
                is ContentSegment.CodeBlock -> CodeBlockCard(
                    language = segment.language,
                    code = segment.code,
                    onCopyToast = onCopyToast
                )
                is ContentSegment.CopyableContentBlock -> CopyableContentCard(
                    label = segment.label,
                    content = segment.content,
                    onCopyToast = onCopyToast
                )
                is ContentSegment.TableBlock -> MarkdownTableCard(
                    headers = segment.headers,
                    rows = segment.rows
                )
            }
        }
    }
}

@Composable
private fun MarkdownTextParagraphs(
    raw: String,
    textColor: Color,
    compact: Boolean = false
) {
    val lines = remember(raw) { raw.split("\n") }
    val numberedRegex = remember { Regex("^(\\d+)\\.\\s+(.*)$") }
    val bodyStyle = if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge
    Column(verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 5.dp)) {
        lines.forEach { line ->
            val trimmed = line.trim()
            val numMatch = numberedRegex.matchEntire(trimmed)
            when {
                trimmed.isEmpty() -> Spacer(Modifier.height(3.dp))
                trimmed == "---" || trimmed == "***" -> HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                trimmed.startsWith("### ") -> Text(
                    text = formatInlineMarkdown(trimmed.removePrefix("### "), MaterialTheme.colorScheme.primary),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = textColor
                )
                trimmed.startsWith("## ") -> Text(
                    text = formatInlineMarkdown(trimmed.removePrefix("## "), MaterialTheme.colorScheme.primary),
                    style = MaterialTheme.typography.titleLarge,
                    color = textColor
                )
                trimmed.startsWith("# ") -> Text(
                    text = formatInlineMarkdown(trimmed.removePrefix("# "), MaterialTheme.colorScheme.primary),
                    style = MaterialTheme.typography.headlineSmall,
                    color = textColor
                )
                trimmed.startsWith("> ") -> Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FormatQuote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(end = 6.dp, top = 2.dp)
                            .size(16.dp)
                    )
                    Text(
                        text = formatInlineMarkdown(trimmed.removePrefix("> "), MaterialTheme.colorScheme.primary),
                        style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                        color = textColor
                    )
                }
                numMatch != null -> Row(
                    modifier = Modifier.padding(start = 4.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = "${numMatch.groupValues[1]}.",
                        color = MaterialTheme.colorScheme.primary,
                        style = bodyStyle.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text(
                        text = formatInlineMarkdown(numMatch.groupValues[2], MaterialTheme.colorScheme.primary),
                        style = bodyStyle,
                        color = textColor
                    )
                }
                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> Row(
                    modifier = Modifier.padding(start = 6.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = "•",
                        color = MaterialTheme.colorScheme.primary,
                        style = bodyStyle.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text(
                        text = formatInlineMarkdown(trimmed.drop(2), MaterialTheme.colorScheme.primary),
                        style = bodyStyle,
                        color = textColor
                    )
                }
                else -> Text(
                    text = formatInlineMarkdown(trimmed, MaterialTheme.colorScheme.primary),
                    style = bodyStyle,
                    color = textColor
                )
            }
        }
    }
}

private fun formatInlineMarkdown(text: String, accent: Color): AnnotatedString {
    return buildAnnotatedString {
        var i = 0
        while (i < text.length) {
            when {
                text.startsWith("***", i) -> {
                    val end = text.indexOf("***", i + 3)
                    if (end != -1) {
                        pushStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic))
                        append(text.substring(i + 3, end))
                        pop()
                        i = end + 3
                    } else {
                        // Hide dangling streaming delimiter cleanly
                        i += 3
                    }
                }
                text.startsWith("**", i) -> {
                    val end = text.indexOf("**", i + 2)
                    if (end != -1) {
                        pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                        append(text.substring(i + 2, end))
                        pop()
                        i = end + 2
                    } else {
                        // Hide dangling streaming "**" rather than flashing raw Markdown
                        pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                        append(text.substring(i + 2))
                        pop()
                        i = text.length
                    }
                }
                text[i] == '`' -> {
                    val end = text.indexOf('`', i + 1)
                    if (end != -1) {
                        pushStyle(
                            SpanStyle(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 13.sp,
                                color = accent,
                                background = accent.copy(alpha = 0.12f)
                            )
                        )
                        append(" ${text.substring(i + 1, end)} ")
                        pop()
                        i = end + 1
                    } else {
                        append('`'); i++
                    }
                }
                text[i] == '*' && i + 1 < text.length && text[i + 1] != ' ' -> {
                    val end = text.indexOf('*', i + 1)
                    if (end != -1) {
                        pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                        append(text.substring(i + 1, end))
                        pop()
                        i = end + 1
                    } else {
                        append('*'); i++
                    }
                }
                else -> {
                    append(text[i])
                    i++
                }
            }
        }
    }
}

@Composable
private fun CopyableContentCard(
    label: String,
    content: String,
    onCopyToast: (String) -> Unit
) {
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(2000)
            copied = false
        }
    }

    val icon = remember(label) {
        when {
            label.contains("Email", ignoreCase = true) -> Icons.Rounded.Email
            label.contains("Prompt", ignoreCase = true) -> Icons.Rounded.AutoAwesome
            label.contains("Script", ignoreCase = true) || label.contains("YouTube", ignoreCase = true) -> Icons.Rounded.Movie
            label.contains("Quiz", ignoreCase = true) -> Icons.Rounded.Quiz
            else -> Icons.Rounded.Description
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                    .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = label.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                TextButton(
                    onClick = {
                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cb.setPrimaryClip(ClipData.newPlainText(label, content))
                        copied = true
                        onCopyToast("$label copied to clipboard ✅")
                    }
                ) {
                    Icon(
                        imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = "Copy $label",
                        tint = if (copied) SuccessMint else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (copied) "Copied!" else "Copy",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (copied) SuccessMint else MaterialTheme.colorScheme.primary
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
            ) {
                MarkdownTextParagraphs(
                    raw = content,
                    textColor = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun MarkdownTableCard(
    headers: List<String>,
    rows: List<List<String>>
) {
    val scrollState = rememberScrollState()
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState)
        ) {
            Column(modifier = Modifier.width(IntrinsicSize.Max)) {
                // Header row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f))
                ) {
                    headers.forEachIndexed { idx, header ->
                        Text(
                            text = formatInlineMarkdown(header, MaterialTheme.colorScheme.primary),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .widthIn(min = 104.dp, max = 210.dp)
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                        if (idx < headers.lastIndex) {
                            Spacer(
                                Modifier
                                    .width(1.dp)
                                    .height(34.dp)
                                    .background(MaterialTheme.colorScheme.outlineVariant)
                            )
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                rows.forEachIndexed { rowIdx, row ->
                    val bg = if (rowIdx % 2 == 1) {
                        MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.65f)
                    } else {
                        Color.Transparent
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(bg)
                    ) {
                        row.forEachIndexed { colIdx, cell ->
                            Text(
                                text = formatInlineMarkdown(cell, MaterialTheme.colorScheme.primary),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .widthIn(min = 104.dp, max = 210.dp)
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                            if (colIdx < row.lastIndex) {
                                Spacer(
                                    Modifier
                                        .width(1.dp)
                                        .height(30.dp)
                                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                )
                            }
                        }
                    }
                    if (rowIdx < rows.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CodeBlockCard(
    language: String,
    code: String,
    onCopyToast: (String) -> Unit
) {
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(2000)
            copied = false
        }
    }

    val highlighted = remember(code, language) { highlightCode(code) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CodeSurfaceDark)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CodeHeaderDark)
                .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Code,
                    contentDescription = null,
                    tint = Color(0xFF7DD3FC),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = language.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF9EB4D8)
                )
            }
            TextButton(
                onClick = {
                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cb.setPrimaryClip(ClipData.newPlainText("Code snippet", code))
                    copied = true
                    onCopyToast("Code copied to clipboard ✅")
                }
            ) {
                Icon(
                    imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                    contentDescription = "Copy code",
                    tint = if (copied) SuccessMint else Color(0xFF7DD3FC),
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = if (copied) "Copied!" else "Copy",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (copied) SuccessMint else Color(0xFFD6E9FF)
                )
            }
        }

        Text(
            text = highlighted,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.5.sp,
                lineHeight = 19.sp
            ),
            color = Color(0xFFE2EEFF),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(14.dp)
        )
    }
}

private val CODE_KEYWORDS = setOf(
    "fun", "val", "var", "class", "object", "interface", "return", "if", "else", "when", "for",
    "while", "do", "try", "catch", "finally", "import", "package", "private", "public", "override",
    "suspend", "def", "from", "as", "async", "await", "function", "const", "let", "export",
    "default", "new", "true", "false", "null", "None", "True", "False", "SELECT", "FROM", "WHERE",
    "INSERT", "UPDATE", "DELETE", "CREATE", "TABLE", "print", "lambda", "with", "yield", "struct",
    "enum", "switch", "case", "break", "continue", "throw", "throws", "void", "int", "float", "bool"
)

private fun highlightCode(code: String): AnnotatedString = buildAnnotatedString {
    val tokenRegex = Regex(
        """(//[^\n]*|#[^\n]*|/\*[\s\S]*?\*/)|("(\\.|[^"\\])*"|'(\\.|[^'\\])*')|(\b\d+(?:\.\d+)?\b)|(\b[A-Z][a-zA-Z0-9_]*\b)|(\b[a-zA-Z_][a-zA-Z0-9_]*\b)"""
    )
    var index = 0
    for (m in tokenRegex.findAll(code)) {
        if (m.range.first > index) {
            append(code.substring(index, m.range.first))
        }
        val token = m.value
        val color = when {
            m.groups[1] != null -> CodeComment
            m.groups[2] != null -> CodeString
            m.groups[5] != null -> CodeNumber
            m.groups[7] != null && token in CODE_KEYWORDS -> CodeKeyword
            m.groups[6] != null -> CodeType
            else -> null
        }
        if (color != null) {
            pushStyle(
                SpanStyle(
                    color = color,
                    fontWeight = if (color == CodeKeyword) FontWeight.SemiBold else FontWeight.Normal
                )
            )
            append(token)
            pop()
        } else {
            append(token)
        }
        index = m.range.last + 1
    }
    if (index < code.length) append(code.substring(index))
}
