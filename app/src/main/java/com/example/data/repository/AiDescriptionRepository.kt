package com.example.data.repository

import com.example.data.local.LearningObjectiveEntity

data class DescriptionGenerationRequest(
    val studentName: String,
    val subjectName: String,
    val classLevel: Int,
    val fase: String,
    val semester: Int,
    val finalScore: Double?,
    val kktpThreshold: Int,
    val objectives: List<LearningObjectiveEntity>,
    val tpScores: Map<String, Int>
)

data class AiDescriptionResult(
    val text: String,
    val isPlaceholderMode: Boolean,
    val noticeMessage: String
)

/**
 * Abstraction for competency description generation.
 * Routes all generative description calls through a single interface so it can be
 * connected to Firebase AI Logic (Gemini) when Firebase is enabled.
 */
interface AiDescriptionRepository {
    suspend fun generateCompetencyDescription(request: DescriptionGenerationRequest): AiDescriptionResult
}

/**
 * Placeholder implementation used when Firebase AI Logic is not enabled.
 * Synthesizes a clearly labeled sample Indonesian competency description from the student's
 * mastered TPs and TPs needing improvement so teachers can review and edit manually.
 */
class PlaceholderAiDescriptionRepository : AiDescriptionRepository {
    override suspend fun generateCompetencyDescription(
        request: DescriptionGenerationRequest
    ): AiDescriptionResult {
        val firstName = request.studentName.trim().ifEmpty { "Ananda" }
        val masteredTps = mutableListOf<String>()
        val needsImprovementTps = mutableListOf<String>()

        request.objectives.forEach { obj ->
            val score = request.tpScores[obj.tpNumber]
            val summaryText = cleanTpClause(obj.tpText.ifBlank { obj.atpText })
            if (summaryText.isNotBlank()) {
                if (score != null && score >= request.kktpThreshold) {
                    masteredTps.add(summaryText)
                } else if (score != null && score < request.kktpThreshold) {
                    needsImprovementTps.add(summaryText)
                }
            }
        }

        val score = request.finalScore
        val opening = when {
            masteredTps.isNotEmpty() -> {
                val joined = masteredTps.take(2).joinToString(" serta ")
                val qualifier = if ((score ?: 80.0) >= 88.0) "sangat baik" else "baik"
                "$firstName menunjukkan penguasaan yang $qualifier dalam $joined."
            }
            score != null && score >= request.kktpThreshold -> {
                "$firstName menunjukkan pemahaman yang baik pada capaian pembelajaran ${request.subjectName} di Fase ${request.fase} dengan sikap belajar yang berkesadaran dan antusias."
            }
            score != null -> {
                "$firstName mulai memahami konsep dasar pada mata pelajaran ${request.subjectName} di Fase ${request.fase} melalui kegiatan pembelajaran bermakna."
            }
            else -> {
                "$firstName aktif mengikuti pembelajaran ${request.subjectName} di Kelas ${request.classLevel} Semester ${request.semester}."
            }
        }

        val closing = when {
            needsImprovementTps.isNotEmpty() -> {
                val joined = needsImprovementTps.take(2).joinToString(" dan ")
                " Perlu pendampingan dan latihan berkelanjutan dalam $joined."
            }
            score != null && score < request.kktpThreshold -> {
                " Perlu bimbingan dan latihan terbimbing secara konsisten untuk memperkuat ketercapaian tujuan pembelajaran."
            }
            else -> {
                " Pertahankan ketelitian, rasa ingin tahu, dan kemandirian dalam menyelesaikan tugas pembelajaran."
            }
        }

        return AiDescriptionResult(
            text = "$opening$closing".trim(),
            isPlaceholderMode = true,
            noticeMessage = "Contoh Otomatis (Mode Lokal): Pembuatan deskripsi cerdas berbasis Gemini memerlukan aktivasi Firebase AI Logic. Anda dapat menyunting teks ini secara manual sebelum rapor diterbitkan."
        )
    }

    private fun cleanTpClause(raw: String): String {
        val trimmed = raw.trim().trimEnd('.')
        if (trimmed.isEmpty()) return ""
        return trimmed.replaceFirstChar { it.lowercase() }
    }
}
