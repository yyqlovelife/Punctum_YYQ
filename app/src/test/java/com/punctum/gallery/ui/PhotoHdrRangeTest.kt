package com.punctum.gallery.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class PhotoHdrRangeTest {
    @Test fun onlyTheRangeAboveWhiteGetsFiftyPercentMoreHeadroom() {
        assertEquals(1f, highlightHeadroom(1f))
        assertEquals(2.125f, highlightHeadroom(1.75f))
        assertEquals(2.5f, highlightHeadroom(2f))
        assertEquals(5.5f, highlightHeadroom(photoHeadroom(1f, 4.9261084f)))
    }

    @Test fun noCompensationWhenDisplayOrPhotoIsAlreadyWithinTheReferenceRange() {
        assertEquals(1f, referenceGainWeight(3.66f, 1f, 4.9261084f))
        assertEquals(1f, referenceGainWeight(4f, 1f, 8f))
        assertEquals(1f, referenceGainWeight(5f, 1f, 3f))
        assertEquals(1f, referenceGainWeight(5f, 5f, 6f))
        assertEquals(1f, referenceGainWeight(Float.NaN, 1f, 6f))
    }

    @Test fun extraDisplayRangeDoesNotApplyTheGainTwiceDuringASwipe() {
        for (headroom in listOf(4.01f, 4.5f, 5.5f)) {
            for (full in listOf(4.9261084f, 8f)) {
                for (minimum in listOf(1f, 2f, 3.9f)) {
                    val weight = referenceGainWeight(headroom, minimum, full)
                    for (amount in listOf(0f, .25f, .5f, .75f, 1f)) {
                        val native = minOf(headroom, full) / minimum
                        val expected = (4f / minimum).pow(amount)
                        assertEquals(expected, native.pow(weight * amount), .00001f)
                    }
                }
            }
        }
    }

    @Test fun onlyRequestTheUsefulRangeOfTheDecodedPhoto() {
        assertEquals(4f, photoHeadroom(1f, 4.9261084f))
        assertEquals(1.75f, photoHeadroom(1f, 1.75f))
        assertEquals(1f, photoHeadroom(1f, 1f))
        assertEquals(1f, photoHeadroom(5f, 8f))
        assertEquals(1f, photoHeadroom(3f, 2f))
        assertEquals(1f, photoHeadroom(.5f, 3f))
        assertEquals(1f, photoHeadroom(Float.NaN, 2f))
        assertEquals(1f, photoHeadroom(1f, Float.POSITIVE_INFINITY))
    }

    @Test fun aPrefetchOrFingerJitterCannotTurnOnHdr() {
        assertEquals(HdrOff, visibleHdrTarget(1f, 4f, 0f))
        assertEquals(HdrOff, visibleHdrTarget(1f, 4f, -.03f))
        assertNull(visibleHdrTarget(null, 4f, .3f))
        assertEquals(HdrTarget(4f, 1f), visibleHdrTarget(4f, null, -.45f))
        assertEquals(HdrOff, visibleHdrTarget(1f, null, 0f))
    }

    @Test fun aSwipeAndItsReverseHaveIdenticalGainAtTheSamePosition() {
        var last = 1f
        for (step in 0..100) {
            val progress = step / 100f
            val outgoing = if (progress <= .5f) visibleHdrTarget(4f, 1f, progress)!!
                else visibleHdrTarget(1f, 4f, progress - 1f)!!
            val incoming = if (progress <= .5f) visibleHdrTarget(1f, 4f, -progress)!!
                else visibleHdrTarget(4f, 1f, 1f - progress)!!
            assertEquals(1f, outgoing.amount + incoming.amount, .00001f)
            assertTrue(outgoing.amount <= last && last - outgoing.amount < .02f)
            last = outgoing.amount
            if (step == 50) assertEquals(.5f, outgoing.amount, .00001f)
        }
        assertEquals(0f, last)
    }

    @Test fun twoHdrPhotosNeverDimThroughSdrAndTwoSdrPhotosStayOff() {
        for (step in -50..50) {
            val offset = step / 100f
            val hdr = visibleHdrTarget(2f, 4f, offset)!!
            assertEquals(1f, hdr.amount)
            assertTrue(hdr.peak >= 2f)
            val sdr = visibleHdrTarget(1f, 1f, offset)!!
            assertEquals(1f, sdr.peak)
            assertEquals(0f, sdr.amount)
        }
    }
}
