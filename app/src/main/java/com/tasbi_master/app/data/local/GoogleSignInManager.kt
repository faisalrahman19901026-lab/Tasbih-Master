package com.tasbi_master.app.data.local

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.annotation.RestrictTo
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import kotlinx.coroutines.withTimeoutOrNull

@RestrictTo(RestrictTo.Scope.LIBRARY_GROUP)
/**
 * Google Sign-In manager.
 *
 * The account picker MUST request an OAuth ID token (`requestIdToken`). Without
 * it, [GoogleSignInAccount.getIdToken] is always null and no Firebase
 * credential can be built, so `FirebaseAuth.signInWithCredential(...)` is never
 * called and no user is ever created under Firebase Authentication -> Users.
 *
 * The requested audience is the project's *web* OAuth client id, exposed by the
 * Google Services Gradle plugin as `R.string.default_web_client_id` when
 * `google-services.json` contains an `oauth_client` entry with `client_type: 3`.
 */
class GoogleSignInManager(private val context: Context) {

    companion object {
        private const val TAG = "GoogleSignIn"

        /**
         * Web client id of Firebase project `tashbih-master`.
         *
         * Used only when the generated `default_web_client_id` resource is
         * missing (e.g. a stale google-services.json that predates the Google
         * provider being enabled). It is the same public value the resource
         * resolves to, and it is already embedded in every shipped APK.
         */
        internal const val FALLBACK_WEB_CLIENT_ID =
            "117552497359-kvaii7ddsgv6m0mbveh9m5v875kjok9p.apps.googleusercontent.com"
    }

    /** Web OAuth client id used as the ID-token audience for Firebase Auth. */
    val webClientId: String? = resolveWebClientId()

    private val googleSignInClient: GoogleSignInClient = GoogleSignIn.getClient(
        context,
        buildOptions(webClientId)
    )

    /** Start the Google Account picker and request an ID token for Firebase. */
    fun signInIntent(): Intent {
        if (webClientId == null) {
            Log.e(TAG, "No web client id: the ID token cannot be requested")
        }
        return googleSignInClient.signInIntent
    }

    /**
     * Sign out the current Google account. Suspends until Play Services has
     * cleared the cached account, so the next [signInIntent] shows the account
     * picker instead of silently reusing the old session.
     */
    suspend fun signOut() {
        googleSignInClient.signOut().awaitCompletion()
    }

    /** Returns true if a Google account is already signed in on this device. */
    fun isSignedIn(): Boolean {
        return GoogleSignIn.getLastSignedInAccount(context) != null
    }

    /**
     * Email of the Google account currently connected to this app, without
     * showing any UI. Used to display the connected Gmail address even before
     * (or without) a live Firebase Auth session.
     */
    fun lastSignedInEmail(): String? {
        return GoogleSignIn.getLastSignedInAccount(context)?.email
    }

    /**
     * Silently re-authenticates the already-connected Google account (no
     * account picker, no UI). Returns null when no account is connected or Play
     * Services cannot answer within [timeoutMs].
     *
     * Used to rebuild a missing Firebase session for an account the user has
     * already connected, so backup/restore can run for that account again.
     */
    suspend fun silentSignInAccount(timeoutMs: Long = 6_000L): GoogleSignInAccount? =
        withTimeoutOrNull(timeoutMs) {
            runCatching { googleSignInClient.silentSignIn().awaitResult() }.getOrNull()
        }

    private fun buildOptions(webClientId: String?): GoogleSignInOptions {
        val builder = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
        if (webClientId != null) {
            builder.requestIdToken(webClientId)
        }
        return builder.build()
    }

    private fun resolveWebClientId(): String? {
        val resId = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName
        )
        val fromResources = if (resId != 0) {
            runCatching { context.getString(resId) }.getOrNull()
        } else {
            null
        }
        val id = fromResources?.takeIf { it.isNotBlank() } ?: FALLBACK_WEB_CLIENT_ID
        Log.d(TAG, "Using Google web client id: $id")
        return id
    }
}
