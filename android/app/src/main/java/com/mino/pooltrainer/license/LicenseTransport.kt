package com.mino.pooltrainer.license

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

sealed interface ApiResult {
    data class Ok(val data: JSONObject) : ApiResult
    data class Fail(val code: String) : ApiResult
    data object Network : ApiResult
}

interface LicenseTransport {
    suspend fun post(path: String, body: JSONObject): ApiResult
}

/** HTTPS JSON client for /api/v1 (base URL must start with https://). */
class HttpLicenseTransport(private val baseUrl: String) : LicenseTransport {
    override suspend fun post(path: String, body: JSONObject): ApiResult = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(baseUrl.trimEnd('/') + path).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10_000
                readTimeout = 15_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "application/json")
            }
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val status = conn.responseCode
            val stream = if (status in 200..299) conn.inputStream else conn.errorStream
            val json = JSONObject(stream?.bufferedReader()?.use { it.readText() } ?: "{}")
            if (json.optBoolean("ok")) ApiResult.Ok(json.getJSONObject("data"))
            else ApiResult.Fail(json.optJSONObject("error")?.optString("code") ?: "SERVER_ERROR")
        } catch (e: IOException) {
            ApiResult.Network
        } catch (e: JSONException) {
            ApiResult.Fail("SERVER_ERROR")
        } finally {
            conn?.disconnect()
        }
    }
}
