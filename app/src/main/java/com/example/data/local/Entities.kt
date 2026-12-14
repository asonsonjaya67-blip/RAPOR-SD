package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "schools")
data class SchoolEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val namaSekolah: String,
    val npsn: String = "",
    val statusSekolah: String = "Negeri",
    val alamatSekolah: String = "",
    val desaKelurahan: String = "",
    val kecamatan: String = "",
    val kabupaten: String = "",
    val provinsi: String = "",
    val kodePos: String = "",
    val namaKepalaSekolah: String = "",
    val nipKepalaSekolah: String = "",
    val namaWaliKelas: String = "",
    val nipWaliKelas: String = "",
    val logoUri: String? = null,
    val tempatRapor: String = "",
    val tanggalRapor: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "class_configs",
    foreignKeys = [
        ForeignKey(
            entity = SchoolEntity::class,
            parentColumns = ["id"],
            childColumns = ["schoolId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("schoolId")]
)
data class ClassConfigEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val schoolId: Long,
    val classLevel: Int, // 1..6
    val semester: Int, // 1 = Ganjil, 2 = Genap
    val academicYear: String, // e.g. "2025/2026"
    val targetStudentCount: Int = 28,
    val formulaMode: String = FORMULA_WEIGHTED_ALL,
    val weightFormative: Int = 30,
    val weightSummativeScope: Int = 35,
    val weightSummativeSemester: Int = 35,
    val kktpThreshold: Int = 75,
    val cpDocumentReference: String = "Keputusan BSKAP / Dokumen CP No. 06 Tahun 2026"
) {
    companion object {
        const val FORMULA_WEIGHTED_ALL = "WEIGHTED_ALL"
        const val FORMULA_SUMMATIVE_ONLY = "SUMMATIVE_ONLY"
        const val FORMULA_AVERAGE_EQUAL = "AVERAGE_EQUAL"
    }
}

@Entity(
    tableName = "students",
    foreignKeys = [
        ForeignKey(
            entity = SchoolEntity::class,
            parentColumns = ["id"],
            childColumns = ["schoolId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("schoolId")]
)
data class StudentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val schoolId: Long,
    val classLevel: Int,
    val academicYear: String,
    val nomorUrut: Int,
    val namaLengkap: String,
    val nisn: String = "",
    val nis: String = "",
    val jenisKelamin: String = "L", // L or P
    val tempatTanggalLahir: String = "",
    val agama: String = "Islam",
    val alamat: String = "",
    val namaAyah: String = "",
    val namaIbu: String = "",
    val pekerjaanOrangTua: String = "",
    val alamatOrangTua: String = "",
    val namaWali: String = "",
    val photoUri: String? = null,
    val sakit: Int = 0,
    val izin: Int = 0,
    val alpha: Int = 0,
    val catatanWaliKelas: String = ""
)

@Entity(
    tableName = "subjects",
    foreignKeys = [
        ForeignKey(
            entity = SchoolEntity::class,
            parentColumns = ["id"],
            childColumns = ["schoolId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("schoolId")]
)
data class SubjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val schoolId: Long,
    val classLevel: Int,
    val namaMapel: String,
    val kodeMapel: String = "",
    val isMuatanLokal: Boolean = false,
    val urutan: Int = 1
)

@Entity(
    tableName = "learning_objectives",
    foreignKeys = [
        ForeignKey(
            entity = SchoolEntity::class,
            parentColumns = ["id"],
            childColumns = ["schoolId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("schoolId"), Index("subjectId")]
)
data class LearningObjectiveEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val schoolId: Long,
    val subjectId: Long,
    val classLevel: Int,
    val fase: String, // A, B, C
    val semester: Int, // 1 or 2
    val academicYear: String,
    val cpText: String = "",
    val tpNumber: String = "TP 1",
    val tpText: String = "",
    val atpText: String = "",
    val deepLearningTag: String = "Bermakna & Berkesadaran",
    val urutan: Int = 1
)

@Entity(
    tableName = "student_grades",
    foreignKeys = [
        ForeignKey(
            entity = StudentEntity::class,
            parentColumns = ["id"],
            childColumns = ["studentId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("schoolId"), Index("studentId"), Index("subjectId")]
)
data class StudentGradeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val schoolId: Long,
    val studentId: Long,
    val subjectId: Long,
    val classLevel: Int,
    val semester: Int,
    val academicYear: String,
    val tpScoresJson: String = "{}", // JSON object e.g. {"TP 1":85,"TP 2":90}
    val salmScoresJson: String = "{}", // JSON object e.g. {"LM 1":82,"LM 2":88}
    val sasScore: Int? = null,
    val finalScore: Double? = null,
    val deskripsiOtomatis: String = "",
    val deskripsiManual: String = "",
    val isDescriptionEdited: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "extracurriculars",
    foreignKeys = [
        ForeignKey(
            entity = StudentEntity::class,
            parentColumns = ["id"],
            childColumns = ["studentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("schoolId"), Index("studentId")]
)
data class ExtracurricularEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val schoolId: Long,
    val studentId: Long,
    val classLevel: Int,
    val semester: Int,
    val academicYear: String,
    val namaEkskul: String,
    val predikat: String = "Baik", // Sangat Baik, Baik, Cukup, Kurang
    val keterangan: String = ""
)
