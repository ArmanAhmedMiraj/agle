package com.agle.app.ai

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import java.nio.FloatBuffer
import kotlin.math.max

/**
 * Image Shield: checks one picture on the phone and says whether it seems to show exposed body parts.
 * It uses the NudeNet 320n detector (third-party, AGPL-3.0, see THIRD_PARTY_NOTICES.md).
 * The picture never leaves the phone and is never saved.
 * The model finds body parts. It cannot know whether the woman asked for the picture,
 * so Agle always asks her. It can also be wrong in both directions.
 */
object ImageShield {

    private const val SIZE = 320

    // Detector classes that mean "exposed": buttocks, female breast, female genitalia, anus, male genitalia.
    private val EXPOSED = intArrayOf(2, 3, 4, 6, 14)

    private val lock = Any()
    private var env: OrtEnvironment? = null
    private var session: OrtSession? = null

    private fun session(context: Context): OrtSession = synchronized(lock) {
        val existing = session
        if (existing != null) {
            existing
        } else {
            val e = OrtEnvironment.getEnvironment()
            val bytes = context.applicationContext.assets.open("nudenet_320n.onnx").use { it.readBytes() }
            val s = e.createSession(bytes, OrtSession.SessionOptions())
            env = e
            session = s
            s
        }
    }

    /** Highest "exposed body part" confidence found in the picture, from 0 to 1. */
    fun explicitScore(context: Context, source: Bitmap): Float {
        val s = session(context)
        val e = env!!

        // Some bitmaps are GPU-only and cannot be drawn on a normal canvas.
        val src = if (source.config == Bitmap.Config.HARDWARE) source.copy(Bitmap.Config.ARGB_8888, false) else source

        // Same preparation as the model's own tool: pad to a square with black, shrink to 320 x 320.
        val side = max(src.width, src.height)
        val square = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(square)
        canvas.drawColor(Color.BLACK)
        canvas.drawBitmap(src, 0f, 0f, null)
        val scaled = Bitmap.createScaledBitmap(square, SIZE, SIZE, true)

        val pixels = IntArray(SIZE * SIZE)
        scaled.getPixels(pixels, 0, SIZE, 0, 0, SIZE, SIZE)
        val plane = SIZE * SIZE
        val data = FloatArray(3 * plane)
        for (i in 0 until plane) {
            val p = pixels[i]
            data[i] = ((p shr 16) and 0xFF) / 255f
            data[plane + i] = ((p shr 8) and 0xFF) / 255f
            data[2 * plane + i] = (p and 0xFF) / 255f
        }

        val best = OnnxTensor.createTensor(e, FloatBuffer.wrap(data), longArrayOf(1, 3, SIZE.toLong(), SIZE.toLong())).use { input ->
            val name = s.inputNames.first()
            s.run(mapOf(name to input)).use { result ->
                @Suppress("UNCHECKED_CAST")
                val out = result.get(0).value as Array<Array<FloatArray>>
                // out[0] has 22 rows: 4 box values, then 18 class scores, each with 2100 candidate boxes.
                var highest = 0f
                for (c in EXPOSED) {
                    for (v in out[0][4 + c]) if (v > highest) highest = v
                }
                highest
            }
        }
        return best
    }

    /** Thresholds were chosen on purpose to be cautious about false alarms (see README). */
    fun severity(score: Float): Severity = when {
        score >= 0.60f -> Severity.HIGH
        score >= 0.45f -> Severity.MEDIUM
        else -> Severity.NONE
    }

    fun reason(score: Float): String =
        "ছবিতে শরীরের প্রকাশিত অংশের চিহ্ন পাওয়া গেছে (স্কোর ${(score * 100).toInt()}%)। আপনি নিজে চেয়ে থাকলে উপেক্ষা করতে পারেন।"

    /** Loads a picture from the gallery or from another app, made smaller and turned upright. */
    fun loadBitmap(context: Context, uri: Uri): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > 1280) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) } ?: return null

        val orientation = try {
            resolver.openInputStream(uri)?.use {
                ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (e: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees == 0f) return decoded
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
    }

    /** A tiny copy of the picture. When it is stretched on screen it looks blurred, so nothing explicit is shown. */
    fun blurredPreview(source: Bitmap): Bitmap {
        val w = max(1, source.width / 48)
        val h = max(1, source.height / 48)
        return Bitmap.createScaledBitmap(source, w, h, true)
    }
}
