package mx.virgo.app.push

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import mx.virgo.app.BuildConfig
import mx.virgo.core.datastore.PushDeviceStore
import mx.virgo.core.domain.DevicesRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class PushModule {
    @Binds
    abstract fun bindTokenSource(impl: FirebasePushTokenSource): PushTokenSource

    companion object {
        @Provides
        @Singleton
        fun provideRegistry(
            tokens: PushTokenSource,
            devices: DevicesRepository,
            store: PushDeviceStore,
        ): PushDeviceRegistry = PushDeviceRegistrar(tokens, devices, store, BuildConfig.VERSION_NAME)
    }
}
