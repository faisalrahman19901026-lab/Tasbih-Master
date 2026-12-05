package com.tasbi_master.app.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class SyncChoiceTest {

    @Test
    fun `storage values are stable`() {
        assertEquals("offline", SyncChoice.OFFLINE.storageValue)
        assertEquals("gmail", SyncChoice.GMAIL.storageValue)
    }

    @Test
    fun `known values round-trip`() {
        assertEquals(SyncChoice.OFFLINE, SyncChoice.fromStorage("offline"))
        assertEquals(SyncChoice.GMAIL, SyncChoice.fromStorage("gmail"))
    }

    @Test
    fun `missing or unknown values fall back to offline`() {
        assertEquals(SyncChoice.OFFLINE, SyncChoice.fromStorage(null))
        assertEquals(SyncChoice.OFFLINE, SyncChoice.fromStorage(""))
        assertEquals(SyncChoice.OFFLINE, SyncChoice.fromStorage("drive"))
    }
}
