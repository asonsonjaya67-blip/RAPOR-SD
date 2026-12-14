package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.StudentEntity
import com.example.data.repository.GradeCalculator
import com.example.ui.RaporUiState
import com.example.ui.components.EmptyStateIllustrationCard
import com.example.ui.components.RaporModuleTopBar
import com.example.util.PhaseHelper

private enum class RecapFilter(val label: String) {
    ALL("Semua"),
    COMPLETE("Nilai Lengkap"),
    INCOMPLETE("Belum Lengkap"),
    NEEDS_SUPPORT("Perlu Penguatan")
}

@Composable
fun RecapAndReportScreen(
    state: RaporUiState,
    onExportRecapExcel: (Context, Uri) -> Unit,
    onExportStudentPdf: (Context, Uri, StudentEntity) -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val ctx = state.activeContext
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(RecapFilter.ALL) }
    var previewStudent by remember { mutableStateOf<StudentEntity?>(null) }
    var pdfTargetStudent by remember { mutableStateOf<StudentEntity?>(null) }

    val exportRecapLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri ->
        if (uri != null) onExportRecapExcel(context, uri)
    }

    val exportPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val target = pdfTargetStudent
        if (uri != null && target != null) {
            onExportStudentPdf(context, uri, target)
        }
    }

    val gradeLookup = remember(state.grades) {
        state.grades.associateBy { it.studentId to it.subjectId }
    }

    val studentSummaries = remember(state.students, state.subjects, gradeLookup, searchQuery, activeFilter) {
        val q = searchQuery.trim().lowercase()
        state.students.mapNotNull { st ->
            if (q.isNotBlank() && !st.namaLengkap.lowercase().contains(q) && !st.nisn.lowercase().contains(q)) {
                return@mapNotNull null
            }
            val scores = state.subjects.map { subj -> gradeLookup[st.id to subj.id]?.finalScore }
            val nonNull = scores.filterNotNull()
            val avg = if (nonNull.isNotEmpty()) nonNull.average() else null
            val isComplete = state.subjects.isNotEmpty() && nonNull.size == state.subjects.size
            val needsSupport = avg != null && avg < state.classConfig.kktpThreshold

            val matchesFilter = when (activeFilter) {
                RecapFilter.ALL -> true
                RecapFilter.COMPLETE -> isComplete
                RecapFilter.INCOMPLETE -> !isComplete
                RecapFilter.NEEDS_SUPPORT -> needsSupport
            }
            if (!matchesFilter) return@mapNotNull null
            Triple(st, scores, avg)
        }
    }

    val classAverage = remember(studentSummaries) {
        val avgs = studentSummaries.mapNotNull { it.third }
        if (avgs.isEmpty()) null else avgs.average()
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            RaporModuleTopBar(
                title = "Rekap Nilai & Rapor PDF",
                subtitle = "Kelas ${ctx.classLevel} • Smt ${PhaseHelper.semesterLabel(ctx.semester)} • TA ${ctx.academicYear}",
                onBack = onBack,
                actions = {
                    OutlinedButton(
                        onClick = {
                            exportRecapLauncher.launch("Rekap_Nilai_Kelas_${ctx.classLevel}_Smt_${ctx.semester}.xlsx")
                        },
                        enabled = state.students.isNotEmpty(),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("export_recap_excel_button")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Excel")
                    }
                }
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
                    // Class Overall Recap Card
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Rata-Rata Kelas", style = MaterialTheme.typography.labelSmall)
                                Text(
                                    text = GradeCalculator.formatScore(classAverage),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Progres Rapor", style = MaterialTheme.typography.labelSmall)
                                Text(
                                    text = "${state.overallProgressPercent}% (${state.students.size} siswa)",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Cari nama atau NISN siswa") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RecapFilter.entries.forEach { filter ->
                            FilterChip(
                                selected = activeFilter == filter,
                                onClick = { activeFilter = filter },
                                label = { Text(filter.label) }
                            )
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (studentSummaries.isEmpty()) {
                        item {
                            EmptyStateIllustrationCard(
                                title = "Belum Ada Data Rekap",
                                description = "Tambahkan peserta didik dan input nilai untuk melihat rekap keseluruhan kelas serta mencetak rapor PDF.",
                                icon = Icons.Default.TableChart
                            )
                        }
                    } else {
                        items(studentSummaries, key = { it.first.id }) { (student, _, avg) ->
                            val statusText = GradeCalculator.predicateLabel(avg, state.classConfig.kktpThreshold)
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
                                                text = "Ket: $statusText",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text(
                                                text = "Rata: ${GradeCalculator.formatScore(avg)}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }

                                    // Subject mini score chips
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        state.subjects.forEach { subj ->
                                            val grade = gradeLookup[student.id to subj.id]
                                            Surface(
                                                color = MaterialTheme.colorScheme.surface,
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                            ) {
                                                Text(
                                                    text = "${subj.kodeMapel.ifBlank { subj.namaMapel.take(6) }}: ${GradeCalculator.formatScore(grade?.finalScore)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { previewStudent = student },
                                            modifier = Modifier
                                                .weight(1f)
                                                .minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.size(4.dp))
                                            Text("Pratinjau Rapor")
                                        }
                                        Button(
                                            onClick = {
                                                pdfTargetStudent = student
                                                val safeName = student.namaLengkap.replace(" ", "_")
                                                exportPdfLauncher.launch("Rapor_${safeName}_Kls${ctx.classLevel}.pdf")
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.size(4.dp))
                                            Text("Cetak PDF")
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

    previewStudent?.let { st ->
        val school = state.activeSchool
        val ekskuls = state.extracurriculars.filter { it.studentId == st.id }
        AlertDialog(
            onDismissRequest = { previewStudent = null },
            title = { Text("Pratinjau Rapor Resmi SD") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = school?.namaSekolah?.uppercase() ?: "SEKOLAH DASAR",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "NPSN: ${school?.npsn.orEmpty()} • ${school?.alamatSekolah.orEmpty()}, ${school?.kabupaten.orEmpty()}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    HorizontalDivider()
                    Text("Nama: ${st.namaLengkap} (${st.nisn.ifBlank { "-" }})", style = MaterialTheme.typography.labelLarge)
                    Text("Kelas ${ctx.classLevel} (Fase ${PhaseHelper.faseForClass(ctx.classLevel)}) • Smt ${PhaseHelper.semesterLabel(ctx.semester)} • TA ${ctx.academicYear}", style = MaterialTheme.typography.bodySmall)
                    HorizontalDivider()
                    state.subjects.forEachIndexed { idx, subj ->
                        val g = gradeLookup[st.id to subj.id]
                        val desc = g?.deskripsiManual?.ifBlank { g.deskripsiOtomatis }
                            ?: g?.deskripsiOtomatis
                            ?: "Belum ada deskripsi."
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${idx + 1}. ${subj.namaMapel}", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                                Text(GradeCalculator.formatScore(g?.finalScore), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            }
                            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        HorizontalDivider()
                    }
                    Text("Ekstrakurikuler:", style = MaterialTheme.typography.labelLarge)
                    if (ekskuls.isEmpty()) {
                        Text("Belum ada data ekstrakurikuler.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        ekskuls.forEach { ex ->
                            Text("• ${ex.namaEkskul} (${ex.predikat}) ${ex.keterangan}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Text(
                        text = "Ketidakhadiran — Sakit: ${st.sakit}, Izin: ${st.izin}, Alpha: ${st.alpha}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "${school?.tempatRapor.orEmpty()}, ${school?.tanggalRapor.orEmpty()}\nWali Kelas: ${school?.namaWaliKelas.orEmpty()}\nKepala Sekolah: ${school?.namaKepalaSekolah.orEmpty()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pdfTargetStudent = st
                        val safeName = st.namaLengkap.replace(" ", "_")
                        exportPdfLauncher.launch("Rapor_${safeName}_Kls${ctx.classLevel}.pdf")
                        previewStudent = null
                    }
                ) { Text("Simpan PDF") }
            },
            dismissButton = {
                TextButton(onClick = { previewStudent = null }) { Text("Tutup") }
            }
        )
    }
}
