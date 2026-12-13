package com.javavisual.interp.ts.lib

/**
 * The Math functions in which the JDK's own algorithm and V8's differ in the last digit on some inputs. V8 ports FreeBSD's
 * fdlibm; these are the same formulas, built on `StrictMath`'s `log`, `log1p` and `expm1` (which agree with V8's), so that
 * `Math.cbrt(27.5)` prints what Node prints. The rest of `Math` comes straight from `StrictMath`.
 */
internal object Fdlibm {
    private const val LN2 = 6.93147180559945286227e-01

    private fun high(x: Double): Int = (java.lang.Double.doubleToRawLongBits(x) ushr 32).toInt()
    private fun low(x: Double): Int = java.lang.Double.doubleToRawLongBits(x).toInt()
    private fun words(high: Int, low: Int): Double = java.lang.Double.longBitsToDouble((high.toLong() shl 32) or (low.toLong() and 0xFFFFFFFFL))

    fun asinh(x: Double): Double {
        val hx = high(x)
        val ix = hx and 0x7fffffff
        if (ix >= 0x7ff00000) return x + x
        if (ix < 0x3e300000) return x
        val a = Math.abs(x)
        val w = when {
            ix > 0x41b00000 -> StrictMath.log(a) + LN2
            ix > 0x40000000 -> StrictMath.log(2.0 * a + 1.0 / (Math.sqrt(x * x + 1.0) + a))
            else -> {
                val t = x * x
                StrictMath.log1p(a + t / (1.0 + Math.sqrt(1.0 + t)))
            }
        }
        return if (hx > 0) w else -w
    }

    fun acosh(x: Double): Double {
        val hx = high(x)
        if (hx < 0x3ff00000) return Double.NaN
        if (hx >= 0x41b00000) return if (hx >= 0x7ff00000) x + x else StrictMath.log(x) + LN2
        if (x == 1.0) return 0.0
        if (hx > 0x40000000) {
            val t = x * x
            return StrictMath.log(2.0 * x - 1.0 / (x + Math.sqrt(t - 1.0)))
        }
        val t = x - 1.0
        return StrictMath.log1p(t + Math.sqrt(2.0 * t + t * t))
    }

    fun atanh(x: Double): Double {
        val hx = high(x)
        val ix = hx and 0x7fffffff
        if ((ix or ((low(x) or -low(x)) ushr 31)) > 0x3ff00000) return Double.NaN
        if (ix == 0x3ff00000) return if (hx >= 0) Double.POSITIVE_INFINITY else Double.NEGATIVE_INFINITY
        if (ix < 0x3e300000) return x
        val a = Math.abs(x)
        val t = if (ix < 0x3fe00000) {
            val u = a + a
            0.5 * StrictMath.log1p(u + u * a / (1.0 - a))
        } else {
            0.5 * StrictMath.log1p((a + a) / (1.0 - a))
        }
        return if (hx >= 0) t else -t
    }

    fun tanh(x: Double): Double {
        val jx = high(x)
        val ix = jx and 0x7fffffff
        if (ix >= 0x7ff00000) return if (jx >= 0) 1.0 / x + 1.0 else 1.0 / x - 1.0
        val z: Double
        if (ix < 0x40360000) {
            if (ix < 0x3e300000) return x
            if (ix >= 0x3ff00000) {
                val t = StrictMath.expm1(2.0 * Math.abs(x))
                z = 1.0 - 2.0 / (t + 2.0)
            } else {
                val t = StrictMath.expm1(-2.0 * Math.abs(x))
                z = -t / (t + 2.0)
            }
        } else {
            z = 1.0
        }
        return if (jx >= 0) z else -z
    }

    fun cbrt(x: Double): Double {
        val b1 = 715094163
        val b2 = 696219795
        val p0 = 1.87595182427177009643
        val p1 = -1.88497979543377169875
        val p2 = 1.621429720105354466140
        val p3 = -0.758397934778766047437
        val p4 = 0.145996192886612446982
        val hx0 = high(x)
        val sign = hx0 and Int.MIN_VALUE
        val hx = hx0 and 0x7fffffff
        if (hx >= 0x7ff00000) return x + x
        var t: Double
        if (hx < 0x00100000) {
            if ((hx or low(x)) == 0) return x
            t = words(0x43500000, 0) * x
            val h = high(t) and 0x7fffffff
            t = words(sign or (h / 3 + b2), 0)
        } else {
            t = words(sign or (hx / 3 + b1), 0)
        }
        var r = (t * t) * (t / x)
        t *= ((p0 + r * (p1 + r * p2)) + ((r * r) * r) * (p3 + r * p4))
        t = java.lang.Double.longBitsToDouble((java.lang.Double.doubleToRawLongBits(t) + 0x80000000L) and -0x40000000L)
        val s = t * t
        r = x / s
        val w = t + t
        r = (r - t) / (w + r)
        return t + t * r
    }

    private const val IVLN2_HI = 1.44269504072144627571e+00
    private const val IVLN2_LO = 1.67517131648865118353e-10
    private const val TWO54 = 1.80143985094819840000e+16

    private fun kLog1p(f: Double): Double {
        val lg1 = 6.666666666666735130e-01
        val lg2 = 3.999999999940941908e-01
        val lg3 = 2.857142874366239149e-01
        val lg4 = 2.222219843214978396e-01
        val lg5 = 1.818357216161805012e-01
        val lg6 = 1.531383769920937332e-01
        val lg7 = 1.479819860511658591e-01
        val s = f / (2.0 + f)
        val z = s * s
        val w = z * z
        val t1 = w * (lg2 + w * (lg4 + w * lg6))
        val t2 = z * (lg1 + w * (lg3 + w * (lg5 + w * lg7)))
        val r = t2 + t1
        val hfsq = 0.5 * f * f
        return s * (hfsq + r)
    }

    fun log2(input: Double): Double {
        var x = input
        var hx = high(x)
        val lx = low(x)
        var k = 0
        if (hx < 0x00100000) {
            if (((hx and 0x7fffffff) or lx) == 0) return Double.NEGATIVE_INFINITY
            if (hx < 0) return Double.NaN
            k -= 54
            x *= TWO54
            hx = high(x)
        }
        if (hx >= 0x7ff00000) return x + x
        if (hx == 0x3ff00000 && low(x) == 0) return 0.0
        k += (hx shr 20) - 1023
        hx = hx and 0x000fffff
        val i = (hx + 0x95f64) and 0x100000
        x = words(hx or (i xor 0x3ff00000), low(x))
        k += i shr 20
        val y = k.toDouble()
        val f = x - 1.0
        val hfsq = 0.5 * f * f
        val r = kLog1p(f)
        val hi = words(high(f - hfsq), 0)
        val lo = (f - hi) - hfsq + r
        var valHi = hi * IVLN2_HI
        var valLo = (lo + hi) * IVLN2_LO + lo * IVLN2_HI
        val w = y + valHi
        valLo += (y - w) + valHi
        valHi = w
        return valLo + valHi
    }
}
