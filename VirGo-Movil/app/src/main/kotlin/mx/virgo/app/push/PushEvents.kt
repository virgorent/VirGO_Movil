package mx.virgo.app.push

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * `059` RF-07 y RF-08: avisa a las pantallas abiertas que hay novedades (llegó un push con la app abierta o
 * la app volvió a primer plano) para que recarguen. No lleva el contenido del aviso.
 */
@Singleton
class PushEvents
    @Inject
    constructor() {
        private val flow =
            MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
        val events: SharedFlow<Unit> = flow.asSharedFlow()

        fun emit() {
            flow.tryEmit(Unit)
        }
    }
