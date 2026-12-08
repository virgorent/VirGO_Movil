package mx.virgo.app.device

import android.Manifest
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.PermissionInfo
import android.net.Uri
import android.security.NetworkSecurityPolicy
import androidx.test.ext.junit.runners.AndroidJUnit4
import mx.virgo.core.network.BuildConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Grupo Seguridad (spec 039): configuración del paquete tal como quedó instalado en el celular. */
@RunWith(AndroidJUnit4::class)
class SecurityDeviceTest {
    private val packageManager: PackageManager = targetContext.packageManager
    private val packageName: String = targetContext.packageName

    @Test
    fun appRequestsInternetAndOnlyApprovedDangerousPermissions() {
        val requested =
            packageManager
                .getPackageInfo(packageName, PackageManager.GET_PERMISSIONS)
                .requestedPermissions
                .orEmpty()
                .toList()

        assertTrue("La app debe pedir INTERNET", Manifest.permission.INTERNET in requested)
        // 043/048: solo ubicación aproximada, pedida al usarla; nunca la precisa.
        val dangerous = requested.filter(::isDangerous) - ALLOWED_DANGEROUS
        assertEquals("Permisos peligrosos no esperados: $dangerous", emptyList<String>(), dangerous)
        assertFalse("No debe pedir ubicación precisa", Manifest.permission.ACCESS_FINE_LOCATION in requested)
    }

    @Test
    fun backupIsDisabled() {
        val flags = targetContext.applicationInfo.flags
        assertEquals("allowBackup debe estar apagado", 0, flags and ApplicationInfo.FLAG_ALLOW_BACKUP)
    }

    @Test
    fun cleartextTrafficIsBlocked() {
        val policy = NetworkSecurityPolicy.getInstance()
        assertFalse("El tráfico HTTP sin cifrar debe estar bloqueado", policy.isCleartextTrafficPermitted)
        assertFalse(policy.isCleartextTrafficPermitted("example.com"))
    }

    @Test
    fun apiBaseUrlUsesHttps() {
        val url = Uri.parse(BuildConfig.API_BASE_URL)
        // Solo el emulador puede apuntar a la API local por HTTP (10.0.2.2).
        if (url.host != EMULATOR_HOST) {
            assertEquals("La API debe usar HTTPS", "https", url.scheme)
        }
    }

    private fun isDangerous(permission: String): Boolean =
        runCatching {
            val info = packageManager.getPermissionInfo(permission, 0)
            info.protection == PermissionInfo.PROTECTION_DANGEROUS
        }.getOrDefault(false)

    private companion object {
        const val EMULATOR_HOST = "10.0.2.2"

        // 043/048: ubicación aproximada; 055: notificaciones push (Android 13+).
        val ALLOWED_DANGEROUS =
            setOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.POST_NOTIFICATIONS)
    }
}
