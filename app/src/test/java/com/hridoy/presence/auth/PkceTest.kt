package com.hridoy.presence.auth

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PkceTest {
    @Test
    fun createsDistinctVerifierChallengeAndState() {
        val first = Pkce.createAttempt()
        val second = Pkce.createAttempt()

        assertNotEquals(first.verifier, first.challenge)
        assertNotEquals(first.state, second.state)
        assertNotEquals(first.verifier, second.verifier)
        assertTrue(first.challenge.matches(Regex("[A-Za-z0-9_-]+")))
    }

    @Test
    fun comparesStateAndRejectsMissingOrIncorrectValue() {
        assertTrue(Pkce.matchesState("expected", "expected"))
        assertFalse(Pkce.matchesState("expected", "wrong"))
        assertFalse(Pkce.matchesState("expected", null))
        assertFalse(Pkce.matchesState("", ""))
    }
}
