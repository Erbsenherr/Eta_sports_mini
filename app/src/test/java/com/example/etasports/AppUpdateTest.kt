package com.example.etasports

import com.example.etasports.domain.update.isNewer
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateTest {
    @Test
    fun `a later stamp is newer`() {
        assertTrue(isNewer("2026-12-16-1930", "2026-12-16-1900"))
        assertFalse(isNewer("2026-12-16-1900", "2026-12-16-1900"))
        assertFalse(isNewer("v1.0", "2026-12-16-1900"))
        assertTrue(isNewer("2026-12-16-1900", "1.0"))
    }
}
