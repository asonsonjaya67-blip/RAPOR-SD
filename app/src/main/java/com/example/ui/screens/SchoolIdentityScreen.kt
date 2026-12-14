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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.LaunchedEffect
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
import com.example.data.local.SchoolEntity
import com.example.ui.RaporUiState
import com.example.ui.components.RaporModuleTopBar
import com.example.util.MediaHelper

@Composable
fun SchoolIdentityScreen(
    state: RaporUiState,
    onSelectSchool: (Long) -> Unit,
    onSaveSchool: (SchoolEntity, Boolean) -> Unit,
    onDeleteSchool: (SchoolEntity) -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activeSchool = state.activeSchool
    var isCreatingNew by remember { mutableStateOf(false) }

    var namaSekolah by remember { mutableStateOf("") }
    var npsn by remember { mutableStateOf("") }
    var statusSekolah by remember { mutableStateOf("Negeri") }
    var alamatSekolah by remember { mutableStateOf("") }
    var desaKelurahan by remember { mutableStateOf("") }
    var kecamatan by remember { mutableStateOf("") }
    var kabupaten by remember { mutableStateOf("") }
    var provinsi by remember { mutableStateOf("") }
    var kodePos by remember { mutableStateOf("") }
    var namaKepalaSekolah by remember { mutableStateOf("") }
    var nipKepalaSekolah by remember { mutableStateOf("") }
    var namaWaliKelas by remember { mutableStateOf("") }
    var nipWaliKelas by remember { mutableStateOf("") }
    var logoUri by remember { mutableStateOf<String?>(null) }
    var tempatRapor by remember { mutableStateOf("") }
    var tanggalRapor by remember { mutableStateOf("") }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(activeSchool?.id, isCreatingNew) {
        if (isCreatingNew) {
            namaSekolah = ""
            npsn = ""
            statusSekolah = "Negeri"
            alamatSekolah = ""
            desaKelurahan = ""
            kecamatan = ""
            kabupaten = ""
            provinsi = ""
            kodePos = ""
            namaKepalaSekolah = ""
            nipKepalaSekolah = ""
            namaWaliKelas = ""
            nipWaliKelas = ""
            logoUri = null
            tempatRapor = ""
            tanggalRapor = ""
        } else if (activeSchool != null) {
            namaSekolah = activeSchool.namaSekolah
            npsn = activeSchool.npsn
            statusSekolah = activeSchool.statusSekolah
            alamatSekolah = activeSchool.alamatSekolah
            desaKelurahan = activeSchool.desaKelurahan
            kecamatan = activeSchool.kecamatan
            kabupaten = activeSchool.kabupaten
            provinsi = activeSchool.provinsi
            kodePos = activeSchool.kodePos
            namaKepalaSekolah = activeSchool.namaKepalaSekolah
            nipKepalaSekolah = activeSchool.nipKepalaSekolah
            namaWaliKelas = activeSchool.namaWaliKelas
            nipWaliKelas = activeSchool.nipWaliKelas
            logoUri = activeSchool.logoUri
            tempatRapor = activeSchool.tempatRapor
            tanggalRapor = activeSchool.tanggalRapor
        }
    }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            logoUri = MediaHelper.persistPickedImage(context, uri, "school_logo")
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            RaporModuleTopBar(
                title = "Identitas Sekolah",
                subtitle = "Multi-sekolah aktif • Otomatis tampil di semua halaman rapor",
                onBack = onBack,
                actions = {
                    if (!isCreatingNew && activeSchool != null && state.schools.size > 1) {
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("delete_school_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Hapus Sekolah"
                            )
                        }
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 820.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Multi-school switcher
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Daftar Sekolah (${state.schools.size})",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                OutlinedButton(
                                    onClick = { isCreatingNew = !isCreatingNew },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("add_new_school_button")
                                ) {
                                    Icon(Icons.Default.AddBusiness, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(if (isCreatingNew) "Batal Tambah" else "Sekolah Baru")
                                }
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                state.schools.forEach { school ->
                                    val selected = !isCreatingNew && school.id == activeSchool?.id
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            isCreatingNew = false
                                            onSelectSchool(school.id)
                                        },
                                        leadingIcon = if (selected) {
                                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                        } else null,
                                        label = { Text(school.namaSekolah) }
                                    )
                                }
                            }
                        }
                    }
                }

                // School Logo Picker
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                if (!logoUri.isNullOrBlank()) {
                                    AsyncImage(
                                        model = logoUri,
                                        contentDescription = "Logo Sekolah",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.School,
                                            contentDescription = "Belum ada logo sekolah",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Logo Sekolah", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Ditampilkan di kop resmi Rapor Digital dan PDF.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            logoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("pick_school_logo_button")
                                    ) {
                                        Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text("Pilih Logo")
                                    }
                                    if (!logoUri.isNullOrBlank()) {
                                        TextButton(onClick = { logoUri = null }) { Text("Hapus") }
                                    }
                                }
                            }
                        }
                    }
                }

                // School Form Fields
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = namaSekolah,
                            onValueChange = { namaSekolah = it },
                            label = { Text("Nama Sekolah *") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("school_name_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = npsn,
                                onValueChange = { npsn = it },
                                label = { Text("NPSN") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = statusSekolah == "Negeri",
                                    onClick = { statusSekolah = "Negeri" },
                                    label = { Text("Negeri") }
                                )
                                FilterChip(
                                    selected = statusSekolah == "Swasta",
                                    onClick = { statusSekolah = "Swasta" },
                                    label = { Text("Swasta") }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = alamatSekolah,
                            onValueChange = { alamatSekolah = it },
                            label = { Text("Alamat Sekolah") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = desaKelurahan,
                                onValueChange = { desaKelurahan = it },
                                label = { Text("Desa / Kelurahan") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = kecamatan,
                                onValueChange = { kecamatan = it },
                                label = { Text("Kecamatan") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = kabupaten,
                                onValueChange = { kabupaten = it },
                                label = { Text("Kabupaten / Kota") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = provinsi,
                                onValueChange = { provinsi = it },
                                label = { Text("Provinsi") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = kodePos,
                            onValueChange = { kodePos = it },
                            label = { Text("Kode Pos") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = namaKepalaSekolah,
                            onValueChange = { namaKepalaSekolah = it },
                            label = { Text("Nama Kepala Sekolah") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = nipKepalaSekolah,
                            onValueChange = { nipKepalaSekolah = it },
                            label = { Text("NIP Kepala Sekolah") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = namaWaliKelas,
                            onValueChange = { namaWaliKelas = it },
                            label = { Text("Nama Wali Kelas") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = nipWaliKelas,
                            onValueChange = { nipWaliKelas = it },
                            label = { Text("NIP Wali Kelas") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = tempatRapor,
                                onValueChange = { tempatRapor = it },
                                label = { Text("Tempat Pembagian Rapor") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = tanggalRapor,
                                onValueChange = { tanggalRapor = it },
                                label = { Text("Tanggal Pembagian Rapor") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = {
                                if (namaSekolah.isBlank()) return@Button
                                val entity = SchoolEntity(
                                    id = if (isCreatingNew) 0L else (activeSchool?.id ?: 0L),
                                    namaSekolah = namaSekolah.trim(),
                                    npsn = npsn.trim(),
                                    statusSekolah = statusSekolah,
                                    alamatSekolah = alamatSekolah.trim(),
                                    desaKelurahan = desaKelurahan.trim(),
                                    kecamatan = kecamatan.trim(),
                                    kabupaten = kabupaten.trim(),
                                    provinsi = provinsi.trim(),
                                    kodePos = kodePos.trim(),
                                    namaKepalaSekolah = namaKepalaSekolah.trim(),
                                    nipKepalaSekolah = nipKepalaSekolah.trim(),
                                    namaWaliKelas = namaWaliKelas.trim(),
                                    nipWaliKelas = nipWaliKelas.trim(),
                                    logoUri = logoUri,
                                    tempatRapor = tempatRapor.trim(),
                                    tanggalRapor = tanggalRapor.trim()
                                )
                                onSaveSchool(entity, isCreatingNew)
                                isCreatingNew = false
                            },
                            enabled = namaSekolah.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("save_school_button")
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null)
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(if (isCreatingNew) "Tambah Sekolah Baru" else "Simpan Identitas Sekolah")
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm && activeSchool != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Hapus Sekolah?") },
            text = { Text("Seluruh data siswa, mata pelajaran, dan nilai milik '${activeSchool.namaSekolah}' akan ikut terhapus.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteSchool(activeSchool)
                    }
                ) { Text("Hapus", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Batal") }
            }
        )
    }
}
