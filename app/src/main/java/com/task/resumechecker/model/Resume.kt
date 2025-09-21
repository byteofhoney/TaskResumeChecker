package com.task.resumechecker.model

data class Resume(
    val id: String,
    val fileName: String,
    val extractedText: String,
    val role: String,
    val fitPercent: Int,
    val matchedKeywords: List<String>,
    val shortlisted: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)
