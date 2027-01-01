package com.family.kidview.pier

import android.graphics.*
import android.graphics.Paint.Style
import androidx.core.graphics.withTranslation
import kotlin.math.*

internal const val INK = 0x193654
internal const val CREAM = 0xfff7d9
internal const val GOLD = 0xffc83b
internal const val RED = 0xf05248
internal const val WHITE = 0xffffff
internal const val TEAL = 0x007f88

/** Small vector sprites. The origin of a character is underneath its feet. */
internal class PierArt(private var canvas: Canvas? = null) {
    val c get() = checkNotNull(canvas)
    fun draw(target: Canvas, block: PierArt.() -> Unit) {
        canvas = target
        try { block() } finally { canvas = null }
    }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
    }
    private val path = Path()

    inline fun at(x: Number, y: Number, scale: Float = 1f, angle: Float = 0f, draw: () -> Unit) {
        c.withTranslation(x.toFloat(), y.toFloat()) {
            if (scale != 1f) c.scale(scale, scale)
            if (angle != 0f) c.rotate(angle)
            draw()
        }
    }

    private fun color(rgb: Int, width: Float = 0f, alpha: Int = 255): Paint {
        paint.color = rgb or (alpha shl 24)
        paint.style = if (width == 0f) Style.FILL else Style.STROKE
        paint.strokeWidth = width
        return paint
    }

    fun sightCone(r:Float,fill:Int) =
        c.drawArc(-r,-r,r,r,-33f,66f,true,color(fill,alpha=69))

    fun oval(x: Number, y: Number, w: Number, h: Number, fill: Int, alpha: Int = 255) {
        val a = x.toFloat()
        val b = y.toFloat()
        c.drawOval(a - w.toFloat(), b - h.toFloat(), a + w.toFloat(), b + h.toFloat(),
            color(fill, alpha = alpha))
    }

    fun dot(x: Number, y: Number, r: Number, fill: Int, alpha: Int = 255) =
        c.drawCircle(x.toFloat(), y.toFloat(), r.toFloat(), color(fill, alpha = alpha))

    fun ring(x: Number, y: Number, r: Number, width: Number, rgb: Int, alpha: Int = 255) =
        c.drawCircle(x.toFloat(), y.toFloat(), r.toFloat(), color(rgb, width.toFloat(), alpha))

    fun line(x: Number, y: Number, u: Number, v: Number, width: Number, rgb: Int, alpha: Int = 255) =
        c.drawLine(x.toFloat(), y.toFloat(), u.toFloat(), v.toFloat(), color(rgb, width.toFloat(), alpha))

    fun box(x: Number, y: Number, w: Number, h: Number, r: Number, rgb: Int, alpha: Int = 255) =
        c.drawRoundRect(x.toFloat(), y.toFloat(), x.toFloat() + w.toFloat(), y.toFloat() + h.toFloat(),
            r.toFloat(), r.toFloat(), color(rgb, alpha = alpha))

    fun poly(rgb: Int, vararg xy: Number) {
        path.rewind()
        path.moveTo(xy[0].toFloat(), xy[1].toFloat())
        for (i in 2 until xy.size step 2) path.lineTo(xy[i].toFloat(), xy[i + 1].toFloat())
        path.close()
        c.drawPath(path, color(rgb))
    }

    fun fitText(s:String,size:Int,span:Float):Float {
        paint.textSize=size.toFloat()
        return size*min(1f,span/paint.measureText(s).coerceAtLeast(1f))
    }

    fun text(s: String, x: Number, baseline: Number, size: Number, rgb: Int) {
        paint.textSize = size.toFloat()
        paint.textAlign = Paint.Align.CENTER
        c.drawText(s, x.toFloat(), baseline.toFloat(), color(rgb))
    }

    fun star(x: Number, y: Number, r: Number, rgb: Int, points: Int = 5) {
        path.rewind()
        for (i in 0 until points * 2) {
            val a = i * PI / points
            val len = r.toFloat() * if (i % 2 == 0) 1f else 0.52f
            val u = x.toFloat() + len * sin(a).toFloat()
            val v = y.toFloat() - len * cos(a).toFloat()
            if (i == 0) path.moveTo(u, v) else path.lineTo(u, v)
        }
        path.close()
        c.drawPath(path, color(rgb))
    }

    fun shadow(w: Int) = oval(0, 1, w, w * 0.29f, 0x643924, 54)

    fun prop(item: Prop, roll: Float = 0f) {
        when (item) {
            Prop.POPCORN -> {
                poly(0xb73232, -27,-13, 27,-13, 21,25, -21,25)
                poly(CREAM, -24,-13, 24,-13, 18,22, -18,22)
                for (i in -1..1) poly(RED, i*17-4,-13, i*17+4,-13, i*13+4,22, i*13-4,22)
                for (i in -2..2) {
                    dot(i*10, -14, 9, 0xdd842e)
                    dot(i*10, -15, 7, GOLD)
                }
                for (i in -1..1) dot(i*12, if (i==0) -23 else -20, 9, 0xffee92)
                box(-28, -14, 56, 6, 3, WHITE)
                star(0, 4, 11, GOLD)
            }
            Prop.REEL -> at(0, 0, angle = roll) {
                dot(0, 0, 29, INK)
                dot(0, 0, 25, 0x9ba4d7)
                dot(-2, -2, 22, 0xdedefe)
                for (i in 0..4) at(0, 0, angle = i * 72f) { dot(0, -15, 6, 0x484c83) }
                dot(0, 0, 5, INK)
                dot(0, 0, 2, CREAM)
            }
            Prop.STAR -> {
                star(0, 0, 34, 0xd87715)
                star(0, -1, 29, GOLD)
                star(-1, -3, 22, 0xfff49b)
                dot(-5, -6, 3, WHITE)
            }
        }
    }

    fun pearl() {
        dot(0, 2, 13, 0x8565c9)
        dot(0, 0, 12, 0xe6adff)
        dot(-1, -2, 10, 0xf5dbff)
        dot(-4, -5, 5, WHITE)
        star(9, -9, 6, WHITE, 4)
    }

    fun pip(t: Float, stride: Float, moving: Boolean, face: Float, shell: Prop?, hiding: Boolean, crown: Boolean, look:Look?=null) {
        shadow(41)
        if (shell == Prop.STAR) dot(0, -34, 64 + sin(t * 5) * 5, 0xfff5a2, 100)
        val bob = if (moving) abs(sin(stride)) * 6 else sin(3 * t) * 1.8f
        val walk = if (moving) sin(stride) else 0f
        c.scale(face, 1f)
        at(-5, (if (hiding) -28 else -46) - bob, 1.13f, walk * 7) {
            if (shell == null) {
                dot(0, 0, 30, 0x663869)
                dot(0, -1, 27, if(look==null || look.bag==0) 0x9464df else bags[look.bag])
                dot(-3, -4, 22, if(look==null || look.bag==0) 0xc29bff else flaps[look.bag])
                ring(-2, -2, 15, 5, 0x8050be)
                dot(-2, -2, 7, 0x8050be)
                oval(-11, -17, 7, 4, 0xfce5ff)
            } else prop(shell, stride * 15f)
        }
        if (hiding) {
            for (s in -1..1 step 2) dot(s * 9, -7, 5, INK)
            return
        }
        for (s in -1..1 step 2) {
            for (i in 0..2) {
                val foot = walk * (if (i == 1) -5 else 5)
                line(s*(28-i*5), -14-bob, s*(37-i*10)+foot, -4+i*2, 8,
                    if(look!=null && look.legs!=0) trousers[look.legs] else 0xaf3642)
                if(look!=null && look.shoes>0) oval(s*(37-i*10)+foot,-3+i*2,7,5,sneakers[look.shoes])
            }
        }
        at(0, -22-bob) {
            oval(0, 2, 32, 21, 0xbb3545)
            oval(0, 0, 31, 19, 0xff694b)
            if(look!=null && look.top>0) {
                oval(0,11,28,13,shirts[look.top])
                star(5,14,7,CREAM)
            } else oval(4, 9, 18, 9, 0xffab6f)
            if(look!=null && look.scarf!=1) line(-21,9,21,9,6,scarves[look.scarf])
            for (s in -1..1 step 2) {
                at(s*36, -4+s*walk*5, angle = s*21f) {
                    dot(0, 1, 14, 0xb73342)
                    dot(0, -1, 12, RED)
                    dot(-6, -7, 7, 0xff7656)
                    dot(8, -7, 6, 0xff7656)
                    dot(-7, -9, 3, 0xffb485)
                }
                at(4 + s*13, -14) {
                    dot(0, 0, 12, 0xd3433b)
                    dot(0, -1, 10, WHITE)
                    if (t % 4.1f < 0.13f) line(-4, 0, 5, 0, 3, INK)
                    else {
                        oval(2, 0, 6, 7, INK)
                        dot(0, -3, 2, WHITE)
                    }
                }
                oval(4+s*18, 3, 5, 3, 0xff9687)
            }
            c.drawArc(-3f, -4f, 12f, 8f, 12f, 156f, false, color(INK, 3f))
            if(look!=null) at(4,-15,1.14f) { specs(look.eyes) }
            if(look!=null && look.hat!=0 && shell==null) at(0,20) { outfit(look.hat,false) }
            else if (crown) at(0, -56, angle = -8f) {
                poly(0xe7801c, -18,-13, -8,-6, 0,-18, 8,-6, 18,-13, 14,4, -14,4)
                poly(GOLD, -15,-10, -8,-3, 0,-15, 8,-3, 15,-10, 12,1, -12,1)
                dot(0, -3, 4, WHITE)
            }
        }
    }

    fun gull(t: Float, left: Boolean, flying: Boolean) {
        shadow(33)
        c.scale(if (left) -1f else 1f, 1f)
        val kick = sin(t * 9) * 6
        for (s in -1..1 step 2) line(s*8, -15, s*(8+kick), -1, 6, 0xe58022)
        at(0, -27 - abs(kick) - if (flying) 8 else 0) {
            poly(INK, -20,0, -44,-12, -32,7, -19,10)
            oval(0, 1, 31, 20, 0x8caaba)
            oval(1, -1, 30, 18, WHITE)
            at(-11, -3, angle = if (flying) sin(t * 25) * 53 else -12f) {
                oval(-7, 0, 20, 10, 0x9eb6ca)
                oval(-13, -4, 17, 8, 0xd2e4ee)
            }
            dot(17, -15, 19, WHITE)
            poly(0xf69720, 30,-14, 51,-8, 30,-5)
            dot(24, -17, 4, INK)
            dot(25, -19, 1.5, WHITE)
            if (flying) line(18,-25, 27,-22, 3, INK)
        }
    }

    fun buddy(t: Float, left: Boolean, moving: Boolean) {
        shadow(29)
        c.scale(if (left) -1f else 1f,1f)
        val paddle = if (moving) 6*sin(t*14) else 0f
        for (s in -1..1 step 2) oval(s*15+paddle, -4, 10, 7, 0x219a78)
        oval(-4, -15, 26, 20, 0x126465)
        oval(-4, -17, 23, 17, 0x28ab88)
        oval(-8, -23, 13, 7, 0x76df91)
        line(-29, -12, 14, -12, 5, 0xffef9e)
        at(22, -19 + 2*sin(t*4)) {
            dot(0,0,16,0x60ca80)
            dot(6,-3,6,WHITE)
            dot(7,-3,4,INK)
            dot(6,-5,1.5,WHITE)
            oval(2,5,4,2,0xff9a83)
        }
    }

    fun ball() {
        dot(0, 0, 28, WHITE)
        for (i in 0..2) c.drawArc(-27f, -27f, 27f, 27f, i * 120f, 61f, true,
            color(when (i) { 0 -> RED; 1 -> GOLD; else -> 0x31bfd3 }))
        dot(0, 0, 6, WHITE)
        oval(-10, -12, 7, 4, WHITE, 166)
    }
}
