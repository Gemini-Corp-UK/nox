package chat.simplex.common.platform

import androidx.compose.runtime.Composable

actual fun hasLocationPermission(): Boolean = false

@Composable
actual fun rememberLocationPermissionRequest(): ((Boolean) -> Unit) -> Unit = { onResult -> onResult(false) }

actual suspend fun currentLocationFix(): LocationFix? = null
