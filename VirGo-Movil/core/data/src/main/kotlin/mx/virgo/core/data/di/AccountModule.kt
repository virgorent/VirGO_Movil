package mx.virgo.core.data.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import mx.virgo.core.data.repository.AccountRepositoryImpl
import mx.virgo.core.data.repository.ContactRepositoryImpl
import mx.virgo.core.data.repository.SafetyRepositoryImpl
import mx.virgo.core.domain.AccountRepository
import mx.virgo.core.domain.ContactRepository
import mx.virgo.core.domain.SafetyRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AccountModule {
    @Binds
    @Singleton
    abstract fun bindAccountRepository(impl: AccountRepositoryImpl): AccountRepository

    @Binds
    @Singleton
    abstract fun bindContactRepository(impl: ContactRepositoryImpl): ContactRepository

    @Binds
    @Singleton
    abstract fun bindSafetyRepository(impl: SafetyRepositoryImpl): SafetyRepository
}
