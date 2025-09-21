package com.task.resumechecker.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.task.resumechecker.model.Resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class ResumeRepository(private val context: Context) {
    private val storageFileName = "resumes.json"
    private val gson = Gson()

    private suspend fun readAll(): MutableList<Resume> = withContext(Dispatchers.IO) {
        try {
            val file = File(context.filesDir, storageFileName)
            if (!file.exists()) return@withContext mutableListOf()
            val text = file.readText()
            if (text.isBlank()) return@withContext mutableListOf()
            val type = object : TypeToken<MutableList<Resume>>() {}.type
            gson.fromJson<MutableList<Resume>>(text, type) ?: mutableListOf()
        } catch (e: Exception) {
            e.printStackTrace()
            mutableListOf()
        }
    }

    private suspend fun writeAll(list: List<Resume>) = withContext(Dispatchers.IO) {
        try {
            val file = File(context.filesDir, storageFileName)
            file.writeText(gson.toJson(list))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun loadAll(): List<Resume> = readAll()

    suspend fun saveResume(resume: Resume) {
        val list = readAll()
        val idx = list.indexOfFirst { it.id == resume.id }
        if (idx >= 0) list[idx] = resume else list.add(resume)
        writeAll(list)
    }

    suspend fun toggleShortlist(id: String) {
        val list = readAll()
        val idx = list.indexOfFirst { it.id == id }
        if (idx >= 0) {
            val r = list[idx]
            list[idx] = r.copy(shortlisted = !r.shortlisted)
            writeAll(list)
        }
    }
}


