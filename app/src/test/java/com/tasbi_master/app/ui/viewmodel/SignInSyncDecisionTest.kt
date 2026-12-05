package com.tasbi_master.app.ui.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Unit tests for the sign-in / account-switch sync rules implemented in
 * [resolveSignInSyncAction].
 *
 * Contract under test:
 *  1. Cloud backup exists                 -> RESTORED (restore that account's data).
 *  2. No backup, no previous account      -> KEPT_LOCAL (offline work preserved).
 *  3. No backup, same account again       -> KEPT_LOCAL (data belongs to it).
 *  4. No backup, different previous uid   -> RESET_FOR_NEW_ACCOUNT (fresh start,
 *     no upload of an empty snapshot).
 */
class SignInSyncDecisionTest {

    private val previousUid = "uid_previous_account"
    private val otherUid = "uid_other_account"

    // ---- Rule 1: a cloud backup always wins ----

    @Test
    fun backupExists_onAccountSwitch_restoresBackup() {
        val result = resolveSignInSyncAction(
            previousUid = previousUid,
            newUid = otherUid,
            hasCloudBackup = true
        )
        assertEquals(SignInSyncResult.RESTORED, result)
    }

    @Test
    fun backupExists_onFirstSignInAfterOfflineUse_restoresBackup() {
        val result = resolveSignInSyncAction(
            previousUid = null,
            newUid = otherUid,
            hasCloudBackup = true
        )
        assertEquals(SignInSyncResult.RESTORED, result)
    }

    // ---- Rule 2: first-ever sign-in after offline usage keeps local data ----

    @Test
    fun noBackup_noPreviousAccount_keepsLocalData() {
        val result = resolveSignInSyncAction(
            previousUid = null,
            newUid = otherUid,
            hasCloudBackup = false
        )
        assertEquals(SignInSyncResult.KEPT_LOCAL, result)
    }

    // ---- Rule 3: re-signing into the same account keeps its local data ----

    @Test
    fun noBackup_sameAccountAgain_keepsLocalData() {
        val result = resolveSignInSyncAction(
            previousUid = otherUid,
            newUid = otherUid,
            hasCloudBackup = false
        )
        assertEquals(SignInSyncResult.KEPT_LOCAL, result)
    }

    // ---- Rule 4: switching to an account without a backup resets locally ----

    @Test
    fun noBackup_differentPreviousAccount_resetsLocalData() {
        val result = resolveSignInSyncAction(
            previousUid = previousUid,
            newUid = otherUid,
            hasCloudBackup = false
        )
        assertEquals(SignInSyncResult.RESET_FOR_NEW_ACCOUNT, result)
    }
}
