package com.example.util

import android.content.Context
import android.net.Uri
import android.util.Xml
import com.example.data.local.LearningObjectiveEntity
import com.example.data.local.SchoolEntity
import com.example.data.local.StudentEntity
import com.example.data.local.StudentGradeEntity
import com.example.data.local.SubjectEntity
import com.example.data.repository.GradeCalculator
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Pure-Kotlin Excel (.xlsx) & CSV codec using standard Java ZipInputStream/ZipOutputStream
 * and Android XmlPullParser so teachers can import/export real .xlsx and .csv spreadsheets
 * without heavy third-party dependencies.
 */
object ExcelCodec {

    fun writeXlsxTable(
        outputStream: OutputStream,
        sheetName: String,
        headers: List<String>,
        rows: List<List<String>>
    ) {
        val allRows = listOf(headers) + rows
        val safeSheetName = sheetName.replace(Regex("[\\\\/*?:\\[\\]]"), " ").take(31).ifBlank { "Data" }

        ZipOutputStream(outputStream).use { zip ->
            zip.putNextEntry(ZipEntry("[Content_Types].xml"))
            zip.write(
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
</Types>""".toByteArray(Charsets.UTF_8)
            )
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("_rels/.rels"))
            zip.write(
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>""".toByteArray(Charsets.UTF_8)
            )
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("xl/workbook.xml"))
            zip.write(
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="${escapeXml(safeSheetName)}" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>""".toByteArray(Charsets.UTF_8)
            )
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("xl/_rels/workbook.xml.rels"))
            zip.write(
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
</Relationships>""".toByteArray(Charsets.UTF_8)
            )
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("xl/worksheets/sheet1.xml"))
            val sb = StringBuilder()
            sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
            allRows.forEachIndexed { rowIdx, row ->
                val rNum = rowIdx + 1
                sb.append("<row r=\"$rNum\">")
                row.forEachIndexed { colIdx, cellValue ->
                    val cellRef = "${columnName(colIdx)}$rNum"
                    val numeric = cellValue.toDoubleOrNull()
                    if (rowIdx > 0 && numeric != null && !cellValue.startsWith("0") && cellValue.length <= 8) {
                        sb.append("<c r=\"$cellRef\"><v>$cellValue</v></c>")
                    } else {
                        sb.append("<c r=\"$cellRef\" t=\"inlineStr\"><is><t>${escapeXml(cellValue)}</t></is></c>")
                    }
                }
                sb.append("</row>")
            }
            sb.append("</sheetData></worksheet>")
            zip.write(sb.toString().toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
    }

    fun readSpreadsheetRows(context: Context, uri: Uri): List<List<String>> {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri).orEmpty().lowercase()
        val uriString = uri.toString().lowercase()
        val isZipSpreadsheet = mime.contains("spreadsheet") ||
            mime.contains("zip") ||
            uriString.endsWith(".xlsx") ||
            uriString.endsWith(".xlsm")

        if (isZipSpreadsheet) {
            resolver.openInputStream(uri)?.use { stream ->
                val xlsxRows = parseXlsx(stream)
                if (xlsxRows.isNotEmpty()) return xlsxRows
            }
        }

        // Fallback to CSV / TSV / semicolon-delimited text
        resolver.openInputStream(uri)?.use { stream ->
            return parseDelimitedText(stream)
        }
        return emptyList()
    }

    private fun parseXlsx(inputStream: InputStream): List<List<String>> {
        val sharedStrings = mutableListOf<String>()
        var sheetXmlBytes: ByteArray? = null

        ZipInputStream(inputStream).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                val name = entry.name.lowercase()
                if (name == "xl/sharedstrings.xml") {
                    val bytes = zip.readBytes()
                    sharedStrings.addAll(parseSharedStrings(bytes.inputStream()))
                } else if (name.startsWith("xl/worksheets/sheet") && name.endsWith(".xml") && sheetXmlBytes == null) {
                    sheetXmlBytes = zip.readBytes()
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        val bytes = sheetXmlBytes ?: return emptyList()
        return parseWorksheetXml(bytes.inputStream(), sharedStrings)
    }

    private fun parseSharedStrings(stream: InputStream): List<String> {
        val strings = mutableListOf<String>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(stream, "UTF-8")
        var inSi = false
        val currentText = StringBuilder()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    if (parser.name == "si") {
                        inSi = true
                        currentText.clear()
                    } else if (inSi && parser.name == "t") {
                        currentText.append(parser.nextText())
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "si") {
                        strings.add(currentText.toString())
                        inSi = false
                    }
                }
            }
            event = parser.next()
        }
        return strings
    }

    private fun parseWorksheetXml(stream: InputStream, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(stream, "UTF-8")

        var currentRow = mutableMapOf<Int, String>()
        var currentColIdx = 0
        var currentCellType = ""
        var currentCellValue = ""
        var inCell = false

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "row" -> {
                            currentRow = mutableMapOf()
                            currentColIdx = 0
                        }
                        "c" -> {
                            inCell = true
                            val ref = parser.getAttributeValue(null, "r")
                            currentColIdx = if (ref != null) parseColumnIndex(ref) else currentColIdx
                            currentCellType = parser.getAttributeValue(null, "t").orEmpty()
                            currentCellValue = ""
                        }
                        "v" -> if (inCell) {
                            val raw = parser.nextText()
                            currentCellValue = if (currentCellType == "s") {
                                val idx = raw.toIntOrNull()
                                if (idx != null && idx in sharedStrings.indices) sharedStrings[idx] else raw
                            } else {
                                raw
                            }
                        }
                        "t" -> if (inCell && currentCellType == "inlineStr") {
                            currentCellValue = parser.nextText()
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "c" -> {
                            currentRow[currentColIdx] = currentCellValue.trim()
                            currentColIdx++
                            inCell = false
                        }
                        "row" -> {
                            if (currentRow.isNotEmpty()) {
                                val maxCol = currentRow.keys.maxOrNull() ?: 0
                                val rowList = (0..maxCol).map { currentRow[it].orEmpty() }
                                if (rowList.any { it.isNotBlank() }) {
                                    rows.add(rowList)
                                }
                            }
                        }
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun parseDelimitedText(stream: InputStream): List<List<String>> {
        val lines = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readLines()
            .filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()
        val first = lines.first()
        val delimiter = when {
            first.count { it == '\t' } >= first.count { it == ',' } && first.contains('\t') -> '\t'
            first.count { it == ';' } > first.count { it == ',' } -> ';'
            else -> ','
        }
        return lines.map { splitCsvLine(it, delimiter) }
    }

    private fun splitCsvLine(line: String, delimiter: Char): List<String> {
        val result = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            if (ch == '"') {
                if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                    sb.append('"')
                    i++
                } else {
                    inQuotes = !inQuotes
                }
            } else if (ch == delimiter && !inQuotes) {
                result.add(sb.toString().trim())
                sb.clear()
            } else {
                sb.append(ch)
            }
            i++
        }
        result.add(sb.toString().trim())
        return result
    }

    fun exportStudentsXlsx(
        outputStream: OutputStream,
        schoolName: String,
        classLevel: Int,
        students: List<StudentEntity>
    ) {
        val headers = listOf(
            "No Urut", "Nama Lengkap", "NISN", "NIS", "L/P",
            "Tempat Tanggal Lahir", "Agama", "Alamat", "Nama Ayah",
            "Nama Ibu", "Pekerjaan Orang Tua", "Alamat Orang Tua", "Nama Wali"
        )
        val rows = students.map { s ->
            listOf(
                s.nomorUrut.toString(),
                s.namaLengkap,
                s.nisn,
                s.nis,
                s.jenisKelamin,
                s.tempatTanggalLahir,
                s.agama,
                s.alamat,
                s.namaAyah,
                s.namaIbu,
                s.pekerjaanOrangTua,
                s.alamatOrangTua,
                s.namaWali
            )
        }
        writeXlsxTable(outputStream, "Siswa Kls $classLevel", headers, rows)
    }

    fun parseImportedStudents(
        rows: List<List<String>>,
        schoolId: Long,
        classLevel: Int,
        academicYear: String,
        startingOrder: Int
    ): List<StudentEntity> {
        if (rows.isEmpty()) return emptyList()
        val firstRowLower = rows.first().joinToString(" ").lowercase()
        val dataRows = if (firstRowLower.contains("nama") || firstRowLower.contains("nisn")) {
            rows.drop(1)
        } else {
            rows
        }
        return dataRows.mapIndexedNotNull { idx, cols ->
            val rawName = cols.getOrNull(1)?.takeIf { it.isNotBlank() } ?: cols.getOrNull(0).orEmpty()
            if (rawName.isBlank()) return@mapIndexedNotNull null
            val hasLeadingNumber = cols.getOrNull(0)?.toIntOrNull() != null && cols.size >= 2
            val offset = if (hasLeadingNumber) 0 else -1
            val nomor = if (hasLeadingNumber) (cols[0].toIntOrNull() ?: (startingOrder + idx)) else (startingOrder + idx)
            val nama = cols.getOrNull(1 + offset).orEmpty().trim()
            if (nama.isBlank()) return@mapIndexedNotNull null
            StudentEntity(
                schoolId = schoolId,
                classLevel = classLevel,
                academicYear = academicYear,
                nomorUrut = nomor,
                namaLengkap = nama,
                nisn = cols.getOrNull(2 + offset).orEmpty().trim(),
                nis = cols.getOrNull(3 + offset).orEmpty().trim(),
                jenisKelamin = cols.getOrNull(4 + offset).orEmpty().trim().uppercase().let { if (it.startsWith("P")) "P" else "L" },
                tempatTanggalLahir = cols.getOrNull(5 + offset).orEmpty().trim(),
                agama = cols.getOrNull(6 + offset).orEmpty().trim().ifEmpty { "Islam" },
                alamat = cols.getOrNull(7 + offset).orEmpty().trim(),
                namaAyah = cols.getOrNull(8 + offset).orEmpty().trim(),
                namaIbu = cols.getOrNull(9 + offset).orEmpty().trim(),
                pekerjaanOrangTua = cols.getOrNull(10 + offset).orEmpty().trim(),
                alamatOrangTua = cols.getOrNull(11 + offset).orEmpty().trim(),
                namaWali = cols.getOrNull(12 + offset).orEmpty().trim()
            )
        }
    }

    fun exportObjectivesXlsx(
        outputStream: OutputStream,
        subjectsById: Map<Long, SubjectEntity>,
        objectives: List<LearningObjectiveEntity>
    ) {
        val headers = listOf(
            "Mata Pelajaran", "Kelas", "Fase", "Semester", "Nomor TP",
            "Capaian Pembelajaran (CP)", "Tujuan Pembelajaran (TP)",
            "Alur Tujuan Pembelajaran (ATP)", "Pendekatan Pembelajaran Mendalam"
        )
        val rows = objectives.map { obj ->
            listOf(
                subjectsById[obj.subjectId]?.namaMapel.orEmpty(),
                obj.classLevel.toString(),
                obj.fase,
                obj.semester.toString(),
                obj.tpNumber,
                obj.cpText,
                obj.tpText,
                obj.atpText,
                obj.deepLearningTag
            )
        }
        writeXlsxTable(outputStream, "CP TP ATP", headers, rows)
    }

    fun exportRecapXlsx(
        outputStream: OutputStream,
        school: SchoolEntity,
        classLevel: Int,
        semester: Int,
        academicYear: String,
        students: List<StudentEntity>,
        subjects: List<SubjectEntity>,
        gradesMap: Map<Pair<Long, Long>, StudentGradeEntity>
    ) {
        val headers = listOf("No", "Nama Siswa", "NISN") +
            subjects.map { it.kodeMapel.ifBlank { it.namaMapel.take(12) } } +
            listOf("Rata-Rata", "Keterangan")

        val rows = students.map { student ->
            val scores = subjects.map { subj ->
                gradesMap[student.id to subj.id]?.finalScore
            }
            val validScores = scores.filterNotNull()
            val avg = if (validScores.isNotEmpty()) validScores.average() else null
            val status = when {
                validScores.isEmpty() -> "Belum Dinilai"
                validScores.size < subjects.size -> "Sebagian (${validScores.size}/${subjects.size})"
                (avg ?: 0.0) >= 75.0 -> "Tuntas / Baik"
                else -> "Perlu Penguatan"
            }
            listOf(
                student.nomorUrut.toString(),
                student.namaLengkap,
                student.nisn
            ) + scores.map { GradeCalculator.formatScore(it) } +
                listOf(GradeCalculator.formatScore(avg), status)
        }
        writeXlsxTable(
            outputStream,
            "Rekap Kls$classLevel S$semester",
            headers,
            rows
        )
    }

    private fun columnName(index: Int): String {
        var i = index
        val sb = StringBuilder()
        while (i >= 0) {
            sb.append(('A'.code + (i % 26)).toChar())
            i = (i / 26) - 1
        }
        return sb.reverse().toString()
    }

    private fun parseColumnIndex(cellRef: String): Int {
        var col = 0
        for (ch in cellRef) {
            if (ch.isLetter()) {
                col = col * 26 + (ch.uppercaseChar().code - 'A'.code + 1)
            } else {
                break
            }
        }
        return (col - 1).coerceAtLeast(0)
    }

    private fun escapeXml(input: String): String =
        input.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
}
