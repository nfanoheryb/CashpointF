package com.example

import com.example.data.export.CsvExporter
import com.example.data.local.DefaultFeeBrackets
import com.example.data.local.OperatorType
import com.example.data.local.TransactionType
import com.example.data.parser.MvolaSmsParser
import com.example.data.parser.ProfitCalculator
import com.example.ui.model.Formatters
import com.example.ui.model.PeriodMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MvolaSmsParserAndProfitTest {

    private val brackets = DefaultFeeBrackets.ALL

    @Test
    fun `parse depot with frais J uses fee table and computes 1092`() {
        val sms = "Vous avez credite JEAN HONORE (0340328503) de 31 300 Ar le 01/06/26 a 08:29. Bonus: 292 Ar. Solde : 3 444 747 Ar. Frais: 500 Ar. Ref: 1439414360"
        val parsed = MvolaSmsParser.parseSingle(sms)!!
        val tx = ProfitCalculator.calculate(parsed, brackets)

        assertEquals(OperatorType.MVOLA, tx.operator)
        assertEquals(TransactionType.DEPOT, tx.type)
        assertEquals(2_600L, tx.mandefaSyMakaK)
        assertEquals(1_300L, tx.vidinyMakaL)
        assertEquals(1_092L, tx.tombonyM)
        assertFalse(tx.needsValidation)
    }

    @Test
    fun `depot without frais J uses bonus I directly without fee table`() {
        val sms = "Vous avez credite JEAN HONORE (0340328503) de 31 300 Ar le 01/06/26 a 08:29. Bonus: 292 Ar. Solde : 3 444 747 Ar. Frais: 0 Ar. Ref: 1439414361"
        val parsed = MvolaSmsParser.parseSingle(sms)!!
        val tx = ProfitCalculator.calculate(parsed, brackets)

        assertEquals(0L, tx.fraisJ)
        assertEquals(0L, tx.mandefaSyMakaK)
        assertEquals(0L, tx.vidinyMakaL)
        assertEquals(292L, tx.tombonyM)
    }

    @Test
    fun `parse orange money retrait depot fahana and facture`() {
        val retraitSms = "Retrait de 0328183457 reussi. Montant: 100000 Ar. Commission: 1017 Ar. Nouveau Solde 322479 Ar. Trans ID: CO261204.0838.A27472."
        val retrait = ProfitCalculator.calculate(MvolaSmsParser.parseSingle(retraitSms)!!, brackets)
        assertEquals(OperatorType.ORANGE_MONEY, retrait.operator)
        assertEquals(TransactionType.RETRAIT, retrait.type)
        assertEquals(100_000L, retrait.amountH)
        assertEquals(1_017L, retrait.bonusI)
        assertEquals(322_479L, retrait.solde)
        assertEquals("04/12/26", retrait.dateText)
        assertEquals("08:38", retrait.timeText)
        assertEquals("CO261204.0838.A27472", retrait.refId)
        assertEquals(1_017L, retrait.tombonyM)

        val fahanaSms = "Votre achat de credit Orange de 500Ar est reussi. Nouveau Solde 34958Ar. TransId RC261204.0941.D53489.Orange Money vous remercie."
        val fahana = ProfitCalculator.calculate(MvolaSmsParser.parseSingle(fahanaSms)!!, brackets)
        assertEquals(OperatorType.ORANGE_MONEY, fahana.operator)
        assertEquals(TransactionType.FAHANA, fahana.type)
        assertEquals(500L, fahana.amountH)
        assertEquals(20L, fahana.bonusI)
        assertEquals(20L, fahana.tombonyM)

        val factureSms = "Paiement JIRAMA reussi , Numero : 257261126336042 Nov 2026 de 5991.0 Ar Nom: RASAMIMANANA HANITRI . Commission : 153.0Ar. Solde 100000 Ar. Trans ID: BP261204.0910.A11111."
        val facture = ProfitCalculator.calculate(MvolaSmsParser.parseSingle(factureSms)!!, brackets)
        assertEquals(OperatorType.ORANGE_MONEY, facture.operator)
        assertEquals(TransactionType.FACTURE, facture.type)
        assertEquals(5_991L, facture.amountH)
        assertEquals(153L, facture.bonusI)
        assertEquals(153L, facture.tombonyM)

        val depotSms = "Depot de 20550 Ar vers le 0326955991 reussi. Commission: 188 Ar. Nouveau Solde : 1207901 Ar. Trans Id: CI261201.1727.C91649."
        val depot = ProfitCalculator.calculate(MvolaSmsParser.parseSingle(depotSms)!!, brackets)
        assertEquals(OperatorType.ORANGE_MONEY, depot.operator)
        assertEquals(TransactionType.DEPOT, depot.type)
        assertTrue(depot.needsValidation)
        assertEquals(188L, depot.tombonyM)

        val validated = ProfitCalculator.validateDepot(depot, fraisJ = 400L, brackets = brackets)
        assertFalse(validated.needsValidation)
        assertEquals(1_500L, validated.mandefaSyMakaK)
        assertEquals(550L, validated.vidinyMakaL)
        assertEquals(1_500L - 550L - 400L + 188L, validated.tombonyM)
    }

    @Test
    fun `parse airtel money depot retrait and fahana with masked phone restoration`() {
        val depot1 = "Depot de Ar10000 pour Tolotriniaina FANOMEZANTSOA *32910698.Commission 170 Ar.Solde Ar981337 ID:CI261204.0830.A12345"
        val tx1 = ProfitCalculator.calculate(MvolaSmsParser.parseSingle(depot1)!!, brackets)
        assertEquals(OperatorType.AIRTEL_MONEY, tx1.operator)
        assertEquals(TransactionType.DEPOT, tx1.type)
        assertEquals("0332910698", tx1.phoneNumber)
        assertEquals(10_000L, tx1.amountH)
        assertEquals(170L, tx1.bonusI)
        assertEquals(981_337L, tx1.solde)
        assertTrue(tx1.needsValidation)

        val depot2 = "Depot de Ar187000 pour MIRANA Nantenaina Vanessa *51261394.Commission 800 Ar.Solde Ar795137 ID:CI261204.0900.A54321"
        val tx2 = ProfitCalculator.calculate(MvolaSmsParser.parseSingle(depot2)!!, brackets)
        assertEquals("0351261394", tx2.phoneNumber)
        assertEquals(187_000L, tx2.amountH)

        val fahana = "Recharge de 1000 Ar envoyee au 331602733. Commission 50 Ar. Solde  794187 Ar. ID MO261204.1005.E07010"
        val tx3 = ProfitCalculator.calculate(MvolaSmsParser.parseSingle(fahana)!!, brackets)
        assertEquals(OperatorType.AIRTEL_MONEY, tx3.operator)
        assertEquals(TransactionType.FAHANA, tx3.type)
        assertEquals("0331602733", tx3.phoneNumber)
        assertEquals(1_000L, tx3.amountH)
        assertEquals(50L, tx3.tombonyM)

        val retrait = "Vous avez recu 10000 Ar de *37868727 avec commission 100Ar. Solde est 744347 Ar. ID: CO261203.1650.C36251"
        val tx4 = ProfitCalculator.calculate(MvolaSmsParser.parseSingle(retrait)!!, brackets)
        assertEquals(OperatorType.AIRTEL_MONEY, tx4.operator)
        assertEquals(TransactionType.RETRAIT, tx4.type)
        assertEquals("0337868727", tx4.phoneNumber)
        assertEquals(10_000L, tx4.amountH)
        assertEquals(100L, tx4.tombonyM)
    }

    @Test
    fun `yearly period label and csv export work properly`() {
        val label = Formatters.periodDisplayLabel(PeriodMode.YEARLY, 0, nowMillis = 1_785_852_000_000L)
        assertTrue(label.startsWith("Taona "))

        val sms = "Retrait de 0328183457 reussi. Montant: 100000 Ar. Commission: 1017 Ar. Nouveau Solde 322479 Ar. Trans ID: CO261204.0838.A27472."
        val parsed = MvolaSmsParser.parseSingle(sms)
        assertNotNull(parsed)
        val tx = ProfitCalculator.calculate(parsed!!, brackets)
        val csv = CsvExporter.toCsvString(listOf(tx))
        assertTrue(csv.startsWith("\uFEFF"))
        val lines = csv.trim().lines()
        assertEquals(2, lines.size)
        assertEquals(15, lines[0].split(",").size)
        assertTrue(lines[1].contains("Orange Money"))
    }
}
