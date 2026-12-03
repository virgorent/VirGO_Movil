package mx.virgo.app.refresh

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import mx.virgo.app.session.SessionRepository
import mx.virgo.app.session.SessionRole
import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext

/** Admisión síncrona por pantalla: los disparos ocupados se descartan, nunca se encolan. */
class RefreshController(
    private val scope: CoroutineScope,
    private val session: SessionRepository,
    private val trigger: RefreshTrigger = PollingRefreshTrigger(),
) {
    private val lock = Any()
    private val refreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = refreshing.asStateFlow()
    private var generation = 0L
    private var request: Job? = null
    private var requestKey: Any? = Unit
    private var identity = currentIdentity()
    private var sessionChanged = false
    private var observation: Job? = null
    private var requested = false
    private var observed = false

    init {
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            session.state
                .map { currentIdentity() }
                .distinctUntilChanged()
                .collect { next ->
                    synchronized(lock) {
                        if (identity != next) {
                            identity = next
                            sessionChanged = true
                            stopObservationLocked()
                            stopLocked()
                        }
                    }
                }
        }
    }

    fun launch(
        key: Any? = Unit,
        block: suspend () -> Unit,
    ): Job? {
        val job =
            synchronized(lock) {
                val nextIdentity = currentIdentity()
                if (nextIdentity != identity) {
                    identity = nextIdentity
                    sessionChanged = true
                    stopObservationLocked()
                    stopLocked()
                }
                val sessionEnded = nextIdentity == null && sessionChanged
                val sameKeyInFlight = request != null && requestKey == key
                if (sessionEnded || sameKeyInFlight) return null
                if (request != null) stopLocked()
                requestKey = key
                requested = true
                val ticket = Ticket(this, generation, key, nextIdentity)
                refreshing.value = true
                scope
                    .launch(ticket, start = CoroutineStart.LAZY) {
                        ensureCurrent()
                        block()
                    }.also { admitted ->
                        request = admitted
                        admitted.invokeOnCompletion {
                            synchronized(lock) {
                                if (request === admitted) {
                                    request = null
                                    refreshing.value = false
                                }
                            }
                        }
                    }
            }
        job.start()
        return job
    }

    /** Se llama inmediatamente después de cada lectura suspendida y antes de publicar datos. */
    suspend fun ensureCurrent() {
        val context = currentCoroutineContext()
        context.ensureActive()
        val ticket = context[Ticket] ?: throw CancellationException("Missing refresh request")
        synchronized(lock) {
            val ownsGeneration = ticket.controller === this && ticket.generation == generation
            if (
                !ownsGeneration ||
                ticket.requestKey != requestKey ||
                ticket.identity != currentIdentity()
            ) {
                throw CancellationException("Obsolete refresh request")
            }
        }
    }

    /** Debe ejecutarse como hijo del bloque cancelable del ciclo de vida visible. */
    suspend fun observe(
        periodic: Boolean,
        onRefresh: () -> Unit,
    ) {
        val observer = currentCoroutineContext()[Job]
        val refreshOnEntry =
            synchronized(lock) {
                observation = observer
                val refresh = observed || !requested
                observed = true
                refresh
            }
        try {
            if (refreshOnEntry) onRefresh()
            if (periodic) {
                trigger.signals().collect { onRefresh() }
            } else {
                awaitCancellation()
            }
        } finally {
            synchronized(lock) {
                if (observation === observer) {
                    observation = null
                    stopLocked()
                }
            }
        }
    }

    fun stop() {
        synchronized(lock) {
            stopObservationLocked()
            stopLocked()
        }
    }

    private fun stopObservationLocked() {
        val previous = observation
        observation = null
        previous?.cancel()
    }

    private fun stopLocked() {
        generation++
        // Una entrada nunca observada debe recuperar la carga cancelada antes de RESUMED.
        if (!observed) requested = false
        val previous = request
        request = null
        refreshing.value = false
        previous?.cancel()
    }

    private fun currentIdentity(): Identity? {
        val state = session.state.value
        if (state.loggingOut) return null
        return state.session?.let { Identity(it.accountId, it.role) }
    }

    private data class Identity(
        val accountId: String,
        val role: SessionRole,
    )

    private class Ticket(
        val controller: RefreshController,
        val generation: Long,
        val requestKey: Any?,
        val identity: Identity?,
    ) : AbstractCoroutineContextElement(Key) {
        companion object Key : CoroutineContext.Key<Ticket>
    }
}
