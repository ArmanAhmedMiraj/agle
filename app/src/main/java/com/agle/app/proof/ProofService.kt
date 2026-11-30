package com.agle.app.proof

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.DisplayMetrics
import android.view.WindowManager
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Captures proof of what is on screen: timestamped screenshots and screen recordings.
 * Android asks the user for permission every session, and a notification stays visible the whole time.
 * One session = one permission. Recording and screenshots are started with the notification buttons.
 */
class ProofService : Service() {

    companion object {
        const val ACTION_START = "agle.proof.START"
        const val ACTION_SHOT = "agle.proof.SHOT"
        const val ACTION_REC_START = "agle.proof.REC_START"
        const val ACTION_REC_STOP = "agle.proof.REC_STOP"
        const val ACTION_STOP = "agle.proof.STOP"
        private const val CHANNEL = "agle_proof"
        private const val NOTIF_ID = 77

        fun send(context: Context, action: String) {
            context.startService(Intent(context, ProofService::class.java).setAction(action))
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private var projection: MediaProjection? = null
    private var display: VirtualDisplay? = null
    private var reader: ImageReader? = null
    private var recorder: MediaRecorder? = null
    private var recordingFile: File? = null
    private var caseId = "NOCASE"
    private var width = 720
    private var height = 1280
    private var dpi = 320
    private var wantShot = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startSession(intent)
            ACTION_SHOT -> takeShot()
            ACTION_REC_START -> startRecording()
            ACTION_REC_STOP -> stopRecording()
            ACTION_STOP -> endSession()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        endSession()
        super.onDestroy()
    }

    // ---------- session ----------

    private fun startSession(intent: Intent) {
        if (projection != null) return
        val code = intent.getIntExtra("code", 0)
        @Suppress("DEPRECATION")
        val data = intent.getParcelableExtra<Intent>("data")
        caseId = intent.getStringExtra("case") ?: "NOCASE"

        // Android requires the foreground notification before the projection is created.
        ServiceCompat.startForeground(
            this, NOTIF_ID, notification(false), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
        )
        if (data == null) {
            endSession()
            return
        }
        try {
            val manager = getSystemService(MediaProjectionManager::class.java)
            val p = manager.getMediaProjection(code, data)
            projection = p
            p.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() {
                    handler.post { endSession() }
                }
            }, handler)

            measure()
            val r = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
            r.setOnImageAvailableListener({ ir -> onFrame(ir) }, handler)
            reader = r
            display = p.createVirtualDisplay(
                "agle-proof", width, height, dpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, r.surface, null, handler
            )
            ProofState.setActive(true, false)
            ProofState.refresh(applicationContext)
        } catch (e: Exception) {
            toast("প্রমাণ সংগ্রহ শুরু করা যায়নি")
            endSession()
        }
    }

    private fun endSession() {
        if (recorder != null) stopRecording()
        try { display?.release() } catch (e: Exception) { }
        display = null
        try { reader?.close() } catch (e: Exception) { }
        reader = null
        val p = projection
        projection = null
        try { p?.stop() } catch (e: Exception) { }
        ProofState.setActive(false, false)
        try { stopForeground(STOP_FOREGROUND_REMOVE) } catch (e: Exception) { }
        stopSelf()
    }

    @Suppress("DEPRECATION")
    private fun measure() {
        val wm = getSystemService(WindowManager::class.java)
        val m = DisplayMetrics()
        wm.defaultDisplay.getRealMetrics(m)
        dpi = m.densityDpi
        val scale = if (m.widthPixels > 1080) 1080f / m.widthPixels else 1f
        // Video encoders need even sizes.
        width = (m.widthPixels * scale).toInt() and -2
        height = (m.heightPixels * scale).toInt() and -2
    }

    // ---------- screenshot ----------

    private fun takeShot() {
        if (display == null) return
        if (recorder != null) {
            toast("রেকর্ডিং চলাকালীন স্ক্রিনশট হয় না। রেকর্ডিং বন্ধ করুন।")
            return
        }
        wantShot = true
        // Re-attaching the surface makes Android draw a fresh frame even when the screen is still.
        display?.setSurface(null)
        display?.setSurface(reader?.surface)
        handler.postDelayed({
            if (wantShot) {
                wantShot = false
                toast("স্ক্রিনশট নেওয়া যায়নি। আবার চেষ্টা করুন।")
            }
        }, 2500)
    }

    private fun onFrame(r: ImageReader) {
        val image = try { r.acquireLatestImage() } catch (e: Exception) { null } ?: return
        try {
            if (wantShot) {
                wantShot = false
                saveShot(image)
            }
        } finally {
            image.close()
        }
    }

    private fun saveShot(image: android.media.Image) {
        try {
            val plane = image.planes[0]
            val pixelStride = plane.pixelStride
            val rowPadding = plane.rowStride - pixelStride * width
            val raw = Bitmap.createBitmap(width + rowPadding / pixelStride, height, Bitmap.Config.ARGB_8888)
            raw.copyPixelsFromBuffer(plane.buffer)

            // Draw onto a fresh bitmap: this crops the padding and lets us burn in the case ID and time.
            val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            canvas.drawBitmap(raw, 0f, 0f, null)
            raw.recycle()

            val label = caseId + "  " + SimpleDateFormat("dd MMM yyyy, HH:mm:ss", Locale.ENGLISH).format(Date())
            val ts = width / 28f
            val text = Paint().apply {
                color = Color.WHITE
                textSize = ts
                isAntiAlias = true
            }
            val box = Paint().apply { color = Color.argb(190, 0, 0, 0) }
            canvas.drawRect(0f, height - ts * 2.2f, width.toFloat(), height.toFloat(), box)
            canvas.drawText(label, ts, height - ts * 0.8f, text)

            val file = File(ProofState.dir(this), "${caseId}_${stamp()}.png")
            FileOutputStream(file).use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
            out.recycle()
            ProofState.refresh(applicationContext)
            toast("স্ক্রিনশট সংরক্ষিত হয়েছে")
        } catch (e: Exception) {
            toast("স্ক্রিনশট সংরক্ষণ করা যায়নি")
        }
    }

    // ---------- recording ----------

    @Suppress("DEPRECATION")
    private fun newRecorder(): MediaRecorder =
        if (Build.VERSION.SDK_INT >= 31) MediaRecorder(this) else MediaRecorder()

    private fun startRecording() {
        if (recorder != null || display == null) return
        try {
            val file = File(ProofState.dir(this), "${caseId}_${stamp()}.mp4")
            val r = newRecorder()
            r.setVideoSource(MediaRecorder.VideoSource.SURFACE)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setVideoEncoder(MediaRecorder.VideoEncoder.H264)
            r.setVideoSize(width, height)
            r.setVideoFrameRate(30)
            r.setVideoEncodingBitRate(5_000_000)
            r.setOutputFile(file.absolutePath)
            r.prepare()
            // Send the screen to the recorder instead of the screenshot reader.
            display?.setSurface(r.surface)
            r.start()
            recorder = r
            recordingFile = file
            ProofState.setActive(true, true)
            refreshNotification(true)
        } catch (e: Exception) {
            recorder = null
            display?.setSurface(reader?.surface)
            toast("রেকর্ডিং শুরু করা যায়নি")
        }
    }

    private fun stopRecording() {
        val r = recorder ?: return
        recorder = null
        var saved = true
        try { r.stop() } catch (e: Exception) {
            // Stopping too quickly makes Android throw. The empty file is useless, so remove it.
            saved = false
            recordingFile?.delete()
        }
        try { r.release() } catch (e: Exception) { }
        recordingFile = null
        try { display?.setSurface(reader?.surface) } catch (e: Exception) { }
        ProofState.setActive(projection != null, false)
        if (projection != null) refreshNotification(false)
        ProofState.refresh(applicationContext)
        toast(if (saved) "রেকর্ডিং সংরক্ষিত হয়েছে" else "রেকর্ডিং খুব ছোট ছিল")
    }

    // ---------- helpers ----------

    private fun stamp(): String =
        SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ENGLISH).format(Date())

    private fun toast(message: String) {
        handler.post { Toast.makeText(applicationContext, message, Toast.LENGTH_SHORT).show() }
    }

    private fun refreshNotification(recording: Boolean) {
        getSystemService(NotificationManager::class.java).notify(NOTIF_ID, notification(recording))
    }

    private fun notification(recording: Boolean): Notification {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "আগলে প্রমাণ সংগ্রহ", NotificationManager.IMPORTANCE_LOW)
        )
        fun pending(action: String, code: Int): PendingIntent = PendingIntent.getService(
            this, code, Intent(this, ProofService::class.java).setAction(action),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val builder = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setContentTitle(if (recording) "আগলে: রেকর্ডিং চলছে" else "আগলে: প্রমাণ সংগ্রহ চালু")
            .setContentText("$caseId · নিচের বোতাম ব্যবহার করুন")
            .setOngoing(true)
            .addAction(0, "স্ক্রিনশট", pending(ACTION_SHOT, 1))
        if (recording) {
            builder.addAction(0, "রেকর্ডিং বন্ধ", pending(ACTION_REC_STOP, 2))
        } else {
            builder.addAction(0, "রেকর্ডিং শুরু", pending(ACTION_REC_START, 3))
        }
        builder.addAction(0, "শেষ করুন", pending(ACTION_STOP, 4))
        return builder.build()
    }
}
