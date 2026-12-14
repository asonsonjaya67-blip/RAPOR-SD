package com.example.data.repository

import com.example.data.local.ClassConfigEntity
import org.json.JSONObject
import kotlin.math.roundToInt

object GradeCalculator {

    fun parseScoreMap(jsonString: String): Map<String, Int> {
        if (jsonString.isBlank()) return emptyMap()
        return try {
            val obj = JSONObject(jsonString)
            val result = linkedMapOf<String, Int>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val value = obj.optInt(key, -1)
                if (value in 0..100) {
                    result[key] = value
                }
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun encodeScoreMap(scores: Map<String, Int>): String {
        val obj = JSONObject()
        scores.forEach { (k, v) ->
            if (v in 0..100) {
                obj.put(k, v)
            }
        }
        return obj.toString()
    }

    fun computeFinalScore(
        tpScores: Map<String, Int>,
        salmScores: Map<String, Int>,
        sasScore: Int?,
        config: ClassConfigEntity
    ): Double? {
        val avgTp = if (tpScores.isNotEmpty()) tpScores.values.average() else null
        val avgSalm = if (salmScores.isNotEmpty()) salmScores.values.average() else null
        val sas = sasScore?.takeIf { it in 0..100 }?.toDouble()

        val raw = when (config.formulaMode) {
            ClassConfigEntity.FORMULA_SUMMATIVE_ONLY -> {
                var weightedSum = 0.0
                var weightTotal = 0
                if (avgSalm != null && config.weightSummativeScope > 0) {
                    weightedSum += avgSalm * config.weightSummativeScope
                    weightTotal += config.weightSummativeScope
                }
                if (sas != null && config.weightSummativeSemester > 0) {
                    weightedSum += sas * config.weightSummativeSemester
                    weightTotal += config.weightSummativeSemester
                }
                if (weightTotal == 0) {
                    listOfNotNull(avgSalm, sas).takeIf { it.isNotEmpty() }?.average()
                } else {
                    weightedSum / weightTotal
                }
            }

            ClassConfigEntity.FORMULA_AVERAGE_EQUAL -> {
                val parts = listOfNotNull(avgTp, avgSalm, sas)
                if (parts.isEmpty()) null else parts.average()
            }

            else -> {
                var weightedSum = 0.0
                var weightTotal = 0
                if (avgTp != null && config.weightFormative > 0) {
                    weightedSum += avgTp * config.weightFormative
                    weightTotal += config.weightFormative
                }
                if (avgSalm != null && config.weightSummativeScope > 0) {
                    weightedSum += avgSalm * config.weightSummativeScope
                    weightTotal += config.weightSummativeScope
                }
                if (sas != null && config.weightSummativeSemester > 0) {
                    weightedSum += sas * config.weightSummativeSemester
                    weightTotal += config.weightSummativeSemester
                }
                if (weightTotal == 0) {
                    listOfNotNull(avgTp, avgSalm, sas).takeIf { it.isNotEmpty() }?.average()
                } else {
                    weightedSum / weightTotal
                }
            }
        }
        return raw?.let { (it * 10.0).roundToInt() / 10.0 }
    }

    fun formatScore(score: Double?): String {
        if (score == null) return "-"
        val rounded = score.roundToInt()
        return if (kotlin.math.abs(score - rounded) < 0.05) {
            rounded.toString()
        } else {
            String.format(java.util.Locale("id", "ID"), "%.1f", score)
        }
    }

    fun predicateLabel(score: Double?, kktp: Int): String {
        if (score == null) return "Belum Dinilai"
        return when {
            score >= 90.0 -> "Sangat Baik (Tuntas)"
            score >= kktp.toDouble() -> "Baik (Tuntas)"
            score >= (kktp - 15).coerceAtLeast(50) -> "Cukup (Perlu Penguatan)"
            else -> "Perlu Bimbingan Khusus"
        }
    }
}
