package com.lumina.design

import org.junit.Assert.assertEquals
import org.junit.Test

class PositionStoreTest {
    @Test fun rejectsNegativeAndZeroPositions() {
        assertEquals(0L, PositionStore.normalize(-1L, 60_000L))
        assertEquals(0L, PositionStore.normalize(0L, 60_000L))
    }

    @Test fun changedDurationThatPlacesCheckpointAtEndTreatsVideoAsFinished() {
        assertEquals(0L, PositionStore.normalize(70_000L, 60_000L))
    }

    @Test fun treatsLastFiveSecondsAsFinished() {
        assertEquals(0L, PositionStore.normalize(55_000L, 60_000L))
        assertEquals(0L, PositionStore.normalize(60_000L, 60_000L))
    }

    @Test fun keepsValidMidVideoPosition() {
        assertEquals(222_000L, PositionStore.normalize(222_000L, 900_000L))
    }

    @Test fun unknownDurationKeepsValidCheckpoint() {
        assertEquals(222_000L, PositionStore.normalize(222_000L, 0L))
    }
}
