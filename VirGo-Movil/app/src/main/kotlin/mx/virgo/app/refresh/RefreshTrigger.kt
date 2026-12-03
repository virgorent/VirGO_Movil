package mx.virgo.app.refresh

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive

/** Fuente fría de invalidaciones; no realiza lecturas ni mantiene trabajo global. */
fun interface RefreshTrigger {
    fun signals(): Flow<Unit>
}

class PollingRefreshTrigger : RefreshTrigger {
    override fun signals(): Flow<Unit> =
        flow {
            while (currentCoroutineContext().isActive) {
                delay(INTERVAL_MILLIS)
                emit(Unit)
            }
        }

    private companion object {
        const val INTERVAL_MILLIS = 10_000L
    }
}
