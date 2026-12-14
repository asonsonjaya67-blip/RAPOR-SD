package com.example.data.repository

import com.example.data.local.ClassConfigEntity
import com.example.data.local.ExtracurricularEntity
import com.example.data.local.LearningObjectiveEntity
import com.example.data.local.RaporDao
import com.example.data.local.SchoolEntity
import com.example.data.local.StudentEntity
import com.example.data.local.StudentGradeEntity
import com.example.data.local.SubjectEntity
import com.example.data.preferences.ActiveAcademicContext
import com.example.data.preferences.ActiveContextStore
import kotlinx.coroutines.flow.Flow

class RaporRepository(
    private val dao: RaporDao,
    private val contextStore: ActiveContextStore,
    private val aiDescriptionRepository: AiDescriptionRepository = PlaceholderAiDescriptionRepository()
) {
    val activeContext: Flow<ActiveAcademicContext> = contextStore.contextFlow
    val schools: Flow<List<SchoolEntity>> = dao.observeSchools()

    fun observeSchool(schoolId: Long): Flow<SchoolEntity?> = dao.observeSchoolById(schoolId)

    fun observeClassConfig(
        schoolId: Long,
        classLevel: Int,
        semester: Int,
        academicYear: String
    ): Flow<ClassConfigEntity?> = dao.observeClassConfig(schoolId, classLevel, semester, academicYear)

    fun observeStudents(
        schoolId: Long,
        classLevel: Int,
        academicYear: String
    ): Flow<List<StudentEntity>> = dao.observeStudents(schoolId, classLevel, academicYear)

    fun observeSubjects(schoolId: Long, classLevel: Int): Flow<List<SubjectEntity>> =
        dao.observeSubjects(schoolId, classLevel)

    fun observeLearningObjectives(
        schoolId: Long,
        classLevel: Int,
        semester: Int,
        academicYear: String
    ): Flow<List<LearningObjectiveEntity>> =
        dao.observeLearningObjectives(schoolId, classLevel, semester, academicYear)

    fun observeGrades(
        schoolId: Long,
        classLevel: Int,
        semester: Int,
        academicYear: String
    ): Flow<List<StudentGradeEntity>> =
        dao.observeGrades(schoolId, classLevel, semester, academicYear)

    fun observeExtracurriculars(
        schoolId: Long,
        classLevel: Int,
        semester: Int,
        academicYear: String
    ): Flow<List<ExtracurricularEntity>> =
        dao.observeExtracurriculars(schoolId, classLevel, semester, academicYear)

    suspend fun ensureInitialized(): Long {
        val existingSchools = dao.getSchoolsOnce()
        val schoolId = if (existingSchools.isEmpty()) {
            val newId = dao.insertSchool(
                SchoolEntity(
                    namaSekolah = "SD Negeri Contoh Nusantara",
                    npsn = "20200001",
                    statusSekolah = "Negeri",
                    alamatSekolah = "Jl. Pendidikan No. 1",
                    desaKelurahan = "Sukamaju",
                    kecamatan = "Cibiru",
                    kabupaten = "Bandung",
                    provinsi = "Jawa Barat",
                    kodePos = "40614",
                    namaKepalaSekolah = "Kepala Sekolah, S.Pd., M.Pd.",
                    nipKepalaSekolah = "19750101 200003 1 001",
                    namaWaliKelas = "Ason Sonjaya, S.Pd.",
                    nipWaliKelas = "19850505 201001 1 002",
                    tempatRapor = "Bandung",
                    tanggalRapor = "20 Juni 2026"
                )
            )
            seedDefaultSubjectsForAllClasses(newId)
            newId
        } else {
            existingSchools.first().id
        }

        // Ensure default subjects exist for classes 1..6 for this school if missing
        for (cls in 1..6) {
            if (dao.getSubjectsOnce(schoolId, cls).isEmpty()) {
                seedDefaultSubjectsForClass(schoolId, cls)
            }
        }
        return schoolId
    }

    suspend fun setActiveSchool(schoolId: Long) = contextStore.setSchoolId(schoolId)
    suspend fun setActiveClassLevel(classLevel: Int) = contextStore.setClassLevel(classLevel)
    suspend fun setActiveSemester(semester: Int) = contextStore.setSemester(semester)
    suspend fun setActiveAcademicYear(year: String) = contextStore.setAcademicYear(year)

    suspend fun ensureClassConfig(
        schoolId: Long,
        classLevel: Int,
        semester: Int,
        academicYear: String
    ): ClassConfigEntity {
        val existing = dao.getClassConfigOnce(schoolId, classLevel, semester, academicYear)
        if (existing != null) return existing
        val created = ClassConfigEntity(
            schoolId = schoolId,
            classLevel = classLevel,
            semester = semester,
            academicYear = academicYear
        )
        val id = dao.insertClassConfig(created)
        return created.copy(id = id)
    }

    suspend fun saveClassConfig(config: ClassConfigEntity) {
        if (config.id == 0L) dao.insertClassConfig(config) else dao.updateClassConfig(config)
    }

    suspend fun createSchool(school: SchoolEntity): Long {
        val newId = dao.insertSchool(school)
        seedDefaultSubjectsForAllClasses(newId)
        contextStore.setSchoolId(newId)
        return newId
    }

    suspend fun updateSchool(school: SchoolEntity) = dao.updateSchool(school)

    suspend fun deleteSchool(school: SchoolEntity) {
        dao.deleteSchool(school)
        val remaining = dao.getSchoolsOnce()
        if (remaining.isNotEmpty()) {
            contextStore.setSchoolId(remaining.first().id)
        }
    }

    suspend fun upsertStudent(student: StudentEntity): Long = dao.insertStudent(student)
    suspend fun insertStudents(students: List<StudentEntity>) = dao.insertStudents(students)
    suspend fun deleteStudent(student: StudentEntity) = dao.deleteStudent(student)

    suspend fun ensureSubjectsForClass(schoolId: Long, classLevel: Int) {
        if (dao.getSubjectsOnce(schoolId, classLevel).isEmpty()) {
            seedDefaultSubjectsForClass(schoolId, classLevel)
        }
    }

    suspend fun upsertSubject(subject: SubjectEntity): Long = dao.insertSubject(subject)
    suspend fun updateSubjectsOrder(subjects: List<SubjectEntity>) = dao.updateSubjects(subjects)
    suspend fun deleteSubject(subject: SubjectEntity) = dao.deleteSubject(subject)

    suspend fun upsertLearningObjective(obj: LearningObjectiveEntity): Long =
        dao.insertLearningObjective(obj)

    suspend fun insertLearningObjectives(objs: List<LearningObjectiveEntity>) =
        dao.insertLearningObjectives(objs)

    suspend fun deleteLearningObjective(obj: LearningObjectiveEntity) =
        dao.deleteLearningObjective(obj)

    suspend fun saveGrade(grade: StudentGradeEntity): Long = dao.insertGrade(grade)

    suspend fun generateDescription(request: DescriptionGenerationRequest): AiDescriptionResult =
        aiDescriptionRepository.generateCompetencyDescription(request)

    suspend fun upsertExtracurricular(item: ExtracurricularEntity): Long =
        dao.insertExtracurricular(item)

    suspend fun deleteExtracurricular(item: ExtracurricularEntity) =
        dao.deleteExtracurricular(item)

    private suspend fun seedDefaultSubjectsForAllClasses(schoolId: Long) {
        for (cls in 1..6) {
            seedDefaultSubjectsForClass(schoolId, cls)
        }
    }

    private suspend fun seedDefaultSubjectsForClass(schoolId: Long, classLevel: Int) {
        val baseSubjects = mutableListOf(
            "Pendidikan Agama dan Budi Pekerti" to "PABP",
            "Pendidikan Pancasila" to "PP",
            "Bahasa Indonesia" to "BIND",
            "Matematika" to "MTK"
        )
        if (classLevel >= 3) {
            baseSubjects.add("Ilmu Pengetahuan Alam dan Sosial (IPAS)" to "IPAS")
        }
        baseSubjects.addAll(
            listOf(
                "Seni Musik" to "SMUS",
                "Seni Rupa" to "SRUP",
                "Seni Tari" to "STAR",
                "Seni Teater" to "STEA",
                "PJOK" to "PJOK",
                "Bahasa Inggris" to "BING"
            )
        )
        val entities = baseSubjects.mapIndexed { index, (name, code) ->
            SubjectEntity(
                schoolId = schoolId,
                classLevel = classLevel,
                namaMapel = name,
                kodeMapel = code,
                isMuatanLokal = false,
                urutan = index + 1
            )
        } + SubjectEntity(
            schoolId = schoolId,
            classLevel = classLevel,
            namaMapel = "Muatan Lokal (Bahasa Daerah)",
            kodeMapel = "MULOK",
            isMuatanLokal = true,
            urutan = baseSubjects.size + 1
        )
        dao.insertSubjects(entities)
    }
}
