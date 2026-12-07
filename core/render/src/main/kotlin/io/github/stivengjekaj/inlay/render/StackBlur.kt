package io.github.stivengjekaj.inlay.render

/**
 * A blur of ARGB pixels in place: three box blurs in each direction, which is close to a Gaussian blur. It works
 * on premultiplied colors, so that transparent pixels do not darken the edges. The time does not grow with the
 * radius.
 */
object StackBlur {
    const val MAX_RADIUS = 254

    /** The channels work in fixed point, so that six passes do not lose small values. */
    private const val SCALE = 128

    fun blur(pixels: IntArray, width: Int, height: Int, radius: Int) {
        val r = radius.coerceIn(0, MAX_RADIUS)
        if (r == 0 || width <= 0 || height <= 0) return
        val n = width * height
        val ch = Array(4) { IntArray(n) }
        for (i in 0 until n) {
            val c = pixels[i]
            val a = c ushr 24
            ch[0][i] = a * SCALE
            ch[1][i] = ((c shr 16) and 0xFF) * a * SCALE / 255
            ch[2][i] = ((c shr 8) and 0xFF) * a * SCALE / 255
            ch[3][i] = (c and 0xFF) * a * SCALE / 255
        }
        val tmp = IntArray(maxOf(width, height))
        for (channel in ch) {
            repeat(3) {
                for (y in 0 until height) pass(channel, y * width, 1, width, r, tmp)
                for (x in 0 until width) pass(channel, x, width, height, r, tmp)
            }
        }
        for (i in 0 until n) {
            val a = (ch[0][i] + SCALE / 2) / SCALE
            val fa = ch[0][i]
            pixels[i] = if (a == 0 || fa == 0) {
                0
            } else {
                val red = ((ch[1][i].toLong() * 255 + fa / 2) / fa).toInt().coerceAtMost(255)
                val green = ((ch[2][i].toLong() * 255 + fa / 2) / fa).toInt().coerceAtMost(255)
                val blue = ((ch[3][i].toLong() * 255 + fa / 2) / fa).toInt().coerceAtMost(255)
                (a shl 24) or (red shl 16) or (green shl 8) or blue
            }
        }
    }

    /** One box blur along a line of [count] values that start at [start] and are [step] apart. Edges repeat. */
    private fun pass(data: IntArray, start: Int, step: Int, count: Int, r: Int, tmp: IntArray) {
        val size = 2 * r + 1
        var sum = 0
        for (k in -r..r) sum += data[start + k.coerceIn(0, count - 1) * step]
        for (i in 0 until count) {
            tmp[i] = sum / size
            val out = (i - r).coerceIn(0, count - 1)
            val inn = (i + r + 1).coerceIn(0, count - 1)
            sum += data[start + inn * step] - data[start + out * step]
        }
        for (i in 0 until count) data[start + i * step] = tmp[i]
    }
}
