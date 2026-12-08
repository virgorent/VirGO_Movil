package mx.virgo.app.refresh

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import mx.virgo.app.session.fakeSessionRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class RefreshLifecycleEffectTest {
    @get:Rule
    val compose = createComposeRule()

    private var reads = 0

    @Test
    fun pausedDestinationHasNoCollectorAndResumeRefreshesOnceWithLatestCallback() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val signals = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        val controller = RefreshController(scope, fakeSessionRepository(), RefreshTrigger { signals })
        val owner = DestinationOwner()
        val multiplier = mutableStateOf(1)
        val visible = mutableStateOf(true)
        compose.setContent {
            if (visible.value) {
                val increment = multiplier.value
                CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                    RefreshLifecycleEffect(controller, periodic = true) {
                        controller.launch { reads += increment }
                    }
                }
            }
        }
        try {
            compose.runOnIdle { owner.registry.currentState = Lifecycle.State.STARTED }
            compose.runOnIdle {
                assertEquals(0, reads)
                assertEquals(0, signals.subscriptionCount.value)
                owner.registry.currentState = Lifecycle.State.RESUMED
            }
            compose.runOnIdle {
                assertEquals(1, reads)
                assertEquals(1, signals.subscriptionCount.value)
                multiplier.value = 10
            }
            compose.runOnIdle {
                assertEquals(1, reads)
                assertTrue(signals.tryEmit(Unit))
            }
            suspendReadAndPause(controller, owner)
            assertPausedDestination(controller, signals, owner)
            compose.runOnIdle {
                assertEquals(11, reads)
                owner.registry.currentState = Lifecycle.State.RESUMED
            }
            compose.runOnIdle {
                assertEquals(21, reads)
                assertEquals(1, signals.subscriptionCount.value)
                visible.value = false
            }
            compose.runOnIdle {
                assertEquals(0, signals.subscriptionCount.value)
                assertFalse(controller.isRequestInFlight.value)
                assertFalse(controller.isRefreshing.value)
                owner.registry.currentState = Lifecycle.State.DESTROYED
            }
        } finally {
            scope.cancel()
        }
    }

    private fun suspendReadAndPause(
        controller: RefreshController,
        owner: DestinationOwner,
    ) {
        compose.runOnIdle {
            controller.launch { awaitCancellation() }
            assertTrue(controller.isRequestInFlight.value)
            assertFalse(controller.isRefreshing.value)
            owner.registry.currentState = Lifecycle.State.STARTED
        }
    }

    private fun assertPausedDestination(
        controller: RefreshController,
        signals: MutableSharedFlow<Unit>,
        owner: DestinationOwner,
    ) {
        compose.runOnIdle {
            assertEquals(0, signals.subscriptionCount.value)
            assertFalse(controller.isRequestInFlight.value)
            assertFalse(controller.isRefreshing.value)
            assertTrue(signals.tryEmit(Unit))
            owner.registry.currentState = Lifecycle.State.CREATED
        }
    }

    private class DestinationOwner : LifecycleOwner {
        val registry = LifecycleRegistry(this)
        override val lifecycle: Lifecycle = registry
    }
}
