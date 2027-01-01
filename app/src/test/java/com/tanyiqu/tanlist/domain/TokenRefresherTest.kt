package com.tanyiqu.tanlist.domain

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TokenRefresherTest {

    @Test
    fun concurrentRefreshesCallRefreshOnce() = runTest {
        var calls = 0
        val refresher = TokenRefresher(
            refreshCall = {
                calls += 1
                RefreshOutcome.Success("new-token")
            },
        )
        refresher.setToken("old-token")
        val results = (1..5).map {
            async { refresher.refreshIfNeeded("old-token") }
        }.awaitAll()
        assertEquals(1, calls)
        assertTrue(results.all { it == "new-token" })
        assertEquals("new-token", refresher.currentToken())
    }

    @Test
    fun alreadyRefreshedTokenReturnedWithoutCallingRefresh() = runTest {
        var calls = 0
        val refresher = TokenRefresher(refreshCall = {
            calls += 1
            RefreshOutcome.Success("unused")
        })
        refresher.setToken("fresh-token")
        assertEquals("fresh-token", refresher.refreshIfNeeded("stale-token"))
        assertEquals(0, calls)
    }

    @Test
    fun invalidSessionClearsTokenAndNotifies() = runTest {
        var notified = false
        val refresher = TokenRefresher(
            refreshCall = { RefreshOutcome.InvalidSession },
            onSessionInvalid = { notified = true },
        )
        refresher.setToken("old-token")
        assertNull(refresher.refreshIfNeeded("old-token"))
        assertNull(refresher.currentToken())
        assertTrue(notified)
    }

    @Test
    fun networkErrorKeepsSession() = runTest {
        var notified = false
        val refresher = TokenRefresher(
            refreshCall = { RefreshOutcome.NetworkError },
            onSessionInvalid = { notified = true },
        )
        refresher.setToken("old-token")
        assertNull(refresher.refreshIfNeeded("old-token"))
        assertEquals("old-token", refresher.currentToken())
        assertTrue(!notified)
    }
}
