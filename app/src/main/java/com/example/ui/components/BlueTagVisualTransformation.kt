package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import com.example.ui.theme.BlueHighlightBg
import com.example.ui.theme.RoyalBlueDeep

/**
 * Highlights every `{{field_key}}` dynamic token directly inside the editable Compose TextField
 * with a crisp blue block background and bold deep-blue text, keeping cursor offsets exact.
 */
class BlueTagVisualTransformation(
    private val highlightBg: Color = BlueHighlightBg,
    private val highlightFg: Color = RoyalBlueDeep
) : VisualTransformation {

    private val tagRegex = Regex("\\{\\{\\s*[a-zA-Z0-9_\\- ]+?\\s*\\}\\}")

    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val styled = buildAnnotatedString {
            append(raw)
            tagRegex.findAll(raw).forEach { match ->
                addStyle(
                    style = SpanStyle(
                        background = highlightBg,
                        color = highlightFg,
                        fontWeight = FontWeight.Bold,
                        textDecoration = TextDecoration.Underline
                    ),
                    start = match.range.first,
                    end = match.range.last + 1
                )
            }
        }
        return TransformedText(styled, OffsetMapping.Identity)
    }
}

/**
 * Builds an AnnotatedString for the live A4 letter preview, optionally highlighting merged
 * values in soft blue so users can verify dynamic fields before downloading/printing.
 */
fun buildMergedPreviewAnnotatedString(
    template: String,
    row: Map<String, String>,
    labelMap: Map<String, String>,
    highlightValues: Boolean,
    highlightBg: Color,
    highlightFg: Color,
    missingBg: Color,
    missingFg: Color
): AnnotatedString {
    val tagRegex = Regex("\\{\\{\\s*([a-zA-Z0-9_\\- ]+?)\\s*\\}\\}")
    return buildAnnotatedString {
        var cursor = 0
        tagRegex.findAll(template).forEach { match ->
            if (match.range.first > cursor) {
                append(template.substring(cursor, match.range.first))
            }
            val key = match.groupValues[1].trim().lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
            val value = row[key]?.trim()
            val startIdx = length
            if (!value.isNullOrEmpty()) {
                append(value)
                if (highlightValues) {
                    addStyle(
                        SpanStyle(
                            background = highlightBg,
                            color = highlightFg,
                            fontWeight = FontWeight.SemiBold
                        ),
                        startIdx,
                        length
                    )
                }
            } else {
                val label = labelMap[key] ?: key
                append("[$label]")
                addStyle(
                    SpanStyle(
                        background = missingBg,
                        color = missingFg,
                        fontWeight = FontWeight.SemiBold
                    ),
                    startIdx,
                    length
                )
            }
            cursor = match.range.last + 1
        }
        if (cursor < template.length) {
            append(template.substring(cursor))
        }
    }
}
