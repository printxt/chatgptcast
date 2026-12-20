package com.chatgptcast.mobile

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var ip: EditText
    private val captureRequest = 1001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        ip = EditText(this).apply {
            hint = "电视 IP 地址，例如 192.168.31.100"
            setSingleLine(true)
            setText("192.168.31.")
        }
        val start = Button(this).apply {
            text = "开始投屏"
            setOnClickListener { startActivityForResult(manager.createScreenCaptureIntent(), captureRequest) }
        }
        val stop = Button(this).apply {
            text = "停止投屏"
            setOnClickListener { stopService(Intent(this@MainActivity, CastService::class.java)) }
        }
        val note = TextView(this).apply {
            text = "确保手机和电视连接同一 Wi-Fi。开始后请在系统弹窗中允许屏幕共享。受保护内容可能无法采集。"
            textSize = 16f
        }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 36, 28, 28)
            addView(TextView(this@MainActivity).apply { text = "SmartCast Mobile"; textSize = 26f })
            addView(ip)
            addView(start)
            addView(stop)
            addView(note)
        })
    }

    @Deprecated("Deprecated in Android API; retained for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == captureRequest && data != null && resultCode == RESULT_OK) {
            val service = Intent(this, CastService::class.java).apply {
                putExtra(CastService.EXTRA_RESULT_CODE, resultCode)
                putExtra(CastService.EXTRA_DATA, data)
                putExtra(CastService.EXTRA_HOST, ip.text.toString().trim())
            }
            startForegroundService(service)
        }
    }
}
