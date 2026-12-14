package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.StudentEntity
import com.example.ui.RaporUiState
import com.example.ui.components.EmptyStateIllustrationCard
import com.example.ui.components.RaporModuleTopBar
import com.example.util.MediaHelper

@Composable
fun StudentsScreen(
    state: RaporUiState,
    onSaveStudent: (StudentEntity) -> Unit,
    onSaveStudentsBatch: (List<StudentEntity>) -> Unit,
    onDeleteStudent: (StudentEntity) -> Unit,
    onImportExcel: (android.content.Context, android.net.Uri) -> Unit,
    onExportExcel: (android.content.Context, android.net.Uri) -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val ctx = state.activeContext
    var searchQuery by remember { mutableStateOf("") }
    var editingStudent by remember { mutableStateOf<StudentEntity?>(null) }
    var showBulkDialog by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportExcel(context, uri)
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri ->
        if (uri != null) onExportExcel(context, uri)
    }

    val filteredStudents = remember(state.students, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) state.students
        else state.students.filter {
            it.namaLengkap.lowercase().contains(q) ||
                it.nisn.lowercase().contains(q) ||
                it.nis.lowercase().contains(q)
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            RaporModuleTopBar(
                title = "Data Peserta Didik",
                subtitle = "Kelas ${ctx.classLevel} • TA ${ctx.academicYear} • ${state.students.size} siswa",
                onBack = onBack
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingStudent = StudentEntity(
                        schoolId = ctx.schoolId,
                        classLevel = ctx.classLevel,
                        academicYear = ctx.academicYear,
                        nomorUrut = state.students.size + 1,
                        namaLengkap = ""
                    )
                },
                modifier = Modifier.testTag("add_student_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Tambah Siswa")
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
                // Search & Excel/Bulk Action Bar
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Cari nama siswa, NISN, atau NIS") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("student_search_input")
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showBulkDialog = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("bulk_add_students_button")
                        ) {
                            Icon(Icons.Default.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Isi Massal")
                        }
                        OutlinedButton(
                            onClick = {
                                importLauncher.launch(
                                    arrayOf(
                                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                        "text/csv",
                                        "text/comma-separated-values",
                                        "text/plain",
                                        "*/*"
                                    )
                                )
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("import_students_excel_button")
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Impor Excel/CSV")
                        }
                        OutlinedButton(
                            onClick = {
                                exportLauncher.launch("Data_Siswa_Kelas_${ctx.classLevel}.xlsx")
                            },
                            enabled = state.students.isNotEmpty(),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("export_students_excel_button")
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
                    if (filteredStudents.isEmpty()) {
                        item {
                            EmptyStateIllustrationCard(
                                title = if (state.students.isEmpty()) "Belum Ada Peserta Didik" else "Siswa Tidak Ditemukan",
                                description = if (state.students.isEmpty()) {
                                    "Tambahkan peserta didik satu per satu, gunakan Isi Massal, atau impor langsung dari file Excel (.xlsx / .csv)."
                                } else {
                                    "Tidak ada data yang cocok dengan kata kunci '$searchQuery'."
                                },
                                icon = Icons.Default.Groups,
                                actionLabel = if (state.students.isEmpty()) "Isi Data Massal" else null,
                                onAction = if (state.students.isEmpty()) ({ showBulkDialog = true }) else null
                            )
                        }
                    } else {
                        items(filteredStudents, key = { it.id }) { student ->
                            StudentCard(
                                student = student,
                                onEdit = { editingStudent = student },
                                onDelete = { onDeleteStudent(student) }
                            )
                        }
                    }
                }
            }
        }
    }

    editingStudent?.let { target ->
        StudentEditorDialog(
            initial = target,
            onDismiss = { editingStudent = null },
            onSave = { updated ->
                onSaveStudent(updated)
                editingStudent = null
            }
        )
    }

    if (showBulkDialog) {
        BulkStudentsDialog(
            schoolId = ctx.schoolId,
            classLevel = ctx.classLevel,
            academicYear = ctx.academicYear,
            startingOrder = state.students.size + 1,
            onDismiss = { showBulkDialog = false },
            onSaveBatch = { list ->
                onSaveStudentsBatch(list)
                showBulkDialog = false
            }
        )
    }
}

@Composable
private fun StudentCard(
    student: StudentEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                if (!student.photoUri.isNullOrBlank()) {
                    AsyncImage(
                        model = student.photoUri,
                        contentDescription = "Foto ${student.namaLengkap}",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${student.nomorUrut}. ${student.namaLengkap}",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "NISN: ${student.nisn.ifBlank { "-" }} • NIS: ${student.nis.ifBlank { "-" }} • ${if (student.jenisKelamin == "P") "Perempuan" else "Laki-laki"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (student.namaAyah.isNotBlank() || student.namaIbu.isNotBlank()) {
                    Text(
                        text = "Ortu: ${listOf(student.namaAyah, student.namaIbu).filter { it.isNotBlank() }.joinToString(" / ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(
                onClick = onEdit,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Default.Edit, contentDescription = "Edit Siswa")
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    Icons.Default.DeleteOutline,
                    contentDescription = "Hapus Siswa",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun StudentEditorDialog(
    initial: StudentEntity,
    onDismiss: () -> Unit,
    onSave: (StudentEntity) -> Unit
) {
    val context = LocalContext.current
    var nomorUrut by remember { mutableStateOf(initial.nomorUrut.toString()) }
    var namaLengkap by remember { mutableStateOf(initial.namaLengkap) }
    var nisn by remember { mutableStateOf(initial.nisn) }
    var nis by remember { mutableStateOf(initial.nis) }
    var jenisKelamin by remember { mutableStateOf(initial.jenisKelamin) }
    var ttl by remember { mutableStateOf(initial.tempatTanggalLahir) }
    var agama by remember { mutableStateOf(initial.agama) }
    var alamat by remember { mutableStateOf(initial.alamat) }
    var namaAyah by remember { mutableStateOf(initial.namaAyah) }
    var namaIbu by remember { mutableStateOf(initial.namaIbu) }
    var pekerjaanOrtu by remember { mutableStateOf(initial.pekerjaanOrangTua) }
    var alamatOrtu by remember { mutableStateOf(initial.alamatOrangTua) }
    var namaWali by remember { mutableStateOf(initial.namaWali) }
    var photoUri by remember { mutableStateOf(initial.photoUri) }
    var sakit by remember { mutableStateOf(initial.sakit.toString()) }
    var izin by remember { mutableStateOf(initial.izin.toString()) }
    var alpha by remember { mutableStateOf(initial.alpha.toString()) }
    var catatan by remember { mutableStateOf(initial.catatanWaliKelas) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            photoUri = MediaHelper.persistPickedImage(context, uri, "student_photo")
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id == 0L) "Tambah Peserta Didik" else "Edit Peserta Didik") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    ) {
                        Text(if (photoUri == null) "Pilih Foto (Opsional)" else "Ganti Foto")
                    }
                    if (photoUri != null) {
                        TextButton(onClick = { photoUri = null }) { Text("Hapus Foto") }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = nomorUrut,
                        onValueChange = { nomorUrut = it.filter { c -> c.isDigit() } },
                        label = { Text("No Urut") },
                        singleLine = true,
                        modifier = Modifier.weight(0.35f)
                    )
                    OutlinedTextField(
                        value = namaLengkap,
                        onValueChange = { namaLengkap = it },
                        label = { Text("Nama Lengkap *") },
                        singleLine = true,
                        modifier = Modifier.weight(0.65f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = nisn,
                        onValueChange = { nisn = it },
                        label = { Text("NISN") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = nis,
                        onValueChange = { nis = it },
                        label = { Text("NIS") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = jenisKelamin == "L",
                        onClick = { jenisKelamin = "L" },
                        label = { Text("Laki-laki (L)") }
                    )
                    FilterChip(
                        selected = jenisKelamin == "P",
                        onClick = { jenisKelamin = "P" },
                        label = { Text("Perempuan (P)") }
                    )
                }
                OutlinedTextField(
                    value = ttl,
                    onValueChange = { ttl = it },
                    label = { Text("Tempat, Tanggal Lahir") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = agama,
                    onValueChange = { agama = it },
                    label = { Text("Agama") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = alamat,
                    onValueChange = { alamat = it },
                    label = { Text("Alamat Siswa") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = namaAyah,
                        onValueChange = { namaAyah = it },
                        label = { Text("Nama Ayah") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = namaIbu,
                        onValueChange = { namaIbu = it },
                        label = { Text("Nama Ibu") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = pekerjaanOrtu,
                    onValueChange = { pekerjaanOrtu = it },
                    label = { Text("Pekerjaan Orang Tua") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = alamatOrtu,
                    onValueChange = { alamatOrtu = it },
                    label = { Text("Alamat Orang Tua") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = namaWali,
                    onValueChange = { namaWali = it },
                    label = { Text("Nama Wali (Jika Ada)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Ketidakhadiran & Catatan Rapor", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sakit,
                        onValueChange = { sakit = it.filter { c -> c.isDigit() } },
                        label = { Text("Sakit") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = izin,
                        onValueChange = { izin = it.filter { c -> c.isDigit() } },
                        label = { Text("Izin") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = alpha,
                        onValueChange = { alpha = it.filter { c -> c.isDigit() } },
                        label = { Text("Alpha") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = catatan,
                    onValueChange = { catatan = it },
                    label = { Text("Catatan Wali Kelas") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = namaLengkap.isNotBlank(),
                onClick = {
                    onSave(
                        initial.copy(
                            nomorUrut = nomorUrut.toIntOrNull() ?: initial.nomorUrut,
                            namaLengkap = namaLengkap.trim(),
                            nisn = nisn.trim(),
                            nis = nis.trim(),
                            jenisKelamin = jenisKelamin,
                            tempatTanggalLahir = ttl.trim(),
                            agama = agama.trim().ifEmpty { "Islam" },
                            alamat = alamat.trim(),
                            namaAyah = namaAyah.trim(),
                            namaIbu = namaIbu.trim(),
                            pekerjaanOrangTua = pekerjaanOrtu.trim(),
                            alamatOrangTua = alamatOrtu.trim(),
                            namaWali = namaWali.trim(),
                            photoUri = photoUri,
                            sakit = sakit.toIntOrNull() ?: 0,
                            izin = izin.toIntOrNull() ?: 0,
                            alpha = alpha.toIntOrNull() ?: 0,
                            catatanWaliKelas = catatan.trim()
                        )
                    )
                }
            ) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun BulkStudentsDialog(
    schoolId: Long,
    classLevel: Int,
    academicYear: String,
    startingOrder: Int,
    onDismiss: () -> Unit,
    onSaveBatch: (List<StudentEntity>) -> Unit
) {
    var bulkText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pengisian Data Siswa Secara Massal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Masukkan satu siswa per baris dengan format:\nNama Lengkap; NISN; NIS; L/P; Agama\n(atau cukup Nama Lengkap saja per baris).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = bulkText,
                    onValueChange = { bulkText = it },
                    label = { Text("Daftar Siswa") },
                    placeholder = { Text("Contoh:\nAhmad Fauzi; 0154321001; 2401; L; Islam\nSiti Aisyah; 0154321002; 2402; P; Islam") },
                    minLines = 6,
                    maxLines = 12,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = bulkText.isNotBlank(),
                onClick = {
                    val lines = bulkText.lines().map { it.trim() }.filter { it.isNotBlank() }
                    val entities = lines.mapIndexedNotNull { idx, line ->
                        val parts = line.split(";", ",", "\t").map { it.trim() }
                        val nama = parts.getOrNull(0).orEmpty()
                        if (nama.isBlank()) return@mapIndexedNotNull null
                        StudentEntity(
                            schoolId = schoolId,
                            classLevel = classLevel,
                            academicYear = academicYear,
                            nomorUrut = startingOrder + idx,
                            namaLengkap = nama,
                            nisn = parts.getOrNull(1).orEmpty(),
                            nis = parts.getOrNull(2).orEmpty(),
                            jenisKelamin = parts.getOrNull(3).orEmpty().uppercase().let { if (it.startsWith("P")) "P" else "L" },
                            agama = parts.getOrNull(4).orEmpty().ifEmpty { "Islam" }
                        )
                    }
                    onSaveBatch(entities)
                }
            ) { Text("Simpan Semua") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
