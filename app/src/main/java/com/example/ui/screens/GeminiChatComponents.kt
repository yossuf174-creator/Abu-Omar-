package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max

private sealed interface MessageBlock {
    data class TextBlock(val text: String) : MessageBlock
    data class FormulaBlock(val code: String) : MessageBlock
}

private fun parseMessageBlocks(raw: String): List<MessageBlock> {
    val blocks = mutableListOf<MessageBlock>()
    val regex = Regex("```(?:[a-zA-Z0-9_-]+)?\\s*([\\s\\S]*?)```")
    var lastIndex = 0
    for (match in regex.findAll(raw)) {
        if (match.range.first > lastIndex) {
            val prose = raw.substring(lastIndex, match.range.first).trim('\n')
            if (prose.isNotBlank()) {
                blocks.add(MessageBlock.TextBlock(prose))
            }
        }
        val code = match.groupValues[1].trim()
        if (code.isNotBlank()) {
            blocks.add(MessageBlock.FormulaBlock(code))
        }
        lastIndex = match.range.last + 1
    }
    if (lastIndex < raw.length) {
        val tail = raw.substring(lastIndex).trim('\n')
        if (tail.isNotBlank()) {
            blocks.add(MessageBlock.TextBlock(tail))
        }
    }
    return if (blocks.isEmpty()) listOf(MessageBlock.TextBlock(raw)) else blocks
}

private fun buildInlineFormattedText(
    text: String,
    inlineCodeBg: Color,
    inlineCodeColor: Color
): AnnotatedString = buildAnnotatedString {
    val tokenRegex = Regex("(\\*\\*[^*]+\\*\\*|`[^`]+`)")
    var cursor = 0
    for (match in tokenRegex.findAll(text)) {
        if (match.range.first > cursor) {
            append(text.substring(cursor, match.range.first))
        }
        val token = match.value
        when {
            token.startsWith("**") && token.endsWith("**") && token.length > 4 -> {
                val inner = token.substring(2, token.length - 2)
                val start = length
                append(inner)
                addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, length)
            }
            token.startsWith("`") && token.endsWith("`") && token.length > 2 -> {
                val inner = token.substring(1, token.length - 1)
                val start = length
                append(" $inner ")
                addStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        background = inlineCodeBg,
                        color = inlineCodeColor,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    ),
                    start,
                    length
                )
            }
            else -> append(token)
        }
        cursor = match.range.last + 1
    }
    if (cursor < text.length) {
        append(text.substring(cursor))
    }
}

/**
 * Renders Arabic engineering prose cleanly with bold headings, inline math/code badges,
 * and LTR-aligned monospace formula blocks for electrical equations.
 */
@Composable
fun FormattedTechnicalText(
    text: String,
    textColor: Color,
    isUserBubble: Boolean,
    modifier: Modifier = Modifier
) {
    val blocks = remember(text) { parseMessageBlocks(text) }
    val inlineCodeBg = if (isUserBubble) {
        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f)
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
    }
    val inlineCodeColor = if (isUserBubble) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.primary
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        blocks.forEach { block ->
            when (block) {
                is MessageBlock.TextBlock -> {
                    val annotated = remember(block.text, inlineCodeBg, inlineCodeColor) {
                        buildInlineFormattedText(block.text, inlineCodeBg, inlineCodeColor)
                    }
                    SelectionContainer {
                        Text(
                            text = annotated,
                            style = MaterialTheme.typography.bodyMedium,
                            color = textColor,
                            lineHeight = 22.sp
                        )
                    }
                }
                is MessageBlock.FormulaBlock -> {
                    Surface(
                        color = if (isUserBubble) {
                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.15f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        shape = RoundedCornerShape(10.dp),
                        tonalElevation = if (isUserBubble) 0.dp else 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            SelectionContainer {
                                Text(
                                    text = block.code,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isUserBubble) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    lineHeight = 20.sp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Animated 3-dot pulsing indicator shown while Gemini processes before emitting the first chunk.
 */
@Composable
fun GeminiTypingIndicator(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "gemini_typing")
    val dot1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 550, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot1"
    )
    val dot2 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 550, delayMillis = 180, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot2"
    )
    val dot3 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 550, delayMillis = 360, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot3"
    )

    Row(
        modifier = modifier.padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(dot1, dot2, dot3).forEach { alpha ->
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .alpha(alpha)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
        Text(
            text = "جاري التحليل وحساب المعادلات…",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp)
        )
    }
}

/**
 * Decodes a user-selected image URI safely downscaled to keep inline multimodal payloads compact.
 */
fun decodeScaledBitmap(context: Context, uri: Uri, maxDimensionPx: Int = 1024): Bitmap? {
    return try {
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
        }
        val origMax = max(boundsOptions.outWidth, boundsOptions.outHeight)
        var sampleSize = 1
        while (origMax / sampleSize > maxDimensionPx) {
            sampleSize *= 2
        }
        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        }
    } catch (_: Exception) {
        null
    }
}
