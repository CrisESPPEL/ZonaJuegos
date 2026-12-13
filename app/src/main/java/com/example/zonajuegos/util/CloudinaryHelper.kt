package com.example.zonajuegos.util

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

/**
 * Utilidad encargada de gestionar la subida asíncrona de imágenes a Cloudinary (Requisito R7)
 * utilizando peticiones HTTP Multipart seguras con un Preset Unsigned.
 */
object CloudinaryHelper {

    private const val CLOUD_NAME = "xzovsbub"

    private const val UPLOAD_PRESET = "app_preset_photos"

    /**
     * Sube un archivo de imagen apuntado por [uri] a Cloudinary y retorna la URL segura HTTPS.
     */
    suspend fun subirImagen(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val archivo = uriAFile(context, uri) ?: return@withContext null
            val client = OkHttpClient()

            val requestBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("file", archivo.name, archivo.asRequestBody("image/*".toMediaTypeOrNull()))
                .addFormDataPart("upload_preset", UPLOAD_PRESET)
                .build()

            val request = Request.Builder()
                .url("https://api.cloudinary.com/v1_1/$CLOUD_NAME/image/upload")
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val jsonData = response.body?.string() ?: return@withContext null
                val jsonObject = JSONObject(jsonData)
                return@withContext jsonObject.optString("secure_url", null)
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Convierte un [Uri] de contenido en un archivo temporal local apto para envío HTTP.
     */
    private fun uriAFile(context: Context, uri: Uri): File? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val archivoTemporal = File.createTempFile("upload_", ".jpg", context.cacheDir)
            val outputStream = FileOutputStream(archivoTemporal)
            inputStream.copyTo(outputStream)
            inputStream.close()
            outputStream.close()
            archivoTemporal
        } catch (_: Exception) {
            null
        }
    }
}
