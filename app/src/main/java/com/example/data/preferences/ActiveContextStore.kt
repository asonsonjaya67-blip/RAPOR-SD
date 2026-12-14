package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.activeContextDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "rapor_active_context"
)

data class ActiveAcademicContext(
    val schoolId: Long = 0L,
    val classLevel: Int = 4,
    val semester: Int = 2,
    val academicYear: String = "2025/2026"
)

class ActiveContextStore(private val context: Context) {
    private val keySchoolId = longPreferencesKey("active_school_id")
    private val keyClassLevel = intPreferencesKey("active_class_level")
    private val keySemester = intPreferencesKey("active_semester")
    private val keyAcademicYear = stringPreferencesKey("active_academic_year")

    val contextFlow: Flow<ActiveAcademicContext> = context.activeContextDataStore.data.map { prefs ->
        ActiveAcademicContext(
            schoolId = prefs[keySchoolId] ?: 0L,
            classLevel = (prefs[keyClassLevel] ?: 4).coerceIn(1, 6),
            semester = (prefs[keySemester] ?: 2).coerceIn(1, 2),
            academicYear = prefs[keyAcademicYear] ?: "2025/2026"
        )
    }

    suspend fun setSchoolId(schoolId: Long) {
        context.activeContextDataStore.edit { it[keySchoolId] = schoolId }
    }

    suspend fun setClassLevel(classLevel: Int) {
        context.activeContextDataStore.edit { it[keyClassLevel] = classLevel.coerceIn(1, 6) }
    }

    suspend fun setSemester(semester: Int) {
        context.activeContextDataStore.edit { it[keySemester] = semester.coerceIn(1, 2) }
    }

    suspend fun setAcademicYear(year: String) {
        context.activeContextDataStore.edit { it[keyAcademicYear] = year.trim().ifEmpty { "2025/2026" } }
    }
}
