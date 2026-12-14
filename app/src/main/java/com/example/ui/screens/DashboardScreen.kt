package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.repository.GradeCalculator
import com.example.ui.RaporUiState
import com.example.ui.components.AcademicContextBar
import com.example.ui.navigation.RaporRoutes
import com.example.util.PhaseHelper

private data class ModuleShortcut(
    val number: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val route: String,
    val testTag: String
)

@Composable
fun DashboardScreen(
    state: RaporUiState,
    onSelectSchool: (Long) -> Unit,
    onSelectClass: (Int) -> Unit,
    onSelectSemester: (Int) -> Unit,
    onSelectAcademicYear: (String) -> Unit,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val school = state.activeSchool
    val ctx = state.activeContext
    val fase = PhaseHelper.faseForClass(ctx.classLevel)

    val shortcuts = listOf(
        ModuleShortcut(
            "2", "Identitas Sekolah",
            "Profil sekolah, kepala sekolah, wali kelas & logo",
            Icons.Default.School, RaporRoutes.ROUTE_SCHOOL, "module_school"
        ),
        ModuleShortcut(
            "3", "Data Peserta Didik",
            "Biodata, foto, impor & ekspor Excel, isi massal",
            Icons.Default.Groups, RaporRoutes.ROUTE_STUDENTS, "module_students"
        ),
        ModuleShortcut(
            "4", "Mata Pelajaran",
            "Atur mapel kelas, muatan lokal & urutan rapor",
            Icons.AutoMirrored.Filled.MenuBook, RaporRoutes.ROUTE_SUBJECTS, "module_subjects"
        ),
        ModuleShortcut(
            "5", "Input CP, TP & ATP",
            "CP No. 06/2026, TP, ATP & pembelajaran mendalam",
            Icons.Default.MenuBook, RaporRoutes.ROUTE_CURRICULUM, "module_curriculum"
        ),
        ModuleShortcut(
            "6", "Input Nilai",
            "Formatif TP, sumatif materi, SAS & bobot sekolah",
            Icons.Default.EditNote, RaporRoutes.ROUTE_GRADES, "module_grades"
        ),
        ModuleShortcut(
            "7", "Deskripsi Otomatis",
            "Sintesis deskripsi capaian & sunting manual",
            Icons.Default.AutoAwesome, RaporRoutes.ROUTE_DESCRIPTIONS, "module_descriptions"
        ),
        ModuleShortcut(
            "8", "Rekap & Rapor PDF",
            "Rekap nilai kelas, ekspor Excel & cetak rapor PDF",
            Icons.Default.TableChart, RaporRoutes.ROUTE_RECAP, "module_recap"
        ),
        ModuleShortcut(
            "9", "Ekstrakurikuler",
            "Kegiatan ekstrakurikuler & predikat siswa",
            Icons.Default.EmojiEvents, RaporRoutes.ROUTE_EXTRACURRICULAR, "module_ekskul"
        )
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero App Branding Banner
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_dashboard_banner),
                            contentDescription = "Ilustrasi Rapor Digital SD",
                            modifier = Modifier
                                .matchParentSize(),
                            contentScale = ContentScale.Crop,
                            alpha = 0.24f
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_launcher_logo),
                                    contentDescription = "Logo Rapor Digital SD",
                                    modifier = Modifier
                                        .size(58.dp)
                                        .clip(RoundedCornerShape(16.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "RAPOR DIGITAL SD – ASON SONJAYA",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Kurikulum Merdeka • CP No. 06 Tahun 2026 • Pembelajaran Mendalam",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.88f)
                                    )
                                }
                            }

                            Surface(
                                color = Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Badge,
                                            contentDescription = null,
                                            tint = Color(0xFFFFE0B8),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Pembuat: Ason Sonjaya",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White
                                        )
                                    }
                                    Text(
                                        text = "Berkesadaran • Bermakna • Menggembirakan",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFFFE0B8),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Multi-school, Class, Semester, Academic Year Selector
            item {
                AcademicContextBar(
                    schools = state.schools,
                    activeSchool = school,
                    context = ctx,
                    onSelectSchool = onSelectSchool,
                    onSelectClass = onSelectClass,
                    onSelectSemester = onSelectSemester,
                    onSelectAcademicYear = onSelectAcademicYear
                )
            }

            // Key Metrics Row + Report Completion Progress
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Progres Pengisian Rapor",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "${school?.namaSekolah ?: "-"} • Kelas ${ctx.classLevel} (Fase $fase) • ${PhaseHelper.semesterLabel(ctx.semester)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "${state.overallProgressPercent}%",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { state.overallProgressPercent / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DashboardStatChip(
                                label = "Siswa Aktif",
                                value = "${state.students.size}",
                                modifier = Modifier.weight(1f)
                            )
                            DashboardStatChip(
                                label = "Mata Pelajaran",
                                value = "${state.subjects.size}",
                                modifier = Modifier.weight(1f)
                            )
                            DashboardStatChip(
                                label = "CP/TP/ATP",
                                value = "${state.learningObjectives.size}",
                                modifier = Modifier.weight(1f)
                            )
                            DashboardStatChip(
                                label = "TA Aktif",
                                value = ctx.academicYear,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Subject Grade Completion Statistics
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Assessment,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Statistik Kelengkapan Nilai per Mapel",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        if (state.students.isEmpty()) {
                            Text(
                                text = "Belum ada peserta didik di Kelas ${ctx.classLevel} TA ${ctx.academicYear}. Tambahkan siswa di modul Data Peserta Didik untuk melihat progres nilai.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            state.subjectStats.forEach { stat ->
                                val ratio = if (stat.totalStudents == 0) 0f
                                else (stat.gradedCount.toFloat() / stat.totalStudents).coerceIn(0f, 1f)
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = stat.subject.namaMapel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${stat.gradedCount}/${stat.totalStudents} • Rata ${GradeCalculator.formatScore(stat.averageScore)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { ratio },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Module Directory Grid
            item {
                Text(
                    text = "Menu Utama Modul Rapor",
                    style = MaterialTheme.typography.headlineSmall
                )
            }

            items(shortcuts.chunked(2).size) { rowIndex ->
                val pair = shortcuts.chunked(2)[rowIndex]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { item ->
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onNavigate(item.route) }
                                .testTag(item.testTag),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ),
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
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = item.title,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        shape = CircleShape
                                    ) {
                                        Text(
                                            text = item.number,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardStatChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
