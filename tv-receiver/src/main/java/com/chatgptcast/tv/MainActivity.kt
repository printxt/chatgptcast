package com.chatgptcast.tv

import android.app.Activity
import android.media.MediaCodec
import android.media.MediaFormat
import android.os.Bundle
import android.view.Gravity
import android.view.SurfaceView
import android.widget.LinearLayout
import android.widget.TextView
import java.io.BufferedInputStream
import java.io.DataInputStream
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.atomic.AtomicBoolean

class MainActivity : Activity() {
    private val running = AtomicBoolean(false)
    private var server: ServerSocket? = null
    private lateinit var status: TextView
    private lateinit var video: SurfaceView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (4 or 1024 or 4096 or 512)
        video = SurfaceView(this)
        status = TextView(this).apply {
            text = "SmartCast TV · Waiting for phone"
            textSize = 20f
            setTextColor(0xffffffff.toInt())
            gravity = Gravity.CENTER
            setPadding(24, 18, 24, 18)
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xff101318.toInt())
            addView(status, LinearLayout.LayoutParams(-1, 64))
            addView(video, LinearLayout.LayoutParams(-1, 0, 1f))
        }
        setContentView(root)
        video.holder.addCallback(object : android.view.SurfaceHolder.Callback {
            override fun surfaceCreated(holder: android.view.SurfaceHolder) { startServer() }
            override fun surfaceChanged(holder: android.view.SurfaceHolder, f: Int, w: Int, h: Int) {}
            override fun surfaceDestroyed(holder: android.view.SurfaceHolder) { stopServer() }
        })
    }

    private fun startServer() {
        if (!running.compareAndSet(false, true)) return
        Thread {
            try {
                server = ServerSocket(PORT)
                runOnUiThread { status.text = "SmartCast TV · Listening on TCP $PORT" }
                while (running.get()) {
                    val client = server!!.accept()
                    runOnUiThread { status.text = "Connected: ${client.inetAddress.hostAddress}" }
                    receive(client)
                    runOnUiThread { status.text = "SmartCast TV · Waiting for phone" }
                }
            } catch (e: Exception) {
                if (running.get()) runOnUiThread { status.text = "Receiver error: ${e.message}" }
            }
        }.start()
    }

    private fun receive(socket: Socket) {
        socket.use { client ->
            client.tcpNoDelay = true
            val input = DataInputStream(BufferedInputStream(client.getInputStream(), 256 * 1024))
            var decoder: MediaCodec? = null
            try {
                while (running.get() && !client.isClosed) {
                    val magic = input.readInt()
                    if (magic != MAGIC) throw IllegalStateException("Invalid stream header")
                    val track = input.readUnsignedByte()
                    val ptsUs = input.readLong()
                    val size = input.readInt()
                    if (size <= 0 || size > MAX_PACKET) throw IllegalStateException("Invalid packet size: $size")
                    val bytes = ByteArray(size)
                    input.readFully(bytes)
                    if (track == VIDEO_TRACK) {
                        if (decoder == null) {
                            decoder = MediaCodec.createDecoderByType("video/avc")
                            val format = MediaFormat.createVideoFormat("video/avc", 1920, 1080)
                            format.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 2 * 1024 * 1024)
                            decoder.configure(format, video.holder.surface, null, 0)
                            decoder.start()
                        }
                        val codec = decoder
                        val index = codec.dequeueInputBuffer(10_000)
                        if (index >= 0) {
                            val buffer = codec.getInputBuffer(index)!!
                            buffer.clear()
                            buffer.put(bytes)
                            codec.queueInputBuffer(index, 0, bytes.size, ptsUs, 0)
                        }
                        val info = MediaCodec.BufferInfo()
                        var out = codec.dequeueOutputBuffer(info, 0)
                        while (out >= 0) {
                            codec.releaseOutputBuffer(out, true)
                            out = codec.dequeueOutputBuffer(info, 0)
                        }
                    }
                }
            } catch (_: Exception) {
                // A disconnected sender is a normal end-of-session condition.
            } finally {
                try { decoder?.stop() } catch (_: Exception) {}
                try { decoder?.release() } catch (_: Exception) {}
            }
        }
    }

    private fun stopServer() {
        running.set(false)
        try { server?.close() } catch (_: Exception) {}
        server = null
    }

    override fun onDestroy() {
        stopServer()
        super.onDestroy()
    }

    companion object {
        private const val PORT = 37655
        private const val MAGIC = 0x53434153 // SCAS
        private const val VIDEO_TRACK = 1
        private const val MAX_PACKET = 4 * 1024 * 1024
    }
}
