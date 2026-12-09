package mx.virgo.core.network.di

import dagger.Lazy
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import mx.virgo.core.common.AuthTokenProvider
import mx.virgo.core.common.SessionRenewer
import mx.virgo.core.network.BuildConfig
import mx.virgo.core.network.api.AuthApi
import mx.virgo.core.network.api.ContactApi
import mx.virgo.core.network.api.DevicesApi
import mx.virgo.core.network.api.FavoritesApi
import mx.virgo.core.network.api.HealthApi
import mx.virgo.core.network.api.ImageUploader
import mx.virgo.core.network.api.NoticesApi
import mx.virgo.core.network.api.ProvidersApi
import mx.virgo.core.network.api.RefreshApi
import mx.virgo.core.network.api.SafetyApi
import mx.virgo.core.network.api.UploadsApi
import mx.virgo.core.network.api.UsersApi
import mx.virgo.core.network.api.VenuesApi
import mx.virgo.core.network.createAuthApi
import mx.virgo.core.network.createContactApi
import mx.virgo.core.network.createDevicesApi
import mx.virgo.core.network.createFavoritesApi
import mx.virgo.core.network.createHealthApi
import mx.virgo.core.network.createNoticesApi
import mx.virgo.core.network.createOkHttpClient
import mx.virgo.core.network.createProvidersApi
import mx.virgo.core.network.createRefreshApi
import mx.virgo.core.network.createSafetyApi
import mx.virgo.core.network.createUploadsApi
import mx.virgo.core.network.createUsersApi
import mx.virgo.core.network.createVenuesApi
import okhttp3.OkHttpClient
import javax.inject.Singleton

// Un proveedor por API del contrato; separarlos solo movería la lista.
@Suppress("TooManyFunctions")
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides
    @Singleton
    fun provideOkHttpClient(
        authTokenProvider: AuthTokenProvider,
        // `058`: perezoso para romper el ciclo cliente HTTP → renovación → cliente HTTP.
        renewer: Lazy<SessionRenewer>,
    ): OkHttpClient =
        createOkHttpClient(
            authTokenProvider = authTokenProvider,
            isDebug = BuildConfig.IS_DEBUGGABLE,
            renewer = { renewer.get() },
        )

    @Provides
    @Singleton
    fun provideRefreshApi(): RefreshApi = createRefreshApi(BuildConfig.API_BASE_URL, BuildConfig.IS_DEBUGGABLE)

    @Provides
    @Singleton
    fun provideAuthApi(client: OkHttpClient): AuthApi = createAuthApi(BuildConfig.API_BASE_URL, client)

    @Provides
    @Singleton
    fun provideVenuesApi(client: OkHttpClient): VenuesApi = createVenuesApi(BuildConfig.API_BASE_URL, client)

    @Provides
    @Singleton
    fun provideHealthApi(client: OkHttpClient): HealthApi = createHealthApi(BuildConfig.API_BASE_URL, client)

    @Provides
    @Singleton
    fun provideFavoritesApi(client: OkHttpClient): FavoritesApi = createFavoritesApi(BuildConfig.API_BASE_URL, client)

    @Provides
    @Singleton
    fun provideContactApi(client: OkHttpClient): ContactApi = createContactApi(BuildConfig.API_BASE_URL, client)

    @Provides
    @Singleton
    fun provideUploadsApi(client: OkHttpClient): UploadsApi = createUploadsApi(BuildConfig.API_BASE_URL, client)

    @Provides
    @Singleton
    fun provideImageUploader(api: UploadsApi): ImageUploader = ImageUploader(api)

    @Provides
    @Singleton
    fun provideDevicesApi(client: OkHttpClient): DevicesApi = createDevicesApi(BuildConfig.API_BASE_URL, client)

    @Provides
    @Singleton
    fun provideNoticesApi(client: OkHttpClient): NoticesApi = createNoticesApi(BuildConfig.API_BASE_URL, client)

    @Provides
    @Singleton
    fun provideProvidersApi(client: OkHttpClient): ProvidersApi = createProvidersApi(BuildConfig.API_BASE_URL, client)

    @Provides
    @Singleton
    fun provideUsersApi(client: OkHttpClient): UsersApi = createUsersApi(BuildConfig.API_BASE_URL, client)

    @Provides
    @Singleton
    fun provideSafetyApi(client: OkHttpClient): SafetyApi = createSafetyApi(BuildConfig.API_BASE_URL, client)
}
