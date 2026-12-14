package com.example.util

object PhaseHelper {
    fun faseForClass(classLevel: Int): String = when (classLevel) {
        1, 2 -> "A"
        3, 4 -> "B"
        5, 6 -> "C"
        else -> "B"
    }

    fun semesterLabel(semester: Int): String = if (semester == 1) "Ganjil (1)" else "Genap (2)"

    fun defaultAcademicYears(): List<String> = listOf(
        "2024/2025",
        "2025/2026",
        "2026/2027",
        "2027/2028"
    )
}
