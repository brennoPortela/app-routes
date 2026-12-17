package com.xateenergia.vendedoresminum.shared.visit

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ArrivalPolicyTest {
    @Test
    fun withinOneHundredFiftyMetersWithGoodGpsIsInside() {
        val check = ArrivalPolicy.evaluate(distanceMeters = 150.0, accuracyMeters = 20.0)
        assertEquals(ArrivalCheck.Inside(150.0), check)
        assertFalse(check.needsWarning)
    }

    @Test
    fun farWithGoodGpsIsOutsideButStillAllowedWithWarning() {
        val check = ArrivalPolicy.evaluate(distanceMeters = 151.0, accuracyMeters = 50.0)
        assertEquals(ArrivalCheck.Outside(151.0), check)
        assertTrue(check.needsWarning)
    }

    @Test
    fun badOrUnknownAccuracyIsImpreciseEvenWhenClose() {
        assertEquals(ArrivalCheck.Imprecise(30.0, 51.0), ArrivalPolicy.evaluate(30.0, 51.0))
        assertEquals(ArrivalCheck.Imprecise(30.0, null), ArrivalPolicy.evaluate(30.0, null))
    }

    @Test
    fun withoutPositionThereIsNoLocation() {
        assertEquals(ArrivalCheck.NoLocation, ArrivalPolicy.evaluate(null, 10.0))
        assertTrue(ArrivalCheck.NoLocation.needsWarning)
    }
}
