package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RaporDao {
    // Schools
    @Query("SELECT * FROM schools ORDER BY id ASC")
    fun observeSchools(): Flow<List<SchoolEntity>>

    @Query("SELECT * FROM schools WHERE id = :schoolId LIMIT 1")
    fun observeSchoolById(schoolId: Long): Flow<SchoolEntity?>

    @Query("SELECT * FROM schools ORDER BY id ASC")
    suspend fun getSchoolsOnce(): List<SchoolEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchool(school: SchoolEntity): Long

    @Update
    suspend fun updateSchool(school: SchoolEntity)

    @Delete
    suspend fun deleteSchool(school: SchoolEntity)

    // Class Configs
    @Query(
        "SELECT * FROM class_configs WHERE schoolId = :schoolId AND classLevel = :classLevel " +
            "AND semester = :semester AND academicYear = :academicYear LIMIT 1"
    )
    fun observeClassConfig(
        schoolId: Long,
        classLevel: Int,
        semester: Int,
        academicYear: String
    ): Flow<ClassConfigEntity?>

    @Query(
        "SELECT * FROM class_configs WHERE schoolId = :schoolId AND classLevel = :classLevel " +
            "AND semester = :semester AND academicYear = :academicYear LIMIT 1"
    )
    suspend fun getClassConfigOnce(
        schoolId: Long,
        classLevel: Int,
        semester: Int,
        academicYear: String
    ): ClassConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClassConfig(config: ClassConfigEntity): Long

    @Update
    suspend fun updateClassConfig(config: ClassConfigEntity)

    // Students
    @Query(
        "SELECT * FROM students WHERE schoolId = :schoolId AND classLevel = :classLevel " +
            "AND academicYear = :academicYear ORDER BY nomorUrut ASC, namaLengkap ASC"
    )
    fun observeStudents(
        schoolId: Long,
        classLevel: Int,
        academicYear: String
    ): Flow<List<StudentEntity>>

    @Query(
        "SELECT * FROM students WHERE schoolId = :schoolId AND classLevel = :classLevel " +
            "AND academicYear = :academicYear ORDER BY nomorUrut ASC, namaLengkap ASC"
    )
    suspend fun getStudentsOnce(
        schoolId: Long,
        classLevel: Int,
        academicYear: String
    ): List<StudentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudent(student: StudentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudents(students: List<StudentEntity>)

    @Update
    suspend fun updateStudent(student: StudentEntity)

    @Delete
    suspend fun deleteStudent(student: StudentEntity)

    // Subjects
    @Query(
        "SELECT * FROM subjects WHERE schoolId = :schoolId AND classLevel = :classLevel " +
            "ORDER BY urutan ASC, id ASC"
    )
    fun observeSubjects(schoolId: Long, classLevel: Int): Flow<List<SubjectEntity>>

    @Query(
        "SELECT * FROM subjects WHERE schoolId = :schoolId AND classLevel = :classLevel " +
            "ORDER BY urutan ASC, id ASC"
    )
    suspend fun getSubjectsOnce(schoolId: Long, classLevel: Int): List<SubjectEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubject(subject: SubjectEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubjects(subjects: List<SubjectEntity>)

    @Update
    suspend fun updateSubject(subject: SubjectEntity)

    @Update
    suspend fun updateSubjects(subjects: List<SubjectEntity>)

    @Delete
    suspend fun deleteSubject(subject: SubjectEntity)

    // Learning Objectives (CP, TP, ATP)
    @Query(
        "SELECT * FROM learning_objectives WHERE schoolId = :schoolId AND classLevel = :classLevel " +
            "AND semester = :semester AND academicYear = :academicYear ORDER BY subjectId ASC, urutan ASC, id ASC"
    )
    fun observeLearningObjectives(
        schoolId: Long,
        classLevel: Int,
        semester: Int,
        academicYear: String
    ): Flow<List<LearningObjectiveEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLearningObjective(objective: LearningObjectiveEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLearningObjectives(objectives: List<LearningObjectiveEntity>)

    @Update
    suspend fun updateLearningObjective(objective: LearningObjectiveEntity)

    @Delete
    suspend fun deleteLearningObjective(objective: LearningObjectiveEntity)

    // Student Grades
    @Query(
        "SELECT * FROM student_grades WHERE schoolId = :schoolId AND classLevel = :classLevel " +
            "AND semester = :semester AND academicYear = :academicYear"
    )
    fun observeGrades(
        schoolId: Long,
        classLevel: Int,
        semester: Int,
        academicYear: String
    ): Flow<List<StudentGradeEntity>>

    @Query(
        "SELECT * FROM student_grades WHERE schoolId = :schoolId AND studentId = :studentId " +
            "AND subjectId = :subjectId AND classLevel = :classLevel AND semester = :semester " +
            "AND academicYear = :academicYear LIMIT 1"
    )
    suspend fun getGradeOnce(
        schoolId: Long,
        studentId: Long,
        subjectId: Long,
        classLevel: Int,
        semester: Int,
        academicYear: String
    ): StudentGradeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGrade(grade: StudentGradeEntity): Long

    @Update
    suspend fun updateGrade(grade: StudentGradeEntity)

    // Extracurriculars
    @Query(
        "SELECT * FROM extracurriculars WHERE schoolId = :schoolId AND classLevel = :classLevel " +
            "AND semester = :semester AND academicYear = :academicYear ORDER BY studentId ASC, id ASC"
    )
    fun observeExtracurriculars(
        schoolId: Long,
        classLevel: Int,
        semester: Int,
        academicYear: String
    ): Flow<List<ExtracurricularEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExtracurricular(item: ExtracurricularEntity): Long

    @Update
    suspend fun updateExtracurricular(item: ExtracurricularEntity)

    @Delete
    suspend fun deleteExtracurricular(item: ExtracurricularEntity)
}
