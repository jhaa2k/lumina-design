package com.lumina.design

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PositionStorePersistenceTest {
    @Test fun savesAndLoadsCheckpointAcrossStoreInstances() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = PositionStore(context)
        store.clear("test-video-a")
        store.save("test-video-a", 42_000L, 300_000L, true, synchronous = true)
        assertEquals(42_000L, PositionStore(context).load("test-video-a"))
        store.clear("test-video-a", synchronous = true)
    }

    @Test fun positionsAreIsolatedPerVideo() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = PositionStore(context)
        store.clear("test-video-a")
        store.clear("test-video-b")
        store.save("test-video-a", 12_000L, 300_000L, true, synchronous = true)
        store.save("test-video-b", 84_000L, 300_000L, true, synchronous = true)
        assertEquals(12_000L, store.load("test-video-a"))
        assertEquals(84_000L, store.load("test-video-b"))
        store.clear("test-video-a", synchronous = true)
        store.clear("test-video-b", synchronous = true)
    }

    @Test fun liveStreamsAreNeverPersisted() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = PositionStore(context)
        store.clear("test-live")
        store.save("test-live", 30_000L, 0L, false, synchronous = true)
        assertEquals(0L, store.load("test-live"))
    }
}
