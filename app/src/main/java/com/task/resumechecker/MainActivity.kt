package com.task.resumechecker

import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.task.resumechecker.data.ResumeRepository
import com.task.resumechecker.model.Resume
import com.task.resumechecker.ui.AdminListScreen
import com.task.resumechecker.ui.ResultScreen
import com.task.resumechecker.ui.UploadScreen
import com.task.resumechecker.ui.theme.ResumeCheckerTheme
import com.task.resumechecker.utils.Analyzer
import com.task.resumechecker.utils.TextExtractor
import kotlinx.coroutines.launch
import java.util.UUID

class MainActivity : ComponentActivity() {
    private lateinit var repository: ResumeRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repository = ResumeRepository(applicationContext)

        setContent {
            ResumeCheckerTheme {
                val scope = rememberCoroutineScope()
                val context = LocalContext.current

                var screen by remember { mutableStateOf("upload") }
                var draft by remember { mutableStateOf<Resume?>(null) }
                var resumes by remember { mutableStateOf(listOf<Resume>()) }
                var loading by remember { mutableStateOf(false) }

                when (screen) {
                    "upload" -> UploadScreen(onFilePicked = { uri: Uri ->
                        scope.launch {
                            loading = true

                            // Debug: Check URI and file info
                            Log.d("MainActivity", "File URI: $uri")
                            val fileName = getFileNameFromUri(context, uri) ?: "resume"
                            Log.d("MainActivity", "File name: $fileName")

                            // Extract text with debug logging
                            val text = TextExtractor.extractTextFromUri(context, uri)
                            Log.d("MainActivity", "Extracted text length: ${text.length}")
                            Log.d("MainActivity", "Extracted text preview: ${text.take(200)}")
                            Log.d("MainActivity", "Full extracted text: $text")

                            // Check analyzer setup
                            val defaultRole = Analyzer.roles.keys.first()
                            Log.d("MainActivity", "Default role: $defaultRole")
                            Log.d("MainActivity", "Role keywords: ${Analyzer.roles[defaultRole]}")

                            // Analyze with debug logging
                            val (fit, matched) = Analyzer.analyze(text, Analyzer.roles[defaultRole]!!)
                            Log.d("MainActivity", "Analysis result - fit: $fit%, matched keywords: $matched")

                            draft = Resume(
                                id = UUID.randomUUID().toString(),
                                fileName = fileName,
                                extractedText = text,
                                role = defaultRole,
                                fitPercent = fit,
                                matchedKeywords = matched
                            )
                            loading = false
                            screen = "result"
                        }
                    }, onOpenList = {
                        scope.launch {
                            resumes = repository.loadAll()
                            screen = "list"
                        }
                    })

                    "result" -> draft?.let { r ->
                        ResultScreen(resumeDraft = r, onRoleChange = { newRole ->
                            scope.launch {
                                Log.d("MainActivity", "Changing role to: $newRole")
                                Log.d("MainActivity", "New role keywords: ${Analyzer.roles[newRole]}")

                                val (fit, matched) = Analyzer.analyze(r.extractedText, Analyzer.roles[newRole]!!)
                                Log.d("MainActivity", "New analysis result - fit: $fit%, matched: $matched")

                                draft = r.copy(role = newRole, fitPercent = fit, matchedKeywords = matched)
                            }
                        }, onSave = {
                            scope.launch {
                                draft?.let { repository.saveResume(it) }
                                resumes = repository.loadAll()
                                screen = "list"
                            }
                        }, onBack = {
                            screen = "upload"
                        })
                    } ?: run { screen = "upload" }

                    "list" -> AdminListScreen(resumes = resumes, onOpen = { r ->
                        draft = r
                        screen = "result"
                    }, onBack = {
                        screen = "upload"
                    }, onToggleShortlist = { id ->
                        scope.launch {
                            repository.toggleShortlist(id)
                            resumes = repository.loadAll()
                        }
                    })
                }
            }
        }
    }

    private fun getFileNameFromUri(context: android.content.Context, uri: Uri): String? {
        val cursor = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        return cursor?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }
    }
}