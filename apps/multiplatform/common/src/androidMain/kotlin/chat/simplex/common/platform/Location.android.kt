package chat.simplex.common.platform

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

private val locationPermissions = arrayOf(
  Manifest.permission.ACCESS_FINE_LOCATION,
  Manifest.permission.ACCESS_COARSE_LOCATION,
)

actual fun hasLocationPermission(): Boolean =
  locationPermissions.any {
    ContextCompat.checkSelfPermission(androidAppContext, it) == PackageManager.PERMISSION_GRANTED
  }

@Composable
actual fun rememberLocationPermissionRequest(): ((Boolean) -> Unit) -> Unit {
  val callback = remember { arrayOf<((Boolean) -> Unit)?>(null) }
  val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
    val granted = result.values.any { it }
    callback[0]?.invoke(granted)
    callback[0] = null
  }
  return { onResult ->
    if (hasLocationPermission()) {
      onResult(true)
    } else {
      callback[0] = onResult
      launcher.launch(locationPermissions)
    }
  }
}

actual suspend fun currentLocationFix(): LocationFix? = withContext(Dispatchers.Main) {
  if (!hasLocationPermission()) return@withContext null
  val manager = androidAppContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return@withContext null
  val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
    .filter { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }
  if (providers.isEmpty()) return@withContext null
  val fresh = providers.firstNotNullOfOrNull { provider ->
    withTimeoutOrNull(8_000) { readProvider(manager, provider) }
  }
  val location = fresh ?: (providers + LocationManager.PASSIVE_PROVIDER).mapNotNull { provider -> lastKnown(manager, provider) }
    .filter { System.currentTimeMillis() - it.time <= 5 * 60_000 }
    .minByOrNull { if (it.hasAccuracy()) it.accuracy else Float.MAX_VALUE }
  location?.let { LocationFix(it.latitude, it.longitude) }
}

@SuppressLint("MissingPermission")
private suspend fun readProvider(manager: LocationManager, provider: String): Location? =
  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
    suspendCancellableCoroutine { cont ->
      val signal = CancellationSignal()
      cont.invokeOnCancellation { signal.cancel() }
      try {
        manager.getCurrentLocation(provider, signal, ContextCompat.getMainExecutor(androidAppContext)) { location ->
          if (cont.isActive) cont.resume(location)
        }
      } catch (_: Exception) {
        if (cont.isActive) cont.resume(null)
      }
    }
  } else {
    suspendCancellableCoroutine { cont ->
      val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
          manager.removeUpdates(this)
          if (cont.isActive) cont.resume(location)
        }
        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}
      }
      cont.invokeOnCancellation { manager.removeUpdates(listener) }
      try {
        manager.requestLocationUpdates(provider, 0L, 0f, listener, Looper.getMainLooper())
      } catch (_: Exception) {
        if (cont.isActive) cont.resume(null)
      }
    }
  }

@SuppressLint("MissingPermission")
private fun lastKnown(manager: LocationManager, provider: String): Location? =
  runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
