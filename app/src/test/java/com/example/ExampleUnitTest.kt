package com.example

import com.example.data.export.CsvExporter
import com.example.data.export.XlsxExporter
import com.example.data.local.DefaultFactureBrackets
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream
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
    private val factureBrackets = DefaultFactureBrackets.ALL

    @Test
    fun `parse depot with frais J uses fee table and computes 1092`() {
        val sms = "Vous avez credite JEAN HONORE (0340328503) de 31 300 Ar le 01/06/26 a 08:29. Bonus: 292 Ar. Solde : 3 444 747 Ar. Frais: 500 Ar. Ref: 1439414360"
        val parsed = MvolaSmsParser.parseSingle(sms)!!
        val tx = ProfitCalculator.calculate(parsed, brackets, factureBrackets)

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
        val tx = ProfitCalculator.calculate(parsed, brackets, factureBrackets)

        assertEquals(0L, tx.fraisJ)
        assertEquals(0L, tx.mandefaSyMakaK)
        assertEquals(0L, tx.vidinyMakaL)
        assertEquals(292L, tx.tombonyM)
    }

    @Test
    fun `parse orange money retrait depot fahana and facture with J500`() {
        val retraitSms = "Retrait de 0328183457 reussi. Montant: 100000 Ar. Commission: 1017 Ar. Nouveau Solde 322479 Ar. Trans ID: CO261204.0838.A27472."
        val retrait = ProfitCalculator.calculate(MvolaSmsParser.parseSingle(retraitSms)!!, brackets, factureBrackets)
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
        val fahana = ProfitCalculator.calculate(MvolaSmsParser.parseSingle(fahanaSms)!!, brackets, factureBrackets)
        assertEquals(OperatorType.ORANGE_MONEY, fahana.operator)
        assertEquals(TransactionType.FAHANA, fahana.type)
        assertEquals(500L, fahana.amountH)
        assertEquals(20L, fahana.bonusI)
        assertEquals(20L, fahana.tombonyM)

        val factureSms = "Paiement JIRAMA reussi , Numero : 257261126336042 Nov 2026 de 5991.0 Ar Nom: RASAMIMANANA HANITRI . Commission : 153.0Ar. Solde 100000 Ar. Trans ID: BP261204.0910.A11111."
        val facture = ProfitCalculator.calculate(MvolaSmsParser.parseSingle(factureSms)!!, brackets, factureBrackets)
        assertEquals(OperatorType.ORANGE_MONEY, facture.operator)
        assertEquals(TransactionType.FACTURE, facture.type)
        assertEquals(5_991L, facture.amountH)
        assertEquals(153L, facture.bonusI)
        assertEquals(500L, facture.fraisJ)
        assertEquals(600L, facture.mandefaSyMakaK)
        assertEquals(600L - 500L + 153L, facture.tombonyM)

        val depotSms = "Depot de 20550 Ar vers le 0326955991 reussi. Commission: 188 Ar. Nouveau Solde : 1207901 Ar. Trans Id: CI261201.1727.C91649."
        val depot = ProfitCalculator.calculate(MvolaSmsParser.parseSingle(depotSms)!!, brackets, factureBrackets)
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
    fun `parse mvola facture and all 6 mvola airtel orange transfer sms`() {
        val batch = """
            7 015 Ar envoye a JIRAMA le 06/12/26 a 11:25. Raison: Achat credit JIRAMA EA. Solde : 221 951 Ar. Ref : 12155763893
            5 000 Ar envoye a TSIORY 0387661205 le 06/12/26 a 11:49. Frais: 25 Ar. Raison: 2. Solde: 216 926 Ar. Ref: 12157090190
            25 000 Ar recu de TSIORY 0387661205 le 06/12/26 a 10:24. Raison: 2. Solde: 1 332 807 Ar. Ref 12152478764
            Vous avez transfere Ar 1008800 au 353255051 pour y. Nouveau solde Ar 368107. Frais: Ar 0. Id: PP261206.1105.E57134
            Vous avez recu Ar 15000 du 331630850 pour 1. Votre solde est Ar 338707. Id: PP261206.1229.C58655
            Votre transfert de 1890000 Ar vers 0328686976 est reussi. Frais: 0 Ar. Nouveau Solde: 145102 Ar. Trans Id: PP261202.1030.C08815. Orange Money vous remercie.
            Vous avez recu un transfert de 5000Ar venant du 0327759018 Nouveau Solde: 751785Ar. Trans Id: PP261206.1359.A57448. Orange Money vous remercie.
        """.trimIndent()

        val parsed = MvolaSmsParser.parseBatch(batch)
        assertEquals(7, parsed.size)

        val entities = parsed.map { ProfitCalculator.calculate(it, brackets, factureBrackets) }

        // 1. MVola Facture JIRAMA
        val mvolaFacture = entities[0]
        assertEquals(OperatorType.MVOLA, mvolaFacture.operator)
        assertEquals(TransactionType.FACTURE, mvolaFacture.type)
        assertEquals(7_015L, mvolaFacture.amountH)
        assertEquals(142L, mvolaFacture.bonusI)
        assertEquals(500L, mvolaFacture.fraisJ)
        assertEquals(600L, mvolaFacture.mandefaSyMakaK)
        assertEquals(600L - 500L + 142L, mvolaFacture.tombonyM)
        assertEquals(600L - 500L + 142L, ProfitCalculator.recalculateFacture(mvolaFacture, factureBrackets).tombonyM)
        assertEquals(221_951L, mvolaFacture.solde)
        assertEquals("12155763893", mvolaFacture.refId)

        // 2. MVola Transfert Mivoaka (with Frais 25 Ar uses K-L-J+I table)
        val mvolaOut = entities[1]
        assertEquals(OperatorType.MVOLA, mvolaOut.operator)
        assertEquals(TransactionType.TRANSFERT_MIVOAKA, mvolaOut.type)
        assertEquals(5_000L, mvolaOut.amountH)
        assertEquals("TSIORY", mvolaOut.name)
        assertEquals("0387661205", mvolaOut.phoneNumber)
        assertEquals(25L, mvolaOut.fraisJ)
        assertEquals(500L, mvolaOut.mandefaSyMakaK)
        assertEquals(150L, mvolaOut.vidinyMakaL)
        assertEquals(325L, mvolaOut.tombonyM)
        assertFalse(mvolaOut.needsValidation)
        assertEquals(216_926L, mvolaOut.solde)

        // 3. MVola Transfert Miditra
        val mvolaIn = entities[2]
        assertEquals(OperatorType.MVOLA, mvolaIn.operator)
        assertEquals(TransactionType.TRANSFERT_MIDITRA, mvolaIn.type)
        assertEquals(25_000L, mvolaIn.amountH)
        assertEquals("TSIORY", mvolaIn.name)
        assertEquals("0387661205", mvolaIn.phoneNumber)
        assertEquals(0L, mvolaIn.tombonyM)
        assertEquals(1_332_807L, mvolaIn.solde)
        assertEquals("12152478764", mvolaIn.refId)

        // 4. Airtel Transfert Mivoaka (Frais: Ar 0 still flags for validation so user can confirm J=0 or enter Vola miala J)
        val airtelOut = entities[3]
        assertEquals(OperatorType.AIRTEL_MONEY, airtelOut.operator)
        assertEquals(TransactionType.TRANSFERT_MIVOAKA, airtelOut.type)
        assertEquals(1_008_800L, airtelOut.amountH)
        assertEquals("0353255051", airtelOut.phoneNumber)
        assertEquals(368_107L, airtelOut.solde)
        assertEquals(0L, airtelOut.fraisJ)
        assertEquals("06/12/26", airtelOut.dateText)
        assertTrue(airtelOut.needsValidation)

        // 5. Airtel Transfert Miditra
        val airtelIn = entities[4]
        assertEquals(OperatorType.AIRTEL_MONEY, airtelIn.operator)
        assertEquals(TransactionType.TRANSFERT_MIDITRA, airtelIn.type)
        assertEquals(15_000L, airtelIn.amountH)
        assertEquals("0331630850", airtelIn.phoneNumber)
        assertEquals(338_707L, airtelIn.solde)

        // 6. Orange Transfert Mivoaka (Frais: 0 Ar still flags for validation so user can confirm J=0 or enter Vola miala J)
        val orangeOut = entities[5]
        assertEquals(OperatorType.ORANGE_MONEY, orangeOut.operator)
        assertEquals(TransactionType.TRANSFERT_MIVOAKA, orangeOut.type)
        assertEquals(1_890_000L, orangeOut.amountH)
        assertEquals("0328686976", orangeOut.phoneNumber)
        assertEquals(145_102L, orangeOut.solde)
        assertTrue(orangeOut.needsValidation)

        // 7. Orange Transfert Miditra
        val orangeIn = entities[6]
        assertEquals(OperatorType.ORANGE_MONEY, orangeIn.operator)
        assertEquals(TransactionType.TRANSFERT_MIDITRA, orangeIn.type)
        assertEquals(5_000L, orangeIn.amountH)
        assertEquals("0327759018", orangeIn.phoneNumber)
        assertEquals(751_785L, orangeIn.solde)
    }

    @Test
    fun `parse airtel money depot retrait and fahana with masked phone restoration`() {
        val depot1 = "Depot de Ar10000 pour Tolotriniaina FANOMEZANTSOA *32910698.Commission 170 Ar.Solde Ar981337 ID:CI261204.0830.A12345"
        val tx1 = ProfitCalculator.calculate(MvolaSmsParser.parseSingle(depot1)!!, brackets, factureBrackets)
        assertEquals(OperatorType.AIRTEL_MONEY, tx1.operator)
        assertEquals(TransactionType.DEPOT, tx1.type)
        assertEquals("0332910698", tx1.phoneNumber)
        assertEquals(10_000L, tx1.amountH)
        assertEquals(170L, tx1.bonusI)
        assertEquals(981_337L, tx1.solde)
        assertTrue(tx1.needsValidation)

        val depot2 = "Depot de Ar187000 pour MIRANA Nantenaina Vanessa *51261394.Commission 800 Ar.Solde Ar795137 ID:CI261204.0900.A54321"
        val tx2 = ProfitCalculator.calculate(MvolaSmsParser.parseSingle(depot2)!!, brackets, factureBrackets)
        assertEquals("0351261394", tx2.phoneNumber)
        assertEquals(187_000L, tx2.amountH)

        val fahana = "Recharge de 1000 Ar envoyee au 331602733. Commission 50 Ar. Solde  794187 Ar. ID MO261204.1005.E07010"
        val tx3 = ProfitCalculator.calculate(MvolaSmsParser.parseSingle(fahana)!!, brackets, factureBrackets)
        assertEquals(OperatorType.AIRTEL_MONEY, tx3.operator)
        assertEquals(TransactionType.FAHANA, tx3.type)
        assertEquals("0331602733", tx3.phoneNumber)
        assertEquals(1_000L, tx3.amountH)
        assertEquals(50L, tx3.tombonyM)

        val retrait = "Vous avez recu 10000 Ar de *37868727 avec commission 100Ar. Solde est 744347 Ar. ID: CO261203.1650.C36251"
        val tx4 = ProfitCalculator.calculate(MvolaSmsParser.parseSingle(retrait)!!, brackets, factureBrackets)
        assertEquals(OperatorType.AIRTEL_MONEY, tx4.operator)
        assertEquals(TransactionType.RETRAIT, tx4.type)
        assertEquals("0337868727", tx4.phoneNumber)
        assertEquals(10_000L, tx4.amountH)
        assertEquals(100L, tx4.tombonyM)
    }

    @Test
    fun `transfer without frais in sms needs validation and calculates K minus L minus J`() {
        val orangeNoFrais = "Votre transfert de 20000 Ar vers 0328686976 est reussi. Nouveau Solde: 145102 Ar. Trans Id: PP261209.0800.C11111."
        val parsedOrange = MvolaSmsParser.parseSingle(orangeNoFrais)!!
        val txOrange = ProfitCalculator.calculate(parsedOrange, brackets, factureBrackets)
        assertEquals(TransactionType.TRANSFERT_MIVOAKA, txOrange.type)
        assertTrue(txOrange.needsValidation)
        assertEquals(0L, txOrange.tombonyM)

        val validatedOrange = ProfitCalculator.validateDepot(txOrange, fraisJ = 400L, brackets = brackets)
        assertFalse(validatedOrange.needsValidation)
        assertEquals(1_500L, validatedOrange.mandefaSyMakaK)
        assertEquals(550L, validatedOrange.vidinyMakaL)
        assertEquals(400L, validatedOrange.fraisJ)
        assertEquals(1_500L - 550L - 400L, validatedOrange.tombonyM)

        val airtelNoFrais = "Vous avez transfere Ar 10000 au 331602733 pour x. Nouveau solde Ar 368107. Id: PP261209.0805.E22222"
        val txAirtel = ProfitCalculator.calculate(MvolaSmsParser.parseSingle(airtelNoFrais)!!, brackets, factureBrackets)
        assertEquals(OperatorType.AIRTEL_MONEY, txAirtel.operator)
        assertEquals(TransactionType.TRANSFERT_MIVOAKA, txAirtel.type)
        assertTrue(txAirtel.needsValidation)
        val validatedAirtel = ProfitCalculator.validateDepot(txAirtel, fraisJ = 200L, brackets = brackets)
        assertFalse(validatedAirtel.needsValidation)
        assertEquals(800L - 275L - 200L, validatedAirtel.tombonyM)
    }

    @Test
    fun `yearly period label and csv export work properly`() {
        val label = Formatters.periodDisplayLabel(PeriodMode.YEARLY, 0, nowMillis = 1_785_852_000_000L)
        assertTrue(label.startsWith("Taona "))

        val sms = "Retrait de 0328183457 reussi. Montant: 100000 Ar. Commission: 1017 Ar. Nouveau Solde 322479 Ar. Trans ID: CO261204.0838.A27472."
        val parsed = MvolaSmsParser.parseSingle(sms)
        assertNotNull(parsed)
        val tx = ProfitCalculator.calculate(parsed!!, brackets, factureBrackets)
        val csv = CsvExporter.toCsvString(listOf(tx))
        assertTrue(csv.startsWith("\uFEFF"))
        val lines = csv.trim().lines()
        assertEquals(2, lines.size)
        assertEquals(15, lines[0].split(",").size)
        assertTrue(lines[0].contains("Vola miala (J)"))
        assertTrue(lines[1].contains("Orange Money"))
    }

    @Test
    fun `parse additional orange money depot sms formats without breaking airtel`() {
        val sms1 = "Votre depot de 15 000 Ar vers 0321234567 est reussi. Commission: 150 Ar. Nouveau Solde: 500 000 Ar. Trans Id: CI261210.0915.A12345."
        val p1 = MvolaSmsParser.parseSingle(sms1)
        assertNotNull(p1)
        assertEquals(OperatorType.ORANGE_MONEY, p1!!.operator)
        assertEquals(TransactionType.DEPOT, p1.type)
        assertEquals(15_000L, p1.amountH)
        assertEquals(150L, p1.bonusI)
        assertEquals("0321234567", p1.phoneNumber)
        assertEquals("CI261210.0915.A12345", p1.refId)

        val sms2 = "Vous avez effectue un depot de Ar 20 000 sur le +261321234567 JEAN PAUL. Commission: 200 Ar. Solde restant: 480000 Ar. Transaction Id: CI261210.1012.B54321"
        val p2 = MvolaSmsParser.parseSingle(sms2)
        assertNotNull(p2)
        assertEquals(OperatorType.ORANGE_MONEY, p2!!.operator)
        assertEquals(TransactionType.DEPOT, p2.type)
        assertEquals(20_000L, p2.amountH)
        assertEquals(200L, p2.bonusI)
        assertEquals(480_000L, p2.solde)
        assertEquals("0321234567", p2.phoneNumber)
        assertEquals("CI261210.1012.B54321", p2.refId)

        val sms3 = "Depot de 0329876543 reussi. Montant: 25 000 Ar. Commission: 250 Ar. Nouveau Solde: 300 000 Ar. Trans ID: CI261210.1120.C99999."
        val p3 = MvolaSmsParser.parseSingle(sms3)
        assertNotNull(p3)
        assertEquals(OperatorType.ORANGE_MONEY, p3!!.operator)
        assertEquals(TransactionType.DEPOT, p3.type)
        assertEquals(25_000L, p3.amountH)
        assertEquals(250L, p3.bonusI)
        assertEquals("0329876543", p3.phoneNumber)

        val airtelDepot = "Depot de Ar10000 pour Tolotriniaina *32910698.Commission 170 Ar.Solde Ar981337 ID:CI261204.0830.A12345"
        val p4 = MvolaSmsParser.parseSingle(airtelDepot)
        assertNotNull(p4)
        assertEquals(OperatorType.AIRTEL_MONEY, p4!!.operator)
        assertEquals(TransactionType.DEPOT, p4.type)

        val orangePour1 = "Depot de 1000 Ar pour NJARANIAINA FANOHERY (0325930748) réussi. Commission : 8.0 Ar. Nouveau solde: 5135 Ar. Trans Id: CI261211.0754.B99820."
        val p5 = MvolaSmsParser.parseSingle(orangePour1)
        assertNotNull(p5)
        assertEquals(OperatorType.ORANGE_MONEY, p5!!.operator)
        assertEquals(TransactionType.DEPOT, p5.type)
        assertEquals(1_000L, p5.amountH)
        assertEquals("NJARANIAINA FANOHERY", p5.name)
        assertEquals("0325930748", p5.phoneNumber)
        assertEquals(8L, p5.bonusI)
        assertEquals(5_135L, p5.solde)
        assertEquals("CI261211.0754.B99820", p5.refId)
        assertEquals("11/12/26", p5.dateText)
        assertEquals("07:54", p5.timeText)

        val orangePour2 = "Depot de 3000 Ar pour NJARANIAINA FANOHERY (0320255544) réussi. Commission : 53.0 Ar. Nouveau solde: 6127 Ar. Trans Id: CI261211.0742.D94109."
        val p6 = MvolaSmsParser.parseSingle(orangePour2)
        assertNotNull(p6)
        assertEquals(OperatorType.ORANGE_MONEY, p6!!.operator)
        assertEquals(TransactionType.DEPOT, p6.type)
        assertEquals(3_000L, p6.amountH)
        assertEquals(53L, p6.bonusI)
        assertEquals(6_127L, p6.solde)
        assertEquals("0320255544", p6.phoneNumber)
    }

    @Test
    fun `parse orange jirama sms with single-s Commision and fix legacy minus 500 rows`() {
        val jirama1 = "Paiement JIRAMA reussi , Numero : 257261226367198 Déc 2026 de 30142.2 Ar Nom: RASOLOARISON . Commision : 354.0Ar. Solde : 1646248.0Ar. TransId : PP261216.1404.C79485."
        val parsed1 = MvolaSmsParser.parseSingle(jirama1)
        assertNotNull(parsed1)
        val tx1 = ProfitCalculator.calculate(parsed1!!, brackets, factureBrackets)
        assertEquals(OperatorType.ORANGE_MONEY, tx1.operator)
        assertEquals(TransactionType.FACTURE, tx1.type)
        assertEquals("JIRAMA • RASOLOARISON", tx1.name)
        assertEquals("257261226367198", tx1.phoneNumber)
        assertEquals(30_142L, tx1.amountH)
        assertEquals(354L, tx1.bonusI)
        assertEquals(500L, tx1.fraisJ)
        assertEquals(600L, tx1.mandefaSyMakaK)
        assertEquals(600L - 500L + 354L, tx1.tombonyM)
        assertEquals(1_646_248L, tx1.solde)
        assertEquals("PP261216.1404.C79485", tx1.refId)

        val jirama2 = "Paiement JIRAMA reussi , Numero : 257260826232091 Août 2026 de 45328.7 Ar Nom: M RANDRIANARISOA GIL . Commision : 315.0Ar. Solde : 1600919.0Ar. TransId : PP261216.1405.C79486."
        val parsed2 = MvolaSmsParser.parseSingle(jirama2)
        assertNotNull(parsed2)
        val tx2 = ProfitCalculator.calculate(parsed2!!, brackets, factureBrackets)
        assertEquals("JIRAMA • M RANDRIANARISOA GIL", tx2.name)
        assertEquals(45_329L, tx2.amountH)
        assertEquals(315L, tx2.bonusI)
        assertEquals(600L, tx2.mandefaSyMakaK)
        assertEquals(600L - 500L + 315L, tx2.tombonyM)

        // Simulate legacy stored row where Commision failed to parse and K was 0 (bonusI = 0, K = 0, tombonyM = -500)
        val legacyBroken = tx1.copy(bonusI = 0L, fraisJ = 500L, mandefaSyMakaK = 0L, tombonyM = -500L, manualOverride = false)
        val zeroJBrackets = factureBrackets.map { it.copy(vidinyMandefaJ = 0L) }
        val fixed = ProfitCalculator.recalculateFacture(legacyBroken, zeroJBrackets)
        assertEquals(354L, fixed.bonusI)
        assertEquals(0L, fixed.fraisJ)
        assertEquals(600L, fixed.mandefaSyMakaK)
        assertEquals(600L - 0L + 354L, fixed.tombonyM)

        // Manual edit sets manualOverride = true so table recalculation preserves custom K, J, I values
        val manual = ProfitCalculator.updateFacture(legacyBroken, bonusI = 354L, fraisJ = 100L, saranyK = 700L)
        assertTrue(manual.manualOverride)
        assertEquals(700L, manual.mandefaSyMakaK)
        assertEquals(700L - 100L + 354L, manual.tombonyM)
        val afterRecalc = ProfitCalculator.recalculateFacture(manual, factureBrackets)
        assertEquals(700L, afterRecalc.mandefaSyMakaK)
        assertEquals(100L, afterRecalc.fraisJ)
        assertEquals(700L - 100L + 354L, afterRecalc.tombonyM)
    }

    @Test
    fun `native xlsx workbook generates valid two-sheet zip with sum formulas`() {
        val retraitSms = "Retrait de 0328183457 reussi. Montant: 100000 Ar. Commission: 1017 Ar. Nouveau Solde 322479 Ar. Trans ID: CO261204.0838.A27472."
        val jiramaSms = "Paiement JIRAMA reussi , Numero : 257261226367198 Déc 2026 de 30142.2 Ar Nom: A & B <Test>. Commision : 354.0Ar. Solde : 1646248.0Ar. TransId : PP261216.1404.C79485."
        val tx1 = ProfitCalculator.calculate(MvolaSmsParser.parseSingle(retraitSms)!!, brackets, factureBrackets)
        val tx2 = ProfitCalculator.calculate(MvolaSmsParser.parseSingle(jiramaSms)!!, brackets, factureBrackets)

        val bytes = XlsxExporter.toXlsxBytes(
            transactions = listOf(tx1, tx2),
            shopName = "CashpointF & Partners",
            shopPhone = "0341234567"
        )
        assertTrue(bytes.size > 500)

        val entries = linkedMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries[entry.name] = zis.readBytes().toString(Charsets.UTF_8)
                entry = zis.nextEntry
            }
        }

        assertEquals(
            setOf(
                "[Content_Types].xml",
                "_rels/.rels",
                "xl/workbook.xml",
                "xl/_rels/workbook.xml.rels",
                "xl/styles.xml",
                "xl/worksheets/sheet1.xml",
                "xl/worksheets/sheet2.xml"
            ),
            entries.keys
        )

        val workbookXml = entries.getValue("xl/workbook.xml")
        assertTrue(workbookXml.contains("""name="Fifanakalozana""""))
        assertTrue(workbookXml.contains("""name="Famintinana""""))

        val sheet1 = entries.getValue("xl/worksheets/sheet1.xml")
        assertTrue(sheet1.contains("A &amp; B &lt;Test&gt;"))
        assertTrue(sheet1.contains("<v>600</v>"))
        assertTrue(sheet1.contains("<f>SUM(I2:I3)</f>"))
        assertTrue(sheet1.contains("<f>SUM(L2:L3)</f>"))
        assertTrue(sheet1.contains("<f>SUM(N2:N3)</f>"))
        assertTrue(sheet1.contains("TOTALY"))

        val sheet2 = entries.getValue("xl/worksheets/sheet2.xml")
        assertTrue(sheet2.contains("CashpointF &amp; Partners"))
        assertTrue(sheet2.contains("0341234567"))
        assertTrue(sheet2.contains("Orange Money"))
        assertTrue(sheet2.contains("Faktiora"))
    }

    @Test
    fun `parse all 5 mvola sms from screenshot in batch and single-line forms`() {
        val newlineBatch = """
            50 000 Ar recu de Andriniaina 0382281392 le 04/08/26 a 17:28. Bonus:500 Ar. Solde: 3 047 682 Ar. Ref: 4879212835.
            Vous avez credite Tsiory A (0386364757) de 3 150 Ar le 04/08/26 a 15:18. Bonus: 67 Ar. Solde : 3 720 274 Ar. Frais: 70 Ar. Ref: 4871053999
            Vous avez credite Estelle (0383456967) de 40 000 Ar le 21/12/26 a 16:21. Bonus:292 Ar. Solde : 1 0186 Ar. Ref: 13078047248
            2 000 Ar recu de RAZAFINARIVO 0349541634 le 21/12/26 a 15:44. Raison: 2. Solde: 1 120 358 Ar. Ref 13075196775
            2 000 Ar envoye a TSIORY 0387661205 le 21/12/26 a 15:44. Frais: 25 Ar. Raison: 2. Solde: 656 480 Ar. Ref: 13075196775
        """.trimIndent()

        val parsed = MvolaSmsParser.parseBatch(newlineBatch)
        assertEquals(5, parsed.size)

        // Row 143: Retrait
        assertEquals(TransactionType.RETRAIT, parsed[0].type)
        assertEquals(50_000L, parsed[0].amountH)
        assertEquals(500L, parsed[0].bonusI)
        assertEquals(3_047_682L, parsed[0].solde)
        assertEquals("4879212835", parsed[0].refId)

        // Row 144: Depot with frais
        assertEquals(TransactionType.DEPOT, parsed[1].type)
        assertEquals(3_150L, parsed[1].amountH)
        assertEquals(67L, parsed[1].bonusI)
        assertEquals(70L, parsed[1].fraisJ)
        assertEquals(3_720_274L, parsed[1].solde)

        // Row 145: Depot with Bonus:292 (no space) and Solde : 1 0186
        assertEquals(TransactionType.DEPOT, parsed[2].type)
        assertEquals(40_000L, parsed[2].amountH)
        assertEquals(292L, parsed[2].bonusI)
        assertEquals(0L, parsed[2].fraisJ)
        assertEquals(10_186L, parsed[2].solde)
        assertEquals("13078047248", parsed[2].refId)

        // Row 146: Transfert Miditra with Ref (no colon)
        assertEquals(TransactionType.TRANSFERT_MIDITRA, parsed[3].type)
        assertEquals(2_000L, parsed[3].amountH)
        assertEquals(1_120_358L, parsed[3].solde)
        assertEquals("13075196775", parsed[3].refId)

        // Row 147: Transfert Mivoaka
        assertEquals(TransactionType.TRANSFERT_MIVOAKA, parsed[4].type)
        assertEquals(2_000L, parsed[4].amountH)
        assertEquals(25L, parsed[4].fraisJ)
        assertEquals(656_480L, parsed[4].solde)

        // Single-line form separated only by spaces after Ref
        val singleLine = newlineBatch.lines().joinToString(" ")
        val singleLineParsed = MvolaSmsParser.parseBatch(singleLine)
        assertEquals(5, singleLineParsed.size)
    }

    @Test
    fun `parse extended orange money and airtel money sms variations`() {
        val orangeRetraitNoDot = "Retrait de +261328183457 reussi Montant: Ar 50000. Commission: 500 Ar. Nouveau Solde 250000 Ar. TID: CO261227.0910.A11111."
        val r1 = MvolaSmsParser.parseSingle(orangeRetraitNoDot)!!
        assertEquals(OperatorType.ORANGE_MONEY, r1.operator)
        assertEquals(TransactionType.RETRAIT, r1.type)
        assertEquals("0328183457", r1.phoneNumber)
        assertEquals(50_000L, r1.amountH)
        assertEquals("CO261227.0910.A11111", r1.refId)

        val orangeFahanaShort = "Achat de credit Orange Money de 1000 Ar reussi. Nouveau Solde: 10000 Ar. Trans Id: RC261227.0915.B22222."
        val r2 = MvolaSmsParser.parseSingle(orangeFahanaShort)!!
        assertEquals(OperatorType.ORANGE_MONEY, r2.operator)
        assertEquals(TransactionType.FAHANA, r2.type)
        assertEquals(1_000L, r2.amountH)

        val orangeInAlt = "Vous avez recu un transfert de Ar 15000 de RAKOTO +261327759018. Solde: 100000 Ar. Txn ID: PP261227.0920.C33333."
        val r3 = MvolaSmsParser.parseSingle(orangeInAlt)!!
        assertEquals(OperatorType.ORANGE_MONEY, r3.operator)
        assertEquals(TransactionType.TRANSFERT_MIDITRA, r3.type)
        assertEquals("0327759018", r3.phoneNumber)
        assertEquals(15_000L, r3.amountH)

        val airtelDepotNoName = "Depot de Ar 20000 pour (*32910698). Commission 200 Ar. Solde Ar 500000 ID. CI261227.0925.D44444"
        val r4 = MvolaSmsParser.parseSingle(airtelDepotNoName)!!
        assertEquals(OperatorType.AIRTEL_MONEY, r4.operator)
        assertEquals(TransactionType.DEPOT, r4.type)
        assertEquals("0332910698", r4.phoneNumber)
        assertEquals(20_000L, r4.amountH)
        assertEquals("CI261227.0925.D44444", r4.refId)

        val airtelInWithName = "Vous avez recu Ar 12000 de JEAN 331630850. Solde Ar 400000. ID: PP261227.0930.E55555"
        val r5 = MvolaSmsParser.parseSingle(airtelInWithName)!!
        assertEquals(OperatorType.AIRTEL_MONEY, r5.operator)
        assertEquals(TransactionType.TRANSFERT_MIDITRA, r5.type)
        assertEquals("0331630850", r5.phoneNumber)
        assertEquals(12_000L, r5.amountH)
    }

    @Test
    fun `parseBatch keeps leading refId and avoids word-boundary collisions or future transId dates`() {
        val leadingRefSms = "Trans ID: CI261227.1430.A99999. Depot de 25000 Ar vers le 0321234567 reussi. Nouveau Solde: 300000 Ar."
        val leadingBatch = MvolaSmsParser.parseBatch(leadingRefSms)
        assertEquals(1, leadingBatch.size)
        assertEquals("CI261227.1430.A99999", leadingBatch[0].refId)
        assertEquals(25_000L, leadingBatch[0].amountH)

        val valideCollisionSms = "Transaction valide et rapide. Votre reference client OK. 50 000 Ar recu de RAKOTO 0341234567 le 27-12-26 a 14h30. Bonus: 500 Ar. Solde: 400 000 Ar. Ref: 9876543210"
        val rValide = MvolaSmsParser.parseSingle(valideCollisionSms)!!
        assertEquals("9876543210", rValide.refId)
        assertEquals("27/12/26", rValide.dateText)
        assertEquals("14:30", rValide.timeText)

        // Future-looking DDMMYY ref should fall back to fallbackMillis instead of filing SMS under year 2027
        val fallbackMs = MvolaSmsParser.parseDateTimeToMillis("27/12/26", "10:00", 0L)
        val futureRefSms = "Vous avez recu Ar 15000 du 331630850. Solde Ar 400000. ID: PP271226.1000.E11111"
        val rFuture = MvolaSmsParser.parseSingle(futureRefSms, fallbackMs)!!
        assertEquals(fallbackMs, rFuture.timestampMillis)
        assertEquals("27/12/26", rFuture.dateText)

        // Trailing .Orange suffix should be trimmed cleanly
        val orangeSuffixSms = "Votre achat de credit Orange de 500Ar est reussi. Nouveau Solde 34958Ar. TransId RC261204.0941.D53489.Orange Money vous remercie."
        val rSuffix = MvolaSmsParser.parseSingle(orangeSuffixSms)!!
        assertEquals("RC261204.0941.D53489", rSuffix.refId)
    }

    @Test
    fun `sanitizeDateTime normalizes MVola future year 27-12-27 to 27-12-26 preserving time`() {
        val receivedOn2026 = MvolaSmsParser.parseDateTimeToMillis("27/12/26", "15:16", 0L)
        val expected2026 = MvolaSmsParser.parseDateTimeToMillis("27/12/26", "15:16", 0L)
        val mvolaRetrait2027 = "4 300 Ar recu de Olisoa Elmine 0383267012 le 27/12/27 a 15:16. Bonus: 58 Ar. Solde: 1 308 832 Ar. Ref: 13433857635"
        val parsed = MvolaSmsParser.parseSingle(mvolaRetrait2027, receivedOn2026)!!
        assertEquals("27/12/26", parsed.dateText)
        assertEquals("15:16", parsed.timeText)
        assertEquals(expected2026, parsed.timestampMillis)
        assertEquals(4_300L, parsed.amountH)
        assertEquals(1_308_832L, parsed.solde)

        val mvolaDepot2027 = "Vous avez credite Jessica Clemence (0345439311) de 6 000 Ar le 27/12/27 a 15:01. Bonus: 58 Ar. Solde : 1 304 474 Ar. Ref: 13433118558"
        val expectedDepot = MvolaSmsParser.parseDateTimeToMillis("27/12/26", "15:01", 0L)
        val parsedDepot = MvolaSmsParser.parseSingle(mvolaDepot2027, receivedOn2026)!!
        assertEquals("27/12/26", parsedDepot.dateText)
        assertEquals("15:01", parsedDepot.timeText)
        assertEquals(expectedDepot, parsedDepot.timestampMillis)
    }
}
