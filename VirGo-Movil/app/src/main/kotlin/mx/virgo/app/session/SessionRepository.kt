package mx.virgo.app.session

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.common.SessionRenewer
import mx.virgo.core.datastore.StoredSession
import mx.virgo.core.datastore.TokenStore
import mx.virgo.core.domain.AuthSession
import mx.virgo.core.domain.SessionRefreshRepository
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

/** `058`: resultado de intentar renovar con el refresh token. */
internal enum class Renewal {
    RENEWED,

    /** El servidor rechazó el refresh token (vencido o revocado): la sesión termina. */
    REJECTED,

    /** Sin refresh token o sin endpoint en el backend: la sesión vence como antes. */
    UNAVAILABLE,

    /** Sin red o tiempo de espera: se conserva la sesión y se reintenta después (RF-06). */
    OFFLINE,
}

/**
 * Fuente compartida de sesión. `058`: renueva el token de acceso con el refresh token, una renovación
 * a la vez, sin alargar su vigencia de 15 minutos. Un solo `Mutex` protege leer, renovar y cerrar la
 * sesión; separarlo en otra clase abriría carreras entre ellos.
 */
@Suppress("TooManyFunctions")
@Singleton
class SessionRepository(
    private val tokenStore: TokenStore,
    private val clock: Clock = Clock.systemUTC(),
    private val refresher: SessionRefreshRepository = SessionRefreshRepository { AppResult.Failure(AppError.NotFound) },
) : SessionRenewer {
    @Inject
    constructor(tokenStore: TokenStore, refresher: SessionRefreshRepository) :
        this(tokenStore, Clock.systemUTC(), refresher)

    private val mutex = Mutex()
    private val mutableState = MutableStateFlow(SessionUiState())
    val state: StateFlow<SessionUiState> = mutableState.asStateFlow()
    private val mutableExpiration = MutableStateFlow(0L)
    internal val expiration: StateFlow<Long> = mutableExpiration.asStateFlow()

    private var blocked = false

    suspend fun refresh() =
        mutex.withLock {
            if (blocked) return@withLock
            protect {
                val stored = tokenStore.session.first()
                when {
                    stored == null -> clearSession(error = false)
                    stored.isValidAt(clock.millis()) -> publish(stored)
                    // RF-03: al abrir con el acceso vencido se renueva antes de mostrar la sesión.
                    else ->
                        when (val renewed = renewStored(stored)) {
                            null -> clearSession(error = false)
                            else -> publish(renewed)
                        }
                }
            }
        }

    /**
     * RF-04 y RF-05: lo llama el `Authenticator` tras un 401. Si otra petición ya renovó, devuelve el
     * token vigente sin volver a llamar al servidor (el refresh token anterior ya no sirve).
     */
    override suspend fun renew(staleToken: String?): String? =
        mutex.withLock {
            if (blocked) return@withLock null
            var token: String? = null
            protect {
                val stored = tokenStore.session.first() ?: return@protect
                if (stored.accessToken != staleToken && stored.isValidAt(clock.millis())) {
                    token = stored.accessToken
                    return@protect
                }
                val (result, next) = attempt(stored)
                when (result) {
                    Renewal.RENEWED -> {
                        val renewed = requireNotNull(next)
                        publish(renewed)
                        token = renewed.accessToken
                    }
                    // CA-03: refresh token rechazado = sesión vencida, con el mismo aviso de siempre.
                    Renewal.REJECTED -> clearSession(error = false, reason = SessionEndReason.EXPIRED)
                    Renewal.UNAVAILABLE, Renewal.OFFLINE -> Unit
                }
            }
            token
        }

    /**
     * RF-02: renovación anticipada del temporizador. Devuelve qué pasó para que el temporizador decida
     * si espera al vencimiento (sin refresh token o sin endpoint) o no hace nada (renovó o sin red).
     */
    internal suspend fun renewAhead(): Renewal =
        mutex.withLock {
            if (blocked || mutableState.value.session == null) return@withLock Renewal.REJECTED
            var outcome = Renewal.UNAVAILABLE
            protect {
                val stored = tokenStore.session.first() ?: return@protect
                val (result, next) = attempt(stored)
                outcome = result
                when (result) {
                    Renewal.RENEWED -> publish(requireNotNull(next))
                    Renewal.REJECTED -> clearSession(error = false, reason = SessionEndReason.EXPIRED)
                    Renewal.UNAVAILABLE, Renewal.OFFLINE -> Unit
                }
            }
            outcome
        }

    /** Renueva una sesión guardada al abrir. Sin red se conserva tal cual (RF-06); `null` si ya no sirve. */
    private suspend fun renewStored(stored: StoredSession): StoredSession? {
        val (result, next) = attempt(stored)
        return when (result) {
            Renewal.RENEWED -> next
            Renewal.OFFLINE -> stored.takeIf { it.canRenewAt(clock.millis()) }
            Renewal.REJECTED, Renewal.UNAVAILABLE -> null
        }
    }

    /** Una sola llamada al servidor; guarda la sesión nueva en una sola escritura cifrada (RNF-02). */
    private suspend fun attempt(stored: StoredSession): Pair<Renewal, StoredSession?> {
        val refreshToken = stored.refreshToken
        if (refreshToken.isNullOrBlank() || !stored.canRenewAt(clock.millis())) return Renewal.UNAVAILABLE to null
        return when (val result = refresher.refresh(refreshToken)) {
            is AppResult.Success -> {
                val next = result.value.toStoredSession(clock.millis())
                tokenStore.saveSession(next)
                Renewal.RENEWED to next
            }
            is AppResult.Failure ->
                when (result.error) {
                    AppError.Unauthorized, AppError.Forbidden, is AppError.Validation -> Renewal.REJECTED to null
                    AppError.NotFound -> Renewal.UNAVAILABLE to null
                    else -> Renewal.OFFLINE to null
                }
        }
    }

    suspend fun establish(auth: AuthSession): Boolean =
        mutex.withLock {
            var established = false
            protect {
                val stored = auth.toStoredSession(clock.millis())
                // Una sola escritura cifrada: nunca hay token nuevo con identidad anterior.
                tokenStore.saveSession(stored)
                blocked = false
                publish(stored)
                established = true
            }
            established
        }

    suspend fun logout() =
        mutex.withLock {
            protect { clearSession(error = false) }
        }

    /** Cierra la sesión local y publica el motivo. Idempotente: un segundo motivo no reemplaza al primero. */
    suspend fun invalidate(reason: SessionEndReason) =
        mutex.withLock {
            if (blocked && mutableState.value.session == null) return@withLock
            protect { clearSession(error = false, reason = reason) }
        }

    /** Llamado por el temporizador: solo cierra si la vigencia realmente terminó. */
    suspend fun expire() =
        mutex.withLock {
            if (mutableState.value.session == null || remainingMillis > 0) return@withLock
            protect { clearSession(error = false, reason = SessionEndReason.EXPIRED) }
        }

    internal fun markLoggingOut(): Boolean {
        val current = mutableState.value
        if (current.loggingOut || current.session == null) return false
        mutableState.update { it.copy(loggingOut = true) }
        return true
    }

    fun consumeEndReason() {
        mutableState.update { it.copy(endReason = null) }
    }

    internal val remainingMillis: Long
        get() = (mutableExpiration.value - clock.millis()).coerceAtLeast(0L)

    private fun publish(stored: StoredSession) {
        // RF-06: sin red se muestra la sesión aunque el acceso haya vencido, si aún se puede renovar.
        require(stored.isValidAt(clock.millis()) || stored.canRenewAt(clock.millis())) { "Expired session" }
        val account = stored.account
        val role = requireNotNull(sessionRole(account.role))
        mutableExpiration.value = stored.expiresAtMillis
        mutableState.value =
            SessionUiState(
                loading = false,
                session = ActiveSession(account.accountId, account.name, account.email, role),
            )
    }

    private suspend fun clearSession(
        error: Boolean,
        reason: SessionEndReason? = null,
    ) {
        blocked = true
        mutableExpiration.value = 0
        mutableState.value = SessionUiState(loading = false, error = error, endReason = reason)
        tokenStore.clear()
    }

    @Suppress("TooGenericExceptionCaught")
    private suspend fun protect(action: suspend () -> Unit) {
        try {
            action()
        } catch (cancellation: CancellationException) {
            // No publicar autorización parcial si se cancela la persistencia.
            blocked = true
            mutableExpiration.value = 0
            mutableState.value = SessionUiState(loading = false, error = true)
            throw cancellation
        } catch (ignored: Exception) {
            try {
                clearSession(error = true)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (ignored: Exception) {
                // El bloqueo en memoria sigue activo aunque falle el disco.
                mutableState.value = SessionUiState(loading = false, error = true)
            }
        }
    }
}
