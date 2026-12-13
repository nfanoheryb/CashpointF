package com.example.license

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import android.provider.Settings
import java.net.URLEncoder
import java.util.UUID
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

enum class LicenseState {
    TRIAL_ACTIVE,
    TRIAL_EXPIRED,
    LICENSE_ACTIVE,
    LICENSE_EXPIRED,
    LIFETIME
}

data class LicenseStatus(
    val deviceId: String,
    val state: LicenseState,
    val isAccessAllowed: Boolean,
    val remainingMillis: Long,
    val expiresAtMillis: Long,
    val activePlan: LicensePlan?,
    val isTampered: Boolean = false
)

sealed interface ActivationResult {
    data class Success(
        val plan: LicensePlan,
        val usedCount: Int,
        val maxUses: Int,
        val status: LicenseStatus
    ) : ActivationResult

    data class Error(val message: String) : ActivationResult
}

class LicenseManager(
    private val prefs: SharedPreferences,
    private val rawDeviceSeed: String,
    private val nowMillisProvider: () -> Long = { System.currentTimeMillis() },
    private val publicKeySpkiB64: String = LicenseCrypto.DEFAULT_PUBLIC_KEY_SPKI_B64
) {
    constructor(context: Context) : this(
        prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
        rawDeviceSeed = resolveDeviceSeed(context.applicationContext)
    )

    val deviceId: String = LicenseCrypto.deriveDeviceId(rawDeviceSeed)

    fun refreshAndGetStatus(): LicenseStatus {
        val now = nowMillisProvider()
        val state = loadOrInitializeState(now)
        val effectiveNow = maxOf(now, state.lastSeenMs)
        if (effectiveNow > state.lastSeenMs && !state.tampered) {
            saveState(state.copy(lastSeenMs = effectiveNow))
        }
        return evaluateStatus(state, effectiveNow)
    }

    fun activateCode(rawInput: String): ActivationResult {
        val now = nowMillisProvider()
        val state = loadOrInitializeState(now)
        val effectiveNow = maxOf(now, state.lastSeenMs)

        val token = LicenseCrypto.verifyToken(
            rawInput = rawInput,
            deviceId = deviceId,
            publicKeySpkiB64 = publicKeySpkiB64
        ) ?: return ActivationResult.Error(
            "Lakile tsy mety na tsy natao ho an'ny ID $deviceId."
        )

        val usedCounts = state.usedCounts.toMutableMap()
        val alreadyUsed = usedCounts[token.fingerprint] ?: 0
        if (alreadyUsed >= token.maxUses) {
            return ActivationResult.Error(
                "Efa nampiasaina ($alreadyUsed/${token.maxUses}) ity lakile ity. Mividiana lakile vaovao."
            )
        }

        val newUsedCount = alreadyUsed + 1
        usedCounts[token.fingerprint] = newUsedCount

        val newIsLifetime = state.isLifetime || token.plan == LicensePlan.LIFETIME
        val newExpiry = if (newIsLifetime) {
            Long.MAX_VALUE
        } else {
            val baseStart = if (!state.tampered && state.licenseExpiryMs > effectiveNow) {
                state.licenseExpiryMs
            } else {
                effectiveNow
            }
            baseStart + token.plan.durationMillis
        }

        val updated = state.copy(
            lastSeenMs = effectiveNow,
            licenseExpiryMs = newExpiry,
            isLifetime = newIsLifetime,
            activePlanCode = token.plan.code,
            usedCounts = usedCounts,
            tampered = false
        )
        saveState(updated)
        return ActivationResult.Success(
            plan = token.plan,
            usedCount = newUsedCount,
            maxUses = token.maxUses,
            status = evaluateStatus(updated, effectiveNow)
        )
    }

    fun buildWhatsAppOrderUrl(plan: LicensePlan): String {
        val message = "Salama o, hangataka lakile CashpointF (${plan.label}) ho an'ny ID Fitaovana: $deviceId"
        val encoded = URLEncoder.encode(message, "UTF-8").replace("+", "%20")
        return "https://wa.me/261331602733?text=$encoded"
    }

    private fun evaluateStatus(state: StoredLicenseState, effectiveNow: Long): LicenseStatus {
        if (state.tampered) {
            return LicenseStatus(
                deviceId = deviceId,
                state = LicenseState.TRIAL_EXPIRED,
                isAccessAllowed = false,
                remainingMillis = 0L,
                expiresAtMillis = 0L,
                activePlan = null,
                isTampered = true
            )
        }

        if (state.isLifetime) {
            return LicenseStatus(
                deviceId = deviceId,
                state = LicenseState.LIFETIME,
                isAccessAllowed = true,
                remainingMillis = Long.MAX_VALUE,
                expiresAtMillis = Long.MAX_VALUE,
                activePlan = LicensePlan.LIFETIME
            )
        }

        if (state.activePlanCode != 0 && state.licenseExpiryMs > 0L) {
            val plan = LicensePlan.fromCode(state.activePlanCode)
            val remaining = (state.licenseExpiryMs - effectiveNow).coerceAtLeast(0L)
            return if (remaining > 0L) {
                LicenseStatus(
                    deviceId = deviceId,
                    state = LicenseState.LICENSE_ACTIVE,
                    isAccessAllowed = true,
                    remainingMillis = remaining,
                    expiresAtMillis = state.licenseExpiryMs,
                    activePlan = plan
                )
            } else {
                LicenseStatus(
                    deviceId = deviceId,
                    state = LicenseState.LICENSE_EXPIRED,
                    isAccessAllowed = false,
                    remainingMillis = 0L,
                    expiresAtMillis = state.licenseExpiryMs,
                    activePlan = plan
                )
            }
        }

        val trialExpiry = state.trialStartMs + TRIAL_DURATION_MILLIS
        val remainingTrial = (trialExpiry - effectiveNow).coerceAtLeast(0L)
        return if (remainingTrial > 0L) {
            LicenseStatus(
                deviceId = deviceId,
                state = LicenseState.TRIAL_ACTIVE,
                isAccessAllowed = true,
                remainingMillis = remainingTrial,
                expiresAtMillis = trialExpiry,
                activePlan = null
            )
        } else {
            LicenseStatus(
                deviceId = deviceId,
                state = LicenseState.TRIAL_EXPIRED,
                isAccessAllowed = false,
                remainingMillis = 0L,
                expiresAtMillis = trialExpiry,
                activePlan = null
            )
        }
    }

    private data class StoredLicenseState(
        val trialStartMs: Long,
        val lastSeenMs: Long,
        val licenseExpiryMs: Long,
        val isLifetime: Boolean,
        val activePlanCode: Int,
        val usedCounts: Map<String, Int>,
        val tampered: Boolean = false
    )

    private fun loadOrInitializeState(now: Long): StoredLicenseState {
        if (!prefs.contains(KEY_TRIAL_START)) {
            val initial = StoredLicenseState(
                trialStartMs = now,
                lastSeenMs = now,
                licenseExpiryMs = 0L,
                isLifetime = false,
                activePlanCode = 0,
                usedCounts = emptyMap()
            )
            saveState(initial)
            return initial
        }

        val trialStart = prefs.getLong(KEY_TRIAL_START, now)
        val lastSeen = prefs.getLong(KEY_LAST_SEEN, trialStart)
        val licenseExpiry = prefs.getLong(KEY_LICENSE_EXPIRY, 0L)
        val isLifetime = prefs.getBoolean(KEY_IS_LIFETIME, false)
        val activePlanCode = prefs.getInt(KEY_ACTIVE_PLAN_CODE, 0)
        val usedCountsRaw = prefs.getString(KEY_USED_COUNTS, "") ?: ""
        val storedTag = prefs.getString(KEY_INTEGRITY_TAG, "") ?: ""

        val expectedTag = computeIntegrityTag(
            trialStart = trialStart,
            lastSeen = lastSeen,
            licenseExpiry = licenseExpiry,
            isLifetime = isLifetime,
            activePlanCode = activePlanCode,
            usedCountsRaw = usedCountsRaw
        )
        val isValid = storedTag.isNotEmpty() && storedTag == expectedTag
        return StoredLicenseState(
            trialStartMs = trialStart,
            lastSeenMs = lastSeen,
            licenseExpiryMs = licenseExpiry,
            isLifetime = isLifetime,
            activePlanCode = activePlanCode,
            usedCounts = parseUsedCounts(usedCountsRaw),
            tampered = !isValid
        )
    }

    private fun saveState(state: StoredLicenseState) {
        val usedCountsRaw = serializeUsedCounts(state.usedCounts)
        val tag = computeIntegrityTag(
            trialStart = state.trialStartMs,
            lastSeen = state.lastSeenMs,
            licenseExpiry = state.licenseExpiryMs,
            isLifetime = state.isLifetime,
            activePlanCode = state.activePlanCode,
            usedCountsRaw = usedCountsRaw
        )
        prefs.edit()
            .putLong(KEY_TRIAL_START, state.trialStartMs)
            .putLong(KEY_LAST_SEEN, state.lastSeenMs)
            .putLong(KEY_LICENSE_EXPIRY, state.licenseExpiryMs)
            .putBoolean(KEY_IS_LIFETIME, state.isLifetime)
            .putInt(KEY_ACTIVE_PLAN_CODE, state.activePlanCode)
            .putString(KEY_USED_COUNTS, usedCountsRaw)
            .putString(KEY_INTEGRITY_TAG, tag)
            .apply()
    }

    private fun computeIntegrityTag(
        trialStart: Long,
        lastSeen: Long,
        licenseExpiry: Long,
        isLifetime: Boolean,
        activePlanCode: Int,
        usedCountsRaw: String
    ): String {
        val payload = "$deviceId|$trialStart|$lastSeen|$licenseExpiry|$isLifetime|$activePlanCode|$usedCountsRaw"
        val mac = Mac.getInstance("HmacSHA256")
        val keyBytes = LicenseCrypto.sha256("cashpointf-hmac-v1:$deviceId:$publicKeySpkiB64".toByteArray(Charsets.UTF_8))
        mac.init(SecretKeySpec(keyBytes, "HmacSHA256"))
        return LicenseCrypto.toHex(mac.doFinal(payload.toByteArray(Charsets.UTF_8)))
    }

    private fun parseUsedCounts(raw: String): Map<String, Int> {
        if (raw.isBlank()) return emptyMap()
        val result = LinkedHashMap<String, Int>()
        raw.split(';').forEach { entry ->
            val parts = entry.split(':')
            if (parts.size == 2) {
                val count = parts[1].toIntOrNull()
                if (parts[0].isNotBlank() && count != null && count > 0) {
                    result[parts[0]] = count
                }
            }
        }
        return result
    }

    private fun serializeUsedCounts(counts: Map<String, Int>): String {
        return counts.entries
            .sortedBy { it.key }
            .joinToString(";") { "${it.key}:${it.value}" }
    }

    companion object {
        const val TRIAL_DURATION_MILLIS: Long = 2L * 24L * 60L * 60L * 1000L // 2 days
        private const val PREFS_NAME = "cash_point_license_prefs"
        private const val FALLBACK_SEED_PREFS = "cash_point_license_seed_prefs"
        private const val KEY_FALLBACK_SEED = "fallback_device_seed"
        private const val KEY_TRIAL_START = "trial_start_ms"
        private const val KEY_LAST_SEEN = "last_seen_ms"
        private const val KEY_LICENSE_EXPIRY = "license_expiry_ms"
        private const val KEY_IS_LIFETIME = "is_lifetime"
        private const val KEY_ACTIVE_PLAN_CODE = "active_plan_code"
        private const val KEY_USED_COUNTS = "used_counts"
        private const val KEY_INTEGRITY_TAG = "integrity_tag"

        @SuppressLint("HardwareIds")
        private fun resolveDeviceSeed(context: Context): String {
            val androidId = try {
                Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
            } catch (_: Exception) {
                null
            }
            if (!androidId.isNullOrBlank() && androidId != "9774d56d682e549c") {
                return androidId
            }
            val seedPrefs = context.getSharedPreferences(FALLBACK_SEED_PREFS, Context.MODE_PRIVATE)
            val saved = seedPrefs.getString(KEY_FALLBACK_SEED, null)
            if (!saved.isNullOrBlank()) return saved
            val generated = UUID.randomUUID().toString()
            seedPrefs.edit().putString(KEY_FALLBACK_SEED, generated).apply()
            return generated
        }
    }
}
