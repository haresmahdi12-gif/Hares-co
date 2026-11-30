package com.example.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

/**
 * Sanitizes a decimal numeric input string so it keeps only ASCII digits
 * (normalizing Persian/Arabic-Indic digits if entered by an IME) and at most one decimal dot.
 */
fun sanitizeDecimalInput(input: String): String {
    val sb = StringBuilder(input.length)
    var hasDot = false
    for (ch in input) {
        val asciiDigit = when (ch) {
            in '0'..'9' -> ch
            in '\u0660'..'\u0669' -> ('0'.code + (ch.code - 0x0660)).toChar()
            in '\u06F0'..'\u06F9' -> ('0'.code + (ch.code - 0x06F0)).toChar()
            else -> null
        }
        when {
            asciiDigit != null -> sb.append(asciiDigit)
            (ch == '.' || ch == '\u066B') && !hasDot -> {
                sb.append('.')
                hasDot = true
            }
        }
    }
    return sb.toString()
}

private data class FormattedNumberMapping(
    val formatted: String,
    val origToTrans: IntArray,
    val transToOrig: IntArray
)

private fun buildFormattedNumberMapping(raw: String): FormattedNumberMapping {
    if (raw.isEmpty()) {
        return FormattedNumberMapping(
            formatted = "",
            origToTrans = intArrayOf(0),
            transToOrig = intArrayOf(0)
        )
    }

    val dotIndex = raw.indexOf('.')
    val intEnd = if (dotIndex >= 0) dotIndex else raw.length
    val intSlice = raw.substring(0, intEnd)
    val canGroupInt = intSlice.isNotEmpty() &&
        intSlice.indices.all { idx ->
            intSlice[idx].isDigit() || (idx == 0 && intSlice[idx] == '-' && intSlice.length > 1)
        }

    val sb = StringBuilder(raw.length + raw.length / 3)
    val origToTrans = IntArray(raw.length + 1)
    val transToOrigList = ArrayList<Int>(raw.length + raw.length / 3 + 1)
    transToOrigList.add(0)

    for (i in raw.indices) {
        origToTrans[i] = sb.length
        val ch = raw[i]
        sb.append(ch)
        transToOrigList.add(i + 1)

        if (canGroupInt && i < intEnd && ch.isDigit()) {
            val digitsRemainingAfter = intEnd - 1 - i
            if (digitsRemainingAfter > 0 && digitsRemainingAfter % 3 == 0) {
                sb.append(',')
                transToOrigList.add(i + 1)
            }
        }
    }
    origToTrans[raw.length] = sb.length

    return FormattedNumberMapping(
        formatted = sb.toString(),
        origToTrans = origToTrans,
        transToOrig = transToOrigList.toIntArray()
    )
}

/**
 * Formats a raw numeric string with thousands commas every 3 integer digits
 * (e.g. "3000" -> "3,000", "45456" -> "45,456", "234334500" -> "234,334,500").
 */
fun formatNumberWithCommas(raw: String): String = buildFormattedNumberMapping(raw).formatted

/**
 * Compose [VisualTransformation] that displays thousands separators (commas) live while typing,
 * preserving exact bidirectional cursor offset mapping without mutating the underlying raw state.
 */
class ThousandSeparatorVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val mapping = buildFormattedNumberMapping(raw)
        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val safe = offset.coerceIn(0, raw.length)
                return mapping.origToTrans[safe]
            }

            override fun transformedToOriginal(offset: Int): Int {
                val safe = offset.coerceIn(0, mapping.formatted.length)
                return mapping.transToOrig[safe]
            }
        }
        return TransformedText(AnnotatedString(mapping.formatted), offsetMapping)
    }
}
