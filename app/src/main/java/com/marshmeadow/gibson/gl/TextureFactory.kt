package com.marshmeadow.gibson.gl

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import java.util.Random

object TextureFactory {

    private val GLYPHS = "0123456789ABCDEF#$%&*+=?".toCharArray()

    /**
     * Vertical strip of faint "code" lines. Mapped onto tower faces with a
     * random V offset; scrolling the offset produces the signature
     * text-flowing-up-the-towers look.
     */
    fun makeGlyphStrip(width: Int = 256, height: Int = 1024, seed: Long = 7): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawARGB(0, 0, 0, 0)
        val rng = Random(seed)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.MONOSPACE
            textSize = 13f
        }
        val lineHeight = 16
        var y = 0
        while (y < height) {
            val bright = rng.nextInt(100) < 12
            paint.color = if (bright) 0xFF9FFBFF.toInt() else 0xFF1FD8E0.toInt()
            paint.alpha = if (bright) 235 else (120 + rng.nextInt(100))
            val n = 1 + rng.nextInt(14)
            val sb = StringBuilder()
            repeat(n) { sb.append(GLYPHS[rng.nextInt(GLYPHS.size)]) }
            if (rng.nextInt(100) < 25) sb.append(' ')
            canvas.drawText(sb.toString(), rng.nextInt(40).toFloat(), y + 12f, paint)
            y += lineHeight + rng.nextInt(6)
        }
        return bmp
    }

    /**
     * Dark circuit-board floor: deep blue-black base, faint grid, occasional
     * brighter traces and node pads. Tiles seamlessly.
     */
    fun makeFloor(size: Int = 512, seed: Long = 13): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawARGB(255, 3, 7, 16)
        val rng = Random(seed)
        val grid = Paint().apply {
            color = 0xFF0E2438.toInt()
            strokeWidth = 1f
        }
        val step = size / 16
        for (i in 0..16) {
            canvas.drawLine(i * step.toFloat(), 0f, i * step.toFloat(), size.toFloat(), grid)
            canvas.drawLine(0f, i * step.toFloat(), size.toFloat(), i * step.toFloat(), grid)
        }
        val trace = Paint().apply { strokeWidth = 2f }
        repeat(28) {
            trace.color = if (rng.nextBoolean()) 0xFF0F4A5C.toInt() else 0xFF123A66.toInt()
            val x = rng.nextInt(size).toFloat()
            val yy = rng.nextInt(size).toFloat()
            if (rng.nextBoolean()) {
                canvas.drawLine(x, yy, x, (yy + rng.nextInt(140)) % size, trace)
            } else {
                canvas.drawLine(x, yy, (x + rng.nextInt(140)) % size, yy, trace)
            }
        }
        val pad = Paint().apply { color = 0xFF186B80.toInt() }
        repeat(40) {
            val r = 1.5f + rng.nextFloat() * 2.5f
            canvas.drawCircle(rng.nextInt(size).toFloat(), rng.nextInt(size).toFloat(), r, pad)
        }
        return bmp
    }
}
