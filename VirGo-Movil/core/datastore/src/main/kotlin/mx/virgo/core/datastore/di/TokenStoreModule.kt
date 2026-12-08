package mx.virgo.core.datastore.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import mx.virgo.core.common.AuthTokenProvider
import mx.virgo.core.datastore.PushDeviceStore
import mx.virgo.core.datastore.PushDeviceStoreImpl
import mx.virgo.core.datastore.TokenStore
import mx.virgo.core.datastore.TokenStoreImpl
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class TokenStoreModule {
    @Binds
    @Singleton
    abstract fun bindTokenStore(impl: TokenStoreImpl): TokenStore

    @Binds
    @Singleton
    abstract fun bindPushDeviceStore(impl: PushDeviceStoreImpl): PushDeviceStore

    @Binds
    @Singleton
    abstract fun bindAuthTokenProvider(impl: TokenStore): AuthTokenProvider
}
