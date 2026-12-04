package com.voicechanger

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.os.IBinder

object VoiceState {
    @Volatile var semitones = 5f
    @Volatile var gain = 1f
    @Volatile var running = false
}

class VoiceService : Service() {
    private var thread: Thread? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel("vc", "Voice Changer", NotificationManager.IMPORTANCE_LOW)
        )
        val n = Notification.Builder(this, "vc")
            .setContentTitle("Đang đổi giọng")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .build()
        startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        if (thread == null) {
            VoiceState.running = true
            thread = Thread { loop() }.also { it.start() }
        }
        return START_NOT_STICKY
    }

    private fun loop() {
        val sr = 48000
        val block = 480
        val minIn = AudioRecord.getMinBufferSize(
            sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val minOut = AudioTrack.getMinBufferSize(
            sr, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val rec = AudioRecord(
            MediaRecorder.AudioSource.MIC, sr,
            AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT,
            maxOf(minIn, block * 4))
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sr)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setBufferSizeInBytes(maxOf(minOut, block * 4))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
            .build()
        val shifter = PitchShifter(sr)
        val inBuf = ShortArray(block)
        val outBuf = ShortArray(block)
        try {
            rec.startRecording()
            track.play()
            while (VoiceState.running) {
                val n = rec.read(inBuf, 0, block)
                if (n <= 0) continue
                shifter.process(inBuf, n, outBuf, VoiceState.semitones, VoiceState.gain)
                track.write(outBuf, 0, n)
            }
        } finally {
            try { rec.stop() } catch (_: Exception) {}
            rec.release()
            track.stop(); track.release()
        }
    }

    override fun onDestroy() {
        VoiceState.running = false
        thread = null
        super.onDestroy()
    }
}
