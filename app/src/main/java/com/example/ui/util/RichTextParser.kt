package com.example.ui.util

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import java.util.regex.Pattern

object RichTextParser {

    private val HASHTAG_PATTERN: Pattern = Pattern.compile("#([\\p{L}0-9_]+)")
    private val BOLD_PATTERN: Pattern = Pattern.compile("\\*\\*(.*?)\\*\\*")
    private val ITALIC_PATTERN: Pattern = Pattern.compile("(?<!\\*)\\*(?!\\*)(.*?)(?<!\\*)\\*(?!\\*)")

    /**
     * Extracts a list of clean hashtag names without the leading '#' symbol.
     */
    fun extractHashtags(text: String): List<String> {
        val matcher = HASHTAG_PATTERN.matcher(text)
        val tags = mutableListOf<String>()
        while (matcher.find()) {
            val tag = matcher.group(1)
            if (!tag.isNullOrBlank() && !tags.contains(tag)) {
                tags.add(tag)
            }
        }
        return tags
    }

    /**
     * Builds an AnnotatedString parsing Bold (**text**), Italic (*text*),
     * Bullets, and Hashtags (#tag) with clickable tag annotations.
     */
    fun parseRichText(
        text: String,
        hashtagColor: Color
    ): AnnotatedString {
        if (text.isEmpty()) return buildAnnotatedString { }

        // Step 1: Pre-process bullet formatting for newlines starting with "- "
        val normalizedText = text.lines().joinToString("\n") { line ->
            if (line.trimStart().startsWith("- ")) {
                "• " + line.trimStart().removePrefix("- ")
            } else {
                line
            }
        }

        // We can parse segments step-by-step
        return buildAnnotatedString {
            // Tokenize by lines or process patterns
            // Let's do regex-driven markup parsing
            val length = normalizedText.length
            var currentIndex = 0

            // Helper regex matching either bold, italic, or hashtag
            val tokenPattern = Pattern.compile("(\\*\\*([^*]+)\\*\\*)|((?<!\\*)\\*([^*]+)\\*(?!\\*))|(#([\\p{L}0-9_]+))")
            val matcher = tokenPattern.matcher(normalizedText)

            while (matcher.find()) {
                val start = matcher.start()
                val end = matcher.end()

                // Append any plain text before match
                if (start > currentIndex) {
                    append(normalizedText.substring(currentIndex, start))
                }

                when {
                    // Bold: group 2 contains inner text
                    matcher.group(2) != null -> {
                        val inner = matcher.group(2) ?: ""
                        val boldStart = this.length
                        append(inner)
                        addStyle(
                            SpanStyle(fontWeight = FontWeight.Bold),
                            boldStart,
                            this.length
                        )
                    }
                    // Italic: group 4 contains inner text
                    matcher.group(4) != null -> {
                        val inner = matcher.group(4) ?: ""
                        val italicStart = this.length
                        append(inner)
                        addStyle(
                            SpanStyle(fontStyle = FontStyle.Italic),
                            italicStart,
                            this.length
                        )
                    }
                    // Hashtag: group 6 contains the tag name
                    matcher.group(6) != null -> {
                        val fullTag = matcher.group(5) ?: ""
                        val tagName = matcher.group(6) ?: ""
                        val tagStart = this.length
                        append(fullTag)
                        // Add hashtag styling
                        addStyle(
                            SpanStyle(
                                color = hashtagColor,
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = TextDecoration.Underline
                            ),
                            tagStart,
                            this.length
                        )
                        // Add tag annotation for click handling
                        addStringAnnotation(
                            tag = "HASHTAG",
                            annotation = tagName,
                            start = tagStart,
                            end = this.length
                        )
                    }
                }

                currentIndex = end
            }

            // Append remaining text
            if (currentIndex < length) {
                append(normalizedText.substring(currentIndex, length))
            }
        }
    }
}
