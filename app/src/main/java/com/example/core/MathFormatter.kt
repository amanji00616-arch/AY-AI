package com.example.core

/**
 * Converts raw LaTeX mathematical markup into clean, human-readable Unicode math
 * while leaving emojis, Markdown syntax, currency values (e.g. "$50"), and code blocks untouched.
 */
object MathFormatter {
    private val SUPERSCRIPTS = mapOf(
        '0' to '⁰', '1' to '¹', '2' to '²', '3' to '³', '4' to '⁴',
        '5' to '⁵', '6' to '⁶', '7' to '⁷', '8' to '⁸', '9' to '⁹',
        '+' to '⁺', '-' to '⁻', '=' to '⁼', '(' to '⁽', ')' to '⁾',
        'n' to 'ⁿ', 'i' to 'ⁱ', 'x' to 'ˣ', 'y' to 'ʸ'
    )

    private val SUBSCRIPTS = mapOf(
        '0' to '₀', '1' to '₁', '2' to '₂', '3' to '₃', '4' to '₄',
        '5' to '₅', '6' to '₆', '7' to '₇', '8' to '₈', '9' to '₉',
        '+' to '₊', '-' to '₋', '=' to '₌', '(' to '₍', ')' to '₎'
    )

    private val COMMAND_REPLACEMENTS = listOf(
        Regex("""\\times\b""") to "×",
        Regex("""\\cdot\b""") to "·",
        Regex("""\\div\b""") to "÷",
        Regex("""\\pm\b""") to "±",
        Regex("""\\mp\b""") to "∓",
        Regex("""\\neq\b|\\ne\b""") to "≠",
        Regex("""\\leq\b|\\le\b|\\leqslant\b""") to "≤",
        Regex("""\\geq\b|\\ge\b|\\geqslant\b""") to "≥",
        Regex("""\\approx\b|\\simeq\b""") to "≈",
        Regex("""\\equiv\b""") to "≡",
        Regex("""\\propto\b""") to "∝",
        Regex("""\\infty\b""") to "∞",
        Regex("""\\pi\b""") to "π",
        Regex("""\\theta\b""") to "θ",
        Regex("""\\alpha\b""") to "α",
        Regex("""\\beta\b""") to "β",
        Regex("""\\gamma\b""") to "γ",
        Regex("""\\delta\b""") to "δ",
        Regex("""\\Delta\b""") to "Δ",
        Regex("""\\lambda\b""") to "λ",
        Regex("""\\mu\b""") to "μ",
        Regex("""\\sigma\b""") to "σ",
        Regex("""\\omega\b""") to "ω",
        Regex("""\\Omega\b""") to "Ω",
        Regex("""\\phi\b|\\varphi\b""") to "φ",
        Regex("""\\rho\b""") to "ρ",
        Regex("""\\degree\b|\\circ\b""") to "°",
        Regex("""\\rightarrow\b|\\to\b""") to "→",
        Regex("""\\leftarrow\b""") to "←",
        Regex("""\\Rightarrow\b|\\implies\b""") to "⇒",
        Regex("""\\Leftrightarrow\b|\\iff\b""") to "⇔",
        Regex("""\\in\b""") to "∈",
        Regex("""\\notin\b""") to "∉",
        Regex("""\\subset\b""") to "⊂",
        Regex("""\\cup\b""") to "∪",
        Regex("""\\cap\b""") to "∩",
        Regex("""\\sum\b""") to "∑",
        Regex("""\\prod\b""") to "∏",
        Regex("""\\int\b""") to "∫",
        Regex("""\\because\b""") to "∵",
        Regex("""\\therefore\b""") to "∴",
        Regex("""\\angle\b""") to "∠",
        Regex("""\\triangle\b""") to "△",
        Regex("""\\perp\b""") to "⊥",
        Regex("""\\parallel\b""") to "∥",
        Regex("""\\ldots\b|\\dots\b|\\cdots\b""") to "…",
        Regex("""\\sin\b""") to "sin",
        Regex("""\\cos\b""") to "cos",
        Regex("""\\tan\b""") to "tan",
        Regex("""\\cot\b""") to "cot",
        Regex("""\\sec\b""") to "sec",
        Regex("""\\csc\b""") to "csc",
        Regex("""\\log\b""") to "log",
        Regex("""\\ln\b""") to "ln",
        Regex("""\\lim\b""") to "lim",
        Regex("""\\(?:displaystyle|textstyle|scriptstyle|nolimits|limits)\b""") to "",
        Regex("""\\(?:big|Big|bigg|Bigg)[lr]?\s*([(\[{|.])""") to "$1",
        Regex("""\\left\s*([(\[{|.])""") to "$1",
        Regex("""\\right\s*([)\]}|.])""") to "$1",
        Regex("""\\%""") to "%",
        Regex("""\\&""") to "&",
        Regex("""\\_""") to "_",
        Regex("""\\[,;:! ]""") to " ",
        Regex("""\\quad\b|\\qquad\b""") to "  ",
        Regex("""\\\\""") to "\n"
    )

    fun cleanLatexToReadable(input: String): String {
        if (input.isEmpty()) return input
        // Quick exit when no LaTeX markers exist
        if (!input.contains('\\') && !input.contains('$') && !input.contains('^') && !input.contains('_')) {
            return input
        }

        // Protect escaped currency \$ briefly
        val dollarPlaceholder = "\uE000DOLLAR\uE000"
        var result = input.replace("""\$""", dollarPlaceholder)

        // Convert block math $$ ... $$ first (including trailing unclosed block during streaming)
        result = Regex("""\$\$([\s\S]*?)\$\$""").replace(result) { match ->
            convertMathExpression(match.groupValues[1].trim())
        }
        result = Regex("""\$\$([\s\S]+)$""").replace(result) { match ->
            val inner = match.groupValues[1]
            if (looksLikeMath(inner)) convertMathExpression(inner) else match.value
        }

        // Convert \[ ... \] block math
        result = Regex("""\\\[([\s\S]*?)\\\]""").replace(result) { match ->
            convertMathExpression(match.groupValues[1].trim())
        }

        // Convert \( ... \) inline math
        result = Regex("""\\\(([\s\S]*?)\\\)""").replace(result) { match ->
            convertMathExpression(match.groupValues[1].trim())
        }

        // Convert inline $ ... $ (allowing inner whitespace around LaTeX like "$ \text{ cm}^3 $")
        // while keeping real currency strings like "$200 to $350" completely untouched.
        result = Regex("""(?<!\$)\$(?!\$)([^$\n]{1,160}?)(?<!\$)\$(?!\$|\d)""").replace(result) { match ->
            val inner = match.groupValues[1]
            if (looksLikeMath(inner)) {
                val converted = convertMathExpression(inner)
                val needsLeadingSpace = (inner.startsWith(' ') || inner.startsWith("""\text{ """)) &&
                    match.range.first > 0 && !result[match.range.first - 1].isWhitespace()
                if (needsLeadingSpace && converted.isNotEmpty()) " $converted" else converted
            } else {
                match.value
            }
        }

        // Safe fallback: strip a lone unclosed "$" directly preceding a LaTeX command (e.g. streaming "$\text{Volume}")
        result = Regex("""(?<!\$)\$(?=\s*\\[a-zA-Z])""").replace(result, "")

        // Also clean any stray raw LaTeX commands outside delimiters
        if (result.contains('\\')) {
            result = applyStructuralLatexTransforms(result)
            for ((regex, replacement) in COMMAND_REPLACEMENTS) {
                result = regex.replace(result, replacement)
            }
            // Safe fallback for any remaining unknown \command{arg} or bare \command
            result = stripRemainingUnknownLatex(result)
        }

        // Clean simple exponents like x^2, (3)^2, cm^3 and numeric subscripts outside delimiters
        result = convertExponents(result)
        result = convertSubscripts(result)

        // Ensure clean spacing when a word runs directly into a fraction or operator (e.g. "Volume4 ÷ 3×")
        result = Regex("""([A-Za-z])(\d+\s*÷)""").replace(result) { m -> "${m.groupValues[1]} ${m.groupValues[2]}" }
        result = Regex("""([×÷])(?=[A-Za-z0-9(\[πθαβγδλμσωφρΔΩ])""").replace(result) { m -> "${m.value} " }
        result = Regex("""(?<=[A-Za-z0-9)\]πθαβγδλμσωφρΔΩ])([×÷])""").replace(result) { m -> " ${m.value}" }

        // Strip trailing lonely "$" immediately after cleaned superscripts/units (e.g. "cm³$")
        result = Regex("""([⁰¹²³⁴⁵⁶⁷⁸⁹]+)\$(?=\s|$|[.,!?;:])""").replace(result, "$1")

        // Restore escaped currency symbols
        result = result.replace(dollarPlaceholder, "$")

        return result
            .replace(Regex("""[ \t]{2,}"""), " ")
            .replace(Regex("""[ \t]+\n"""), "\n")
            .replace(Regex("""\n{3,}"""), "\n\n")
            .trim()
    }

    private fun looksLikeMath(expr: String): Boolean {
        return expr.contains('\\') ||
            expr.contains('^') ||
            expr.contains('_') ||
            expr.contains('=') ||
            expr.contains('+') ||
            expr.contains('×') ||
            expr.contains('÷') ||
            Regex("""^[a-zA-Z0-9\s().,*/+-]+$""").matches(expr) &&
            (expr.any { it.isLetter() } && (expr.any { it in "+-*/=^_" } || expr.trim().length <= 3))
    }

    private fun convertMathExpression(raw: String): String {
        var text = raw.trim()
        text = applyStructuralLatexTransforms(text)
        for ((regex, replacement) in COMMAND_REPLACEMENTS) {
            text = regex.replace(text, replacement)
        }
        text = convertExponents(text)
        text = convertSubscripts(text)
        // Friendly implicit multiplication for simple numeric groups like 2(3) -> 2 × 3
        text = Regex("""(\d)\((\d+(?:\.\d+)?)\)""").replace(text) { m ->
            "${m.groupValues[1]} × ${m.groupValues[2]}"
        }
        // Remove stray unescaped braces around plain words/numbers
        text = text.replace(Regex("""\{([^{}\n]+)\}"""), "$1")
        // Replace plain ASCII * between numbers/variables inside math expressions
        text = Regex("""(\S)\s*\*\s*(\S)""").replace(text) { m ->
            "${m.groupValues[1]} × ${m.groupValues[2]}"
        }
        // Safe fallback for any leftover unknown \command inside math expressions
        text = stripRemainingUnknownLatex(text)
        return text.trim()
    }

    private fun applyStructuralLatexTransforms(input: String): String {
        var text = input
        // Repeat nested transforms safely up to 4 passes
        repeat(4) {
            // \text{...}, \mathrm{...}, \textbf{...}, \mathbf{...}, etc.
            text = Regex("""\\(?:text|textnormal|textup|textbf|textit|mathrm|mathbf|mathit|mathbb|mathcal|mathsf|operatorname|boldsymbol)\s*\{([^{}]*)\}""")
                .replace(text) { it.groupValues[1] }

            // \frac{a}{b}, \dfrac{a}{b}, \tfrac{a}{b}
            text = Regex("""\\[dt]?frac\s*\{([^{}]+)\}\s*\{([^{}]+)\}""")
                .replace(text) { m ->
                    val num = m.groupValues[1].trim()
                    val den = m.groupValues[2].trim()
                    val fmtNum = if (needsParens(num)) "($num)" else num
                    val fmtDen = if (needsParens(den)) "($den)" else den
                    " $fmtNum ÷ $fmtDen "
                }

            // Shorthand \frac43 (two single digits/letters without braces)
            text = Regex("""\\[dt]?frac([0-9a-zA-Z])([0-9a-zA-Z])\b""")
                .replace(text) { m -> " ${m.groupValues[1]} ÷ ${m.groupValues[2]} " }

            // \sqrt[n]{x} and \sqrt{x}
            text = Regex("""\\sqrt\[([^\]]+)\]\s*\{([^{}]+)\}""")
                .replace(text) { m ->
                    "${toSuperscript(m.groupValues[1].trim())}√(${m.groupValues[2].trim()})"
                }
            text = Regex("""\\sqrt\s*\{([^{}]+)\}""")
                .replace(text) { m ->
                    val inner = m.groupValues[1].trim()
                    if (inner.length == 1 || inner.all { it.isDigit() || it == '.' }) "√$inner" else "√($inner)"
                }

            // \overline{x}, \bar{x}, \vec{x}, \hat{x}
            text = Regex("""\\(?:overline|underline|bar|vec|hat|tilde|boxed)\s*\{([^{}]+)\}""")
                .replace(text) { it.groupValues[1] }
        }
        return text
    }

    /**
     * Final safe fallback so raw broken LaTeX tokens never leak into the UI.
     */
    private fun stripRemainingUnknownLatex(input: String): String {
        var text = input
        // \begin{...} / \end{...}
        text = Regex("""\\(?:begin|end)\{[^{}]*\}""").replace(text, "")
        // \unknown{content} -> content
        text = Regex("""\\[a-zA-Z]+\{([^{}]*)\}""").replace(text) { it.groupValues[1] }
        // Remaining bare LaTeX control words (avoid touching Windows-like paths or "\n")
        text = Regex("""\\[a-zA-Z]{2,}""").replace(text, "")
        return text
    }

    private fun convertExponents(input: String): String {
        // ^{...}
        var text = Regex("""\^\{([^{}]+)\}""").replace(input) { m ->
            val exp = m.groupValues[1].trim()
            if (exp.all { it in SUPERSCRIPTS }) toSuperscript(exp) else "^($exp)"
        }
        // ^x (single digit/sign/letter like x^2, (3)^2, cm^3, n^2)
        text = Regex("""([A-Za-z0-9)\]])\^([0-9nxyi+-])(?![A-Za-z0-9])""").replace(text) { m ->
            val expChar = m.groupValues[2][0]
            val sup = SUPERSCRIPTS[expChar]
            if (sup != null) "${m.groupValues[1]}$sup" else m.value
        }
        return text
    }

    private fun convertSubscripts(input: String): String {
        var text = Regex("""_\{([^{}]+)\}""").replace(input) { m ->
            val sub = m.groupValues[1].trim()
            if (sub.all { it in SUBSCRIPTS }) sub.map { SUBSCRIPTS[it] ?: it }.joinToString("") else "_($sub)"
        }
        text = Regex("""([A-Za-z0-9)])_([0-9])(?![A-Za-z0-9])""").replace(text) { m ->
            val subChar = SUBSCRIPTS[m.groupValues[2][0]]
            if (subChar != null) "${m.groupValues[1]}$subChar" else m.value
        }
        return text
    }

    private fun toSuperscript(raw: String): String =
        raw.map { SUPERSCRIPTS[it] ?: it }.joinToString("")

    private fun needsParens(part: String): Boolean =
        part.contains('+') || part.contains('-') || part.contains(' ') || part.contains('×')
}
