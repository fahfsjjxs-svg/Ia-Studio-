package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class TripoTaskSnapshot(
    val taskId: String,
    val status: String,
    val progress: Int,
    val modelUrl: String?,
    val pbrModelUrl: String?,
    val baseModelUrl: String?,
    val renderedImageUrl: String?
) {
    val bestGlbPreviewUrl: String?
        get() = listOfNotNull(pbrModelUrl, modelUrl, baseModelUrl)
            .firstOrNull { it.isNotBlank() }

    val bestDownloadUrl: String?
        get() = listOfNotNull(modelUrl, pbrModelUrl, baseModelUrl)
            .firstOrNull { it.isNotBlank() }
}

class Tripo3dClient {
    companion object {
        private const val BASE_URL = "https://api.tripo3d.ai/v2/openapi"
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun uploadImage(
        apiKey: String,
        imageBytes: ByteArray,
        fileName: String,
        mimeType: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Cole sua Tripo3D API Key antes de continuar."))
        }
        try {
            val mediaType = mimeType.toMediaType()
            val fileBody = imageBytes.toRequestBody(mediaType)
            val multipart = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("file", fileName, fileBody)
                .build()

            val request = Request.Builder()
                .url("$BASE_URL/upload")
                .header("Authorization", "Bearer $cleanKey")
                .post(multipart)
                .build()

            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IOException(parseApiError(raw, response.code, "Falha no upload da imagem"))
                    )
                }
                val json = JSONObject(raw)
                val code = json.optInt("code", -1)
                if (code != 0) {
                    return@withContext Result.failure(
                        IOException(json.optString("message", "Erro Tripo3D ($code) no upload."))
                    )
                }
                val data = json.optJSONObject("data")
                val token = data?.optString("image_token").orEmpty()
                    .ifBlank { data?.optString("file_token").orEmpty() }
                if (token.isBlank()) {
                    return@withContext Result.failure(IOException("Tripo3D não retornou image_token."))
                }
                Result.success(token)
            }
        } catch (e: Exception) {
            Result.failure(IOException("Erro de rede no upload: ${e.localizedMessage ?: e.javaClass.simpleName}", e))
        }
    }

    suspend fun createImageToModelTask(
        apiKey: String,
        imageToken: String,
        imageExt: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val bodyJson = JSONObject().apply {
            put("type", "image_to_model")
            put("file", JSONObject().apply {
                put("type", imageExt)
                put("file_token", imageToken)
            })
        }
        createTask(apiKey, bodyJson)
    }

    suspend fun createAnimateRigTask(
        apiKey: String,
        originalModelTaskId: String,
        outFormat: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val bodyJson = JSONObject().apply {
            put("type", "animate_rig")
            put("original_model_task_id", originalModelTaskId)
            put("out_format", outFormat.lowercase())
        }
        createTask(apiKey, bodyJson)
    }

    private fun createTask(apiKey: String, payload: JSONObject): Result<String> {
        return try {
            val request = Request.Builder()
                .url("$BASE_URL/task")
                .header("Authorization", "Bearer ${apiKey.trim()}")
                .header("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return Result.failure(
                        IOException(parseApiError(raw, response.code, "Falha ao criar task"))
                    )
                }
                val json = JSONObject(raw)
                val code = json.optInt("code", -1)
                if (code != 0) {
                    return Result.failure(
                        IOException(json.optString("message", "Erro Tripo3D ($code) ao criar task."))
                    )
                }
                val taskId = json.optJSONObject("data")?.optString("task_id").orEmpty()
                if (taskId.isBlank()) {
                    return Result.failure(IOException("Tripo3D não retornou task_id."))
                }
                Result.success(taskId)
            }
        } catch (e: Exception) {
            Result.failure(IOException("Erro ao criar task na Tripo3D: ${e.localizedMessage ?: e.javaClass.simpleName}", e))
        }
    }

    suspend fun getTaskStatus(apiKey: String, taskId: String): Result<TripoTaskSnapshot> =
        withContext(Dispatchers.IO) {
            try {
                val request = Request.Builder()
                    .url("$BASE_URL/task/$taskId")
                    .header("Authorization", "Bearer ${apiKey.trim()}")
                    .get()
                    .build()

                client.newCall(request).execute().use { response ->
                    val raw = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(
                            IOException(parseApiError(raw, response.code, "Falha ao consultar progresso"))
                        )
                    }
                    val json = JSONObject(raw)
                    val code = json.optInt("code", -1)
                    if (code != 0) {
                        return@withContext Result.failure(
                            IOException(json.optString("message", "Erro Tripo3D ($code) ao consultar task."))
                        )
                    }
                    val data = json.optJSONObject("data") ?: JSONObject()
                    val output = data.optJSONObject("output") ?: JSONObject()
                    Result.success(
                        TripoTaskSnapshot(
                            taskId = data.optString("task_id", taskId),
                            status = data.optString("status", "unknown").lowercase(),
                            progress = data.optInt("progress", 0).coerceIn(0, 100),
                            modelUrl = output.optString("model").takeIf { it.isNotBlank() && it != "null" },
                            pbrModelUrl = output.optString("pbr_model").takeIf { it.isNotBlank() && it != "null" },
                            baseModelUrl = output.optString("base_model").takeIf { it.isNotBlank() && it != "null" },
                            renderedImageUrl = output.optString("rendered_image").takeIf { it.isNotBlank() && it != "null" }
                        )
                    )
                }
            } catch (e: Exception) {
                Result.failure(
                    IOException("Erro ao consultar status ($taskId): ${e.localizedMessage ?: e.javaClass.simpleName}", e)
                )
            }
        }

    suspend fun downloadBytes(url: String): Result<ByteArray> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder().url(url).get().build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(IOException("HTTP ${response.code} ao baixar arquivo 3D."))
                }
                val bytes = response.body?.bytes()
                    ?: return@withContext Result.failure(IOException("Arquivo vazio retornado pelo servidor."))
                Result.success(bytes)
            }
        } catch (e: Exception) {
            Result.failure(IOException("Falha ao baixar modelo: ${e.localizedMessage ?: e.javaClass.simpleName}", e))
        }
    }

    private fun parseApiError(rawBody: String, httpCode: Int, fallback: String): String {
        val msg = runCatching {
            val obj = JSONObject(rawBody)
            obj.optString("message").ifBlank { obj.optString("detail") }
        }.getOrNull().orEmpty()
        return if (msg.isNotBlank()) "HTTP $httpCode: $msg" else "HTTP $httpCode: $fallback"
    }
}
