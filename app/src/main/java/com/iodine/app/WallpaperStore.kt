package com.iodine.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.net.Uri
import android.view.WindowManager
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

object WallpaperStore {
    private const val FILE_NAME = "iodine_wallpaper.jpg"

    fun hasCustomWallpaper(context: Context): Boolean {
        return File(context.filesDir, FILE_NAME).exists()
    }

    fun saveWallpaperFromUri(context: Context, uri: Uri): Boolean {
        return try {
            val wm = context.getSystemService(WindowManager::class.java)
            val bounds = wm.maximumWindowMetrics.bounds
            val targetW = bounds.width().coerceAtLeast(720)
            val targetH = bounds.height().coerceAtLeast(1280)

            val source = ImageDecoder.createSource(context.contentResolver, uri)
            val decoded = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val srcW = info.size.width
                val srcH = info.size.height
                if (srcW > targetW * 2 || srcH > targetH * 2) {
                    val scaleDown = max(targetW.toFloat() / srcW, targetH.toFloat() / srcH)
                    decoder.setTargetSize(
                        (srcW * scaleDown).toInt().coerceAtLeast(1),
                        (srcH * scaleDown).toInt().coerceAtLeast(1)
                    )
                }
            }

            val cropped = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(cropped)
            val scale = max(
                targetW.toFloat() / decoded.width,
                targetH.toFloat() / decoded.height
            )
            val dx = (targetW - decoded.width * scale) * 0.5f
            val dy = (targetH - decoded.height * scale) * 0.5f
            val matrix = Matrix().apply {
                setScale(scale, scale)
                postTranslate(dx, dy)
            }
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(decoded, matrix, paint)
            decoded.recycle()

            val outFile = File(context.filesDir, FILE_NAME)
            FileOutputStream(outFile).use { stream ->
                cropped.compress(Bitmap.CompressFormat.JPEG, 95, stream)
            }
            cropped.recycle()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun loadGpuBitmap(context: Context): Bitmap {
        val file = File(context.filesDir, FILE_NAME)
        if (file.exists()) {
            try {
                val source = ImageDecoder.createSource(file)
                return ImageDecoder.decodeBitmap(source)
            } catch (_: Exception) {
                // Fall back to default gradient if file is unreadable
            }
        }
        return createFallbackBitmap(context)
    }

    private fun createFallbackBitmap(context: Context): Bitmap {
        val wm = context.getSystemService(WindowManager::class.java)
        val bounds = wm.maximumWindowMetrics.bounds
        val w = bounds.width().coerceAtLeast(720)
        val h = bounds.height().coerceAtLeast(1280)

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val bgPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(
                    Color.rgb(18, 12, 42),
                    Color.rgb(42, 20, 82),
                    Color.rgb(14, 48, 72)
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        val glowPaint = Paint().apply {
            shader = RadialGradient(
                w * 0.5f, h * 0.72f, w * 0.65f,
                intArrayOf(Color.argb(140, 120, 95, 255), Color.TRANSPARENT),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), glowPaint)
        return bmp
    }
}