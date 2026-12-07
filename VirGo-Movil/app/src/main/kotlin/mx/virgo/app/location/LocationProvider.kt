package mx.virgo.app.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.os.CancellationSignal
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import mx.virgo.core.domain.AddressLookup
import mx.virgo.core.domain.StartPointStore
import java.util.concurrent.Executor
import javax.inject.Inject
import kotlin.coroutines.resume

/** Coordenadas de la persona; no se guardan en disco ni en registros (`043` RNF-01). */
data class Coordinates(
    val latitude: Double,
    val longitude: Double,
)

/** Ubicación aproximada bajo demanda (`043` ADR-01, ADR-04). */
fun interface LocationProvider {
    /** `null` sin permiso, sin proveedor activo o si no llega a tiempo. */
    suspend fun current(): Coordinates?
}

/** Usa el `LocationManager` del sistema; no depende de Google Play Services. */
class SystemLocationProvider
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) : LocationProvider {
        @SuppressLint("MissingPermission")
        override suspend fun current(): Coordinates? {
            val granted =
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                    PackageManager.PERMISSION_GRANTED
            val manager = context.getSystemService(LocationManager::class.java)
            val provider =
                manager?.takeIf { granted }?.let { system ->
                    PROVIDERS.firstOrNull { name -> runCatching { system.isProviderEnabled(name) }.getOrDefault(false) }
                }
            val location =
                if (manager == null || provider == null) {
                    null
                } else {
                    withTimeoutOrNull(TIMEOUT_MILLIS) { request(manager, provider) } ?: lastKnown(manager)
                }
            return location?.let { Coordinates(it.latitude, it.longitude) }
        }

        @SuppressLint("MissingPermission")
        private suspend fun request(
            manager: LocationManager,
            provider: String,
        ): Location? =
            suspendCancellableCoroutine { continuation ->
                val signal = CancellationSignal()
                continuation.invokeOnCancellation { signal.cancel() }
                val direct = Executor { it.run() }
                LocationManagerCompat.getCurrentLocation(manager, provider, signal, direct) { location ->
                    if (continuation.isActive) continuation.resume(location)
                }
            }

        @SuppressLint("MissingPermission")
        private fun lastKnown(manager: LocationManager): Location? =
            PROVIDERS
                .mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }
                .maxByOrNull { it.time }

        private companion object {
            const val TIMEOUT_MILLIS = 10_000L
            val PROVIDERS =
                listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER, LocationManager.PASSIVE_PROVIDER)
        }
    }

@Module
@InstallIn(SingletonComponent::class)
abstract class LocationModule {
    @Binds
    abstract fun bindLocationProvider(provider: SystemLocationProvider): LocationProvider

    @Binds
    abstract fun bindAddressLookup(lookup: SystemAddressLookup): AddressLookup

    @Binds
    abstract fun bindStartPointStore(store: DeviceStartPointStore): StartPointStore
}
