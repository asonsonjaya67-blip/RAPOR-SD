package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.StudentEntity
import com.example.data.local.StudentGradeEntity
import com.example.data.local.SubjectEntity
import com.example.data.repository.GradeCalculator
import com.example.ui.RaporUiState
import com.example.ui.components.AiFirebaseNoticeBanner
import com.example.ui.components.EmptyStateIllustrationCard
import com.example.ui.components.RaporModuleTopBar
import com.example.util.PhaseHelper

@Composable
fun DescriptionsScreen(
    state: RaporUiState,
    onGenerateSingle: (StudentEntity, SubjectEntity, StudentGradeEntity?) -> Unit,
    onGenerateAllForSubject: (SubjectEntity) -> Unit,
    onSaveManualDescription: (StudentEntity, SubjectEntity, StudentGradeEntity?, String) -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val ctx = state.activeContext
    var selectedSubjectId by remember(state.subjects) {
        mutableStateOf(state.subjects.firstOrNull()?.id ?: 0L)
    }
    val selectedSubject = state.subjects.firstOrNull { it.id == selectedSubjectId }
        ?: state.subjects.firstOrNull()

    var editingTarget by remember { mutableStateOf<Pair<StudentEntity, StudentGradeEntity?>?>(null) }

    val gradeByStudent = remember(state.grades, selectedSubject?.id) {
        if (selectedSubject == null) emptyMap()
        else state.grades.filter { it.subjectId == selectedSubject.id }.associateBy { it.studentId }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            RaporModuleTopBar(
                title = "Deskripsi Capaian Otomatis",
                subtitle = "Kelas ${ctx.classLevel} (Fase ${PhaseHelper.faseForClass(ctx.classLevel)}) • Smt ${PhaseHelper.semesterLabel(ctx.semester)}",
                onBack = onBack
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 860.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AiFirebaseNoticeBanner(
                        message = "Mode Pratinjau Deskripsi (Contoh Lokal): Fitur pembuatan deskripsi cerdas Gemini memerlukan aktivasi Firebase AI Logic. Contoh deskripsi di bawah dirangkum otomatis dari data CP, TP, ATP, dan nilai siswa serta dapat disunting manual."
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.subjects.forEach { subj ->
                            FilterChip(
                                selected = subj.id == selectedSubject?.id,
                                onClick = { selectedSubjectId = subj.id },
                                label = { Text(subj.kodeMapel.ifBlank { subj.namaMapel }) }
                            )
                        }
                    }

                    if (selectedSubject != null && state.students.isNotEmpty()) {
                        Button(
                            onClick = { onGenerateAllForSubject(selectedSubject) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("generate_all_descriptions_button")
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null)
                            Spacer(modifier = Modifier.size(8.dp))
                            Text("Buat Contoh Deskripsi Semua Siswa (${selectedSubject.kodeMapel.ifBlank { selectedSubject.namaMapel }})")
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (state.students.isEmpty() || selectedSubject == null) {
                        item {
                            EmptyStateIllustrationCard(
                                title = "Belum Ada Siswa atau Mapel",
                                description = "Tambahkan peserta didik dan input nilai terlebih dahulu agar deskripsi capaian pembelajaran dapat disusun.",
                                icon = Icons.Default.AutoAwesome
                            )
                        }
                    } else {
                        items(state.students, key = { it.id }) { student ->
                            val grade = gradeByStudent[student.id]
                            val effectiveDesc = when {
                                grade?.deskripsiManual?.isNotBlank() == true -> grade.deskripsiManual
                                grade?.deskripsiOtomatis?.isNotBlank() == true -> grade.deskripsiOtomatis
                                else -> ""
                            }
                            val statusTag = when {
                                grade?.deskripsiManual?.isNotBlank() == true -> "Disunting Manual"
                                grade?.deskripsiOtomatis?.isNotBlank() == true -> "Contoh Otomatis"
                                else -> "Belum Dibuat"
                            }

                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${student.nomorUrut}. ${student.namaLengkap}",
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            Text(
                                                text = "Nilai Akhir: ${GradeCalculator.formatScore(grade?.finalScore)} • ${GradeCalculator.predicateLabel(grade?.finalScore, state.classConfig.kktpThreshold)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Surface(
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = statusTag,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = effectiveDesc.ifBlank { "Belum ada deskripsi. Tekan 'Buat Contoh' atau 'Sunting Manual'." },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (effectiveDesc.isBlank()) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { onGenerateSingle(student, selectedSubject, grade) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.size(4.dp))
                                            Text("Buat Contoh")
                                        }
                                        OutlinedButton(
                                            onClick = { editingTarget = student to grade },
                                            modifier = Modifier
                                                .weight(1f)
                                                .minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.size(4.dp))
                                            Text("Sunting Manual")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingTarget?.let { (student, grade) ->
        if (selectedSubject != null) {
            var manualText by remember {
                mutableStateOf(
                    grade?.deskripsiManual?.ifBlank { grade.deskripsiOtomatis }
                        ?: grade?.deskripsiOtomatis
                        ?: ""
                )
            }
            AlertDialog(
                onDismissRequest = { editingTarget = null },
                title = { Text("Sunting Deskripsi — ${student.namaLengkap}") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Mata Pelajaran: ${selectedSubject.namaMapel} (Nilai: ${GradeCalculator.formatScore(grade?.finalScore)})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        OutlinedTextField(
                            value = manualText,
                            onValueChange = { manualText = it },
                            label = { Text("Deskripsi Rapor Santun & Komunikatif") },
                            minLines = 4,
                            maxLines = 8,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onSaveManualDescription(student, selectedSubject, grade, manualText.trim())
                            editingTarget = null
                        }
                    ) { Text("Simpan") }
                },
                dismissButton = {
                    TextButton(onClick = { editingTarget = null }) { Text("Batal") }
                }
            )
        }
    }
}
