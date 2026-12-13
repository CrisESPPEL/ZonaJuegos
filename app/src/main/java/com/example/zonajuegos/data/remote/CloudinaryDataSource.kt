package com.example.zonajuegos.data.remote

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
import java.io.IOException
import android.content.ContentResolver
import android.webkit.MimeTypeMap

class CloudinaryDataSource(context: Context) {

    private val appContext = context.applicationContext

    companion object {
        private const val CLOUD_NAME = "xzovsbub"
        private const val UPLOAD_PRESET = "app_preset_photos"
    }

    suspend fun subirImagen(uri: Uri): String =
        withContext(Dispatchers.IO) {

            val archivo = uriAFile(uri)
                ?: throw IOException("No se pudo leer la imagen seleccionada.")

            try {
                val requestBody = MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart(
                        "file",
                        archivo.name,
                        archivo.asRequestBody(
                            "image/*".toMediaTypeOrNull()
                        )
                    )
                    .addFormDataPart(
                        "upload_preset",
                        UPLOAD_PRESET
                    )
                    .build()

                val request = Request.Builder()
                    .url(
                        "https://api.cloudinary.com/v1_1/$CLOUD_NAME/image/upload"
                    )
                    .post(requestBody)
                    .build()

                OkHttpClient().newCall(request).execute().use { response ->

                    if (!response.isSuccessful) {
                        throw IOException(
                            "Cloudinary respondió con HTTP ${response.code}."
                        )
                    }

                    val contenido = response.body?.string()
                        ?: throw IOException(
                            "Cloudinary devolvió una respuesta vacía."
                        )

                    val url = JSONObject(contenido)
                        .optString("secure_url")

                    if (url.isBlank()) {
                        throw IOException(
                            "Cloudinary no devolvió la URL de la imagen."
                        )
                    }

                    url
                }
            } finally {
                // El archivo temporal no debe quedarse acumulado en caché.
                archivo.delete()
            }
        }

    private fun uriAFile(uri: Uri): File? {
        return try {
            val input = appContext.contentResolver
                .openInputStream(uri) ?: return null

            val archivo = File.createTempFile(
                "zonajuegos_upload_",
                ".jpg",
                appContext.cacheDir
            )

            input.use { entrada ->
                FileOutputStream(archivo).use { salida ->
                    entrada.copyTo(salida)
                }
            }

            archivo
        } catch (_: Exception) {
            null
        }
    }
}