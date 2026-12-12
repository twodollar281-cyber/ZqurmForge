package com.zqurmforge.launcher

import android.content.Context
import android.net.Uri
import android.util.Base64
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom

data class MinecraftAccount(
    val uuid: String,
    val username: String
)

data class MinecraftAuthSession(
    val account: MinecraftAccount,
    val accessToken: String
)

/**
 * Microsoft -> Xbox Live -> XSTS -> Minecraft Services authentication.
 * The OAuth client ID is a public native-app identifier, never a client secret.
 */
object MicrosoftAuthRepository {
    const val REDIRECT_URI = "com.zqurmforge.launcher://oauth2redirect"
    private const val AUTH_ENDPOINT = "https://login.microsoftonline.com/consumers/oauth2/v2.0/authorize"
    private const val TOKEN_ENDPOINT = "https://login.microsoftonline.com/consumers/oauth2/v2.0/token"
    private const val PREFS = "microsoft_oauth_temp"

    @Volatile
    var session: MinecraftAuthSession? = null
        private set

    fun authorizationUrl(context: Context): String {
        val clientId = BuildConfig.MICROSOFT_CLIENT_ID.trim()
        require(clientId.isNotEmpty()) {
            "Microsoft OAuth Client ID is not configured. Register an Android public client and set MICROSOFT_CLIENT_ID in Gradle properties."
        }

        val random = SecureRandom()
        val state = ByteArray(32).also(random::nextBytes).let(::base64Url)
        val verifier = ByteArray(64).also(random::nextBytes).let(::base64Url)
        val challenge = base64Url(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII)))
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("state", state)
            .putString("verifier", verifier)
            .apply()

        return Uri.parse(AUTH_ENDPOINT).buildUpon()
            .appendQueryParameter("client_id", clientId)
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("redirect_uri", REDIRECT_URI)
            .appendQueryParameter("response_mode", "query")
            .appendQueryParameter("scope", "XboxLive.signin offline_access")
            .appendQueryParameter("state", state)
            .appendQueryParameter("code_challenge", challenge)
            .appendQueryParameter("code_challenge_method", "S256")
            .build().toString()
    }

    suspend fun completeSignIn(context: Context, callback: Uri): MinecraftAccount =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val expectedState = prefs.getString("state", null)
            val verifier = prefs.getString("verifier", null)
            val returnedState = callback.getQueryParameter("state")
            require(expectedState != null && expectedState == returnedState) {
                "Microsoft sign-in state validation failed. Please try again."
            }
            callback.getQueryParameter("error_description")?.let {
                throw IllegalStateException(it)
            }
            val code = callback.getQueryParameter("code")
                ?: throw IllegalStateException("Microsoft did not return an authorization code.")
            require(!verifier.isNullOrBlank()) { "The PKCE verifier is missing. Please sign in again." }
            prefs.edit().clear().apply()

            val token = postForm(TOKEN_ENDPOINT, mapOf(
                "client_id" to BuildConfig.MICROSOFT_CLIENT_ID,
                "grant_type" to "authorization_code",
                "code" to code,
                "redirect_uri" to REDIRECT_URI,
                "code_verifier" to verifier,
                "scope" to "XboxLive.signin offline_access"
            ))
            val microsoftToken = token.getString("access_token")

            val xbox = postJson("https://user.auth.xboxlive.com/user/authenticate", JSONObject()
                .put("Properties", JSONObject()
                    .put("AuthMethod", "RPS")
                    .put("SiteName", "user.auth.xboxlive.com")
                    .put("RpsTicket", "d=$microsoftToken"))
                .put("RelyingParty", "http://auth.xboxlive.com")
                .put("TokenType", "JWT"))
            val xboxToken = xbox.getString("Token")
            val userHash = xbox.getJSONObject("DisplayClaims").getJSONArray("xui")
                .getJSONObject(0).getString("uhs")

            val xsts = postJson("https://xsts.auth.xboxlive.com/xsts/authorize", JSONObject()
                .put("Properties", JSONObject()
                    .put("SandboxId", "RETAIL")
                    .put("UserTokens", org.json.JSONArray().put(xboxToken)))
                .put("RelyingParty", "rp://api.minecraftservices.com/")
                .put("TokenType", "JWT"))
            val xstsToken = xsts.getString("Token")
            val xstsUserHash = xsts.getJSONObject("DisplayClaims").getJSONArray("xui")
                .getJSONObject(0).getString("uhs")

            val minecraft = postJson("https://api.minecraftservices.com/authentication/login_with_xbox",
                JSONObject().put("identityToken", "XBL3.0 x=$xstsUserHash;$xstsToken"))
            val minecraftToken = minecraft.getString("access_token")

            val entitlements = getJson("https://api.minecraftservices.com/entitlements/mcstore", minecraftToken)
            val items = entitlements.optJSONArray("items")
            require(items != null && items.length() > 0) {
                "This Microsoft account does not have a Minecraft Java Edition entitlement."
            }
            val profile = getJson("https://api.minecraftservices.com/minecraft/profile", minecraftToken)
            val account = MinecraftAccount(
                uuid = profile.getString("id"),
                username = profile.getString("name")
            )
            session = MinecraftAuthSession(account, minecraftToken)
            account
        }

    private fun postForm(endpoint: String, values: Map<String, String>): JSONObject {
        val body = values.entries.joinToString("&") {
            "${encode(it.key)}=${encode(it.value)}"
        }
        return request(endpoint, "application/x-www-form-urlencoded", body.toByteArray(Charsets.UTF_8))
    }

    private fun postJson(endpoint: String, body: JSONObject): JSONObject =
        request(endpoint, "application/json", body.toString().toByteArray(Charsets.UTF_8))

    private fun getJson(endpoint: String, bearer: String): JSONObject =
        request(endpoint, null, null, bearer)

    private fun request(
        endpoint: String,
        contentType: String?,
        body: ByteArray?,
        bearer: String? = null
    ): JSONObject {
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = if (body == null) "GET" else "POST"
            connectTimeout = 20_000
            readTimeout = 30_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "ZqurmForge/0.1.0")
            if (contentType != null) setRequestProperty("Content-Type", contentType)
            if (bearer != null) setRequestProperty("Authorization", "Bearer $bearer")
            if (body != null) {
                doOutput = true
                outputStream.use { it.write(body) }
            }
        }
        try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val detail = runCatching { JSONObject(text).optString("errorMessage") }.getOrNull()
                    ?.takeIf { it.isNotBlank() } ?: text.take(300)
                throw IllegalStateException("Authentication request failed (HTTP $code): $detail")
            }
            return JSONObject(text)
        } finally {
            connection.disconnect()
        }
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun base64Url(bytes: ByteArray): String =
        Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
}
