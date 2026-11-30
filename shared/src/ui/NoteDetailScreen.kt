package org.example.reflexarchkmp.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteDetailScreen(
    state: NoteDetailUiState,
    onUpdateTitle: (String) -> Unit,
    onUpdateBody: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (state.isNewNote) "New Note" else "Edit Note") },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text("Back")
                    }
                },
                actions = {
                    if (!state.isNewNote) {
                        TextButton(onClick = onDelete) {
                            Text("Delete", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    TextButton(onClick = onSave) {
                        Text("Save")
                    }
                },
            )
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
        ) {
            if (state.errorMessage != null) {
                Text(
                    text = state.errorMessage,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }

            OutlinedTextField(
                value = state.title,
                onValueChange = onUpdateTitle,
                label = { Text("Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = state.body,
                onValueChange = onUpdateBody,
                label = { Text("Body") },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
        }
    }
}

@Preview
@Composable
fun NoteDetailScreenNewPreview() {
    NoteDetailScreen(
        state = NoteDetailUiState(
            noteId = null,
            title = "",
            body = "",
            isNewNote = true,
        ),
        onUpdateTitle = {},
        onUpdateBody = {},
        onSave = {},
        onDelete = {},
        onBack = {},
    )
}

@Preview
@Composable
fun NoteDetailScreenEditPreview() {
    NoteDetailScreen(
        state = NoteDetailUiState(
            noteId = "note-1",
            title = "My Note",
            body = "Some body text here.",
            hasUnsavedChanges = false,
            isNewNote = false,
            errorMessage = null,
        ),
        onUpdateTitle = {},
        onUpdateBody = {},
        onSave = {},
        onDelete = {},
        onBack = {},
    )
}

@Preview
@Composable
fun NoteDetailScreenErrorPreview() {
    NoteDetailScreen(
        state = NoteDetailUiState(
            isNewNote = true,
            errorMessage = "Cannot save an empty note.",
        ),
        onUpdateTitle = {},
        onUpdateBody = {},
        onSave = {},
        onDelete = {},
        onBack = {},
    )
}
