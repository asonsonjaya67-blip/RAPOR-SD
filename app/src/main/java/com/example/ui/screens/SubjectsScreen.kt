package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import com.example.data.local.SubjectEntity
import com.example.ui.RaporUiState
import com.example.ui.components.EmptyStateIllustrationCard
import com.example.ui.components.RaporModuleTopBar
import com.example.util.PhaseHelper

@Composable
fun SubjectsScreen(
    state: RaporUiState,
    onSaveSubject: (SubjectEntity) -> Unit,
    onMoveSubject: (SubjectEntity, Boolean) -> Unit,
    onDeleteSubject: (SubjectEntity) -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val ctx = state.activeContext
    var editingSubject by remember { mutableStateOf<SubjectEntity?>(null) }

    Scaffold(
        modifier = modifier,
        topBar = {
            RaporModuleTopBar(
                title = "Pengaturan Mata Pelajaran",
                subtitle = "Kelas ${ctx.classLevel} (Fase ${PhaseHelper.faseForClass(ctx.classLevel)}) • Tidak dikunci, bebas atur urutan",
                onBack = onBack
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingSubject = SubjectEntity(
                        schoolId = ctx.schoolId,
                        classLevel = ctx.classLevel,
                        namaMapel = "",
                        kodeMapel = "",
                        isMuatanLokal = false,
                        urutan = state.subjects.size + 1
                    )
                },
                modifier = Modifier.testTag("add_subject_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Tambah Mata Pelajaran")
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 820.dp),
                contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (state.subjects.isEmpty()) {
                    item {
                        EmptyStateIllustrationCard(
                            title = "Daftar Mata Pelajaran Kosong",
                            description = "Tambahkan mata pelajaran Kurikulum Merdeka dan Muatan Lokal sesuai kebutuhan Kelas ${ctx.classLevel}.",
                            icon = Icons.AutoMirrored.Filled.MenuBook
                        )
                    }
                } else {
                    itemsIndexed(state.subjects, key = { _, s -> s.id }) { idx, subject ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = subject.namaMapel,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (subject.kodeMapel.isNotBlank()) {
                                            Text(
                                                text = "Kode: ${subject.kodeMapel}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (subject.isMuatanLokal) {
                                            Text(
                                                text = "• Muatan Lokal",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = { onMoveSubject(subject, true) },
                                    enabled = idx > 0,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.ArrowUpward, contentDescription = "Naikkan Urutan")
                                }
                                IconButton(
                                    onClick = { onMoveSubject(subject, false) },
                                    enabled = idx < state.subjects.lastIndex,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.ArrowDownward, contentDescription = "Turunkan Urutan")
                                }
                                IconButton(
                                    onClick = { editingSubject = subject },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit Mapel")
                                }
                                IconButton(
                                    onClick = { onDeleteSubject(subject) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = "Hapus Mapel",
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

    editingSubject?.let { target ->
        var nama by remember { mutableStateOf(target.namaMapel) }
        var kode by remember { mutableStateOf(target.kodeMapel) }
        var isMulok by remember { mutableStateOf(target.isMuatanLokal) }

        AlertDialog(
            onDismissRequest = { editingSubject = null },
            title = { Text(if (target.id == 0L) "Tambah Mata Pelajaran" else "Edit Mata Pelajaran") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nama,
                        onValueChange = { nama = it },
                        label = { Text("Nama Mata Pelajaran *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = kode,
                        onValueChange = { kode = it },
                        label = { Text("Singkatan / Kode (mis. MTK)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Termasuk Muatan Lokal?", style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.size(8.dp))
                        Switch(checked = isMulok, onCheckedChange = { isMulok = it })
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = nama.isNotBlank(),
                    onClick = {
                        onSaveSubject(
                            target.copy(
                                namaMapel = nama.trim(),
                                kodeMapel = kode.trim().uppercase(),
                                isMuatanLokal = isMulok
                            )
                        )
                        editingSubject = null
                    }
                ) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { editingSubject = null }) { Text("Batal") }
            }
        )
    }
}
