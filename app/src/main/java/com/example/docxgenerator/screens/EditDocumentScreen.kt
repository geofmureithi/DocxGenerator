package com.example.docxgenerator.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.docxgenerator.screens.widgets.InlineTextFieldWithSuggestion
import com.example.docxgenerator.viewmodels.TextSuggestionViewModel
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditDocumentScreen(
    viewModel: TextSuggestionViewModel = koinViewModel(),
    onAddImage: () -> Unit,
    onGenerateDocument: (name:String?, content: String) -> Unit
) {

    val userText by viewModel.userText.collectAsStateWithLifecycle()
    val documentName by viewModel.documentName.collectAsStateWithLifecycle()
    val suggestionState by viewModel.suggestionState.collectAsStateWithLifecycle()
    val isAiEnabled by viewModel.isAiEnabled.collectAsStateWithLifecycle()
    var textFieldValue by remember { mutableStateOf(TextFieldValue(userText)) }
    var isErrorVisible by remember { mutableStateOf(false) }

    // Update textFieldValue when userText changes externally
    LaunchedEffect(userText) {
        if (textFieldValue.text != userText) {
            textFieldValue = TextFieldValue(
                text = userText,
                selection = androidx.compose.ui.text.TextRange(userText.length)
            )
        }
    }
    val currentSuggestion = when (val state = suggestionState) {
        is SuggestionState.Success -> state.suggestion
        else -> ""
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Docx Generator") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .padding(paddingValues)
                    .fillMaxSize()
                    .padding(horizontal = 20.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = "AI Suggestions",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.width(10.dp))
                    Checkbox(
                        checked = isAiEnabled,
                        onCheckedChange = { viewModel.toggleAi(it) }
                    )
                    //Spacer(Modifier.width(5.dp))
                    when (suggestionState) {
                        is SuggestionState.Error -> {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Suggestion Error",
                                tint = Color.Red,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable {
                                        isErrorVisible = true
                                    }
                            )
                        }

                        is SuggestionState.Success -> {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Suggestion Available",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        is SuggestionState.Loading -> {
                            CircularProgressIndicator(
                                modifier = Modifier
                                    .size(18.dp),
                                strokeWidth = 2.dp
                            )
                        }

                        else -> {}
                    }
                }
                OutlinedTextField(
                    value = documentName,
                    onValueChange = { value ->
                        viewModel.onDocumentNameChanged(value)
                    },
                    label = {
                        Text("Document Name")
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                InlineTextFieldWithSuggestion(
                    modifier = Modifier
                        .weight(1f),
                    textFieldValue = textFieldValue,
                    suggestion = if (isAiEnabled) currentSuggestion else "",
                    onValueChange = { newValue ->
                        textFieldValue = newValue
                        viewModel.onTextChanged(newValue.text)
                    },
                    onSuggestionAccepted = {
                        viewModel.applySuggestion(userText + currentSuggestion)
                    },
                    isLoading = isAiEnabled && suggestionState is SuggestionState.Loading
                )
                Button(
                    onClick = {
                        onAddImage()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp)
                ) {
                    Text(text = "Add Image")
                }

                Button(
                    onClick = {
                        onGenerateDocument(documentName, userText)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp)
                ) {
                    Text(text = "Generate Document")
                }

            }
            AnimatedVisibility(
                modifier = Modifier
                    .padding(paddingValues),
                visible = isErrorVisible && suggestionState is SuggestionState.Error
            ) {
                ErrorCard(
                    message = (suggestionState as? SuggestionState.Error)?.message
                        ?: "An unknown error occurred",
                    onDismiss = { isErrorVisible = false }
                )
            }
        }
    }
}

@Composable
fun ErrorCard(
    message: String,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .padding(20.dp)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.errorContainer
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = onDismiss) {
                    Text("Dismiss")
                }
            }
        }
    }
}