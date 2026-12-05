package com.tasbi_master.app.data.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionComparatorTest {

    @Test
    fun `leading v is ignored`() {
        assertFalse(VersionComparator.isNewer("v1.0.0", "1.0"))
        assertTrue(VersionComparator.isNewer("v1.0.1", "1.0"))
    }

    @Test
    fun `missing components count as zero`() {
        assertFalse(VersionComparator.isNewer("1.0", "1.0.0"))
        assertFalse(VersionComparator.isNewer("1.0.0", "1.0"))
    }

    @Test
    fun `numeric segments compare numerically`() {
        assertTrue(VersionComparator.isNewer("1.10", "1.9"))
        assertFalse(VersionComparator.isNewer("1.9", "1.10"))
    }

    @Test
    fun `older release is not an update`() {
        assertFalse(VersionComparator.isNewer("1.0", "1.0.1"))
    }

    @Test
    fun `pre-release is older than the same stable version`() {
        assertFalse(VersionComparator.isNewer("1.0.0-beta", "1.0.0"))
        assertTrue(VersionComparator.isNewer("1.1.0-beta", "1.0"))
    }

    @Test
    fun `build metadata is ignored`() {
        assertFalse(VersionComparator.isNewer("1.0.0+build5", "1.0.0"))
    }

    @Test
    fun `uppercase V is ignored`() {
        assertTrue(VersionComparator.isNewer("V2.0", "1.9.9"))
    }
}
