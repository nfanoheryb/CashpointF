package com.example.license

import java.math.BigInteger
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.PublicKey
import java.security.Signature
import java.security.spec.X509EncodedKeySpec

enum class LicensePlan(
    val code: Int,
    val label: String,
    val durationDays: Int
) {
    ONE_MONTH(1, "1 Volana (30 andro)", 30),
    THREE_MONTHS(3, "3 Volana (90 andro)", 90),
    ONE_YEAR(12, "1 Taona (365 andro)", 365),
    LIFETIME(255, "Mandrakizay", Int.MAX_VALUE);

    val durationMillis: Long
        get() = if (this == LIFETIME) Long.MAX_VALUE else durationDays.toLong() * 86_400_000L

    companion object {
        fun fromCode(code: Int): LicensePlan? = entries.firstOrNull { it.code == code }
    }
}

data class VerifiedLicenseToken(
    val plan: LicensePlan,
    val maxUses: Int,
    val fingerprint: String
)

object LicenseCrypto {

    // Matches EXPECTED_PUBLIC_KEY_SPKI_B64 in keygen/cashpointf-generator.html (ECDSA P-256 public key).
    const val DEFAULT_PUBLIC_KEY_SPKI_B64 =
        "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEYSbxyPgM6+aQyDOSWAWmqk+uRpBexkO1o0TBAZOIS9+BdSroeahPLD/2qNeCYc3HEjWDLbP77D6iMjafKPNsLw=="

    const val TOKEN_PREFIX = "CPF1-"
    const val DEVICE_PREFIX = "CPF-"
    private const val DEVICE_ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"
    private const val PAYLOAD_SIZE = 11
    private const val SIG_SIZE = 64
    private const val TOTAL_SIZE = PAYLOAD_SIZE + SIG_SIZE

    private val tokenExtractRegex = Regex("""CPF1-[A-Za-z0-9_-]{90,120}""")

    fun deriveDeviceId(rawSeed: String): String {
        val digest = sha256("cashpointf-device-v1:$rawSeed".toByteArray(Charsets.UTF_8))
        val chars = CharArray(8) { idx ->
            val byteVal = digest[idx].toInt() and 0xFF
            DEVICE_ALPHABET[byteVal % DEVICE_ALPHABET.length]
        }
        val part1 = String(chars, 0, 4)
        val part2 = String(chars, 4, 4)
        return "$DEVICE_PREFIX$part1-$part2"
    }

    fun isValidDeviceId(deviceId: String): Boolean {
        return Regex("""^CPF-[2-9A-HJ-NP-Z]{4}-[2-9A-HJ-NP-Z]{4}$""").matches(deviceId.trim().uppercase())
    }

    fun extractLicenseCode(rawInput: String): String {
        val trimmed = rawInput.trim()
        tokenExtractRegex.find(trimmed)?.value?.let { return it }
        return trimmed
    }

    fun verifyToken(
        rawInput: String,
        deviceId: String,
        publicKeySpkiB64: String = DEFAULT_PUBLIC_KEY_SPKI_B64
    ): VerifiedLicenseToken? {
        val code = extractLicenseCode(rawInput)
        if (!code.startsWith(TOKEN_PREFIX)) return null

        val normalizedDeviceId = deviceId.trim().uppercase()
        if (!isValidDeviceId(normalizedDeviceId)) return null

        val body = code.removePrefix(TOKEN_PREFIX)
        val full = decodeBase64Url(body) ?: return null
        if (full.size != TOTAL_SIZE) return null

        val payload = full.copyOfRange(0, PAYLOAD_SIZE)
        val rawSig = full.copyOfRange(PAYLOAD_SIZE, TOTAL_SIZE)

        if (payload[0] != 0x01.toByte()) return null

        val expectedDevHash = sha256(normalizedDeviceId.toByteArray(Charsets.UTF_8)).copyOfRange(0, 4)
        val tokenDevHash = payload.copyOfRange(1, 5)
        if (!expectedDevHash.contentEquals(tokenDevHash)) return null

        val planCode = payload[5].toInt() and 0xFF
        val plan = LicensePlan.fromCode(planCode) ?: return null

        val maxUses = payload[6].toInt() and 0xFF
        if (maxUses != 1 && maxUses != 3) return null

        val publicKey = parseSpkiPublicKey(publicKeySpkiB64) ?: return null
        val derSig = raw64ToDer(rawSig) ?: return null

        val verified = try {
            val verifier = Signature.getInstance("SHA256withECDSA")
            verifier.initVerify(publicKey)
            verifier.update(payload)
            verifier.verify(derSig)
        } catch (_: Exception) {
            false
        }
        if (!verified) return null

        val fingerprint = toHex(sha256(payload)).take(24)
        return VerifiedLicenseToken(
            plan = plan,
            maxUses = maxUses,
            fingerprint = fingerprint
        )
    }

    internal fun parseSpkiPublicKey(spkiB64: String): PublicKey? {
        val bytes = decodeBase64Standard(spkiB64.trim()) ?: return null
        return try {
            KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(bytes))
        } catch (_: Exception) {
            null
        }
    }

    internal fun raw64ToDer(sig64: ByteArray): ByteArray? {
        if (sig64.size != SIG_SIZE) return null
        val rBytes = BigInteger(1, sig64.copyOfRange(0, 32)).toByteArray()
        val sBytes = BigInteger(1, sig64.copyOfRange(32, 64)).toByteArray()
        val seqLen = 2 + rBytes.size + 2 + sBytes.size
        if (seqLen >= 128) return null
        val out = ByteArray(2 + seqLen)
        var pos = 0
        out[pos++] = 0x30
        out[pos++] = seqLen.toByte()
        out[pos++] = 0x02
        out[pos++] = rBytes.size.toByte()
        System.arraycopy(rBytes, 0, out, pos, rBytes.size)
        pos += rBytes.size
        out[pos++] = 0x02
        out[pos++] = sBytes.size.toByte()
        System.arraycopy(sBytes, 0, out, pos, sBytes.size)
        return out
    }

    internal fun derToRaw64(der: ByteArray): ByteArray? {
        return try {
            if (der.size < 8 || der[0] != 0x30.toByte()) return null
            var idx = 2
            if ((der[1].toInt() and 0x80) != 0) idx++
            if (der[idx] != 0x02.toByte()) return null
            val rLen = der[idx + 1].toInt() and 0xFF
            val rStart = idx + 2
            val r = der.copyOfRange(rStart, rStart + rLen)
            idx = rStart + rLen
            if (der[idx] != 0x02.toByte()) return null
            val sLen = der[idx + 1].toInt() and 0xFF
            val sStart = idx + 2
            val s = der.copyOfRange(sStart, sStart + sLen)

            val out = ByteArray(64)
            copyUnsigned32(r, out, 0)
            copyUnsigned32(s, out, 32)
            out
        } catch (_: Exception) {
            null
        }
    }

    private fun copyUnsigned32(src: ByteArray, dest: ByteArray, destOffset: Int) {
        val stripped = if (src.size > 1 && src[0] == 0.toByte()) {
            src.copyOfRange(1, src.size)
        } else {
            src
        }
        val len = stripped.size.coerceAtMost(32)
        val srcStart = stripped.size - len
        val dstStart = destOffset + (32 - len)
        System.arraycopy(stripped, srcStart, dest, dstStart, len)
    }

    internal fun sha256(bytes: ByteArray): ByteArray =
        MessageDigest.getInstance("SHA-256").digest(bytes)

    internal fun toHex(bytes: ByteArray): String {
        val hex = "0123456789abcdef"
        val sb = StringBuilder(bytes.size * 2)
        for (b in bytes) {
            val v = b.toInt() and 0xFF
            sb.append(hex[v ushr 4])
            sb.append(hex[v and 0x0F])
        }
        return sb.toString()
    }

    internal fun encodeBase64Url(input: ByteArray): String {
        val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"
        val out = StringBuilder(((input.size + 2) / 3) * 4)
        var i = 0
        while (i < input.size) {
            val b0 = input[i++].toInt() and 0xFF
            val hasB1 = i < input.size
            val b1 = if (hasB1) input[i++].toInt() and 0xFF else 0
            val hasB2 = i < input.size
            val b2 = if (hasB2) input[i++].toInt() and 0xFF else 0

            out.append(chars[b0 ushr 2])
            out.append(chars[((b0 and 0x03) shl 4) or (b1 ushr 4)])
            if (hasB1) out.append(chars[((b1 and 0x0F) shl 2) or (b2 ushr 6)])
            if (hasB2) out.append(chars[b2 and 0x3F])
        }
        return out.toString()
    }

    internal fun decodeBase64Url(str: String): ByteArray? =
        decodeBase64Internal(str.replace('-', '+').replace('_', '/'))

    internal fun decodeBase64Standard(str: String): ByteArray? =
        decodeBase64Internal(str)

    private fun decodeBase64Internal(input: String): ByteArray? {
        val clean = input.trim().trimEnd('=')
        if (clean.isEmpty()) return ByteArray(0)
        val out = ArrayList<Byte>((clean.length * 3) / 4)
        var acc = 0
        var bits = 0
        for (c in clean) {
            val v = when (c) {
                in 'A'..'Z' -> c.code - 'A'.code
                in 'a'..'z' -> c.code - 'a'.code + 26
                in '0'..'9' -> c.code - '0'.code + 52
                '+' -> 62
                '/' -> 63
                else -> return null
            }
            acc = (acc shl 6) or v
            bits += 6
            if (bits >= 8) {
                bits -= 8
                out.add(((acc ushr bits) and 0xFF).toByte())
            }
        }
        return out.toByteArray()
    }
}
