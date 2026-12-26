package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.util.RichTextParser

@Composable
fun RichTextEditor(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    placeholderText: String = stringResource(R.string.whats_on_your_mind)
) {
    var isPreviewMode by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(12.dp)
            )
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
    ) {
        // Formatting Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
                )
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Bold button
            IconButton(
                onClick = {
                    val selection = value.selection
                    val text = value.text
                    val newText: String
                    val newCursor: Int

                    if (selection.collapsed) {
                        // Insert placeholder bold markers
                        val insert = "**عريض**"
                        newText = text.substring(0, selection.start) + insert + text.substring(selection.end)
                        newCursor = selection.start + 2 + 4 // inside the markers
                    } else {
                        // Wrap selected text
                        val selectedContent = text.substring(selection.start, selection.end)
                        val wrapped = "**$selectedContent**"
                        newText = text.substring(0, selection.start) + wrapped + text.substring(selection.end)
                        newCursor = selection.start + wrapped.length
                    }
                    onValueChange(TextFieldValue(newText, TextRange(newCursor)))
                },
                modifier = Modifier
                    .size(44.dp)
                    .testTag("format_bold_button")
            ) {
                Icon(
                    imageVector = Icons.Default.FormatBold,
                    contentDescription = stringResource(R.string.format_bold),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Italic button
            IconButton(
                onClick = {
                    val selection = value.selection
                    val text = value.text
                    val newText: String
                    val newCursor: Int

                    if (selection.collapsed) {
                        val insert = "*مائل*"
                        newText = text.substring(0, selection.start) + insert + text.substring(selection.end)
                        newCursor = selection.start + 1 + 4
                    } else {
                        val selectedContent = text.substring(selection.start, selection.end)
                        val wrapped = "*$selectedContent*"
                        newText = text.substring(0, selection.start) + wrapped + text.substring(selection.end)
                        newCursor = selection.start + wrapped.length
                    }
                    onValueChange(TextFieldValue(newText, TextRange(newCursor)))
                },
                modifier = Modifier
                    .size(44.dp)
                    .testTag("format_italic_button")
            ) {
                Icon(
                    imageVector = Icons.Default.FormatItalic,
                    contentDescription = stringResource(R.string.format_italic),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Bullet List button
            IconButton(
                onClick = {
                    val selection = value.selection
                    val text = value.text
                    val insert = if (selection.start == 0 || text.getOrNull(selection.start - 1) == '\n') "• " else "\n• "
                    val newText = text.substring(0, selection.start) + insert + text.substring(selection.end)
                    val newCursor = selection.start + insert.length
                    onValueChange(TextFieldValue(newText, TextRange(newCursor)))
                },
                modifier = Modifier
                    .size(44.dp)
                    .testTag("format_bullet_button")
            ) {
                Icon(
                    imageVector = Icons.Default.FormatListBulleted,
                    contentDescription = stringResource(R.string.format_bullet),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            // Preview Toggle
            IconButton(
                onClick = { isPreviewMode = !isPreviewMode },
                modifier = Modifier
                    .size(44.dp)
                    .testTag("toggle_preview_button")
            ) {
                Icon(
                    imageVector = if (isPreviewMode) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = "معاينة التنسيق",
                    tint = if (isPreviewMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Editor or Preview Body
        if (isPreviewMode) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 140.dp)
                    .padding(14.dp)
            ) {
                if (value.text.isBlank()) {
                    Text(
                        text = "معاينة المنشور ستظهر هنا…",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        fontSize = 15.sp
                    )
                } else {
                    val annotated = RichTextParser.parseRichText(
                        text = value.text,
                        hashtagColor = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = annotated,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        } else {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                placeholder = {
                    Text(
                        text = placeholderText,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        fontSize = 15.sp
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 140.dp)
                    .testTag("post_content_input")
                    .testTag("post_input_field")
                    .testTag("new_post_text_field"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    disabledBorderColor = Color.Transparent
                )
            )
        }
    }
}
