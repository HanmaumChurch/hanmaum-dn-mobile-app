package com.hanmaum.dn.mobile.features.faithlife

import com.hanmaum.dn.mobile.features.faithlife.domain.model.FaithLife
import com.hanmaum.dn.mobile.features.faithlife.domain.model.Streak
import com.hanmaum.dn.mobile.features.faithlife.presentation.FaithLifeViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import kotlinx.datetime.LocalDate
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class FaithLifeViewModelTest {
    @Test
    fun retryAndRefreshPreserveKnownGrowthOnNetworkFailure() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val snapshot = FaithLife(
                LocalDate(2026, 12, 20), null, Streak(0, 10, 36), null, null, null, null,
            )
            var calls = 0
            val model = FaithLifeViewModel {
                calls++
                if (calls == 2) Result.success(snapshot) else Result.failure(Exception("offline"))
            }
            assertTrue(model.uiState.value.loading)
            model.refresh()
            model.refresh()
            advanceUntilIdle()
            assertEquals(1, calls)
            assertTrue(model.uiState.value.failed)
            assertNull(model.uiState.value.life)
            model.refresh()
            advanceUntilIdle()
            assertFalse(model.uiState.value.failed)
            assertEquals(snapshot, model.uiState.value.life)
            model.refresh()
            advanceUntilIdle()
            assertTrue(model.uiState.value.failed)
            assertTrue(model.uiState.value.showRetry)
            assertFalse(model.uiState.value.loading)
            assertEquals(snapshot, model.uiState.value.life)
        } finally {
            Dispatchers.resetMain()
        }
    }
}
