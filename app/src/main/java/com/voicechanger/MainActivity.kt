package com.voicechanger

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView

class MainActivity : Activity() {
    private val presets = listOf(
        "Giọng nữ" to 5, "Giọng nữ cao" to 8, "Giọng trẻ em" to 10,
        "Giọng nam trầm" to -4, "Giọng quái vật" to -8, "Gốc" to 0
    )
    private lateinit var btn: Button
    private lateinit var lblSemi: TextView
    private lateinit var seek: SeekBar

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val p = (16 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(p, p * 2, p, p)
        }
        root.addView(TextView(this).apply {
            text = "Voice Changer"; textSize = 24f
        })
        root.addView(TextView(this).apply {
            text = "Dùng TAI NGHE để tránh hú. App đổi giọng từ micro rồi phát ra " +
                "tai nghe/thiết bị âm thanh. Android không cho app thay micro của " +
                "game/Streamlabs; muốn chúng nhận giọng đã đổi cần thiết bị đổi giọng " +
                "phần cứng cắm vào điện thoại."
            setTextColor(Color.DKGRAY); setPadding(0, p / 2, 0, p)
        })
        val sp = Spinner(this)
        sp.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item,
            presets.map { it.first })
        root.addView(sp)
        lblSemi = TextView(this).apply { setPadding(0, p, 0, 0) }
        root.addView(lblSemi)
        seek = SeekBar(this).apply { max = 24; progress = 12 + 5 }
        root.addView(seek)
        btn = Button(this).apply { text = "▶ BẮT ĐẦU" }
        root.addView(btn)
        setContentView(root)

        fun update(v: Int) {
            VoiceState.semitones = (v - 12).toFloat()
            lblSemi.text = "Cao độ: %+d nửa cung".format(v - 12)
        }
        update(seek.progress)
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, v: Int, u: Boolean) = update(v)
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
        sp.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(a: AdapterView<*>?, v: View?, i: Int, id: Long) {
                seek.progress = presets[i].second + 12
            }
            override fun onNothingSelected(a: AdapterView<*>?) {}
        }
        btn.setOnClickListener {
            if (VoiceState.running) stop() else {
                if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
                    PackageManager.PERMISSION_GRANTED) start()
                else requestPermissions(arrayOf(
                    Manifest.permission.RECORD_AUDIO,
                    Manifest.permission.POST_NOTIFICATIONS), 1)
            }
        }
    }

    override fun onRequestPermissionsResult(c: Int, p: Array<out String>, r: IntArray) {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED) start()
    }

    private fun start() {
        startForegroundService(Intent(this, VoiceService::class.java))
        btn.text = "■ DỪNG"
    }

    private fun stop() {
        stopService(Intent(this, VoiceService::class.java))
        VoiceState.running = false
        btn.text = "▶ BẮT ĐẦU"
    }
}
