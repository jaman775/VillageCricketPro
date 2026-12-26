package com.para.scorebook

import android.accounts.Account
import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.widget.Toast
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.auth.api.identity.RevokeAccessRequest
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

private const val SCOPE = "https://www.googleapis.com/auth/drive.appdata"
private const val API = "https://www.googleapis.com/drive/v3"
private const val UPLOAD = "https://www.googleapis.com/upload/drive/v3/files"
private const val FILE_NAME = "scorebook-backup.json"
const val DRIVE_AUTH_REQUEST = 100

private class HttpError(val code: Int) : IOException("HTTP $code")

/** Google sign-in and one backup file in the app's private Drive folder. */
class Drive(private val activity: Activity, private val store: Store, private val changed: () -> Unit) {
    private val prefs = activity.getSharedPreferences("drive", Context.MODE_PRIVATE)
    private var waiting: ((String) -> Unit)? = null
    private var progress: AlertDialog? = null
    private var busy = false

    val email: String get() = prefs.getString("email", "") ?: ""
    val lastBackup: Long get() = prefs.getLong("last", 0L)
    var frequency: Int
        get() = prefs.getInt("frequency", 0)
        set(v) = prefs.edit().putInt("frequency", v).apply()
    var wifiOnly: Boolean
        get() = prefs.getBoolean("wifi", true)
        set(v) = prefs.edit().putBoolean("wifi", v).apply()

    // ------------------------------------------------------------ public actions

    fun signIn() = withToken(true) { token ->
        work(token, { fetchEmail(token) }) { toast("লগইন হয়েছে") }
    }

    fun backup() = withToken(true) { token -> upload(token, silent = false) }

    fun restore() = withToken(true) { token ->
        work(token, {
            fetchEmail(token)
            val id = findBackup(token)
            if (id == null) null else request("$API/files/$id?alt=media", token)
        }) { text ->
            if (text == null) {
                toast("Drive-এ কোনো ব্যাকআপ নেই")
            } else {
                try {
                    store.load(text)
                    store.save()
                    prefs.edit().putLong("last", System.currentTimeMillis()).apply()
                    toast("ফিরিয়ে আনা হয়েছে")
                } catch (e: Exception) {
                    toast("ব্যাকআপ ফাইলটি পড়া গেল না")
                }
            }
        }
    }

    fun signOut() {
        val account = email
        prefs.edit().clear().apply()
        if (account.isNotEmpty()) {
            Identity.getAuthorizationClient(activity).revokeAccess(
                RevokeAccessRequest.builder()
                    .setAccount(Account(account, "com.google"))
                    .setScopes(listOf(Scope(SCOPE)))
                    .build()
            ).addOnFailureListener { toast("Google থেকে অনুমতি বাতিল করা যায়নি") }
        }
        changed()
    }

    /**
     * Scheduled backup, checked whenever the app comes forward. It only runs after a manual backup or
     * restore on this install, so a fresh install can never overwrite an existing backup on its own.
     */
    fun autoBackup() {
        val days = intArrayOf(0, 1, 7, 30)[frequency]
        if (days == 0 || busy || lastBackup == 0L || store.matches.isEmpty()) return
        if (System.currentTimeMillis() - lastBackup < days * 86_400_000L) return
        val network = activity.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        if (wifiOnly && network.isActiveNetworkMetered) return
        withToken(false) { token -> upload(token, silent = true) }
    }

    // ------------------------------------------------------------ authorization

    private fun withToken(interactive: Boolean, use: (String) -> Unit) {
        if (busy) return
        val request = AuthorizationRequest.builder().setRequestedScopes(listOf(Scope(SCOPE))).build()
        Identity.getAuthorizationClient(activity).authorize(request)
            .addOnSuccessListener { result ->
                if (!result.hasResolution()) {
                    deliver(result, use)
                } else if (interactive) {
                    waiting = use
                    try {
                        activity.startIntentSenderForResult(
                            result.pendingIntent!!.intentSender, DRIVE_AUTH_REQUEST, null, 0, 0, 0,
                        )
                    } catch (e: Exception) {
                        waiting = null
                        toast("লগইন স্ক্রিন খোলা গেল না")
                    }
                }
            }
            .addOnFailureListener { e -> if (interactive) toast(authMessage(e)) }
    }

    fun onAuthResult(data: Intent?) {
        val use = waiting ?: return
        waiting = null
        try {
            deliver(Identity.getAuthorizationClient(activity).getAuthorizationResultFromIntent(data), use)
        } catch (e: ApiException) {
            toast(authMessage(e))
        }
    }

    private fun deliver(result: AuthorizationResult, use: (String) -> Unit) {
        val token = result.accessToken
        if (token == null) toast("Google থেকে অনুমতি পাওয়া যায়নি") else use(token)
    }

    private fun authMessage(e: Exception): String = when ((e as? ApiException)?.statusCode) {
        10 -> "Google Cloud-এ প্যাকেজ নাম বা SHA-1 মেলেনি (README দেখুন)"
        7 -> "ইন্টারনেট সংযোগ নেই"
        16, 12501 -> "লগইন বাতিল হয়েছে"
        else -> "Google লগইন হলো না: ${e.message}"
    }

    // ------------------------------------------------------------ Drive calls

    private fun upload(token: String, silent: Boolean) {
        val data = store.export() // read on the main thread, before any further edits
        val empty = store.matches.isEmpty() && store.teams.isEmpty()
        work(token, {
            fetchEmail(token)
            val id = findBackup(token)
            when {
                id != null && empty -> false
                id != null -> {
                    request("$UPLOAD/$id?uploadType=media", token, "PATCH", "application/json; charset=UTF-8", data)
                    true
                }
                else -> {
                    create(token, data)
                    true
                }
            }
        }, silent) { saved ->
            if (saved) {
                prefs.edit().putLong("last", System.currentTimeMillis()).apply()
                if (!silent) toast("Drive-এ ব্যাকআপ হয়েছে")
            } else {
                toast("ফোনে কোনো তথ্য নেই, তাই আগের ব্যাকআপ বদলানো হয়নি। আগে রিস্টোর করুন")
            }
        }
    }

    private fun fetchEmail(token: String) {
        val user = JSONObject(request("$API/about?fields=user(emailAddress)", token)).getJSONObject("user")
        prefs.edit().putString("email", user.getString("emailAddress")).apply()
    }

    private fun findBackup(token: String): String? {
        val url = "$API/files?spaces=appDataFolder&fields=files(id)&orderBy=modifiedTime%20desc" +
            "&q=name%3D%27$FILE_NAME%27"
        val files = JSONObject(request(url, token)).getJSONArray("files")
        return if (files.length() == 0) null else files.getJSONObject(0).getString("id")
    }

    private fun create(token: String, data: String) {
        val boundary = "scorebook${System.currentTimeMillis()}"
        val meta = JSONObject().put("name", FILE_NAME).put("parents", JSONArray(listOf("appDataFolder")))
        val body = "--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$meta\r\n" +
            "--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$data\r\n--$boundary--"
        request("$UPLOAD?uploadType=multipart", token, "POST", "multipart/related; boundary=$boundary", body)
    }

    private fun request(
        url: String, token: String, method: String = "GET", type: String? = null, body: String? = null,
    ): String {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 20_000
            c.readTimeout = 30_000
            c.setRequestProperty("Authorization", "Bearer $token")
            if (method == "PATCH") {
                // HttpURLConnection has no PATCH; Google APIs accept this override
                c.requestMethod = "POST"
                c.setRequestProperty("X-HTTP-Method-Override", "PATCH")
            } else {
                c.requestMethod = method
            }
            if (body != null) {
                c.doOutput = true
                c.setRequestProperty("Content-Type", type)
                c.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            if (c.responseCode !in 200..299) throw HttpError(c.responseCode)
            return c.inputStream.use { it.readBytes() }.toString(Charsets.UTF_8)
        } finally {
            c.disconnect()
        }
    }

    // ------------------------------------------------------------ helpers

    private fun <T> work(token: String, job: () -> T, silent: Boolean = false, done: (T) -> Unit) {
        busy = true
        if (!silent) {
            progress = AlertDialog.Builder(activity).setMessage("অপেক্ষা করুন…").setCancelable(false).show()
        }
        Thread {
            val result = runCatching(job)
            activity.runOnUiThread {
                busy = false
                if (activity.isFinishing || activity.isDestroyed) return@runOnUiThread
                progress?.dismiss()
                progress = null
                val error = result.exceptionOrNull()
                if (error == null) {
                    done(result.getOrThrow())
                } else {
                    if ((error as? HttpError)?.code == 401) {
                        Identity.getAuthorizationClient(activity)
                            .clearToken(ClearTokenRequest.builder().setToken(token).build())
                    }
                    if (!silent) toast(driveMessage(error))
                }
                changed()
            }
        }.start()
    }

    private fun driveMessage(e: Throwable) = when ((e as? HttpError)?.code) {
        401 -> "অনুমতির মেয়াদ শেষ, আবার চেষ্টা করুন"
        403 -> "Drive অনুমতি দেয়নি (Drive API চালু আছে কি না দেখুন)"
        null -> "Drive-এর সাথে যোগাযোগ হলো না। ইন্টারনেট দেখুন"
        else -> "Drive ত্রুটি: ${(e as HttpError).code}"
    }

    private fun toast(message: String) = Toast.makeText(activity, message, Toast.LENGTH_LONG).show()
}
