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
        Regex("""\\leq\b|\\le\b""") to "≤",
        Regex("""\\geq\b|\\ge\b""") to "≥",
        Regex("""\\approx\b""") to "≈",
        Regex("""\\equiv\b""") to "≡",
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
        Regex("""\\degree\b|\\circ\b""") to "°",
        Regex("""\\rightarrow\b|\\to\b""") to "→",
        Regex("""\\leftarrow\b""") to "←",
        Regex("""\\Rightarrow\b""") to "⇒",
        Regex("""\\Leftrightarrow\b""") to "⇔",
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
        Regex("""\\ldots\b|\\dots\b""") to "…",
        Regex("""\\left\s*([(\[{|.])""") to "$1",
        Regex("""\\right\s*([)\]}|.])""") to "$1",
        Regex("""\\[,;:! ]""") to " ",
        Regex("""\\quad\b|\\qquad\b""") to "  ",
        Regex("""\\\\""") to "\n"
    )

    fun cleanLatexToReadable(input: String): String {
        if (input.isEmpty()) return input
        // Quick exit when no LaTeX markers exist
        if (!input.contains('\\') && !input.contains('$') && !input.contains('^')) {
            return input
        }

        // Convert block math $$ ... $$ first
        var result = Regex("""\$\$([\s\S]*?)\$\$""").replace(input) { match ->
            convertMathExpression(match.groupValues[1].trim())
        }

        // Convert \[ ... \] block math
        result = Regex("""\\\[([\s\S]*?)\\\]""").replace(result) { match ->
            convertMathExpression(match.groupValues[1].trim())
        }

        // Convert \( ... \) inline math
        result = Regex("""\\\(([\s\S]*?)\\\)""").replace(result) { match ->
            convertMathExpression(match.groupValues[1].trim())
        }

        // Convert inline $ ... $ ONLY when it actually looks like math (not "$50 to $100")
        result = Regex("""(?<!\$)\$(?!\$|\s)([^$\n]{1,120}?)(?<!\s)\$(?!\$|\d)""").replace(result) { match ->
            val inner = match.groupValues[1]
            if (looksLikeMath(inner)) convertMathExpression(inner) else match.value
        }

        // Also clean any stray raw LaTeX commands outside delimiters
        if (result.contains('\\')) {
            result = applyStructuralLatexTransforms(result)
            for ((regex, replacement) in COMMAND_REPLACEMENTS) {
                result = regex.replace(result, replacement)
            }
        }

        // Clean simple exponents like x^2, (3)^2 outside delimiters
        result = convertExponents(result)

        // Normalize multiplication like "2(3)²" -> "2 × 3²" only inside already-cleaned lines with "="
        return result
            .replace(Regex("""[ \t]+\n"""), "\n")
            .replace(Regex("""\n{3,}"""), "\n\n")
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
        return text.trim()
    }

    private fun applyStructuralLatexTransforms(input: String): String {
        var text = input
        // Repeat nested transforms safely up to 3 passes
        repeat(3) {
            // \text{...}, \mathrm{...}, \textbf{...}, \mathbf{...}
            text = Regex("""\\(?:text|mathrm|textbf|mathbf|mathit|operatorname)\{([^{}]*)\}""")
                .replace(text) { it.groupValues[1] }

            // \frac{a}{b}, \dfrac{a}{b}, \tfrac{a}{b}
            text = Regex("""\\[dt]?frac\{([^{}]+)\}\{([^{}]+)\}""")
                .replace(text) { m ->
                    val num = m.groupValues[1].trim()
                    val den = m.groupValues[2].trim()
                    val fmtNum = if (needsParens(num)) "($num)" else num
                    val fmtDen = if (needsParens(den)) "($den)" else den
                    "$fmtNum ÷ $fmtDen"
                }

            // \sqrt[n]{x} and \sqrt{x}
            text = Regex("""\\sqrt\[([^\]]+)\]\{([^{}]+)\}""")
                .replace(text) { m ->
                    "${toSuperscript(m.groupValues[1].trim())}√(${m.groupValues[2].trim()})"
                }
            text = Regex("""\\sqrt\{([^{}]+)\}""")
                .replace(text) { m ->
                    val inner = m.groupValues[1].trim()
                    if (inner.length == 1 || inner.all { it.isDigit() || it == '.' }) "√$inner" else "√($inner)"
                }

            // \overline{x} -> x
            text = Regex("""\\overline\{([^{}]+)\}""")
                .replace(text) { it.groupValues[1] }

            // \boxed{x} -> [x]
            text = Regex("""\\boxed\{([^{}]+)\}""")
                .replace(text) { it.groupValues[1] }
        }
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
