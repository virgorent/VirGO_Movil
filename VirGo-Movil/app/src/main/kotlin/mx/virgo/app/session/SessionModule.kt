package mx.virgo.app.session

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import mx.virgo.core.common.SessionRenewer

/** `058`: el `Authenticator` de OkHttp renueva a través de la sesión compartida. */
@Module
@InstallIn(SingletonComponent::class)
abstract class SessionModule {
    @Binds
    abstract fun bindSessionRenewer(impl: SessionRepository): SessionRenewer
}
