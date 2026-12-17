package com.hridoy.presence.data.model

import java.net.URI

data class PresenceDraft(
    val name: String = "",
    val details: String = "",
    val state: String = "",
    val largeImage: String = "",
    val smallImage: String = "",
    val largeImageText: String = "",
    val smallImageText: String = "",
    val buttonOneLabel: String = "",
    val buttonOneUrl: String = "",
    val buttonTwoLabel: String = "",
    val buttonTwoUrl: String = "",
    val startedAtEpochMillis: Long? = null,
    val endsAtEpochMillis: Long? = null,
    val activityType: String = "Playing"
) {
    fun validationError(): String? {
        if (name.isBlank()) return "Add an activity name."
        if (name.length > 128 || details.length > 128 || state.length > 128) {
            return "Activity text must be 128 characters or fewer."
        }
        val buttons = listOf(buttonOneLabel to buttonOneUrl, buttonTwoLabel to buttonTwoUrl)
        if (buttons.any { (label, url) -> label.isNotBlank() != url.isNotBlank() }) {
            return "Each custom button needs both a label and a URL."
        }
        if (buttons.any { (label, url) ->
                label.length > 32 || (url.isNotBlank() && !url.isValidHttpsUrl())
            }) {
            return "Button labels must be at most 32 characters and URLs must use HTTPS."
        }
        if (largeImage.length > 256 || smallImage.length > 256 ||
            largeImageText.length > 128 || smallImageText.length > 128
        ) {
            return "Artwork keys and hover text exceed their allowed lengths."
        }
        if (startedAtEpochMillis != null && endsAtEpochMillis != null &&
            endsAtEpochMillis <= startedAtEpochMillis
        ) {
            return "The end time must be later than the start time."
        }
        return null
    }

    private fun String.isValidHttpsUrl(): Boolean {
        if (length > 512) return false
        val parsed = runCatching { URI(this) }.getOrNull() ?: return false
        return parsed.scheme.equals("https", ignoreCase = true) &&
            !parsed.host.isNullOrBlank() && parsed.userInfo == null
    }
}
