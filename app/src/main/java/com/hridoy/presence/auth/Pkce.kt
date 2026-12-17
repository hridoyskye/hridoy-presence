package com.hridoy.presence.auth

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

data class OAuthAttempt(val state: String, val verifier: String, val challenge: String)

object Pkce {
    private val random = SecureRandom()

    fun createAttempt(): OAuthAttempt {
        val verifier = randomBytes(32)
        val state = randomBytes(32)
        val challenge = Base64.getUrlEncoder().withoutPadding()
            .encodeToString(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray()))
        return OAuthAttempt(state, verifier, challenge)
    }

    fun matchesState(expected: String, actual: String?): Boolean =
        actual != null && expected.isNotBlank() && MessageDigest.isEqual(
            expected.toByteArray(Charsets.UTF_8),
            actual.toByteArray(Charsets.UTF_8)
        )

    private fun randomBytes(size: Int): String {
        val bytes = ByteArray(size)
        random.nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }
}
