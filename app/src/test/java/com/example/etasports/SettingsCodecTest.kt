package com.example.etasports

import com.example.etasports.data.settings.decodeBands
import com.example.etasports.data.settings.encodeBands
import com.example.etasports.domain.plan.Band
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsCodecTest {
    @Test
    fun `bands survive the round trip, odd names included`() {
        val bands = listOf(Band("Rot", 12), Band("Mein, Band; 2", 30))
        assertEquals(bands, decodeBands(encodeBands(bands)))
        assertEquals(emptyList<Band>(), decodeBands(encodeBands(emptyList())))
    }
}
