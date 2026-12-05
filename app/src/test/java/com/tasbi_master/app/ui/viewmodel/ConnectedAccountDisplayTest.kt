package com.tasbi_master.app.ui.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for [resolveConnectedAccount], the rule that decides what
 * Settings -> Backup & sync shows for the account row.
 *
 * Regression contract: a connected Google account must keep the card in the
 * signed-in state (exact Gmail address shown) even while the Firebase backup
 * session is missing or still being re-established — it must never fall back to
 * "Backup unavailable in offline mode".
 */
class ConnectedAccountDisplayTest {

    @Test
    fun firebaseUser_showsFirebaseEmail() {
        val account = resolveConnectedAccount(
            googleSignInConnected = true,
            firebaseUid = "uid_a",
            firebaseEmail = "a@gmail.com",
            googleEmail = "a@gmail.com"
        )
        assertTrue(account.isConnected)
        assertEquals("a@gmail.com", account.email)
    }

    @Test
    fun googleAccountConnectedWithoutFirebaseSession_stillShowsAddress() {
        val account = resolveConnectedAccount(
            googleSignInConnected = true,
            firebaseUid = null,
            firebaseEmail = null,
            googleEmail = "connected@gmail.com"
        )
        assertTrue(account.isConnected)
        assertEquals("connected@gmail.com", account.email)
    }

    @Test
    fun googleAccountKnownOnlyFromEmail_countsAsConnected() {
        val account = resolveConnectedAccount(
            googleSignInConnected = false,
            firebaseUid = null,
            firebaseEmail = null,
            googleEmail = "cached@gmail.com"
        )
        assertTrue(account.isConnected)
        assertEquals("cached@gmail.com", account.email)
    }

    @Test
    fun firebaseEmailWinsOverGoogleEmail() {
        val account = resolveConnectedAccount(
            googleSignInConnected = true,
            firebaseUid = "uid_a",
            firebaseEmail = "firebase@gmail.com",
            googleEmail = "google@gmail.com"
        )
        assertEquals("firebase@gmail.com", account.email)
    }

    @Test
    fun blankFirebaseEmail_fallsBackToGoogleEmail() {
        val account = resolveConnectedAccount(
            googleSignInConnected = true,
            firebaseUid = "uid_a",
            firebaseEmail = "   ",
            googleEmail = "google@gmail.com"
        )
        assertTrue(account.isConnected)
        assertEquals("google@gmail.com", account.email)
    }

    @Test
    fun firebaseUidWithoutAnyEmail_isStillConnected() {
        val account = resolveConnectedAccount(
            googleSignInConnected = false,
            firebaseUid = "uid_a",
            firebaseEmail = null,
            googleEmail = null
        )
        assertTrue(account.isConnected)
        assertNull(account.email)
    }

    @Test
    fun nothingConnected_isOffline() {
        val account = resolveConnectedAccount(
            googleSignInConnected = false,
            firebaseUid = null,
            firebaseEmail = null,
            googleEmail = null
        )
        assertFalse(account.isConnected)
        assertNull(account.email)
    }
}
