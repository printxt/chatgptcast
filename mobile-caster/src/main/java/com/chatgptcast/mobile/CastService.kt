package com.chatgptcast.mobile

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import android.util.DisplayMetrics
import android.view.WindowManager
import java.io.DataOutputStream
import java.net.Socket
import java.util.concurrent.atomic.AtomicBoolean

class CastService : Service() {
    private val running = AtomicBoolean(false)
    private var projection: MediaProjection? = null
    private var display: VirtualDisplay? = null
    private var encoder: MediaCodec? = null
    private var socket: Socket? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) return START_NOT_STICKY
        createNotification()
        val code = intent.getIntExtra(EXTRA_RESULT_CODE, 0)
        val data = if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(EXTRA_DATA, Intent::class.java)
                   else @Suppress("DEPRECATION") intent.getParcelableExtra(EXTRA_DATA)
        val host = intent.getStringExtra(EXTRA_HOST).orEmpty()
        if (data == null || host.isBlank() || !running.compareAndSet(false, true)) {
            stopSelf()
            return START_NOT_STICKY
        }
        Thread { stream(code, data, host) }.start()
        return START_NOT_STICKY
    }

    private fun createNotification() {
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel("cast", "Screen casting", NotificationManager.IMPORTANCE_LOW))
        }
        val notification = if (Build.VERSION.SDK_INT >= 26)
            Notification.Builder(this, "cast").setContentTitle("SmartCast 正在投屏").setSmallIcon(android.R.drawable.ic_menu_view).build()
        else @Suppress("DEPRECATION") Notification.Builder(this).setContentTitle("SmartCast 正在投屏").setSmallIcon(android.R.drawable.ic_menu_view).build()
        startForeground(7, notification)
    }

    private fun stream(resultCode: Int, data: Intent, host: String) {
        try {
            socket = Socket(host, PORT).apply { tcpNoDelay = true; sendBufferSize = 2 * 1024 * 1024 }
            val output = DataOutputStream(socket!!.getOutputStream())
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            (getSystemService(WINDOW_SERVICE) as WindowManager).defaultDisplay.getRealMetrics(metrics)
            val width = (metrics.widthPixels / 2 * 2).coerceIn(640, 1920)
            val height = (metrics.heightPixels / 2 * 2).coerceIn(360, 1080)
            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, 6_000_000)
                setInteger(MediaFormat.KEY_FRAME_RATE, 30)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2)
            }
            encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC).apply {
                configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            }
            val inputSurface = encoder!!.createInputSurface()
            encoder!!.start()
            val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            projection = manager.getMediaProjection(resultCode, data)
            display = projection!!.createVirtualDisplay(
                "SmartCast", width, height, metrics.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, inputSurface, null, null
            )
            val info = MediaCodec.BufferInfo()
            while (running.get()) {
                val index = encoder!!.dequeueOutputBuffer(info, 10_000)
                if (index >= 0) {
                    val buffer = encoder!!.getOutputBuffer(index)!!
                    val bytes = ByteArray(info.size)
                    buffer.position(info.offset)
                    buffer.limit(info.offset + info.size)
                    buffer.get(bytes)
                    synchronized(output) {
                        output.writeInt(MAGIC)
                        output.writeByte(VIDEO_TRACK)
                        output.writeLong(info.presentationTimeUs)
                        output.writeInt(bytes.size)
                        output.write(bytes)
                        output.flush()
                    }
                    encoder!!.releaseOutputBuffer(index, false)
                }
            }
        } catch (_: Exception) {
            // Network disconnect or encoder failure ends the session.
        } finally {
            running.set(false)
            try { display?.release() } catch (_: Exception) {}
            try { projection?.stop() } catch (_: Exception) {}
            try { encoder?.stop() } catch (_: Exception) {}
            try { encoder?.release() } catch (_: Exception) {}
            try { socket?.close() } catch (_: Exception) {}
            stopSelf()
        }
    }

    override fun onDestroy() {
        running.set(false)
        try { socket?.close() } catch (_: Exception) {}
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_DATA = "projection_data"
        const val EXTRA_HOST = "receiver_host"
        private const val PORT = 37655
        private const val MAGIC = 0x53434153
        private const val VIDEO_TRACK = 1
    }
}
