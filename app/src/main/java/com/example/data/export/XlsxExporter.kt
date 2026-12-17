package com.example.data.export

import com.example.data.local.MvolaTransactionEntity
import com.example.data.local.OperatorType
import com.example.data.local.TransactionType
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object XlsxExporter {

    private val ledgerHeaders = listOf(
        "Mpandraharaha",
        "Karazana",
        "ID (Ref)",
        "Ambimbola (Solde)",
        "Anarana",
        "Laharana",
        "Daty",
        "Ora",
        "Vola (H)",
        "Bonus (I)",
        "Vola miala (J)",
        "Mandefa/Maka (K)",
        "Vidiny Maka (L)",
        "Tombony (M)",
        "Fanamarinana"
    )

    private val columnWidths = listOf(
        16, 18, 22, 16, 24, 16, 12, 9, 15, 13, 15, 17, 16, 16, 18
    )

    fun toXlsxBytes(
        transactions: List<MvolaTransactionEntity>,
        shopName: String = "CashpointF",
        shopPhone: String = "",
        exportedAtMillis: Long = System.currentTimeMillis()
    ): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zip ->
            writeEntry(zip, "[Content_Types].xml", contentTypesXml())
            writeEntry(zip, "_rels/.rels", rootRelsXml())
            writeEntry(zip, "xl/workbook.xml", workbookXml())
            writeEntry(zip, "xl/_rels/workbook.xml.rels", workbookRelsXml())
            writeEntry(zip, "xl/styles.xml", stylesXml())
            writeEntry(zip, "xl/worksheets/sheet1.xml", buildTransactionsSheetXml(transactions))
            writeEntry(
                zip,
                "xl/worksheets/sheet2.xml",
                buildSummarySheetXml(transactions, shopName, shopPhone, exportedAtMillis)
            )
        }
        return baos.toByteArray()
    }

    private fun writeEntry(zip: ZipOutputStream, name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun buildTransactionsSheetXml(transactions: List<MvolaTransactionEntity>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        sb.append("""<sheetViews><sheetView workbookViewId="0"><pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews>""")
        sb.append("""<sheetFormatPr defaultRowHeight="20"/>""")
        sb.append("<cols>")
        columnWidths.forEachIndexed { index, width ->
            val col = index + 1
            sb.append("""<col min="$col" max="$col" width="$width" customWidth="1"/>""")
        }
        sb.append("</cols>")
        sb.append("<sheetData>")

        // Header Row (Row 1)
        sb.append("""<row r="1" ht="24" customHeight="1">""")
        ledgerHeaders.forEachIndexed { idx, title ->
            sb.append(inlineStringCell(colLetter(idx), 1, title, style = 1))
        }
        sb.append("</row>")

        // Data Rows
        transactions.forEachIndexed { rowIndex, tx ->
            val r = rowIndex + 2
            val profitStyle = if (tx.tombonyM >= 0L) 3 else 4
            val statusText = if (tx.needsValidation) "Mila fanamarinana" else "Voamarina"
            sb.append("""<row r="$r">""")
            sb.append(inlineStringCell("A", r, tx.operator.label, style = 0))
            sb.append(inlineStringCell("B", r, tx.type.label, style = 0))
            sb.append(inlineStringCell("C", r, tx.refId, style = 0))
            sb.append(numberCell("D", r, tx.solde, style = 2))
            sb.append(inlineStringCell("E", r, tx.name, style = 0))
            sb.append(inlineStringCell("F", r, tx.phoneNumber, style = 0))
            sb.append(inlineStringCell("G", r, tx.dateText, style = 0))
            sb.append(inlineStringCell("H", r, tx.timeText, style = 0))
            sb.append(numberCell("I", r, tx.amountH, style = 2))
            sb.append(numberCell("J", r, tx.bonusI, style = 2))
            sb.append(numberCell("K", r, tx.fraisJ, style = 2))
            sb.append(numberCell("L", r, tx.mandefaSyMakaK, style = 2))
            sb.append(numberCell("M", r, tx.vidinyMakaL, style = 2))
            sb.append(numberCell("N", r, tx.tombonyM, style = profitStyle))
            sb.append(inlineStringCell("O", r, statusText, style = 0))
            sb.append("</row>")
        }

        // Totals Row
        val lastDataRow = transactions.size + 1
        val totalRow = lastDataRow + 1
        val totalH = transactions.sumOf { it.amountH }
        val totalI = transactions.sumOf { it.bonusI }
        val totalJ = transactions.sumOf { it.fraisJ }
        val totalK = transactions.sumOf { it.mandefaSyMakaK }
        val totalL = transactions.sumOf { it.vidinyMakaL }
        val totalM = transactions.sumOf { it.tombonyM }

        sb.append("""<row r="$totalRow" ht="22" customHeight="1">""")
        sb.append(inlineStringCell("A", totalRow, "TOTALY (${transactions.size} isa)", style = 5))
        for (colIdx in 1..7) {
            sb.append(inlineStringCell(colLetter(colIdx), totalRow, "", style = 5))
        }
        if (transactions.isNotEmpty()) {
            sb.append(formulaNumberCell("I", totalRow, "SUM(I2:I$lastDataRow)", totalH, style = 6))
            sb.append(formulaNumberCell("J", totalRow, "SUM(J2:J$lastDataRow)", totalI, style = 6))
            sb.append(formulaNumberCell("K", totalRow, "SUM(K2:K$lastDataRow)", totalJ, style = 6))
            sb.append(formulaNumberCell("L", totalRow, "SUM(L2:L$lastDataRow)", totalK, style = 6))
            sb.append(formulaNumberCell("M", totalRow, "SUM(M2:M$lastDataRow)", totalL, style = 6))
            sb.append(formulaNumberCell("N", totalRow, "SUM(N2:N$lastDataRow)", totalM, style = 6))
        } else {
            for (colIdx in 8..13) {
                sb.append(numberCell(colLetter(colIdx), totalRow, 0L, style = 6))
            }
        }
        sb.append(inlineStringCell("O", totalRow, "", style = 5))
        sb.append("</row>")

        sb.append("</sheetData>")
        val filterEndRow = lastDataRow.coerceAtLeast(1)
        sb.append("""<autoFilter ref="A1:O$filterEndRow"/>""")
        sb.append("</worksheet>")
        return sb.toString()
    }

    private fun buildSummarySheetXml(
        transactions: List<MvolaTransactionEntity>,
        shopName: String,
        shopPhone: String,
        exportedAtMillis: Long
    ): String {
        val sb = StringBuilder()
        val exportDate = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE).format(Date(exportedAtMillis))

        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        sb.append("""<sheetFormatPr defaultRowHeight="20"/>""")
        sb.append("<cols>")
        sb.append("""<col min="1" max="1" width="26" customWidth="1"/>""")
        sb.append("""<col min="2" max="2" width="12" customWidth="1"/>""")
        sb.append("""<col min="3" max="3" width="18" customWidth="1"/>""")
        sb.append("""<col min="4" max="4" width="16" customWidth="1"/>""")
        sb.append("""<col min="5" max="5" width="16" customWidth="1"/>""")
        sb.append("""<col min="6" max="6" width="18" customWidth="1"/>""")
        sb.append("</cols>")
        sb.append("<sheetData>")

        var row = 1
        sb.append("""<row r="$row" ht="26" customHeight="1">""")
        sb.append(inlineStringCell("A", row, "TATITRA — $shopName", style = 7))
        sb.append("</row>")
        row++

        val infoLine = buildString {
            append("Nivoaka tamin'ny: $exportDate")
            if (shopPhone.isNotBlank()) append(" • Tel: $shopPhone")
        }
        sb.append("""<row r="$row">""")
        sb.append(inlineStringCell("A", row, infoLine, style = 0))
        sb.append("</row>")
        row += 2

        // Overall KPI Section
        val totalProfit = transactions.sumOf { it.tombonyM }
        val totalBonus = transactions.sumOf { it.bonusI }
        val totalFrais = transactions.sumOf { it.fraisJ }
        val totalVolume = transactions.sumOf { it.amountH }

        sb.append("""<row r="$row" ht="22" customHeight="1">""")
        listOf("Famintinana Ankapobeny", "Isa", "Vola (H)", "Bonus (I)", "Vola miala (J)", "Tombony (M)").forEachIndexed { idx, h ->
            sb.append(inlineStringCell(colLetter(idx), row, h, style = 1))
        }
        sb.append("</row>")
        row++

        sb.append("""<row r="$row">""")
        sb.append(inlineStringCell("A", row, "Fitambarany rehetra", style = 5))
        sb.append(numberCell("B", row, transactions.size.toLong(), style = 6))
        sb.append(numberCell("C", row, totalVolume, style = 6))
        sb.append(numberCell("D", row, totalBonus, style = 6))
        sb.append(numberCell("E", row, totalFrais, style = 6))
        sb.append(numberCell("F", row, totalProfit, style = if (totalProfit >= 0L) 3 else 4))
        sb.append("</row>")
        row += 2

        // By Operator
        sb.append("""<row r="$row" ht="22" customHeight="1">""")
        listOf("Mpandraharaha", "Isa", "Vola (H)", "Bonus (I)", "Vola miala (J)", "Tombony (M)").forEachIndexed { idx, h ->
            sb.append(inlineStringCell(colLetter(idx), row, h, style = 1))
        }
        sb.append("</row>")
        row++

        for (op in OperatorType.entries) {
            val opTx = transactions.filter { it.operator == op }
            val profit = opTx.sumOf { it.tombonyM }
            sb.append("""<row r="$row">""")
            sb.append(inlineStringCell("A", row, op.label, style = 0))
            sb.append(numberCell("B", row, opTx.size.toLong(), style = 2))
            sb.append(numberCell("C", row, opTx.sumOf { it.amountH }, style = 2))
            sb.append(numberCell("D", row, opTx.sumOf { it.bonusI }, style = 2))
            sb.append(numberCell("E", row, opTx.sumOf { it.fraisJ }, style = 2))
            sb.append(numberCell("F", row, profit, style = if (profit >= 0L) 3 else 4))
            sb.append("</row>")
            row++
        }
        row++

        // By Transaction Type
        sb.append("""<row r="$row" ht="22" customHeight="1">""")
        listOf("Karazana Fifanakalozana", "Isa", "Vola (H)", "Bonus (I)", "Vola miala (J)", "Tombony (M)").forEachIndexed { idx, h ->
            sb.append(inlineStringCell(colLetter(idx), row, h, style = 1))
        }
        sb.append("</row>")
        row++

        for (type in TransactionType.entries) {
            val typeTx = transactions.filter { it.type == type }
            val profit = typeTx.sumOf { it.tombonyM }
            sb.append("""<row r="$row">""")
            sb.append(inlineStringCell("A", row, type.label, style = 0))
            sb.append(numberCell("B", row, typeTx.size.toLong(), style = 2))
            sb.append(numberCell("C", row, typeTx.sumOf { it.amountH }, style = 2))
            sb.append(numberCell("D", row, typeTx.sumOf { it.bonusI }, style = 2))
            sb.append(numberCell("E", row, typeTx.sumOf { it.fraisJ }, style = 2))
            sb.append(numberCell("F", row, profit, style = if (profit >= 0L) 3 else 4))
            sb.append("</row>")
            row++
        }

        sb.append("</sheetData>")
        sb.append("</worksheet>")
        return sb.toString()
    }

    private fun inlineStringCell(col: String, row: Int, value: String, style: Int): String {
        val escaped = escapeXml(value)
        return """<c r="$col$row" s="$style" t="inlineStr"><is><t>$escaped</t></is></c>"""
    }

    private fun numberCell(col: String, row: Int, value: Long, style: Int): String {
        return """<c r="$col$row" s="$style"><v>$value</v></c>"""
    }

    private fun formulaNumberCell(
        col: String,
        row: Int,
        formula: String,
        cachedValue: Long,
        style: Int
    ): String {
        return """<c r="$col$row" s="$style"><f>$formula</f><v>$cachedValue</v></c>"""
    }

    private fun colLetter(index: Int): String {
        var n = index
        val sb = StringBuilder()
        while (n >= 0) {
            sb.append(('A'.code + (n % 26)).toChar())
            n = (n / 26) - 1
        }
        return sb.reverse().toString()
    }

    private fun escapeXml(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                '\t', '\n', '\r' -> sb.append(ch)
                else -> if (ch.code >= 0x20) sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun contentTypesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""

    private fun rootRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private fun workbookXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Fifanakalozana" sheetId="1" r:id="rId1"/>
    <sheet name="Famintinana" sheetId="2" r:id="rId2"/>
  </sheets>
</workbook>"""

    private fun workbookRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

    private fun stylesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/package/2006/main">
  <numFmts count="1">
    <numFmt numFmtId="164" formatCode="#,##0"/>
  </numFmts>
  <fonts count="6">
    <font><sz val="11"/><color rgb="FF101C16"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FF0D7A4F"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FFBA1A1A"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FF052B1B"/><name val="Calibri"/></font>
    <font><b/><sz val="14"/><color rgb="FF0A4D3C"/><name val="Calibri"/></font>
  </fonts>
  <fills count="4">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF0A4D3C"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFD0F2E1"/></patternFill></fill>
  </fills>
  <borders count="3">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border>
      <left style="thin"><color rgb="FFDCE4DF"/></left>
      <right style="thin"><color rgb="FFDCE4DF"/></right>
      <top style="thin"><color rgb="FFDCE4DF"/></top>
      <bottom style="thin"><color rgb="FFDCE4DF"/></bottom>
      <diagonal/>
    </border>
    <border>
      <left style="thin"><color rgb="FFB9C6BE"/></left>
      <right style="thin"><color rgb="FFB9C6BE"/></right>
      <top style="medium"><color rgb="FF0A4D3C"/></top>
      <bottom style="double"><color rgb="FF0A4D3C"/></bottom>
      <diagonal/>
    </border>
  </borders>
  <cellStyleXfs count="1">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
  </cellStyleXfs>
  <cellXfs count="8">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center"/></xf>
    <xf numFmtId="164" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1"/>
    <xf numFmtId="164" fontId="2" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1"/>
    <xf numFmtId="164" fontId="3" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1"/>
    <xf numFmtId="0" fontId="4" fillId="3" borderId="2" xfId="0" applyFont="1" applyFill="1" applyBorder="1"/>
    <xf numFmtId="164" fontId="4" fillId="3" borderId="2" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1"/>
    <xf numFmtId="0" fontId="5" fillId="0" borderId="0" xfId="0" applyFont="1"/>
  </cellXfs>
</styleSheet>"""
}
