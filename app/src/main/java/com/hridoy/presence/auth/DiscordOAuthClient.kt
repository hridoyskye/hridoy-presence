package com.hridoy.presence.auth

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class DiscordAccount(
    val id: String,
    val username: String,
    val globalName: String?,
    val avatarUrl: String?,
    val bannerUrl: String?
)

data class OAuthTokens(
    val accessToken: String,
    val refreshToken: String,
    val expiresAtMillis: Long
)

class DiscordOAuthClient(
    private val clientId: String,
    private val redirectUri: String,
    private val http: OkHttpClient = OkHttpClient.Builder()
        .callTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    fun authorizationUrl(attempt: OAuthAttempt): String {
        require(clientId.isNotBlank()) { "Add your Discord application ID to enable account connection." }
        return "https://discord.com/oauth2/authorize" +
            "?client_id=${encode(clientId)}" +
            "&response_type=code" +
            "&redirect_uri=${encode(redirectUri)}" +
            "&scope=identify" +
            "&state=${encode(attempt.state)}" +
            "&code_challenge=${encode(attempt.challenge)}" +
            "&code_challenge_method=S256"
    }

    suspend fun exchange(code: String, verifier: String): OAuthTokens = withContext(Dispatchers.IO) {
        val body = FormBody.Builder()
            .add("client_id", clientId)
            .add("grant_type", "authorization_code")
            .add("code", code)
            .add("redirect_uri", redirectUri)
            .add("code_verifier", verifier)
            .build()
        val response = http.newCall(
            Request.Builder().url("https://discord.com/api/v10/oauth2/token").post(body).build()
        ).execute()
        val text = response.body?.string().orEmpty()
        check(response.isSuccessful) { oauthError(text, response.code) }
        val json = JSONObject(text)
        OAuthTokens(
            json.getString("access_token"),
            json.getString("refresh_token"),
            System.currentTimeMillis() + json.getLong("expires_in") * 1000L
        )
    }

    suspend fun refresh(refreshToken: String): OAuthTokens = withContext(Dispatchers.IO) {
        val body = FormBody.Builder()
            .add("client_id", clientId)
            .add("grant_type", "refresh_token")
            .add("refresh_token", refreshToken)
            .build()
        val response = http.newCall(
            Request.Builder().url("https://discord.com/api/v10/oauth2/token").post(body).build()
        ).execute()
        val text = response.body?.string().orEmpty()
        check(response.isSuccessful) { oauthError(text, response.code) }
        val json = JSONObject(text)
        OAuthTokens(
            json.getString("access_token"),
            json.optString("refresh_token", refreshToken),
            System.currentTimeMillis() + json.getLong("expires_in") * 1000L
        )
    }

    suspend fun profile(accessToken: String): DiscordAccount = withContext(Dispatchers.IO) {
        val response = http.newCall(
            Request.Builder()
                .url("https://discord.com/api/v10/users/@me")
                .header("Authorization", "Bearer $accessToken")
                .build()
        ).execute()
        val text = response.body?.string().orEmpty()
        check(response.isSuccessful) { oauthError(text, response.code) }
        val user = JSONObject(text)
        val id = user.getString("id")
        val avatar = user.optString("avatar").takeIf(String::isNotBlank)?.let {
            val extension = if (it.startsWith("a_")) "gif" else "png"
            "https://cdn.discordapp.com/avatars/$id/$it.$extension?size=256"
        }
        val banner = user.optString("banner").takeIf(String::isNotBlank)?.let {
            val extension = if (it.startsWith("a_")) "gif" else "png"
            "https://cdn.discordapp.com/banners/$id/$it.$extension?size=512"
        }
        DiscordAccount(
            id,
            user.getString("username"),
            user.optString("global_name").takeIf(String::isNotBlank),
            avatar,
            banner
        )
    }

    private fun encode(value: String) = URLEncoder.encode(value, Charsets.UTF_8.name())

    private fun oauthError(body: String, code: Int): String = runCatching {
        JSONObject(body).optString("error_description").ifBlank {
            JSONObject(body).optString("message").ifBlank { "Discord request failed (HTTP $code)." }
        }
    }.getOrDefault("Discord request failed (HTTP $code).")
}
