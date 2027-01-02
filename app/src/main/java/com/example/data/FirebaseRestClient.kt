package com.example.data

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

const val FIREBASE_AUTH_DOMAIN = "hazari-app-cd06a.firebaseapp.com"
const val FIREBASE_PROJECT_ID = "hazari-app-cd06a"
const val FIREBASE_MESSAGING_SENDER_ID = "824496595711"
const val FIREBASE_APP_ID = "1:824496595711:web:25593f12c2dca36b6de2ca"
const val FIREBASE_MEASUREMENT_ID = "G-N9CF1E7HM9"
const val AUTH_EMAIL_DOMAIN = "@factoryhazri.app"
const val FIRESTORE_COMPANIES_COLLECTION = "hazari_companies"
const val FIRESTORE_USERS_COLLECTION = "users"

data class FirebaseWebConfig(
    val authDomain: String = FIREBASE_AUTH_DOMAIN,
    val projectId: String = FIREBASE_PROJECT_ID,
    val messagingSenderId: String = FIREBASE_MESSAGING_SENDER_ID,
    val appId: String = FIREBASE_APP_ID,
    val measurementId: String = FIREBASE_MEASUREMENT_ID
)

sealed class FirebaseAuthResult {
    data class Success(
        val uid: String,
        val idToken: String,
        val email: String,
        val displayName: String = "",
        val emailVerified: Boolean = false,
        val refreshToken: String = ""
    ) : FirebaseAuthResult()

    data class Error(val message: String) : FirebaseAuthResult()
    data object NotConfigured : FirebaseAuthResult()
}

data class FirebaseAccountInfo(
    val uid: String,
    val email: String,
    val displayName: String,
    val emailVerified: Boolean
)

sealed class AccountLookupResult {
    data class Success(val info: FirebaseAccountInfo) : AccountLookupResult()
    data class Error(val message: String) : AccountLookupResult()
}

sealed class CloudSyncResult {
    data class Success(val message: String) : CloudSyncResult()
    data class DataLoaded(val payloadJson: String) : CloudSyncResult()
    data class Error(val message: String) : CloudSyncResult()
    data object NotConfigured : CloudSyncResult()
}

sealed class CompaniesListResult {
    data class Success(val companies: List<Company>) : CompaniesListResult()
    data class Error(val message: String) : CompaniesListResult()
}

sealed class FirestoreDocResult {
    data class Success(val doc: JSONObject) : FirestoreDocResult()
    data object NotFound : FirestoreDocResult()
    data class Error(val message: String) : FirestoreDocResult()
}

object FirebaseRestClient {

    val config: FirebaseWebConfig = FirebaseWebConfig()

    private fun sanitizeKey(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.isEmpty() || trimmed.startsWith("YOUR_") || trimmed.startsWith("MY_")) "" else trimmed
    }

    private fun webApiKey(): String {
        val primary = sanitizeKey(runCatching { BuildConfig.FIREBASE_WEB_API_KEY }.getOrDefault(""))
        if (primary.isNotEmpty()) return primary
        return sanitizeKey(runCatching { BuildConfig.VITE_FIREBASE_API_KEY }.getOrDefault(""))
    }

    fun googleWebClientId(): String =
        sanitizeKey(runCatching { BuildConfig.GOOGLE_WEB_CLIENT_ID }.getOrDefault(""))

    fun isConfigured(): Boolean = webApiKey().isNotEmpty()
    fun isGoogleConfigured(): Boolean = isConfigured() && googleWebClientId().isNotEmpty()

    fun mobileToAuthEmail(mobileRaw: String): String {
        val digits = normalizeMobileDigits(mobileRaw)
        return "$digits$AUTH_EMAIL_DOMAIN"
    }

    fun companyDocRelativePath(companyId: String): String =
        "$FIRESTORE_COMPANIES_COLLECTION/$companyId"

    fun companyDocFullPath(companyId: String): String =
        "projects/$FIREBASE_PROJECT_ID/databases/(default)/documents/$FIRESTORE_COMPANIES_COLLECTION/$companyId"

    fun userDocFullPath(uid: String): String =
        "projects/$FIREBASE_PROJECT_ID/databases/(default)/documents/$FIRESTORE_USERS_COLLECTION/$uid"

    private fun HttpURLConnection.applyNoCacheHeaders() {
        useCaches = false
        setRequestProperty("Cache-Control", "no-cache, no-store, must-revalidate")
        setRequestProperty("Pragma", "no-cache")
        setRequestProperty("Expires", "0")
    }

    // --- Email/Password Auth ---
    suspend fun signInWithEmailPassword(email: String, password: String): FirebaseAuthResult =
        withContext(Dispatchers.IO) {
            val key = webApiKey()
            if (key.isEmpty()) return@withContext FirebaseAuthResult.NotConfigured
            val endpoint = "https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=$key"
            postEmailAuthRequest(endpoint, email, password)
        }

    suspend fun signUpWithEmailPassword(email: String, password: String): FirebaseAuthResult =
        withContext(Dispatchers.IO) {
            val key = webApiKey()
            if (key.isEmpty()) return@withContext FirebaseAuthResult.NotConfigured
            val endpoint = "https://identitytoolkit.googleapis.com/v1/accounts:signUp?key=$key"
            postEmailAuthRequest(endpoint, email, password)
        }

    private fun postEmailAuthRequest(endpoint: String, email: String, password: String): FirebaseAuthResult {
        val body = JSONObject().apply {
            put("email", email)
            put("password", password)
            put("returnSecureToken", true)
        }.toString()
        return executeAuthPost(endpoint, body, fallbackEmail = email)
    }

    // --- Google Sign-In (ID Token exchange with Firebase Auth) ---
    suspend fun signInWithGoogleIdToken(googleIdToken: String): FirebaseAuthResult =
        withContext(Dispatchers.IO) {
            val key = webApiKey()
            if (key.isEmpty()) return@withContext FirebaseAuthResult.NotConfigured
            val endpoint = "https://identitytoolkit.googleapis.com/v1/accounts:signInWithIdp?key=$key"
            val body = JSONObject().apply {
                put("postBody", "id_token=$googleIdToken&providerId=google.com")
                put("requestUri", "https://$FIREBASE_AUTH_DOMAIN")
                put("returnIdpCredential", true)
                put("returnSecureToken", true)
            }.toString()
            executeAuthPost(endpoint, body, fallbackEmail = "")
        }

    private fun executeAuthPost(endpoint: String, body: String, fallbackEmail: String): FirebaseAuthResult {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL(endpoint)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10_000
                readTimeout = 10_000
                doOutput = true
                applyNoCacheHeaders()
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body) }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.let { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).readText() }.orEmpty()
            val json = runCatching { JSONObject(text) }.getOrNull()

            if (code in 200..299 && json != null) {
                FirebaseAuthResult.Success(
                    uid = json.optString("localId"),
                    idToken = json.optString("idToken"),
                    email = json.optString("email", fallbackEmail),
                    displayName = json.optString("displayName", ""),
                    emailVerified = json.optBoolean("emailVerified", false),
                    refreshToken = json.optString("refreshToken", "")
                )
            } else {
                val errObj = json?.optJSONObject("error")
                val errStatus = errObj?.optString("status").orEmpty()
                val errMsg = errObj?.optString("message").orEmpty()
                val exactDetail = buildString {
                    append("Firebase Auth HTTP $code")
                    if (errStatus.isNotBlank() && errStatus != errMsg) append(" [$errStatus]")
                    if (errMsg.isNotBlank()) append(": $errMsg")
                    else if (text.isNotBlank()) append(": ${text.take(220)}")
                }
                FirebaseAuthResult.Error(exactDetail)
            }
        } catch (e: Exception) {
            FirebaseAuthResult.Error("No Internet / Network error (${e.javaClass.simpleName}): ${e.message ?: "Unable to reach Firebase"}")
        } finally {
            conn?.disconnect()
        }
    }

    // --- Refresh Firebase ID Token (keeps session alive across app restarts) ---
    suspend fun refreshIdToken(refreshToken: String): FirebaseAuthResult =
        withContext(Dispatchers.IO) {
            val key = webApiKey()
            if (key.isEmpty()) return@withContext FirebaseAuthResult.NotConfigured
            if (refreshToken.isBlank()) return@withContext FirebaseAuthResult.Error("INVALID_REFRESH_TOKEN")
            var conn: HttpURLConnection? = null
            try {
                val url = URL("https://securetoken.googleapis.com/v1/token?key=$key")
                conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 10_000
                    readTimeout = 10_000
                    doOutput = true
                    applyNoCacheHeaders()
                    setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                }
                val body = "grant_type=refresh_token&refresh_token=${java.net.URLEncoder.encode(refreshToken, "UTF-8")}"
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body) }
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val text = stream?.let { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).readText() }.orEmpty()
                val json = runCatching { JSONObject(text) }.getOrNull()
                if (code in 200..299 && json != null) {
                    FirebaseAuthResult.Success(
                        uid = json.optString("user_id"),
                        idToken = json.optString("id_token"),
                        email = "",
                        refreshToken = json.optString("refresh_token", refreshToken)
                    )
                } else {
                    val errMsg = json?.optJSONObject("error")?.optString("message").orEmpty().ifBlank { text.take(180) }
                    FirebaseAuthResult.Error("HTTP $code: $errMsg")
                }
            } catch (e: Exception) {
                FirebaseAuthResult.Error("No Internet (${e.javaClass.simpleName}): ${e.message ?: "Offline"}")
            } finally {
                conn?.disconnect()
            }
        }

    // --- Account Lookup (always fresh server check for emailVerified) ---
    suspend fun lookupAccount(idToken: String): AccountLookupResult = withContext(Dispatchers.IO) {
        val key = webApiKey()
        if (key.isEmpty() || idToken.isBlank()) {
            return@withContext AccountLookupResult.Error("Firebase API key or Auth token missing.")
        }
        var conn: HttpURLConnection? = null
        try {
            val url = URL("https://identitytoolkit.googleapis.com/v1/accounts:lookup?key=$key")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10_000
                readTimeout = 10_000
                doOutput = true
                applyNoCacheHeaders()
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            val body = JSONObject().put("idToken", idToken).toString()
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.let { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).readText() }.orEmpty()
            val json = runCatching { JSONObject(text) }.getOrNull()
            val userObj = json?.optJSONArray("users")?.optJSONObject(0)
            if (code in 200..299 && userObj != null) {
                AccountLookupResult.Success(
                    FirebaseAccountInfo(
                        uid = userObj.optString("localId"),
                        email = userObj.optString("email"),
                        displayName = userObj.optString("displayName"),
                        emailVerified = userObj.optBoolean("emailVerified", false)
                    )
                )
            } else {
                AccountLookupResult.Error(formatFirestoreError(code, text))
            }
        } catch (e: Exception) {
            AccountLookupResult.Error("No Internet (${e.javaClass.simpleName}): ${e.message ?: "Offline"}")
        } finally {
            conn?.disconnect()
        }
    }

    // --- Send Email Verification Link ---
    suspend fun sendEmailVerification(idToken: String): CloudSyncResult = withContext(Dispatchers.IO) {
        val key = webApiKey()
        if (key.isEmpty() || idToken.isBlank()) {
            return@withContext CloudSyncResult.Error("Firebase API key or Auth token missing.")
        }
        var conn: HttpURLConnection? = null
        try {
            val url = URL("https://identitytoolkit.googleapis.com/v1/accounts:sendOobCode?key=$key")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10_000
                readTimeout = 10_000
                doOutput = true
                applyNoCacheHeaders()
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            val body = JSONObject().apply {
                put("requestType", "VERIFY_EMAIL")
                put("idToken", idToken)
            }.toString()
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body) }
            val code = conn.responseCode
            if (code in 200..299) {
                CloudSyncResult.Success("Verification email sent! Check your inbox and tap 'I've Verified'.")
            } else {
                val errText = conn.errorStream?.let { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).readText() }.orEmpty()
                CloudSyncResult.Error(formatFirestoreError(code, errText))
            }
        } catch (e: Exception) {
            CloudSyncResult.Error("No Internet (${e.javaClass.simpleName}): ${e.message ?: "Offline"}")
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun sendPasswordResetEmail(email: String): CloudSyncResult = withContext(Dispatchers.IO) {
        val key = webApiKey()
        val cleanEmail = email.trim().lowercase()
        if (key.isEmpty()) {
            return@withContext CloudSyncResult.Error("Firebase API key missing.")
        }
        if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
            return@withContext CloudSyncResult.Error("Enter a valid email address.")
        }
        var conn: HttpURLConnection? = null
        try {
            val url = URL("https://identitytoolkit.googleapis.com/v1/accounts:sendOobCode?key=$key")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10_000
                readTimeout = 10_000
                doOutput = true
                applyNoCacheHeaders()
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            val body = JSONObject().apply {
                put("requestType", "PASSWORD_RESET")
                put("email", cleanEmail)
            }.toString()
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body) }
            val code = conn.responseCode
            if (code in 200..299) {
                CloudSyncResult.Success("Password reset link sent to $cleanEmail. Check your inbox and spam folder.")
            } else {
                val errText = conn.errorStream?.let { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).readText() }.orEmpty()
                val friendly = if (errText.contains("EMAIL_NOT_FOUND", ignoreCase = true)) {
                    "No account found with that email address."
                } else {
                    formatFirestoreError(code, errText)
                }
                CloudSyncResult.Error(friendly)
            }
        } catch (e: Exception) {
            CloudSyncResult.Error("No Internet (${e.javaClass.simpleName}): ${e.message ?: "Offline"}")
        } finally {
            conn?.disconnect()
        }
    }

    // --- Firestore Users Collection (`users/{uid}`) ---
    suspend fun saveUserProfileFull(
        uid: String,
        idToken: String,
        email: String,
        emailVerified: Boolean,
        phone: String,
        role: String,
        companyId: String,
        name: String
    ): CloudSyncResult = withContext(Dispatchers.IO) {
        if (!isConfigured() || idToken.isBlank() || uid.isBlank()) {
            return@withContext CloudSyncResult.NotConfigured
        }
        val fields = JSONObject().apply {
            put("uid", JSONObject().put("stringValue", uid))
            put("name", JSONObject().put("stringValue", name))
            put("email", JSONObject().put("stringValue", email))
            put("emailVerified", JSONObject().put("booleanValue", emailVerified))
            put("phone", JSONObject().put("stringValue", normalizeMobileDigits(phone)))
            put("role", JSONObject().put("stringValue", role))
            put("companyId", JSONObject().put("stringValue", companyId))
            put("updatedAt", JSONObject().put("integerValue", System.currentTimeMillis().toString()))
        }
        patchFirestoreDoc("$FIRESTORE_USERS_COLLECTION/$uid", idToken, fields)
    }

    suspend fun loadUserProfileResult(
        uid: String,
        idToken: String
    ): FirestoreDocResult = withContext(Dispatchers.IO) {
        if (!isConfigured() || idToken.isBlank() || uid.isBlank()) {
            return@withContext FirestoreDocResult.Error("Firestore not configured or missing Auth token.")
        }
        getFirestoreDocResult("$FIRESTORE_USERS_COLLECTION/$uid", idToken)
    }

    // --- Firestore Companies Collection (`hazari_companies`) ---
    suspend fun listAllCompanies(idToken: String): CompaniesListResult = withContext(Dispatchers.IO) {
        if (!isConfigured() || idToken.isBlank()) {
            return@withContext CompaniesListResult.Error("Firebase not configured or missing Auth token.")
        }
        var conn: HttpURLConnection? = null
        try {
            val url = URL("https://firestore.googleapis.com/v1/projects/$FIREBASE_PROJECT_ID/databases/(default)/documents/$FIRESTORE_COMPANIES_COLLECTION?pageSize=100")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 12_000
                readTimeout = 12_000
                applyNoCacheHeaders()
                setRequestProperty("Authorization", "Bearer $idToken")
            }
            val code = conn.responseCode
            if (code in 200..299) {
                val text = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).readText()
                val json = JSONObject(text)
                val docs = json.optJSONArray("documents") ?: JSONArray()
                val list = mutableListOf<Company>()
                for (i in 0 until docs.length()) {
                    val doc = docs.optJSONObject(i) ?: continue
                    val parsed = decodeCompanyFromFirestoreDoc(doc)
                    if (parsed != null) list.add(parsed)
                }
                CompaniesListResult.Success(list)
            } else {
                val errText = conn.errorStream?.let { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).readText() }.orEmpty()
                CompaniesListResult.Error("[$FIRESTORE_COMPANIES_COLLECTION] ${formatFirestoreError(code, errText)}")
            }
        } catch (e: Exception) {
            CompaniesListResult.Error("No Internet (${e.javaClass.simpleName}): ${e.message ?: "Offline"}")
        } finally {
            conn?.disconnect()
        }
    }

    private fun decodeCompanyFromFirestoreDoc(doc: JSONObject): Company? {
        val docName = doc.optString("name", "")
        val docId = docName.substringAfterLast("/", "")
        val fields = doc.optJSONObject("fields") ?: return null
        val payload = fields.optJSONObject("payloadJson")?.optString("stringValue").orEmpty()
        if (payload.isNotBlank()) {
            val parsed = StateJsonCodec.decodeCompaniesJson(payload)?.firstOrNull()
            if (parsed != null) {
                val creatorField = fields.optJSONObject("creatorUid")?.optString("stringValue").orEmpty()
                return parsed.copy(
                    id = docId.ifBlank { parsed.id },
                    creatorUid = parsed.creatorUid.ifBlank { creatorField }
                )
            }
        }
        val name = fields.optJSONObject("name")?.optString("stringValue").orEmpty()
        if (name.isBlank() || docId.isBlank()) return null
        return Company(
            id = docId,
            name = name,
            location = fields.optJSONObject("location")?.optString("stringValue").orEmpty(),
            creatorUid = fields.optJSONObject("creatorUid")?.optString("stringValue").orEmpty(),
            shifts = fields.optJSONObject("shifts")?.optString("stringValue").orEmpty().ifBlank { "Day / Night" }
        )
    }

    suspend fun pushCompanySnapshot(
        companyId: String,
        idToken: String,
        payloadJson: String,
        creatorUid: String = "",
        name: String = ""
    ): CloudSyncResult = withContext(Dispatchers.IO) {
        if (!isConfigured() || idToken.isBlank()) {
            return@withContext CloudSyncResult.NotConfigured
        }
        val fields = JSONObject().apply {
            put("payloadJson", JSONObject().put("stringValue", payloadJson))
            if (creatorUid.isNotBlank()) put("creatorUid", JSONObject().put("stringValue", creatorUid))
            if (name.isNotBlank()) put("name", JSONObject().put("stringValue", name))
            put("updatedAt", JSONObject().put("integerValue", System.currentTimeMillis().toString()))
        }
        patchFirestoreDoc(companyDocRelativePath(companyId), idToken, fields)
    }

    suspend fun pullCompanySnapshot(
        companyId: String,
        idToken: String
    ): CloudSyncResult = withContext(Dispatchers.IO) {
        if (!isConfigured() || idToken.isBlank()) {
            return@withContext CloudSyncResult.NotConfigured
        }
        val docPath = companyDocRelativePath(companyId)
        when (val res = getFirestoreDocResult(docPath, idToken)) {
            is FirestoreDocResult.Success -> {
                val raw = res.doc.optJSONObject("fields")?.optJSONObject("payloadJson")?.optString("stringValue").orEmpty()
                if (raw.isBlank()) CloudSyncResult.Error("Firestore HTTP 200: $docPath document has no payloadJson field.")
                else CloudSyncResult.DataLoaded(raw)
            }
            FirestoreDocResult.NotFound -> {
                CloudSyncResult.Error("Firestore HTTP 404 [NOT_FOUND]: Document $docPath does not exist yet.")
            }
            is FirestoreDocResult.Error -> CloudSyncResult.Error(res.message)
        }
    }

    suspend fun deleteCompanyDoc(
        companyId: String,
        idToken: String
    ): CloudSyncResult = withContext(Dispatchers.IO) {
        if (!isConfigured() || idToken.isBlank()) {
            return@withContext CloudSyncResult.NotConfigured
        }
        val docPath = companyDocRelativePath(companyId)
        val fullPath = "projects/$FIREBASE_PROJECT_ID/databases/(default)/documents/$docPath"
        var conn: HttpURLConnection? = null
        try {
            val url = URL("https://firestore.googleapis.com/v1/$fullPath")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "DELETE"
                connectTimeout = 12_000
                readTimeout = 12_000
                applyNoCacheHeaders()
                setRequestProperty("Authorization", "Bearer $idToken")
            }
            val code = conn.responseCode
            if (code in 200..299 || code == 404) {
                CloudSyncResult.Success("Deleted from Firestore: $docPath")
            } else {
                val errText = conn.errorStream?.let { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).readText() }.orEmpty()
                CloudSyncResult.Error("[$docPath] ${formatFirestoreError(code, errText)}")
            }
        } catch (e: Exception) {
            CloudSyncResult.Error("[$docPath] No Internet / Network error (${e.javaClass.simpleName}): ${e.message ?: "Offline"}")
        } finally {
            conn?.disconnect()
        }
    }

    private fun patchFirestoreDoc(docPath: String, idToken: String, fields: JSONObject): CloudSyncResult {
        var conn: HttpURLConnection? = null
        val fullPath = "projects/$FIREBASE_PROJECT_ID/databases/(default)/documents/$docPath"
        return try {
            val url = URL("https://firestore.googleapis.com/v1/$fullPath")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "PATCH"
                connectTimeout = 12_000
                readTimeout = 12_000
                doOutput = true
                applyNoCacheHeaders()
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Authorization", "Bearer $idToken")
            }
            val body = JSONObject().put("fields", fields).toString()
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body) }
            val code = conn.responseCode
            if (code in 200..299) {
                CloudSyncResult.Success("Saved to Firestore: $docPath")
            } else {
                val errText = conn.errorStream?.let { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).readText() }.orEmpty()
                CloudSyncResult.Error("[$docPath] ${formatFirestoreError(code, errText)}")
            }
        } catch (e: Exception) {
            CloudSyncResult.Error("[$docPath] No Internet / Network error (${e.javaClass.simpleName}): ${e.message ?: "Offline"}")
        } finally {
            conn?.disconnect()
        }
    }

    private fun getFirestoreDocResult(docPath: String, idToken: String): FirestoreDocResult {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL("https://firestore.googleapis.com/v1/projects/$FIREBASE_PROJECT_ID/databases/(default)/documents/$docPath")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                applyNoCacheHeaders()
                setRequestProperty("Authorization", "Bearer $idToken")
            }
            val code = conn.responseCode
            when {
                code in 200..299 -> {
                    val text = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).readText()
                    FirestoreDocResult.Success(JSONObject(text))
                }
                code == 404 -> FirestoreDocResult.NotFound
                else -> {
                    val errText = conn.errorStream?.let { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).readText() }.orEmpty()
                    FirestoreDocResult.Error("[$docPath] ${formatFirestoreError(code, errText)}")
                }
            }
        } catch (e: Exception) {
            FirestoreDocResult.Error("[$docPath] No Internet / Network error (${e.javaClass.simpleName}): ${e.message ?: "Offline"}")
        } finally {
            conn?.disconnect()
        }
    }

    private fun formatFirestoreError(code: Int, errText: String): String {
        val errObj = runCatching { JSONObject(errText).optJSONObject("error") }.getOrNull()
        val status = errObj?.optString("status").orEmpty()
        val message = errObj?.optString("message").orEmpty()
        return buildString {
            append("HTTP $code")
            if (status.isNotBlank()) append(" [$status]")
            if (message.isNotBlank()) append(": $message")
            else if (errText.isNotBlank()) append(": ${errText.take(220)}")
        }
    }

    /**
     * Real Discord Webhook test sender (POST JSON payload to user-provided webhook URL).
     */
    suspend fun sendDiscordWebhookPayload(
        webhookUrl: String,
        payloadJson: String,
        successMessage: String = "Sent to Discord!"
    ): CloudSyncResult = withContext(Dispatchers.IO) {
        val clean = webhookUrl.trim()
        if (!clean.startsWith("https://discord.com/api/webhooks/") &&
            !clean.startsWith("https://discordapp.com/api/webhooks/")
        ) {
            return@withContext CloudSyncResult.Error("Enter a valid Discord webhook URL.")
        }
        var conn: HttpURLConnection? = null
        try {
            val url = URL(clean)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 12_000
                readTimeout = 12_000
                doOutput = true
                applyNoCacheHeaders()
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(payloadJson) }
            val code = conn.responseCode
            if (code in 200..299) {
                CloudSyncResult.Success(successMessage)
            } else {
                val err = runCatching { conn.errorStream?.bufferedReader()?.readText().orEmpty() }.getOrDefault("")
                CloudSyncResult.Error("Discord returned HTTP $code${if (err.isNotBlank()) ": ${err.take(140)}" else ""}")
            }
        } catch (e: Exception) {
            CloudSyncResult.Error("Webhook failed: ${e.message ?: "Network error"}")
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun sendDiscordWebhookTest(
        webhookUrl: String,
        message: String
    ): CloudSyncResult {
        val payload = JSONObject().put("content", message.take(1900)).toString()
        return sendDiscordWebhookPayload(webhookUrl, payload, "Discord webhook test delivered!")
    }

    suspend fun fetchLatestAppUpdate(idToken: String): AppUpdateInfo? = withContext(Dispatchers.IO) {
        if (!isConfigured() || idToken.isBlank()) return@withContext null
        when (val res = getFirestoreDocResult("app_meta/latest", idToken)) {
            is FirestoreDocResult.Success -> {
                val f = res.doc.optJSONObject("fields") ?: return@withContext null
                AppUpdateInfo(
                    versionCode = f.optJSONObject("versionCode")?.optString("integerValue")?.toIntOrNull() ?: 1,
                    versionName = f.optJSONObject("versionName")?.optString("stringValue").orEmpty().ifBlank { "1.0" },
                    downloadUrl = f.optJSONObject("downloadUrl")?.optString("stringValue").orEmpty(),
                    releaseNotes = f.optJSONObject("releaseNotes")?.optString("stringValue").orEmpty()
                )
            }
            else -> null
        }
    }

    suspend fun saveLatestAppUpdate(idToken: String, info: AppUpdateInfo): CloudSyncResult =
        withContext(Dispatchers.IO) {
            if (!isConfigured() || idToken.isBlank()) return@withContext CloudSyncResult.NotConfigured
            val fields = JSONObject().apply {
                put("versionCode", JSONObject().put("integerValue", info.versionCode.toString()))
                put("versionName", JSONObject().put("stringValue", info.versionName.trim()))
                put("downloadUrl", JSONObject().put("stringValue", info.downloadUrl.trim()))
                put("releaseNotes", JSONObject().put("stringValue", info.releaseNotes.trim()))
                put("updatedAt", JSONObject().put("integerValue", System.currentTimeMillis().toString()))
            }
            patchFirestoreDoc("app_meta/latest", idToken, fields)
        }

    suspend fun fetchLivePatch(idToken: String): LivePatchConfig? = withContext(Dispatchers.IO) {
        if (!isConfigured() || idToken.isBlank()) return@withContext null
        when (val res = getFirestoreDocResult("app_meta/live_patch", idToken)) {
            is FirestoreDocResult.Success -> {
                val f = res.doc.optJSONObject("fields") ?: return@withContext null
                fun str(key: String) = f.optJSONObject(key)?.optString("stringValue").orEmpty()
                fun intVal(key: String): Int {
                    val obj = f.optJSONObject(key) ?: return 0
                    return obj.optString("integerValue").toIntOrNull()
                        ?: obj.optString("doubleValue").toDoubleOrNull()?.toInt()
                        ?: obj.optString("stringValue").toIntOrNull()
                        ?: 0
                }
                fun longVal(key: String): Long {
                    val obj = f.optJSONObject(key) ?: return 0L
                    return obj.optString("integerValue").toLongOrNull()
                        ?: obj.optString("stringValue").toLongOrNull()
                        ?: 0L
                }
                fun boolVal(key: String, default: Boolean = false): Boolean {
                    val obj = f.optJSONObject(key) ?: return default
                    return if (obj.has("booleanValue")) obj.optBoolean("booleanValue", default) else default
                }
                LivePatchConfig(
                    patchVersion = intVal("patchVersion"),
                    patchName = str("patchName").ifBlank {
                        val v = intVal("patchVersion")
                        if (v > 0) "Patch v$v" else ""
                    },
                    releaseNotes = str("releaseNotes"),
                    noticeBanner = str("noticeBanner"),
                    noticeBannerEnabled = boolVal("noticeBannerEnabled", false),
                    minAppVersionCode = intVal("minAppVersionCode"),
                    maintenanceMode = boolVal("maintenanceMode", false),
                    maintenanceMessage = str("maintenanceMessage"),
                    taglineOverride = str("taglineOverride"),
                    builtByOverride = str("builtByOverride"),
                    supportUrlOverride = str("supportUrlOverride"),
                    copyOverridesJson = str("copyOverridesJson"),
                    forceRestart = boolVal("forceRestart", true),
                    updatedAt = longVal("updatedAt")
                )
            }
            else -> null
        }
    }

    suspend fun saveLivePatch(idToken: String, patch: LivePatchConfig): CloudSyncResult =
        withContext(Dispatchers.IO) {
            if (!isConfigured() || idToken.isBlank()) return@withContext CloudSyncResult.NotConfigured
            val fields = JSONObject().apply {
                put("patchVersion", JSONObject().put("integerValue", patch.patchVersion.coerceAtLeast(1).toString()))
                put("patchName", JSONObject().put("stringValue", patch.patchName.trim()))
                put("releaseNotes", JSONObject().put("stringValue", patch.releaseNotes.trim()))
                put("noticeBanner", JSONObject().put("stringValue", patch.noticeBanner.trim()))
                put("noticeBannerEnabled", JSONObject().put("booleanValue", patch.noticeBannerEnabled))
                put("minAppVersionCode", JSONObject().put("integerValue", patch.minAppVersionCode.coerceAtLeast(0).toString()))
                put("maintenanceMode", JSONObject().put("booleanValue", patch.maintenanceMode))
                put("maintenanceMessage", JSONObject().put("stringValue", patch.maintenanceMessage.trim()))
                put("taglineOverride", JSONObject().put("stringValue", patch.taglineOverride.trim()))
                put("builtByOverride", JSONObject().put("stringValue", patch.builtByOverride.trim()))
                put("supportUrlOverride", JSONObject().put("stringValue", patch.supportUrlOverride.trim()))
                put("copyOverridesJson", JSONObject().put("stringValue", patch.copyOverridesJson.trim()))
                put("forceRestart", JSONObject().put("booleanValue", patch.forceRestart))
                put("updatedAt", JSONObject().put("integerValue", System.currentTimeMillis().toString()))
            }
            patchFirestoreDoc("app_meta/live_patch", idToken, fields)
        }
}
