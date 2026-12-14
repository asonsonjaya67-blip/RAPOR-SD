package com.example

import com.example.data.local.ClassConfigEntity
import com.example.data.local.LearningObjectiveEntity
import com.example.data.repository.DescriptionGenerationRequest
import com.example.data.repository.GradeCalculator
import com.example.data.repository.PlaceholderAiDescriptionRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RaporLogicTest {

    @Test
    fun weightedGradeCalculation_matchesSchoolWeights() {
        val config = ClassConfigEntity(
            schoolId = 1L,
            classLevel = 4,
            semester = 2,
            academicYear = "2025/2026",
            formulaMode = ClassConfigEntity.FORMULA_WEIGHTED_ALL,
            weightFormative = 30,
            weightSummativeScope = 35,
            weightSummativeSemester = 35
        )
        val result = GradeCalculator.computeFinalScore(
            tpScores = mapOf("TP 1" to 80, "TP 2" to 90), // avg = 85
            salmScores = mapOf("LM 1" to 80), // avg = 80
            sasScore = 90,
            config = config
        )
        // 85*0.30 + 80*0.35 + 90*0.35 = 25.5 + 28.0 + 31.5 = 85.0
        assertEquals(85.0, result!!, 0.01)
    }

    @Test
    fun summativeOnlyCalculation_usesOnlySummativeScores() {
        val config = ClassConfigEntity(
            schoolId = 1L,
            classLevel = 4,
            semester = 2,
            academicYear = "2025/2026",
            formulaMode = ClassConfigEntity.FORMULA_SUMMATIVE_ONLY,
            weightFormative = 0,
            weightSummativeScope = 40,
            weightSummativeSemester = 60
        )
        val result = GradeCalculator.computeFinalScore(
            tpScores = mapOf("TP 1" to 60),
            salmScores = mapOf("LM 1" to 80),
            sasScore = 90,
            config = config
        )
        // (80*40 + 90*60) / 100 = 86.0
        assertEquals(86.0, result!!, 0.01)
    }

    @Test
    fun placeholderDescription_synthesizesMasteredAndImprovementTps() = runTest {
        val repo = PlaceholderAiDescriptionRepository()
        val res = repo.generateCompetencyDescription(
            DescriptionGenerationRequest(
                studentName = "Budi Santoso",
                subjectName = "Matematika",
                classLevel = 4,
                fase = "B",
                semester = 2,
                finalScore = 82.0,
                kktpThreshold = 75,
                objectives = listOf(
                    LearningObjectiveEntity(
                        schoolId = 1L,
                        subjectId = 1L,
                        classLevel = 4,
                        fase = "B",
                        semester = 2,
                        academicYear = "2025/2026",
                        tpNumber = "TP 1",
                        tpText = "Menghitung luas bangun datar dengan tepat"
                    ),
                    LearningObjectiveEntity(
                        schoolId = 1L,
                        subjectId = 1L,
                        classLevel = 4,
                        fase = "B",
                        semester = 2,
                        academicYear = "2025/2026",
                        tpNumber = "TP 2",
                        tpText = "Menyelesaikan soal cerita pecahan sederhana"
                    )
                ),
                tpScores = mapOf("TP 1" to 88, "TP 2" to 68)
            )
        )
        assertTrue(res.isPlaceholderMode)
        assertTrue(res.text.contains("Budi Santoso"))
        assertTrue(res.text.contains("menghitung luas bangun datar"))
        assertTrue(res.text.contains("menyelesaikan soal cerita pecahan sederhana"))
    }
}
