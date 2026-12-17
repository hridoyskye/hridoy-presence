package com.hridoy.presence.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PresenceDraftTest {
    @Test
    fun requiresActivityNameAndValidButtonPair() {
        assertEquals("Add an activity name.", PresenceDraft().validationError())
        assertEquals(
            "Each custom button needs both a label and a URL.",
            PresenceDraft(name = "Playing", buttonOneLabel = "Open").validationError()
        )
    }

    @Test
    fun acceptsValidDraftAndRejectsNonHttpsButton() {
        assertNull(PresenceDraft(name = "Playing", buttonOneLabel = "Visit", buttonOneUrl = "https://example.com").validationError())
        assertEquals(
            "Button labels must be at most 32 characters and URLs must use HTTPS.",
            PresenceDraft(name = "Playing", buttonOneLabel = "Visit", buttonOneUrl = "http://example.com").validationError()
        )
    }
}
