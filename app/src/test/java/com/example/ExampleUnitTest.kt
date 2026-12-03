package com.example

import com.example.data.export.CsvExporter
import com.example.data.local.DefaultFeeBrackets
import com.example.data.local.TransactionType
import com.example.data.parser.MvolaSmsParser
import com.example.data.parser.ProfitCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class MvolaSmsParserAndProfitTest {

    private val brackets = DefaultFeeBrackets.ALL

    @Test
    fun `parse depot example 1 and compute exact profit 1092`() {
        val sms = "Vous avez credite JEAN HONORE (0340328503) de 31 300 Ar le 01/06/26 a 08:29. Bonus: 292 Ar. Solde : 3 444 747 Ar. Frais: 500 Ar. Ref: 1439414360"
        val parsed = MvolaSmsParser.parseSingle(sms)
        assertNotNull(parsed)
        parsed!!

        assertEquals(TransactionType.DEPOT, parsed.type)
        assertEquals("JEAN HONORE", parsed.name)
        assertEquals("0340328503", parsed.phoneNumber)
        assertEquals(31_300L, parsed.amountH)
        assertEquals("01/06/26", parsed.dateText)
        assertEquals("08:29", parsed.timeText)
        assertEquals(292L, parsed.bonusI)
        assertEquals(3_444_747L, parsed.solde)
        assertEquals(500L, parsed.fraisJ)
        assertEquals("1439414360", parsed.refId)

        val tx = ProfitCalculator.calculate(parsed, brackets)
        assertEquals(2_600L, tx.mandefaSyMakaK)
        assertEquals(1_300L, tx.vidinyMakaL)
        assertEquals(1_092L, tx.tombonyM)
    }

    @Test
    fun `parse depot examples 2 and 3`() {
        val sms2 = "Vous avez credite Tsiory Antenaina (0386364757) de 3 150 Ar le 04/08/26 a 15:18. Bonus: 67 Ar. Solde : 3 720 274 Ar. Frais: 70 Ar. Ref: 4871053382"
        val tx2 = ProfitCalculator.calculate(MvolaSmsParser.parseSingle(sms2)!!, brackets)
        assertEquals("Tsiory Antenaina", tx2.name)
        assertEquals(3_150L, tx2.amountH)
        assertEquals(500L, tx2.mandefaSyMakaK)
        assertEquals(150L, tx2.vidinyMakaL)
        assertEquals(500L - 150L - 70L + 67L, tx2.tombonyM)

        val sms3 = "Vous avez credite Elysa (0341724908) de 13 550 Ar le 04/08/26 a 15:21. Bonus: 208 Ar. Solde : 3 706 682 Ar. Frais: 250 Ar. Ref: 4871264390"
        val tx3 = ProfitCalculator.calculate(MvolaSmsParser.parseSingle(sms3)!!, brackets)
        assertEquals("Elysa", tx3.name)
        assertEquals(13_550L, tx3.amountH)
        assertEquals(1_500L, tx3.mandefaSyMakaK)
        assertEquals(550L, tx3.vidinyMakaL)
        assertEquals(1_500L - 550L - 250L + 208L, tx3.tombonyM)
    }

    @Test
    fun `parse retrait examples with trailing dot and no space after colon`() {
        val sms1 = "96 000 Ar recu de Hasiniaina Tsihory 0380332722 le 04/08/26 a 17:17. Bonus:1 000 Ar. Solde: 3 011 640 Ar. Ref: 4878319951."
        val tx1 = ProfitCalculator.calculate(MvolaSmsParser.parseSingle(sms1)!!, brackets)
        assertEquals(TransactionType.RETRAIT, tx1.type)
        assertEquals("Hasiniaina Tsihory", tx1.name)
        assertEquals("0380332722", tx1.phoneNumber)
        assertEquals(96_000L, tx1.amountH)
        assertEquals(1_000L, tx1.bonusI)
        assertEquals(3_011_640L, tx1.solde)
        assertEquals("4878319951", tx1.refId)
        assertEquals(0L, tx1.fraisJ)
        assertEquals(0L, tx1.mandefaSyMakaK)
        assertEquals(0L, tx1.vidinyMakaL)
        assertEquals(1_000L, tx1.tombonyM)

        val sms2 = "50 000 Ar recu de Andriniaina 0382281392 le 04/08/26 a 17:28. Bonus:500 Ar. Solde: 3 047 682 Ar. Ref: 4879212835."
        val tx2 = ProfitCalculator.calculate(MvolaSmsParser.parseSingle(sms2)!!, brackets)
        assertEquals("Andriniaina", tx2.name)
        assertEquals(500L, tx2.tombonyM)
        assertEquals("4879212835", tx2.refId)
    }

    @Test
    fun `parse fahana example using fallback timestamp`() {
        val sms = "Achat de credit YAS reussi: 3 600 Ar pour 0384628906. Frais: 0 Ar. Bonus:171 Ar. Solde MVola : 1 062 227 Ar. Ref: 11998175984"
        val fallbackMillis = 1_785_852_000_000L
        val parsed = MvolaSmsParser.parseSingle(sms, fallbackMillis)!!
        val tx = ProfitCalculator.calculate(parsed, brackets)

        assertEquals(TransactionType.FAHANA, tx.type)
        assertEquals("Fahana YAS", tx.name)
        assertEquals("0384628906", tx.phoneNumber)
        assertEquals(3_600L, tx.amountH)
        assertEquals(171L, tx.bonusI)
        assertEquals(0L, tx.fraisJ)
        assertEquals(1_062_227L, tx.solde)
        assertEquals("11998175984", tx.refId)
        assertEquals(171L, tx.tombonyM)
        assertEquals(fallbackMillis, tx.timestampMillis)
    }

    @Test
    fun `parse batch of pasted sms messages`() {
        val batch = """
            Vous avez credite JEAN HONORE (0340328503) de 31 300 Ar le 01/06/26 a 08:29. Bonus: 292 Ar. Solde : 3 444 747 Ar. Frais: 500 Ar. Ref: 1439414360
            96 000 Ar recu de Hasiniaina Tsihory 0380332722 le 04/08/26 a 17:17. Bonus:1 000 Ar. Solde: 3 011 640 Ar. Ref: 4878319951.
            Achat de credit YAS reussi: 3 600 Ar pour 0384628906. Frais: 0 Ar. Bonus:171 Ar. Solde MVola : 1 062 227 Ar. Ref: 11998175984
        """.trimIndent()

        val list = MvolaSmsParser.parseBatch(batch)
        assertEquals(3, list.size)
        assertEquals(TransactionType.DEPOT, list[0].type)
        assertEquals(TransactionType.RETRAIT, list[1].type)
        assertEquals(TransactionType.FAHANA, list[2].type)
    }

    @Test
    fun `csv export includes utf8 bom and all 13 columns`() {
        val sms = "Vous avez credite JEAN HONORE (0340328503) de 31 300 Ar le 01/06/26 a 08:29. Bonus: 292 Ar. Solde : 3 444 747 Ar. Frais: 500 Ar. Ref: 1439414360"
        val tx = ProfitCalculator.calculate(MvolaSmsParser.parseSingle(sms)!!, brackets)
        val csv = CsvExporter.toCsvString(listOf(tx))

        assert(csv.startsWith("\uFEFF"))
        val lines = csv.trim().lines()
        assertEquals(2, lines.size)
        assertEquals(13, lines[0].split(",").size)
        assert(lines[1].contains("1439414360"))
        assert(lines[1].contains("1092"))
    }
}
