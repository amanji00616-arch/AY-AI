package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
}

fun parseMarkdownSegments(input: String): List<ContentSegment> {
    val regex = Regex("```([a-zA-Z0-9_+#.-]*)\\s*\\n([\\s\\S]*?)```")
    val segments = mutableListOf<ContentSegment>()
    var lastIndex = 0
    for (match in regex.findAll(input)) {
        if (match.range.first > lastIndex) {
            val before = input.substring(lastIndex, match.range.first).trim('\n')
            if (before.isNotBlank()) segments.add(ContentSegment.TextBlock(before))
        }
        val lang = match.groupValues[1].ifBlank { "code" }
        val code = match.groupValues[2].trimEnd()
        segments.add(ContentSegment.CodeBlock(lang, code))
        lastIndex = match.range.last + 1
    }
    if (lastIndex < input.length) {
        val tail = input.substring(lastIndex).trim('\n')
        if (tail.isNotBlank()) segments.add(ContentSegment.TextBlock(tail))
    }
    if (segments.isEmpty() && input.isNotBlank()) {
        segments.add(ContentSegment.TextBlock(input))
    }
    return segments
}

@Composable
fun RichMessageBody(
    text: String,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    onCopyToast: (String) -> Unit
) {
    val segments = remember(text) { parseMarkdownSegments(text) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        segments.forEach { segment ->
            when (segment) {
                is ContentSegment.TextBlock -> MarkdownTextParagraphs(segment.text, textColor)
                is ContentSegment.CodeBlock -> CodeBlockCard(
                    language = segment.language,
                    code = segment.code,
                    onCopyToast = onCopyToast
                )
            }
        }
    }
}

@Composable
private fun MarkdownTextParagraphs(raw: String, textColor: Color) {
    val lines = remember(raw) { raw.split("\n") }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        lines.forEach { line ->
            val trimmed = line.trim()
            when {
                trimmed.isEmpty() -> Spacer(Modifier.height(4.dp))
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
                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> Row(
                    modifier = Modifier.padding(start = 6.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = "•",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text(
                        text = formatInlineMarkdown(trimmed.drop(2), MaterialTheme.colorScheme.primary),
                        style = MaterialTheme.typography.bodyLarge,
                        color = textColor
                    )
                }
                else -> Text(
                    text = formatInlineMarkdown(trimmed, MaterialTheme.colorScheme.primary),
                    style = MaterialTheme.typography.bodyLarge,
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
                text.startsWith("**", i) -> {
                    val end = text.indexOf("**", i + 2)
                    if (end != -1) {
                        pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                        append(text.substring(i + 2, end))
                        pop()
                        i = end + 2
                    } else {
                        append("**"); i += 2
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
                    onCopyToast("Code copied to clipboard")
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
                    text = if (copied) "Copied" else "Copy",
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
