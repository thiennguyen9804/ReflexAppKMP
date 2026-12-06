package org.example.reflexarchkmp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import okio.Path.Companion.toPath
import org.example.reflexarchkmp.core.repository.Clock
import org.example.reflexarchkmp.persistence.JsonFileNoteRepository

class MainActivity : ComponentActivity() {
    private val noteRepository by lazy {
        JsonFileNoteRepository(
            directory = filesDir.absolutePath.toPath(),
            clock = object : Clock {
                override fun now(): Long = System.currentTimeMillis()
            },
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            var backAction by remember { mutableStateOf<(() -> Unit)?>(null) }

            BackHandler(enabled = backAction != null) {
                backAction?.invoke()
            }

            App(
                onRegisterBackHandler = { backAction = it },
                repository = noteRepository,
            )
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
