package chat.simplex.common.views.remote

import java.net.HttpURLConnection
import java.net.URL

actual suspend fun postNoxWebJson(origin: String, path: String, body: String): String? {
  return try {
    val connection = (URL(origin.trimEnd('/') + path).openConnection() as HttpURLConnection).apply {
      requestMethod = "POST"
      connectTimeout = 5000
      readTimeout = 5000
      doOutput = true
      setRequestProperty("Content-Type", "application/json")
      setRequestProperty("Accept", "application/json")
    }
    connection.outputStream.use { it.write(body.toByteArray()) }
    val stream = if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream
    val text = stream?.bufferedReader()?.use { it.readText() }
    if (connection.responseCode in 200..299) text else null
  } catch (_: Exception) {
    null
  }
}
