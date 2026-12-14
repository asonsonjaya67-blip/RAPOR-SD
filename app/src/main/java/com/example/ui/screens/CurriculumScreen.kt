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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.UploadFile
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.LearningObjectiveEntity
import com.example.data.local.SubjectEntity
import com.example.ui.RaporUiState
import com.example.ui.components.EmptyStateIllustrationCard
import com.example.ui.components.RaporModuleTopBar
import com.example.util.PhaseHelper

@Composable
fun CurriculumScreen(
    state: RaporUiState,
    onSaveObjective: (LearningObjectiveEntity) -> Unit,
    onDeleteObjective: (LearningObjectiveEntity) -> Unit,
    onImportObjectivesFile: (Context, Uri, SubjectEntity) -> Unit,
    onImportCpTextDocument: (SubjectEntity, String) -> Unit,
    onExportObjectivesFile: (Context, Uri) -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val ctx = state.activeContext
    val fase = PhaseHelper.faseForClass(ctx.classLevel)

    var selectedSubjectId by remember(state.subjects) {
        mutableStateOf(state.subjects.firstOrNull()?.id ?: 0L)
    }
    val selectedSubject = state.subjects.firstOrNull { it.id == selectedSubjectId }
        ?: state.subjects.firstOrNull()

    var editingObjective by remember { mutableStateOf<LearningObjectiveEntity?>(null) }
    var showCpPasteDialog by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null && selectedSubject != null) {
            onImportObjectivesFile(context, uri, selectedSubject)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri ->
        if (uri != null) {
            onExportObjectivesFile(context, uri)
        }
    }

    val filteredObjectives = remember(state.learningObjectives, selectedSubject?.id) {
        if (selectedSubject == null) emptyList()
        else state.learningObjectives.filter { it.subjectId == selectedSubject.id }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            RaporModuleTopBar(
                title = "Input CP, TP & ATP",
                subtitle = "Kelas ${ctx.classLevel} (Fase $fase) • Smt ${PhaseHelper.semesterLabel(ctx.semester)} • CP No. 06/2026",
                onBack = onBack
            )
        },
        floatingActionButton = {
            if (selectedSubject != null) {
                FloatingActionButton(
                    onClick = {
                        editingObjective = LearningObjectiveEntity(
                            schoolId = ctx.schoolId,
                            subjectId = selectedSubject.id,
                            classLevel = ctx.classLevel,
                            fase = fase,
                            semester = ctx.semester,
                            academicYear = ctx.academicYear,
                            tpNumber = "TP ${filteredObjectives.size + 1}",
                            urutan = filteredObjectives.size + 1
                        )
                    },
                    modifier = Modifier.testTag("add_objective_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Tambah CP/TP/ATP")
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
                    .widthIn(max = 860.dp)
            ) {
                // Subject Filter Strip + Import/Export CP 06/2026
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showCpPasteDialog = true },
                            enabled = selectedSubject != null,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("paste_cp_doc_button")
                        ) {
                            Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Tempel Teks CP 06/2026")
                        }
                        OutlinedButton(
                            onClick = {
                                importLauncher.launch(
                                    arrayOf(
                                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                        "text/csv",
                                        "text/plain",
                                        "*/*"
                                    )
                                )
                            },
                            enabled = selectedSubject != null,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("import_cp_file_button")
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Impor File CP/ATP")
                        }
                        OutlinedButton(
                            onClick = {
                                exportLauncher.launch("CP_TP_ATP_Kelas_${ctx.classLevel}_Smt_${ctx.semester}.xlsx")
                            },
                            enabled = state.learningObjectives.isNotEmpty(),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("export_cp_file_button")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Ekspor Excel")
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (filteredObjectives.isEmpty()) {
                        item {
                            EmptyStateIllustrationCard(
                                title = "Belum Ada CP, TP & ATP untuk ${selectedSubject?.namaMapel ?: "Mapel Ini"}",
                                description = "Sesuai kebijakan Kurikulum Merdeka, aplikasi tidak mengarang CP resmi. Silakan impor dokumen CP Nomor 06 Tahun 2026 atau isi CP, TP, dan ATP secara manual khusus untuk Kelas ${ctx.classLevel} (Fase $fase) Semester ${ctx.semester}.",
                                drawableRes = R.drawable.img_curriculum_art,
                                actionLabel = "Isi CP/TP Manual",
                                onAction = {
                                    if (selectedSubject != null) {
                                        editingObjective = LearningObjectiveEntity(
                                            schoolId = ctx.schoolId,
                                            subjectId = selectedSubject.id,
                                            classLevel = ctx.classLevel,
                                            fase = fase,
                                            semester = ctx.semester,
                                            academicYear = ctx.academicYear,
                                            tpNumber = "TP 1",
                                            urutan = 1
                                        )
                                    }
                                }
                            )
                        }
                    } else {
                        items(filteredObjectives, key = { it.id }) { obj ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = obj.tpNumber,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                            Surface(
                                                color = MaterialTheme.colorScheme.secondaryContainer,
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = obj.deepLearningTag,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                        Row {
                                            IconButton(
                                                onClick = { editingObjective = obj },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit TP")
                                            }
                                            IconButton(
                                                onClick = { onDeleteObjective(obj) },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(
                                                    Icons.Default.DeleteOutline,
                                                    contentDescription = "Hapus TP",
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }

                                    if (obj.cpText.isNotBlank()) {
                                        Text(
                                            text = "CP: ${obj.cpText}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "TP: ${obj.tpText}",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    if (obj.atpText.isNotBlank()) {
                                        Text(
                                            text = "ATP: ${obj.atpText}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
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

    editingObjective?.let { target ->
        var tpNumber by remember { mutableStateOf(target.tpNumber) }
        var cpText by remember { mutableStateOf(target.cpText) }
        var tpText by remember { mutableStateOf(target.tpText) }
        var atpText by remember { mutableStateOf(target.atpText) }
        var deepTag by remember { mutableStateOf(target.deepLearningTag) }

        val tags = listOf(
            "Berkesadaran (Mindful)",
            "Bermakna (Meaningful)",
            "Menggembirakan (Joyful)",
            "Pembelajaran Mendalam Terpadu"
        )

        AlertDialog(
            onDismissRequest = { editingObjective = null },
            title = { Text("${selectedSubject?.namaMapel ?: ""} • Kelas ${ctx.classLevel} Fase $fase") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = tpNumber,
                        onValueChange = { tpNumber = it },
                        label = { Text("Nomor TP (mis. TP 1)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = cpText,
                        onValueChange = { cpText = it },
                        label = { Text("Capaian Pembelajaran (CP No. 06/2026)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tpText,
                        onValueChange = { tpText = it },
                        label = { Text("Tujuan Pembelajaran (TP) *") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = atpText,
                        onValueChange = { atpText = it },
                        label = { Text("Alur Tujuan Pembelajaran (ATP)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Pendekatan Pembelajaran Mendalam", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        tags.forEach { t ->
                            FilterChip(
                                selected = deepTag == t,
                                onClick = { deepTag = t },
                                label = { Text(t) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = tpText.isNotBlank() && tpNumber.isNotBlank(),
                    onClick = {
                        onSaveObjective(
                            target.copy(
                                tpNumber = tpNumber.trim(),
                                cpText = cpText.trim(),
                                tpText = tpText.trim(),
                                atpText = atpText.trim(),
                                deepLearningTag = deepTag
                            )
                        )
                        editingObjective = null
                    }
                ) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { editingObjective = null }) { Text("Batal") }
            }
        )
    }

    if (showCpPasteDialog && selectedSubject != null) {
        var docText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCpPasteDialog = false },
            title = { Text("Impor Teks Dokumen CP No. 06 Tahun 2026") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Tempel salinan butir CP/TP dari dokumen CP Nomor 06 Tahun 2026 untuk ${selectedSubject.namaMapel} Kelas ${ctx.classLevel} Fase $fase (1 baris = 1 TP).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = docText,
                        onValueChange = { docText = it },
                        label = { Text("Teks Dokumen CP 06/2026") },
                        minLines = 6,
                        maxLines = 12,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = docText.isNotBlank(),
                    onClick = {
                        onImportCpTextDocument(selectedSubject, docText)
                        showCpPasteDialog = false
                    }
                ) { Text("Impor ke TP/ATP") }
            },
            dismissButton = {
                TextButton(onClick = { showCpPasteDialog = false }) { Text("Batal") }
            }
        )
    }
}
