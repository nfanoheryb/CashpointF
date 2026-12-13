package com.example

import android.content.SharedPreferences
import com.example.license.ActivationResult
import com.example.license.LicenseCrypto
import com.example.license.LicenseManager
import com.example.license.LicensePlan
import com.example.license.LicenseState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.Signature
import java.security.spec.ECGenParameterSpec

class LicenseTest {

    private class InMemorySharedPreferences : SharedPreferences {
        private val data = linkedMapOf<String, Any?>()

        override fun getAll(): MutableMap<String, *> = data.toMutableMap()
        override fun getString(key: String?, defValue: String?): String? =
            (data[key] as? String) ?: defValue
        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            (data[key] as? MutableSet<String>) ?: defValues
        override fun getInt(key: String?, defValue: Int): Int =
            (data[key] as? Int) ?: defValue
        override fun getLong(key: String?, defValue: Long): Long =
            (data[key] as? Long) ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float =
            (data[key] as? Float) ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean =
            (data[key] as? Boolean) ?: defValue
        override fun contains(key: String?): Boolean = data.containsKey(key)
        override fun edit(): SharedPreferences.Editor = EditorImpl()
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit

        fun tamperRaw(key: String, value: Any?) {
            data[key] = value
        }

        private inner class EditorImpl : SharedPreferences.Editor {
            private val pending = linkedMapOf<String, Any?>()
            private val removals = hashSetOf<String>()
            private var clearAll = false

            override fun putString(key: String?, value: String?): SharedPreferences.Editor = apply {
                if (key != null) { removals.remove(key); pending[key] = value }
            }
            override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor = apply {
                if (key != null) { removals.remove(key); pending[key] = values }
            }
            override fun putInt(key: String?, value: Int): SharedPreferences.Editor = apply {
                if (key != null) { removals.remove(key); pending[key] = value }
            }
            override fun putLong(key: String?, value: Long): SharedPreferences.Editor = apply {
                if (key != null) { removals.remove(key); pending[key] = value }
            }
            override fun putFloat(key: String?, value: Float): SharedPreferences.Editor = apply {
                if (key != null) { removals.remove(key); pending[key] = value }
            }
            override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor = apply {
                if (key != null) { removals.remove(key); pending[key] = value }
            }
            override fun remove(key: String?): SharedPreferences.Editor = apply {
                if (key != null) { pending.remove(key); removals.add(key) }
            }
            override fun clear(): SharedPreferences.Editor = apply {
                clearAll = true; pending.clear(); removals.clear()
            }
            override fun commit(): Boolean {
                apply()
                return true
            }
            override fun apply() {
                if (clearAll) data.clear()
                removals.forEach { data.remove(it) }
                pending.forEach { (k, v) -> data[k] = v }
            }
        }
    }

    private fun generateEcKeyPair(): KeyPair {
        val kpg = KeyPairGenerator.getInstance("EC")
        kpg.initialize(ECGenParameterSpec("secp256r1"))
        return kpg.generateKeyPair()
    }

    private fun encodeStandardBase64(bytes: ByteArray): String {
        val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
        val out = StringBuilder(((bytes.size + 2) / 3) * 4)
        var i = 0
        while (i < bytes.size) {
            val b0 = bytes[i++].toInt() and 0xFF
            val hasB1 = i < bytes.size
            val b1 = if (hasB1) bytes[i++].toInt() and 0xFF else 0
            val hasB2 = i < bytes.size
            val b2 = if (hasB2) bytes[i++].toInt() and 0xFF else 0
            out.append(chars[b0 ushr 2])
            out.append(chars[((b0 and 0x03) shl 4) or (b1 ushr 4)])
            out.append(if (hasB1) chars[((b1 and 0x0F) shl 2) or (b2 ushr 6)] else '=')
            out.append(if (hasB2) chars[b2 and 0x3F] else '=')
        }
        return out.toString()
    }

    private fun signToken(
        keyPair: KeyPair,
        deviceId: String,
        plan: LicensePlan,
        maxUses: Int,
        nonce: Int = 12345678
    ): String {
        val devHash = MessageDigest.getInstance("SHA-256")
            .digest(deviceId.trim().uppercase().toByteArray(Charsets.UTF_8))
        val payload = ByteArray(11)
        payload[0] = 0x01
        System.arraycopy(devHash, 0, payload, 1, 4)
        payload[5] = plan.code.toByte()
        payload[6] = maxUses.toByte()
        val nonceBuf = ByteBuffer.allocate(4).putInt(nonce).array()
        System.arraycopy(nonceBuf, 0, payload, 7, 4)

        val signer = Signature.getInstance("SHA256withECDSA")
        signer.initSign(keyPair.private)
        signer.update(payload)
        val rawSig = LicenseCrypto.derToRaw64(signer.sign())!!

        val full = ByteArray(11 + 64)
        System.arraycopy(payload, 0, full, 0, 11)
        System.arraycopy(rawSig, 0, full, 11, 64)
        return LicenseCrypto.TOKEN_PREFIX + LicenseCrypto.encodeBase64Url(full)
    }

    @Test
    fun `device id format and direct link extraction`() {
        val id = LicenseCrypto.deriveDeviceId("sample-android-seed-01")
        assertTrue(LicenseCrypto.isValidDeviceId(id))
        assertTrue(id.startsWith("CPF-"))

        val fakeCode = "CPF1-" + "A".repeat(100)
        assertEquals(
            fakeCode,
            LicenseCrypto.extractLicenseCode("cashpointf://activate?code=$fakeCode")
        )
        assertEquals(
            fakeCode,
            LicenseCrypto.extractLicenseCode("https://cashpointf.app/activate?code=$fakeCode")
        )
    }

    @Test
    fun `2 day trial expires and clock rollback does not unlock`() {
        val prefs = InMemorySharedPreferences()
        var now = 1_700_000_000_000L
        val mgr = LicenseManager(prefs, "device-seed-trial", { now })

        val startStatus = mgr.refreshAndGetStatus()
        assertEquals(LicenseState.TRIAL_ACTIVE, startStatus.state)
        assertTrue(startStatus.isAccessAllowed)

        // Advance 49 hours -> 2-day trial expired
        now += 49L * 3600L * 1000L
        val expired = mgr.refreshAndGetStatus()
        assertEquals(LicenseState.TRIAL_EXPIRED, expired.state)
        assertFalse(expired.isAccessAllowed)

        // Clock rollback attempt back to day 0 stays expired
        now = 1_700_000_000_000L
        val afterRollback = mgr.refreshAndGetStatus()
        assertEquals(LicenseState.TRIAL_EXPIRED, afterRollback.state)
        assertFalse(afterRollback.isAccessAllowed)
    }

    @Test
    fun `ecdsa activation supports 1M 3M 1Y lifetime and 1x vs 3x usage limits`() {
        val kp = generateEcKeyPair()
        val spkiB64 = encodeStandardBase64(kp.public.encoded)
        val prefs = InMemorySharedPreferences()
        var now = 1_700_000_000_000L
        val mgr = LicenseManager(prefs, "device-seed-ecdsa", { now }, spkiB64)
        val devId = mgr.deviceId

        // Wrong device key is rejected
        val wrongDeviceKey = signToken(kp, "CPF-2345-6789", LicensePlan.ONE_MONTH, 1)
        assertTrue(mgr.activateCode(wrongDeviceKey) is ActivationResult.Error)
        assertNull(LicenseCrypto.verifyToken(wrongDeviceKey, devId, spkiB64))

        // 1x key works once, rejected on 2nd attempt
        val oneUseKey = signToken(kp, devId, LicensePlan.ONE_MONTH, maxUses = 1, nonce = 111)
        val res1 = mgr.activateCode("cashpointf://activate?code=$oneUseKey")
        assertTrue(res1 is ActivationResult.Success)
        val s1 = (res1 as ActivationResult.Success).status
        assertEquals(LicenseState.LICENSE_ACTIVE, s1.state)
        assertEquals(LicensePlan.ONE_MONTH, s1.activePlan)
        assertEquals(1, res1.usedCount)
        assertEquals(1, res1.maxUses)
        assertTrue(mgr.activateCode(oneUseKey) is ActivationResult.Error)

        // 3x key for 3 months works exactly 3 times, rejected on 4th
        val threeUseKey = signToken(kp, devId, LicensePlan.THREE_MONTHS, maxUses = 3, nonce = 222)
        for (expectedCount in 1..3) {
            val r = mgr.activateCode(threeUseKey)
            assertTrue(r is ActivationResult.Success)
            assertEquals(expectedCount, (r as ActivationResult.Success).usedCount)
            assertEquals(3, r.maxUses)
        }
        assertTrue(mgr.activateCode(threeUseKey) is ActivationResult.Error)

        // 1 Year plan
        val oneYearKey = signToken(kp, devId, LicensePlan.ONE_YEAR, maxUses = 1, nonce = 333)
        val yr = mgr.activateCode(oneYearKey)
        assertTrue(yr is ActivationResult.Success)
        assertEquals(LicensePlan.ONE_YEAR, (yr as ActivationResult.Success).plan)

        // Lifetime plan
        val lifetimeKey = signToken(kp, devId, LicensePlan.LIFETIME, maxUses = 1, nonce = 444)
        val lt = mgr.activateCode(lifetimeKey)
        assertTrue(lt is ActivationResult.Success)
        val ltStatus = (lt as ActivationResult.Success).status
        assertEquals(LicenseState.LIFETIME, ltStatus.state)
        assertTrue(ltStatus.isAccessAllowed)
        assertNotNull(ltStatus.activePlan)
    }

    @Test
    fun `tampered preferences locks access and whatsapp order url includes device id`() {
        val prefs = InMemorySharedPreferences()
        val mgr = LicenseManager(prefs, "device-seed-tamper")
        assertTrue(mgr.refreshAndGetStatus().isAccessAllowed)

        prefs.tamperRaw("is_lifetime", true)
        val tamperedStatus = mgr.refreshAndGetStatus()
        assertTrue(tamperedStatus.isTampered)
        assertFalse(tamperedStatus.isAccessAllowed)

        val waUrl = mgr.buildWhatsAppOrderUrl(LicensePlan.LIFETIME)
        assertTrue(waUrl.startsWith("https://wa.me/261331602733?text="))
        assertTrue(waUrl.contains(mgr.deviceId))
    }
}
