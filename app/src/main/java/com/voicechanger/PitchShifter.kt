package com.voicechanger

import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin

/** Đổi cao độ realtime: 2 đầu đọc trượt trên vòng đệm, trộn bằng cửa sổ sin². */
class PitchShifter(sampleRate: Int) {
    private val w = (sampleRate * 0.040).toInt()          // cửa sổ 40 ms
    private val size = 8192
    private val mask = size - 1
    private val buf = FloatArray(size)
    private var wi = 0
    private var d = 0.0

    fun process(input: ShortArray, n: Int, out: ShortArray, semitones: Float, gain: Float) {
        val ratio = 2.0.pow(semitones / 12.0)
        val step = 1.0 - ratio
        val wd = w.toDouble()
        for (k in 0 until n) {
            val x = input[k] / 32768f
            buf[wi and mask] = x
            d += step
            while (d < 0) d += wd
            while (d >= wd) d -= wd
            var dB = d + wd / 2
            if (dB >= wd) dB -= wd
            val y = read(d) * sq(sin(PI * d / wd)) + read(dB) * sq(sin(PI * dB / wd))
            wi++
            val v = (y * gain).coerceIn(-1.0, 1.0)
            out[k] = (v * 32767).toInt().toShort()
        }
    }

    private fun sq(a: Double) = a * a

    private fun read(delay: Double): Double {
        val pos = wi - delay
        val i0 = floor(pos).toInt()
        val fr = pos - i0
        val a = buf[i0 and mask]
        val b = buf[(i0 + 1) and mask]
        return a * (1 - fr) + b * fr
    }
}
