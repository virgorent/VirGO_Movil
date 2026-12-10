// Una fábrica por API del backend; crecen juntas.
@file:Suppress("TooManyFunctions")

package mx.virgo.core.network

import kotlinx.serialization.json.Json
import mx.virgo.core.common.AuthTokenProvider
import mx.virgo.core.common.SessionRenewer
import mx.virgo.core.network.api.AuthApi
import mx.virgo.core.network.api.ContactApi
import mx.virgo.core.network.api.DevicesApi
import mx.virgo.core.network.api.FavoritesApi
import mx.virgo.core.network.api.HealthApi
import mx.virgo.core.network.api.NoticesApi
import mx.virgo.core.network.api.ProvidersApi
import mx.virgo.core.network.api.RefreshApi
import mx.virgo.core.network.api.SafetyApi
import mx.virgo.core.network.api.UploadsApi
import mx.virgo.core.network.api.UsersApi
import mx.virgo.core.network.api.VenuesApi
import mx.virgo.core.network.interceptor.AuthInterceptor
import mx.virgo.core.network.interceptor.CorrelationIdInterceptor
import mx.virgo.core.network.interceptor.SessionAuthenticator
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

private const val CONNECT_TIMEOUT_SECONDS = 10L
private const val READ_TIMEOUT_SECONDS = 20L
private const val JSON_MEDIA_TYPE = "application/json"

fun createAuthApi(
    baseUrl: String,
    client: OkHttpClient = defaultOkHttpClient(),
): AuthApi = createRetrofit(baseUrl, client).create(AuthApi::class.java)

fun createVenuesApi(
    baseUrl: String,
    client: OkHttpClient = defaultOkHttpClient(),
): VenuesApi = createRetrofit(baseUrl, client).create(VenuesApi::class.java)

fun createHealthApi(
    baseUrl: String,
    client: OkHttpClient = defaultOkHttpClient(),
): HealthApi = createRetrofit(baseUrl, client).create(HealthApi::class.java)

fun createFavoritesApi(
    baseUrl: String,
    client: OkHttpClient = defaultOkHttpClient(),
): FavoritesApi = createRetrofit(baseUrl, client).create(FavoritesApi::class.java)

fun createProvidersApi(
    baseUrl: String,
    client: OkHttpClient = defaultOkHttpClient(),
): ProvidersApi = createRetrofit(baseUrl, client).create(ProvidersApi::class.java)

fun createContactApi(
    baseUrl: String,
    client: OkHttpClient = defaultOkHttpClient(),
): ContactApi = createRetrofit(baseUrl, client).create(ContactApi::class.java)

fun createUploadsApi(
    baseUrl: String,
    client: OkHttpClient = defaultOkHttpClient(),
): UploadsApi = createRetrofit(baseUrl, client).create(UploadsApi::class.java)

fun createDevicesApi(
    baseUrl: String,
    client: OkHttpClient = defaultOkHttpClient(),
): DevicesApi = createRetrofit(baseUrl, client).create(DevicesApi::class.java)

fun createNoticesApi(
    baseUrl: String,
    client: OkHttpClient = defaultOkHttpClient(),
): NoticesApi = createRetrofit(baseUrl, client).create(NoticesApi::class.java)

fun createUsersApi(
    baseUrl: String,
    client: OkHttpClient = defaultOkHttpClient(),
): UsersApi = createRetrofit(baseUrl, client).create(UsersApi::class.java)

fun createSafetyApi(
    baseUrl: String,
    client: OkHttpClient = defaultOkHttpClient(),
): SafetyApi = createRetrofit(baseUrl, client).create(SafetyApi::class.java)

/**
 * `058`: renovación con su propio cliente (y su propio `Dispatcher`): sin token de acceso y sin
 * `Authenticator`, así no compite por cupo con las peticiones que esperan la renovación.
 */
fun createRefreshApi(
    baseUrl: String,
    isDebug: Boolean,
): RefreshApi {
    val client =
        defaultOkHttpClient()
            .newBuilder()
            .addInterceptor(CorrelationIdInterceptor())
            .apply {
                if (isDebug) addInterceptor(HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BASIC))
            }.build()
    return createRetrofit(baseUrl, client).create(RefreshApi::class.java)
}

fun defaultOkHttpClient(): OkHttpClient =
    OkHttpClient
        .Builder()
        .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .build()

fun createOkHttpClient(
    authTokenProvider: AuthTokenProvider,
    isDebug: Boolean,
    renewer: (() -> SessionRenewer)? = null,
): OkHttpClient =
    defaultOkHttpClient()
        .newBuilder()
        .addInterceptor(CorrelationIdInterceptor())
        .addInterceptor(AuthInterceptor(authTokenProvider))
        .apply {
            renewer?.let { authenticator(SessionAuthenticator(it)) }
            if (isDebug) {
                addInterceptor(HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BASIC))
            }
        }.build()

internal fun createRetrofit(
    baseUrl: String,
    client: OkHttpClient,
): Retrofit {
    val json = Json { ignoreUnknownKeys = true }
    return Retrofit
        .Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(json.asConverterFactory(JSON_MEDIA_TYPE.toMediaType()))
        .build()
}
