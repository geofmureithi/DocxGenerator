package com.example.docxgenerator.screens.widgets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.withStyle

@Composable
fun InlineTextFieldWithSuggestion(
    modifier: Modifier = Modifier,
    textFieldValue: TextFieldValue,
    suggestion: String,
    onValueChange: (TextFieldValue) -> Unit,
    onSuggestionAccepted: () -> Unit,
    isLoading: Boolean
) {
    val suggestionColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
    val textColor = MaterialTheme.colorScheme.onSurface
    // Custom offset mapping to handle the suggestion text
    val offsetMapping = remember(textFieldValue.text.length, suggestion) {
        object : androidx.compose.ui.text.input.OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                return offset
            }
            override fun transformedToOriginal(offset: Int): Int {
                // Map any offset in the suggestion back to the end of the original text
                return offset.coerceAtMost(textFieldValue.text.length)
            }
        }
    }
    Box(
        modifier = modifier
    ) {
        OutlinedTextField(
            value = textFieldValue,
            onValueChange = onValueChange,
            label = { Text("Document content") },
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(),
            textStyle = LocalTextStyle.current.copy(color = textColor),
            visualTransformation = { text ->
                val annotatedString = buildAnnotatedString {
                    // Add the user's text
                    withStyle(SpanStyle(color = textColor)) {
                        append(text.text)
                    }
                    // Add the suggestion with lighter color
                    if (suggestion.isNotEmpty() && !isLoading) {
                        withStyle(SpanStyle(color = suggestionColor)) {
                            append(suggestion)
                        }
                    }
                }
                androidx.compose.ui.text.input.TransformedText(
                    annotatedString,
                    offsetMapping
                )
            }
        )
        // Clickable overlay to detect taps and accept suggestion
        if (suggestion.isNotEmpty() && !isLoading) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        onSuggestionAccepted()
                    }
            )
        }
    }
}