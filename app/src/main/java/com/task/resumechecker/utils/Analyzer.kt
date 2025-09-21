package com.task.resumechecker.utils

import kotlin.math.roundToInt

object Analyzer {
    val roles: Map<String, List<String>> = mapOf(
        "Android Intern" to listOf("kotlin", "android", "firebase", "recyclerview", "jetpack", "compose","git"),
        "Backend Intern" to listOf("java", "kotlin", "spring", "hibernate", "sql", "rest","git"),
        "Data Intern" to listOf("python", "pandas", "numpy", "sql", "ml", "tensorflow")
    )

    // Returns Pair
    fun analyze(resumeText: String, roleKeywords: List<String>): Pair<Int, List<String>> {
        val words = resumeText
            .lowercase()
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }

        val resumeSet = words.toSet()
        val matched = roleKeywords.map { it.lowercase() }.filter { it in resumeSet }

        val keywordScore = if (roleKeywords.isEmpty()) 0.0 else matched.size.toDouble() / roleKeywords.size.toDouble()
        val lengthBonus = (words.size / 500.0).coerceAtMost(0.2)
        val fit = (keywordScore * 0.8 + lengthBonus) * 100.0
        return fit.roundToInt() to matched
    }
}


