package com.punctum.gallery.model

import org.junit.Assert.*
import org.junit.Test

class PhotoCaptionTest {
    private val raw = PhotoCaption("2026.12.27 08:12", "丽江", "LEICA Q3")

    @Test fun oldPhotosWithoutChangesKeepAllOriginalValues() {
        assertEquals(raw, PhotoCaption().displayOver(raw))
    }

    @Test fun onlyEditedFieldsOverrideNewGeocodingAndMetadata() {
        val changes = raw.copy(camera = "我的相机").changesFrom(raw)
        assertEquals(PhotoCaption(camera = "我的相机"), changes)
        assertEquals("香格里拉", changes.displayOver(raw.copy(place = "香格里拉")).place)
        assertEquals("LEICA Q3", raw.camera)
    }

    @Test fun clearingHidesRowsAndResetDropsAllOverrides() {
        val hidden = PhotoCaption("", "", "").changesFrom(raw)
        assertEquals(PhotoCaption(), hidden.displayOver(raw))
        assertEquals(PhotoCaption(), raw.changesFrom(raw))
        assertEquals(raw, raw.changesFrom(raw).displayOver(raw))
    }

    @Test fun filmCaptionHasNoDanglingSeparator() {
        assertEquals("2026.12.27 08:12  ·  丽江", raw.filmDatePlace)
        assertEquals("丽江", raw.copy(date = "").filmDatePlace)
        assertEquals("", PhotoCaption().filmDatePlace)
    }

    @Test fun oversizedPasteLeavesEarlierValueUntouchedAndAllowsReplacing() {
        val start = "梅里"
        assertFalse(canEditCaption(start, "梅里" + "W".repeat(150), false))
        assertTrue(canEditCaption(start, "雨崩", true))
        assertTrue(canEditCaption(start, start, false))
    }

    @Test fun aLongInheritedCameraCanBeShortenedBeforeItFits() {
        assertTrue(canEditCaption("LEICA Camera AG Q3", "LEICA Camera AG", false))
        assertTrue(canEditCaption("LEICA Camera AG Q3", "LEICA Q3", false))
        assertFalse(canEditCaption("LEICA Camera AG", "SONY Camera AG", false))
        assertTrue(canEditCaption("LEICA", "", true))
    }

    @Test fun preservesCompleteUnicodeAndRejectsBrokenUtf16OrLineBreaks() {
        for (valid in listOf("👩🏽‍🚀", "🇨🇳", "e\u0301", "哈巴雪山 · Fuji X100", "العربية", "𠀀")) {
            assertTrue(valid, canEditCaption("", valid, true))
        }
        for (invalid in listOf("\ud800", "\udfff", "A\nB", "\r", "x\u2028y", "x\u2029y")) {
            assertFalse(canEditCaption("", invalid, true))
        }
    }
}
