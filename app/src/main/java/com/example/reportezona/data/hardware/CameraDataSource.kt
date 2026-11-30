package com.example.reportezona.data.hardware

import android.content.Context
import android.net.Uri
import com.example.reportezona.util.ImageUtils
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CameraDataSource @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    fun createTempUri(): Uri = ImageUtils.createTempImageUri(context)

    suspend fun processAndSaveImage(sourceUri: Uri): String? {
        return ImageUtils.processAndSaveImage(context, sourceUri)
    }
}
