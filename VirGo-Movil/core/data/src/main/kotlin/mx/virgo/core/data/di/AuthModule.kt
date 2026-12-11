package mx.virgo.core.data.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import mx.virgo.core.data.repository.AuthRepositoryImpl
import mx.virgo.core.data.repository.MfaSettingsRepositoryImpl
import mx.virgo.core.data.repository.SessionRefreshRepositoryImpl
import mx.virgo.core.domain.AuthRepository
import mx.virgo.core.domain.MfaSettingsRepository
import mx.virgo.core.domain.SessionRefreshRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AuthModule {
    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    @Singleton
    abstract fun bindSessionRefreshRepository(impl: SessionRefreshRepositoryImpl): SessionRefreshRepository

    @Binds
    @Singleton
    abstract fun bindMfaSettingsRepository(impl: MfaSettingsRepositoryImpl): MfaSettingsRepository
}
