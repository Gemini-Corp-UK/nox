package chat.simplex.common.platform

import androidx.compose.runtime.Composable

data class LocationFix(val latitude: Double, val longitude: Double)

expect fun hasLocationPermission(): Boolean

@Composable
expect fun rememberLocationPermissionRequest(): ((Boolean) -> Unit) -> Unit

expect suspend fun currentLocationFix(): LocationFix?
