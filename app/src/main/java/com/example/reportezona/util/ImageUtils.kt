package com.example.reportezona.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ImageUtils {

    /**
     * Crea un archivo temporal y devuelve su content URI usando FileProvider para capturar foto con la Cámara.
     */
    fun createTempImageUri(context: Context): Uri {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val storageDir = File(context.cacheDir, "images")
        if (!storageDir.exists()) {
            storageDir.mkdirs()
        }
        val imageFile = File.createTempFile("JPEG_${timeStamp}_", ".jpg", storageDir)
        val authority = "${context.packageName}.fileprovider"
        return FileProvider.getUriForFile(context, authority, imageFile)
    }

    /**
     * Procesa, redimensiona (máximo 1024px) y comprime la imagen original guardándola en el almacenamiento interno de la app.
     * Se ejecuta en Dispatchers.IO para no bloquear la interfaz de usuario.
     */
    suspend fun processAndSaveImage(context: Context, sourceUri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val contentResolver = context.contentResolver
            contentResolver.openInputStream(sourceUri)?.use { inputStream ->
                // Decodificar dimensiones sin cargar toda la imagen en memoria
                val options = BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }
                BitmapFactory.decodeStream(inputStream, null, options)
                
                val reqWidth = 1024
                val reqHeight = 1024
                options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight)
                options.inJustDecodeBounds = false

                // Reabrir stream para decodificar la imagen escalada
                contentResolver.openInputStream(sourceUri)?.use { scaledInputStream ->
                    val sampledBitmap = BitmapFactory.decodeStream(scaledInputStream, null, options)
                        ?: return@withContext null

                    // Corregir la orientación de la foto leída de los metadatos EXIF si aplica
                    val rotatedBitmap = rotateBitmapIfNeeded(context, sourceUri, sampledBitmap)

                    // Guardar en el directorio de fotos de la aplicación
                    val imagesDir = File(context.filesDir, "images")
                    if (!imagesDir.exists()) {
                        imagesDir.mkdirs()
                    }

                    val fileName = "incident_${System.currentTimeMillis()}.jpg"
                    val outputFile = File(imagesDir, fileName)

                    FileOutputStream(outputFile).use { out ->
                        rotatedBitmap.compress(Bitmap.CompressFormat.JPEG, 80, out)
                    }

                    if (rotatedBitmap != sampledBitmap) {
                        sampledBitmap.recycle()
                    }

                    return@withContext outputFile.absolutePath
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return@withContext null
    }

    private fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
        val (height: Int, width: Int) = options.outHeight to options.outWidth
        var inSampleSize = 1

        if (height > reqHeight || width > reqWidth) {
            val halfHeight: Int = height / 2
            val halfWidth: Int = width / 2

            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    private fun rotateBitmapIfNeeded(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
        return try {
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                val exif = ExifInterface(inputStream)
                val orientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )

                val degrees = when (orientation) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }

                if (degrees != 0f) {
                    val matrix = Matrix().apply { postRotate(degrees) }
                    Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                } else {
                    bitmap
                }
            } ?: bitmap
        } catch (e: Exception) {
            bitmap
        }
    }
}
