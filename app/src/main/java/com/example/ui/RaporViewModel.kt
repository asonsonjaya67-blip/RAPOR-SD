package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ClassConfigEntity
import com.example.data.local.ExtracurricularEntity
import com.example.data.local.LearningObjectiveEntity
import com.example.data.local.RaporDatabase
import com.example.data.local.SchoolEntity
import com.example.data.local.StudentEntity
import com.example.data.local.StudentGradeEntity
import com.example.data.local.SubjectEntity
import com.example.data.preferences.ActiveAcademicContext
import com.example.data.preferences.ActiveContextStore
import com.example.data.repository.DescriptionGenerationRequest
import com.example.data.repository.GradeCalculator
import com.example.data.repository.RaporRepository
import com.example.util.ExcelCodec
import com.example.util.PhaseHelper
import com.example.util.RaporPdfExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SubjectCompletionStat(
    val subject: SubjectEntity,
    val gradedCount: Int,
    val describedCount: Int,
    val totalStudents: Int,
    val averageScore: Double?
)

data class RaporUiState(
    val isLoading: Boolean = true,
    val schools: List<SchoolEntity> = emptyList(),
    val activeContext: ActiveAcademicContext = ActiveAcademicContext(),
    val activeSchool: SchoolEntity? = null,
    val classConfig: ClassConfigEntity = ClassConfigEntity(
        schoolId = 0L,
        classLevel = 4,
        semester = 2,
        academicYear = "2025/2026"
    ),
    val students: List<StudentEntity> = emptyList(),
    val subjects: List<SubjectEntity> = emptyList(),
    val learningObjectives: List<LearningObjectiveEntity> = emptyList(),
    val grades: List<StudentGradeEntity> = emptyList(),
    val extracurriculars: List<ExtracurricularEntity> = emptyList(),
    val overallProgressPercent: Int = 0,
    val subjectStats: List<SubjectCompletionStat> = emptyList(),
    val snackbarMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class RaporViewModel(
    private val repository: RaporRepository
) : ViewModel() {

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    private val _isReady = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            val defaultSchoolId = repository.ensureInitialized()
            repository.activeContext.collect { ctx ->
                if (ctx.schoolId == 0L && defaultSchoolId > 0L) {
                    repository.setActiveSchool(defaultSchoolId)
                }
                if (ctx.schoolId > 0L) {
                    repository.ensureSubjectsForClass(ctx.schoolId, ctx.classLevel)
                    repository.ensureClassConfig(
                        ctx.schoolId,
                        ctx.classLevel,
                        ctx.semester,
                        ctx.academicYear
                    )
                    _isReady.value = true
                }
            }
        }
    }

    private val scopedDataFlow = repository.activeContext.flatMapLatest { ctx ->
        if (ctx.schoolId == 0L) {
            flowOf(null)
        } else {
            combine(
                repository.observeSchool(ctx.schoolId),
                repository.observeClassConfig(
                    ctx.schoolId,
                    ctx.classLevel,
                    ctx.semester,
                    ctx.academicYear
                ),
                repository.observeStudents(ctx.schoolId, ctx.classLevel, ctx.academicYear),
                repository.observeSubjects(ctx.schoolId, ctx.classLevel),
                repository.observeLearningObjectives(
                    ctx.schoolId,
                    ctx.classLevel,
                    ctx.semester,
                    ctx.academicYear
                ),
                repository.observeGrades(
                    ctx.schoolId,
                    ctx.classLevel,
                    ctx.semester,
                    ctx.academicYear
                ),
                repository.observeExtracurriculars(
                    ctx.schoolId,
                    ctx.classLevel,
                    ctx.semester,
                    ctx.academicYear
                )
            ) { array ->
                @Suppress("UNCHECKED_CAST")
                ScopedBundle(
                    context = ctx,
                    school = array[0] as SchoolEntity?,
                    config = array[1] as ClassConfigEntity?,
                    students = array[2] as List<StudentEntity>,
                    subjects = array[3] as List<SubjectEntity>,
                    objectives = array[4] as List<LearningObjectiveEntity>,
                    grades = array[5] as List<StudentGradeEntity>,
                    extracurriculars = array[6] as List<ExtracurricularEntity>
                )
            }
        }
    }

    val uiState: StateFlow<RaporUiState> = combine(
        repository.schools,
        scopedDataFlow,
        _snackbarMessage,
        _isReady
    ) { schools, bundle, message, ready ->
        if (bundle == null) {
            RaporUiState(
                isLoading = !ready,
                schools = schools,
                snackbarMessage = message
            )
        } else {
            val activeSchool = bundle.school ?: schools.firstOrNull()
            val config = bundle.config ?: ClassConfigEntity(
                schoolId = bundle.context.schoolId,
                classLevel = bundle.context.classLevel,
                semester = bundle.context.semester,
                academicYear = bundle.context.academicYear
            )
            val totalStudents = bundle.students.size
            val gradeLookup = bundle.grades.associateBy { it.studentId to it.subjectId }
            val subjectStats = bundle.subjects.map { subj ->
                var graded = 0
                var described = 0
                val scores = mutableListOf<Double>()
                bundle.students.forEach { st ->
                    val g = gradeLookup[st.id to subj.id]
                    if (g?.finalScore != null) {
                        graded++
                        scores.add(g.finalScore)
                    }
                    if (g != null && (g.deskripsiManual.isNotBlank() || g.deskripsiOtomatis.isNotBlank())) {
                        described++
                    }
                }
                SubjectCompletionStat(
                    subject = subj,
                    gradedCount = graded,
                    describedCount = described,
                    totalStudents = totalStudents,
                    averageScore = if (scores.isNotEmpty()) scores.average() else null
                )
            }
            val totalSlots = totalStudents * bundle.subjects.size
            val completedSlots = subjectStats.sumOf { it.gradedCount }
            val progressPct = if (totalSlots == 0) 0 else ((completedSlots * 100f) / totalSlots).toInt()
                .coerceIn(0, 100)

            RaporUiState(
                isLoading = false,
                schools = schools,
                activeContext = bundle.context,
                activeSchool = activeSchool,
                classConfig = config,
                students = bundle.students,
                subjects = bundle.subjects,
                learningObjectives = bundle.objectives,
                grades = bundle.grades,
                extracurriculars = bundle.extracurriculars,
                overallProgressPercent = progressPct,
                subjectStats = subjectStats,
                snackbarMessage = message
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = RaporUiState(isLoading = true)
    )

    fun clearMessage() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun selectSchool(schoolId: Long) {
        viewModelScope.launch { repository.setActiveSchool(schoolId) }
    }

    fun selectClassLevel(classLevel: Int) {
        viewModelScope.launch { repository.setActiveClassLevel(classLevel) }
    }

    fun selectSemester(semester: Int) {
        viewModelScope.launch { repository.setActiveSemester(semester) }
    }

    fun selectAcademicYear(year: String) {
        viewModelScope.launch { repository.setActiveAcademicYear(year) }
    }

    fun saveSchool(school: SchoolEntity, isNew: Boolean = false) {
        viewModelScope.launch {
            if (isNew) {
                repository.createSchool(school)
                _snackbarMessage.value = "Sekolah baru '${school.namaSekolah}' berhasil ditambahkan."
            } else {
                repository.updateSchool(school)
                _snackbarMessage.value = "Identitas '${school.namaSekolah}' disimpan."
            }
        }
    }

    fun deleteSchool(school: SchoolEntity) {
        viewModelScope.launch {
            if (uiState.value.schools.size <= 1) {
                _snackbarMessage.value = "Minimal harus tersedia satu profil sekolah."
                return@launch
            }
            repository.deleteSchool(school)
            _snackbarMessage.value = "Sekolah '${school.namaSekolah}' dihapus."
        }
    }

    fun saveClassConfig(config: ClassConfigEntity) {
        viewModelScope.launch {
            repository.saveClassConfig(config)
            _snackbarMessage.value = "Pengaturan bobot & kelas berhasil disimpan."
        }
    }

    fun saveStudent(student: StudentEntity) {
        viewModelScope.launch {
            repository.upsertStudent(student)
            _snackbarMessage.value = "Data siswa '${student.namaLengkap}' disimpan."
        }
    }

    fun saveStudentsBatch(students: List<StudentEntity>) {
        viewModelScope.launch {
            if (students.isEmpty()) return@launch
            repository.insertStudents(students)
            _snackbarMessage.value = "${students.size} data peserta didik berhasil disimpan."
        }
    }

    fun deleteStudent(student: StudentEntity) {
        viewModelScope.launch {
            repository.deleteStudent(student)
            _snackbarMessage.value = "Siswa '${student.namaLengkap}' dihapus."
        }
    }

    fun saveSubject(subject: SubjectEntity) {
        viewModelScope.launch {
            repository.upsertSubject(subject)
            _snackbarMessage.value = "Mata pelajaran '${subject.namaMapel}' disimpan."
        }
    }

    fun moveSubject(subject: SubjectEntity, moveUp: Boolean) {
        val current = uiState.value.subjects.toMutableList()
        val idx = current.indexOfFirst { it.id == subject.id }
        if (idx == -1) return
        val targetIdx = if (moveUp) idx - 1 else idx + 1
        if (targetIdx !in current.indices) return
        val swapped = current[targetIdx]
        current[targetIdx] = subject
        current[idx] = swapped
        val reindexed = current.mapIndexed { i, s -> s.copy(urutan = i + 1) }
        viewModelScope.launch {
            repository.updateSubjectsOrder(reindexed)
        }
    }

    fun deleteSubject(subject: SubjectEntity) {
        viewModelScope.launch {
            repository.deleteSubject(subject)
            _snackbarMessage.value = "Mata pelajaran '${subject.namaMapel}' dihapus."
        }
    }

    fun saveObjective(objective: LearningObjectiveEntity) {
        viewModelScope.launch {
            repository.upsertLearningObjective(objective)
            _snackbarMessage.value = "${objective.tpNumber} disimpan."
        }
    }

    fun deleteObjective(objective: LearningObjectiveEntity) {
        viewModelScope.launch {
            repository.deleteLearningObjective(objective)
            _snackbarMessage.value = "${objective.tpNumber} dihapus."
        }
    }

    fun saveGrade(
        studentId: Long,
        subjectId: Long,
        tpScores: Map<String, Int>,
        salmScores: Map<String, Int>,
        sasScore: Int?,
        manualDescription: String? = null,
        existingGrade: StudentGradeEntity? = null,
        autoGenerateDescription: Boolean = false
    ) {
        viewModelScope.launch {
            val state = uiState.value
            val ctx = state.activeContext
            val config = state.classConfig
            val finalScore = GradeCalculator.computeFinalScore(tpScores, salmScores, sasScore, config)
            val student = state.students.firstOrNull { it.id == studentId }
            val subject = state.subjects.firstOrNull { it.id == subjectId }
            val objectives = state.learningObjectives.filter { it.subjectId == subjectId }

            var autoDesc = existingGrade?.deskripsiOtomatis.orEmpty()
            var notice: String? = null
            if (autoGenerateDescription && student != null && subject != null) {
                val res = repository.generateDescription(
                    DescriptionGenerationRequest(
                        studentName = student.namaLengkap,
                        subjectName = subject.namaMapel,
                        classLevel = ctx.classLevel,
                        fase = PhaseHelper.faseForClass(ctx.classLevel),
                        semester = ctx.semester,
                        finalScore = finalScore,
                        kktpThreshold = config.kktpThreshold,
                        objectives = objectives,
                        tpScores = tpScores
                    )
                )
                autoDesc = res.text
                notice = res.noticeMessage
            }

            val updatedManual = manualDescription ?: existingGrade?.deskripsiManual.orEmpty()
            val entity = StudentGradeEntity(
                id = existingGrade?.id ?: 0L,
                schoolId = ctx.schoolId,
                studentId = studentId,
                subjectId = subjectId,
                classLevel = ctx.classLevel,
                semester = ctx.semester,
                academicYear = ctx.academicYear,
                tpScoresJson = GradeCalculator.encodeScoreMap(tpScores),
                salmScoresJson = GradeCalculator.encodeScoreMap(salmScores),
                sasScore = sasScore,
                finalScore = finalScore,
                deskripsiOtomatis = autoDesc,
                deskripsiManual = updatedManual,
                isDescriptionEdited = manualDescription != null && manualDescription != autoDesc,
                updatedAt = System.currentTimeMillis()
            )
            repository.saveGrade(entity)
            _snackbarMessage.value = notice ?: "Nilai berhasil disimpan."
        }
    }

    fun generateDescriptionForGrade(
        student: StudentEntity,
        subject: SubjectEntity,
        grade: StudentGradeEntity?,
        onResult: (String, String) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            val state = uiState.value
            val ctx = state.activeContext
            val config = state.classConfig
            val tpScores = GradeCalculator.parseScoreMap(grade?.tpScoresJson.orEmpty())
            val objectives = state.learningObjectives.filter { it.subjectId == subject.id }
            val result = repository.generateDescription(
                DescriptionGenerationRequest(
                    studentName = student.namaLengkap,
                    subjectName = subject.namaMapel,
                    classLevel = ctx.classLevel,
                    fase = PhaseHelper.faseForClass(ctx.classLevel),
                    semester = ctx.semester,
                    finalScore = grade?.finalScore,
                    kktpThreshold = config.kktpThreshold,
                    objectives = objectives,
                    tpScores = tpScores
                )
            )
            val entity = (grade ?: StudentGradeEntity(
                schoolId = ctx.schoolId,
                studentId = student.id,
                subjectId = subject.id,
                classLevel = ctx.classLevel,
                semester = ctx.semester,
                academicYear = ctx.academicYear
            )).copy(
                deskripsiOtomatis = result.text,
                updatedAt = System.currentTimeMillis()
            )
            repository.saveGrade(entity)
            onResult(result.text, result.noticeMessage)
            _snackbarMessage.value = "Deskripsi contoh berhasil dibuat untuk ${student.namaLengkap}."
        }
    }

    fun generateAllDescriptionsForSubject(subject: SubjectEntity) {
        viewModelScope.launch {
            val state = uiState.value
            val ctx = state.activeContext
            val config = state.classConfig
            val gradeMap = state.grades.filter { it.subjectId == subject.id }.associateBy { it.studentId }
            val objectives = state.learningObjectives.filter { it.subjectId == subject.id }
            state.students.forEach { student ->
                val grade = gradeMap[student.id]
                val tpScores = GradeCalculator.parseScoreMap(grade?.tpScoresJson.orEmpty())
                val res = repository.generateDescription(
                    DescriptionGenerationRequest(
                        studentName = student.namaLengkap,
                        subjectName = subject.namaMapel,
                        classLevel = ctx.classLevel,
                        fase = PhaseHelper.faseForClass(ctx.classLevel),
                        semester = ctx.semester,
                        finalScore = grade?.finalScore,
                        kktpThreshold = config.kktpThreshold,
                        objectives = objectives,
                        tpScores = tpScores
                    )
                )
                val entity = (grade ?: StudentGradeEntity(
                    schoolId = ctx.schoolId,
                    studentId = student.id,
                    subjectId = subject.id,
                    classLevel = ctx.classLevel,
                    semester = ctx.semester,
                    academicYear = ctx.academicYear
                )).copy(
                    deskripsiOtomatis = res.text,
                    updatedAt = System.currentTimeMillis()
                )
                repository.saveGrade(entity)
            }
            _snackbarMessage.value = "Deskripsi contoh dibuat untuk ${state.students.size} siswa pada ${subject.namaMapel}."
        }
    }

    fun saveExtracurricular(item: ExtracurricularEntity) {
        viewModelScope.launch {
            repository.upsertExtracurricular(item)
            _snackbarMessage.value = "Data ekstrakurikuler '${item.namaEkskul}' disimpan."
        }
    }

    fun deleteExtracurricular(item: ExtracurricularEntity) {
        viewModelScope.launch {
            repository.deleteExtracurricular(item)
            _snackbarMessage.value = "Ekstrakurikuler '${item.namaEkskul}' dihapus."
        }
    }

    fun importStudentsFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val state = uiState.value
            val ctx = state.activeContext
            val imported = withContext(Dispatchers.IO) {
                val rows = ExcelCodec.readSpreadsheetRows(context, uri)
                ExcelCodec.parseImportedStudents(
                    rows = rows,
                    schoolId = ctx.schoolId,
                    classLevel = ctx.classLevel,
                    academicYear = ctx.academicYear,
                    startingOrder = state.students.size + 1
                )
            }
            if (imported.isEmpty()) {
                _snackbarMessage.value = "Tidak ada data siswa yang terbaca dari file Excel/CSV."
            } else {
                repository.insertStudents(imported)
                _snackbarMessage.value = "Berhasil mengimpor ${imported.size} siswa dari file Excel/CSV."
            }
        }
    }

    fun exportStudentsToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val state = uiState.value
            withContext(Dispatchers.IO) {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    ExcelCodec.exportStudentsXlsx(
                        outputStream = out,
                        schoolName = state.activeSchool?.namaSekolah.orEmpty(),
                        classLevel = state.activeContext.classLevel,
                        students = state.students
                    )
                }
            }
            _snackbarMessage.value = "Data siswa berhasil diekspor ke file Excel (.xlsx)."
        }
    }

    fun importObjectivesFromUri(context: Context, uri: Uri, targetSubject: SubjectEntity) {
        viewModelScope.launch {
            val state = uiState.value
            val ctx = state.activeContext
            val fase = PhaseHelper.faseForClass(ctx.classLevel)
            val existingCount = state.learningObjectives.count { it.subjectId == targetSubject.id }
            val imported = withContext(Dispatchers.IO) {
                val rows = ExcelCodec.readSpreadsheetRows(context, uri)
                if (rows.isEmpty()) return@withContext emptyList()
                val hasHeader = rows.first().joinToString(" ").lowercase().let {
                    it.contains("tp") || it.contains("capaian") || it.contains("tujuan")
                }
                val dataRows = if (hasHeader) rows.drop(1) else rows
                dataRows.mapIndexedNotNull { idx, cols ->
                    if (cols.size == 1 && cols[0].isNotBlank()) {
                        // Plain text line from CP 06/2026 document
                        LearningObjectiveEntity(
                            schoolId = ctx.schoolId,
                            subjectId = targetSubject.id,
                            classLevel = ctx.classLevel,
                            fase = fase,
                            semester = ctx.semester,
                            academicYear = ctx.academicYear,
                            cpText = cols[0],
                            tpNumber = "TP ${existingCount + idx + 1}",
                            tpText = cols[0],
                            atpText = "",
                            urutan = existingCount + idx + 1
                        )
                    } else {
                        val cp = cols.getOrNull(1).orEmpty().ifBlank { cols.getOrNull(0).orEmpty() }
                        val tpNum = cols.getOrNull(0).orEmpty().takeIf { it.length <= 16 && it.isNotBlank() }
                            ?: "TP ${existingCount + idx + 1}"
                        val tp = cols.getOrNull(2).orEmpty().ifBlank { cp }
                        val atp = cols.getOrNull(3).orEmpty()
                        if (cp.isBlank() && tp.isBlank()) return@mapIndexedNotNull null
                        LearningObjectiveEntity(
                            schoolId = ctx.schoolId,
                            subjectId = targetSubject.id,
                            classLevel = ctx.classLevel,
                            fase = fase,
                            semester = ctx.semester,
                            academicYear = ctx.academicYear,
                            cpText = cp,
                            tpNumber = tpNum,
                            tpText = tp,
                            atpText = atp,
                            urutan = existingCount + idx + 1
                        )
                    }
                }
            }
            if (imported.isEmpty()) {
                _snackbarMessage.value = "Dokumen tidak memiliki baris CP/TP/ATP yang valid."
            } else {
                repository.insertLearningObjectives(imported)
                _snackbarMessage.value = "Berhasil mengimpor ${imported.size} data CP/TP/ATP ke ${targetSubject.namaMapel}."
            }
        }
    }

    fun importCpTextDocument(subject: SubjectEntity, cpDocumentText: String) {
        viewModelScope.launch {
            val state = uiState.value
            val ctx = state.activeContext
            val fase = PhaseHelper.faseForClass(ctx.classLevel)
            val lines = cpDocumentText.lines().map { it.trim() }.filter { it.isNotBlank() }
            if (lines.isEmpty()) {
                _snackbarMessage.value = "Teks dokumen CP No. 06 Tahun 2026 masih kosong."
                return@launch
            }
            val existingCount = state.learningObjectives.count { it.subjectId == subject.id }
            val items = lines.mapIndexed { idx, line ->
                LearningObjectiveEntity(
                    schoolId = ctx.schoolId,
                    subjectId = subject.id,
                    classLevel = ctx.classLevel,
                    fase = fase,
                    semester = ctx.semester,
                    academicYear = ctx.academicYear,
                    cpText = line,
                    tpNumber = "TP ${existingCount + idx + 1}",
                    tpText = line,
                    atpText = "Alur ${existingCount + idx + 1}: $line",
                    urutan = existingCount + idx + 1
                )
            }
            repository.insertLearningObjectives(items)
            _snackbarMessage.value = "${items.size} poin CP/TP dari dokumen berhasil ditambahkan ke ${subject.namaMapel}."
        }
    }

    fun exportObjectivesToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val state = uiState.value
            val map = state.subjects.associateBy { it.id }
            withContext(Dispatchers.IO) {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    ExcelCodec.exportObjectivesXlsx(out, map, state.learningObjectives)
                }
            }
            _snackbarMessage.value = "Data CP, TP, dan ATP berhasil diekspor ke Excel (.xlsx)."
        }
    }

    fun exportRecapToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val state = uiState.value
            val school = state.activeSchool ?: return@launch
            val gradesMap = state.grades.associateBy { it.studentId to it.subjectId }
            withContext(Dispatchers.IO) {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    ExcelCodec.exportRecapXlsx(
                        outputStream = out,
                        school = school,
                        classLevel = state.activeContext.classLevel,
                        semester = state.activeContext.semester,
                        academicYear = state.activeContext.academicYear,
                        students = state.students,
                        subjects = state.subjects,
                        gradesMap = gradesMap
                    )
                }
            }
            _snackbarMessage.value = "Rekap nilai kelas berhasil diekspor ke Excel (.xlsx)."
        }
    }

    fun exportStudentPdfToUri(context: Context, uri: Uri, student: StudentEntity) {
        viewModelScope.launch {
            val state = uiState.value
            val school = state.activeSchool ?: return@launch
            val gradesBySubj = state.grades
                .filter { it.studentId == student.id }
                .associateBy { it.subjectId }
            val ekskuls = state.extracurriculars.filter { it.studentId == student.id }
            withContext(Dispatchers.IO) {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    RaporPdfExporter.generateStudentReportPdf(
                        context = context,
                        outputStream = out,
                        school = school,
                        student = student,
                        classLevel = state.activeContext.classLevel,
                        semester = state.activeContext.semester,
                        academicYear = state.activeContext.academicYear,
                        subjects = state.subjects,
                        gradesBySubject = gradesBySubj,
                        extracurriculars = ekskuls
                    )
                }
            }
            _snackbarMessage.value = "Rapor PDF '${student.namaLengkap}' berhasil disimpan."
        }
    }

    private data class ScopedBundle(
        val context: ActiveAcademicContext,
        val school: SchoolEntity?,
        val config: ClassConfigEntity?,
        val students: List<StudentEntity>,
        val subjects: List<SubjectEntity>,
        val objectives: List<LearningObjectiveEntity>,
        val grades: List<StudentGradeEntity>,
        val extracurriculars: List<ExtracurricularEntity>
    )

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val appContext = context.applicationContext
                val db = RaporDatabase.getInstance(appContext)
                val store = ActiveContextStore(appContext)
                val repo = RaporRepository(db.raporDao(), store)
                return RaporViewModel(repo) as T
            }
        }
    }
}
