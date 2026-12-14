package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.data.local.ExtracurricularEntity
import com.example.data.local.SchoolEntity
import com.example.data.local.StudentEntity
import com.example.data.local.StudentGradeEntity
import com.example.data.local.SubjectEntity
import com.example.data.repository.GradeCalculator
import java.io.OutputStream

object RaporPdfExporter {

    private const val PAGE_WIDTH = 595 // A4 ~72dpi
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f

    fun generateStudentReportPdf(
        context: Context,
        outputStream: OutputStream,
        school: SchoolEntity,
        student: StudentEntity,
        classLevel: Int,
        semester: Int,
        academicYear: String,
        subjects: List<SubjectEntity>,
        gradesBySubject: Map<Long, StudentGradeEntity>,
        extracurriculars: List<ExtracurricularEntity>
    ) {
        val document = PdfDocument()
        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create()
        var page = document.startPage(pageInfo)
        var canvas = page.canvas
        var y = MARGIN

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 92, 77)
            textSize = 13f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(40, 48, 45)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val boldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 35, 33)
            textSize = 8.8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 92, 77)
            strokeWidth = 1.5f
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(190, 200, 196)
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        val headerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(232, 244, 239)
            style = Paint.Style.FILL
        }

        // School Logo if available
        val logoBitmap = loadLogoBitmap(context, school.logoUri)
        if (logoBitmap != null) {
            canvas.drawBitmap(
                logoBitmap,
                null,
                Rect(MARGIN.toInt(), y.toInt(), (MARGIN + 46).toInt(), (y + 46).toInt()),
                null
            )
        }

        val headerX = if (logoBitmap != null) MARGIN + 56f else MARGIN
        canvas.drawText(school.namaSekolah.uppercase(), headerX, y + 14f, titlePaint)
        canvas.drawText(
            "NPSN: ${school.npsn.ifBlank { "-" }} • Status: ${school.statusSekolah}",
            headerX,
            y + 28f,
            subtitlePaint
        )
        val addrLine = listOf(
            school.alamatSekolah,
            school.desaKelurahan,
            school.kecamatan,
            school.kabupaten,
            school.provinsi
        ).filter { it.isNotBlank() }.joinToString(", ")
        canvas.drawText(addrLine.ifBlank { "Alamat Sekolah" }.take(82), headerX, y + 40f, subtitlePaint)
        y += 52f
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
        y += 16f

        // Report Title
        val mainTitle = "LAPORAN HASIL BELAJAR (RAPOR) PESERTA DIDIK"
        canvas.drawText(mainTitle, MARGIN, y, boldPaint)
        y += 14f
        canvas.drawText(
            "Kurikulum Merdeka • Kelas $classLevel (Fase ${PhaseHelper.faseForClass(classLevel)}) • Semester ${PhaseHelper.semesterLabel(semester)} • Tahun Pelajaran $academicYear",
            MARGIN,
            y,
            subtitlePaint
        )
        y += 16f

        // Student Identity Box
        canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 54f, borderPaint)
        canvas.drawText("Nama Peserta Didik : ${student.namaLengkap}", MARGIN + 8f, y + 14f, boldPaint)
        canvas.drawText("NIS / NISN : ${student.nis.ifBlank { "-" }} / ${student.nisn.ifBlank { "-" }}", MARGIN + 8f, y + 28f, bodyPaint)
        canvas.drawText("Jenis Kelamin : ${if (student.jenisKelamin == "P") "Perempuan" else "Laki-laki"} • Agama: ${student.agama}", MARGIN + 8f, y + 42f, bodyPaint)
        y += 66f

        // Table Header
        val contentWidth = PAGE_WIDTH - (MARGIN * 2)
        val colNo = 24f
        val colMapel = 135f
        val colNilai = 44f
        val colDesc = contentWidth - colNo - colMapel - colNilai

        fun drawTableHeader(atY: Float): Float {
            canvas.drawRect(MARGIN, atY, PAGE_WIDTH - MARGIN, atY + 22f, headerBgPaint)
            canvas.drawRect(MARGIN, atY, PAGE_WIDTH - MARGIN, atY + 22f, borderPaint)
            canvas.drawText("No", MARGIN + 6f, atY + 14f, boldPaint)
            canvas.drawText("Mata Pelajaran", MARGIN + colNo + 6f, atY + 14f, boldPaint)
            canvas.drawText("Nilai", MARGIN + colNo + colMapel + 8f, atY + 14f, boldPaint)
            canvas.drawText("Capaian Kompetensi", MARGIN + colNo + colMapel + colNilai + 6f, atY + 14f, boldPaint)
            return atY + 22f
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > PAGE_HEIGHT - MARGIN) {
                document.finishPage(page)
                pageNum++
                pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create()
                page = document.startPage(pageInfo)
                canvas = page.canvas
                y = MARGIN
            }
        }

        y = drawTableHeader(y)

        subjects.forEachIndexed { index, subject ->
            val grade = gradesBySubject[subject.id]
            val descText = when {
                grade?.deskripsiManual?.isNotBlank() == true -> grade.deskripsiManual
                grade?.deskripsiOtomatis?.isNotBlank() == true -> grade.deskripsiOtomatis
                else -> "Belum ada deskripsi capaian pembelajaran."
            }
            val descLayout = StaticLayout.Builder
                .obtain(descText, 0, descText.length, bodyPaint, (colDesc - 12f).toInt())
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(1.5f, 1.0f)
                .build()
            val mapelLayout = StaticLayout.Builder
                .obtain(subject.namaMapel, 0, subject.namaMapel.length, bodyPaint, (colMapel - 10f).toInt())
                .build()
            val rowHeight = maxOf(descLayout.height, mapelLayout.height, 20) + 12f

            if (y + rowHeight > PAGE_HEIGHT - MARGIN) {
                document.finishPage(page)
                pageNum++
                pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create()
                page = document.startPage(pageInfo)
                canvas = page.canvas
                y = drawTableHeader(MARGIN)
            }

            canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowHeight, borderPaint)
            canvas.drawLine(MARGIN + colNo, y, MARGIN + colNo, y + rowHeight, borderPaint)
            canvas.drawLine(MARGIN + colNo + colMapel, y, MARGIN + colNo + colMapel, y + rowHeight, borderPaint)
            canvas.drawLine(MARGIN + colNo + colMapel + colNilai, y, MARGIN + colNo + colMapel + colNilai, y + rowHeight, borderPaint)

            canvas.drawText("${index + 1}", MARGIN + 7f, y + 14f, bodyPaint)
            drawStaticLayout(canvas, mapelLayout, MARGIN + colNo + 5f, y + 6f)
            canvas.drawText(
                GradeCalculator.formatScore(grade?.finalScore),
                MARGIN + colNo + colMapel + 11f,
                y + 14f,
                boldPaint
            )
            drawStaticLayout(canvas, descLayout, MARGIN + colNo + colMapel + colNilai + 6f, y + 6f)
            y += rowHeight
        }

        y += 14f
        ensureSpace(90f)
        canvas.drawText("B. EKSTRAKURIKULER", MARGIN, y, boldPaint)
        y += 8f
        if (extracurriculars.isEmpty()) {
            canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 22f, borderPaint)
            canvas.drawText("Belum ada data ekstrakurikuler.", MARGIN + 8f, y + 14f, bodyPaint)
            y += 28f
        } else {
            extracurriculars.forEachIndexed { idx, ex ->
                ensureSpace(24f)
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 20f, borderPaint)
                canvas.drawText(
                    "${idx + 1}. ${ex.namaEkskul} — Predikat: ${ex.predikat}${if (ex.keterangan.isNotBlank()) " (${ex.keterangan})" else ""}",
                    MARGIN + 8f,
                    y + 13f,
                    bodyPaint
                )
                y += 20f
            }
            y += 8f
        }

        ensureSpace(95f)
        canvas.drawText("C. KETIDAKHADIRAN & CATATAN WALI KELAS", MARGIN, y, boldPaint)
        y += 8f
        val noteText = student.catatanWaliKelas.ifBlank {
            "Terus semangat belajar dengan kesadaran, makna, dan kegembiraan."
        }
        canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 48f, borderPaint)
        canvas.drawText(
            "Sakit: ${student.sakit} hari   |   Izin: ${student.izin} hari   |   Tanpa Keterangan: ${student.alpha} hari",
            MARGIN + 8f,
            y + 15f,
            bodyPaint
        )
        canvas.drawText("Catatan: ${noteText.take(92)}", MARGIN + 8f, y + 33f, bodyPaint)
        y += 68f

        // Signatures
        ensureSpace(96f)
        val placeDate = "${school.tempatRapor.ifBlank { school.kabupaten.ifBlank { "Tempat" } }}, ${school.tanggalRapor.ifBlank { "Tanggal Rapor" }}"
        canvas.drawText("Mengetahui,", MARGIN, y, bodyPaint)
        canvas.drawText(placeDate, PAGE_WIDTH - MARGIN - 180f, y, bodyPaint)
        y += 13f
        canvas.drawText("Orang Tua/Wali,", MARGIN, y, bodyPaint)
        canvas.drawText("Wali Kelas $classLevel,", PAGE_WIDTH - MARGIN - 180f, y, bodyPaint)
        y += 42f
        canvas.drawText(student.namaWali.ifBlank { student.namaAyah.ifBlank { "............................" } }, MARGIN, y, boldPaint)
        canvas.drawText(school.namaWaliKelas.ifBlank { "............................" }, PAGE_WIDTH - MARGIN - 180f, y, boldPaint)
        y += 12f
        canvas.drawText("NIP. ${school.nipWaliKelas.ifBlank { "-" }}", PAGE_WIDTH - MARGIN - 180f, y, bodyPaint)
        y += 20f
        canvas.drawText("Mengetahui, Kepala ${school.namaSekolah}", MARGIN + 150f, y, bodyPaint)
        y += 38f
        canvas.drawText(school.namaKepalaSekolah.ifBlank { "............................" }, MARGIN + 150f, y, boldPaint)
        y += 12f
        canvas.drawText("NIP. ${school.nipKepalaSekolah.ifBlank { "-" }}", MARGIN + 150f, y, bodyPaint)

        document.finishPage(page)
        document.writeTo(outputStream)
        document.close()
    }

    private fun drawStaticLayout(canvas: Canvas, layout: StaticLayout, x: Float, y: Float) {
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun loadLogoBitmap(context: Context, uriStr: String?): Bitmap? {
        if (uriStr.isNullOrBlank()) return null
        return try {
            context.contentResolver.openInputStream(Uri.parse(uriStr))?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        } catch (_: Exception) {
            null
        }
    }
}
