package at.lukaechen.nplanner

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

internal fun pinValid(pin: String): Boolean = pin.length >= 4 && pin.all { it in '0'..'9' }

private fun pbkdf2(pin: String, salt: ByteArray): ByteArray =
    SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        .generateSecret(PBEKeySpec(pin.toCharArray(), salt, 120_000, 256)).encoded

/** Stored form is "salt:hash", both Base64. */
internal fun pinHash(pin: String, salt: ByteArray = SecureRandom().let { r -> ByteArray(16).also(r::nextBytes) }): String {
    val b64 = Base64.getEncoder()
    return b64.encodeToString(salt) + ":" + b64.encodeToString(pbkdf2(pin, salt))
}

internal fun pinMatches(pin: String, stored: String): Boolean {
    val parts = stored.split(":")
    if (parts.size != 2) return false
    return try {
        val (salt, hash) = parts.map(Base64.getDecoder()::decode)
        MessageDigest.isEqual(pbkdf2(pin, salt), hash)
    } catch (_: IllegalArgumentException) { // bad Base64 or empty salt: a damaged value never matches
        false
    }
}

/** No wait for the first 4 fails, then 30 s doubling; exponent capped so it cannot overflow. */
internal fun pinWaitMillis(fails: Int): Long =
    if (fails < 5) 0L else 30_000L shl (fails - 5).coerceAtMost(10)

/** End of the wait, pulled in when the clock was moved back, so nobody waits longer than [pinWaitMillis]. */
internal fun pinLockEnd(storedEnd: Long, now: Long, fails: Int): Long = minOf(storedEnd, now + pinWaitMillis(fails))
