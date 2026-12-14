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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.data.local.ExtracurricularEntity
import com.example.ui.RaporUiState
import com.example.ui.components.EmptyStateIllustrationCard
import com.example.ui.components.RaporModuleTopBar
import com.example.util.PhaseHelper

@Composable
fun ExtracurricularScreen(
    state: RaporUiState,
    onSaveExtracurricular: (ExtracurricularEntity) -> Unit,
    onDeleteExtracurricular: (ExtracurricularEntity) -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val ctx = state.activeContext
    var selectedStudentId by remember(state.students) {
        mutableStateOf(state.students.firstOrNull()?.id ?: 0L)
    }
    val selectedStudent = state.students.firstOrNull { it.id == selectedStudentId }
        ?: state.students.firstOrNull()

    var editingItem by remember { mutableStateOf<ExtracurricularEntity?>(null) }

    val studentEkskuls = remember(state.extracurriculars, selectedStudent?.id) {
        if (selectedStudent == null) emptyList()
        else state.extracurriculars.filter { it.studentId == selectedStudent.id }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            RaporModuleTopBar(
                title = "Ekstrakurikuler",
                subtitle = "Kelas ${ctx.classLevel} • Smt ${PhaseHelper.semesterLabel(ctx.semester)}",
                onBack = onBack
            )
        },
        floatingActionButton = {
            if (selectedStudent != null) {
                FloatingActionButton(
                    onClick = {
                        editingItem = ExtracurricularEntity(
                            schoolId = ctx.schoolId,
                            studentId = selectedStudent.id,
                            classLevel = ctx.classLevel,
                            semester = ctx.semester,
                            academicYear = ctx.academicYear,
                            namaEkskul = "Pramuka",
                            predikat = "Baik"
                        )
                    },
                    modifier = Modifier.testTag("add_ekskul_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Tambah Ekstrakurikuler")
                }
            }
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
                    .widthIn(max = 820.dp)
            ) {
                if (state.students.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.students.forEach { st ->
                            FilterChip(
                                selected = st.id == selectedStudent?.id,
                                onClick = { selectedStudentId = st.id },
                                label = { Text("${st.nomorUrut}. ${st.namaLengkap}") }
                            )
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (selectedStudent == null) {
                        item {
                            EmptyStateIllustrationCard(
                                title = "Belum Ada Peserta Didik",
                                description = "Tambahkan peserta didik terlebih dahulu untuk mengisi kegiatan ekstrakurikuler dan predikatnya.",
                                icon = Icons.Default.EmojiEvents
                            )
                        }
                    } else if (studentEkskuls.isEmpty()) {
                        item {
                            EmptyStateIllustrationCard(
                                title = "Belum Ada Ekstrakurikuler untuk ${selectedStudent.namaLengkap}",
                                description = "Tambahkan kegiatan ekstrakurikuler (seperti Pramuka, Seni Tari, Pencak Silat, BTQ) beserta predikatnya.",
                                icon = Icons.Default.EmojiEvents,
                                actionLabel = "Tambah Ekstrakurikuler",
                                onAction = {
                                    editingItem = ExtracurricularEntity(
                                        schoolId = ctx.schoolId,
                                        studentId = selectedStudent.id,
                                        classLevel = ctx.classLevel,
                                        semester = ctx.semester,
                                        academicYear = ctx.academicYear,
                                        namaEkskul = "Pramuka",
                                        predikat = "Baik"
                                    )
                                }
                            )
                        }
                    } else {
                        items(studentEkskuls, key = { it.id }) { item ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.namaEkskul,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.padding(top = 4.dp)
                                        ) {
                                            Text(
                                                text = "Predikat: ${item.predikat}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        if (item.keterangan.isNotBlank()) {
                                            Text(
                                                text = item.keterangan,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(top = 4.dp)
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { editingItem = item },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit Ekskul")
                                    }
                                    IconButton(
                                        onClick = { onDeleteExtracurricular(item) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = "Hapus Ekskul",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingItem?.let { target ->
        var nama by remember { mutableStateOf(target.namaEkskul) }
        var predikat by remember { mutableStateOf(target.predikat) }
        var keterangan by remember { mutableStateOf(target.keterangan) }
        val presets = listOf("Pramuka", "Seni Tari", "Pencak Silat", "BTQ / Tahfidz", "Futsal", "PMR / UKS")
        val predicates = listOf("Sangat Baik", "Baik", "Cukup", "Kurang")

        AlertDialog(
            onDismissRequest = { editingItem = null },
            title = { Text("Ekstrakurikuler — ${selectedStudent?.namaLengkap.orEmpty()}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { preset ->
                            FilterChip(
                                selected = nama == preset,
                                onClick = { nama = preset },
                                label = { Text(preset) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = nama,
                        onValueChange = { nama = it },
                        label = { Text("Nama Ekstrakurikuler *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Predikat", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        predicates.forEach { pred ->
                            FilterChip(
                                selected = predikat == pred,
                                onClick = { predikat = pred },
                                label = { Text(pred) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = keterangan,
                        onValueChange = { keterangan = it },
                        label = { Text("Keterangan (Opsional)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = nama.isNotBlank(),
                    onClick = {
                        onSaveExtracurricular(
                            target.copy(
                                namaEkskul = nama.trim(),
                                predikat = predikat,
                                keterangan = keterangan.trim()
                            )
                        )
                        editingItem = null
                    }
                ) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { editingItem = null }) { Text("Batal") }
            }
        )
    }
}
