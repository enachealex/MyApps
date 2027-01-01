package com.family.kidview.pier

import android.graphics.*
import androidx.core.graphics.createBitmap
import kotlin.math.*
import kotlin.random.Random

/** Paint the non-moving part once per visit, rather than redraw each plank and grain of sand. */
internal fun paintIsland(): Bitmap {
    val land = createBitmap(1440, 1000)
    with(PierArt(Canvas(land))) {
        val random = Random(27)
        fun shore(inset: Int, fill: Int, alpha: Int = 255) {
            val x = 80 + inset
            val y = 96 + inset
            box(x, y, 1440 - 2*x, 1000 - 2*y, 188-inset, fill, alpha)
        }
        shore(-72, 0x70e4ce, 144)
        shore(-42, 0x91efdb)
        shore(-20, 0xd1ffec)
        shore(-10, WHITE)
        shore(-3, 0xf1ae5c)
        shore(5, 0xffce7e)
        shore(22, 0xffe3a2)
        shore(42, 0xffe8af)
        repeat(560) {
            val x = random.nextInt(106, 1334)
            val y = random.nextInt(126, 874)
            if (hypot((x-x.coerceIn(268,1172)).toFloat(), (y-y.coerceIn(284,716)).toFloat()) < 161) {
                oval(x, y, random.nextInt(2, 7), 2, if (it % 2 == 0) WHITE else 0xe29c46, 120)
            }
        }
        // Weathered paths between the three little shops and the movie deck.
        for ((x, y) in listOf(244 to 324, 1190 to 316, 990 to 785)) {
            line(x, y, 720, 517, 94, 0xfff2ca, 157)
            for (i in 1..12) {
                val f = i / 13f
                val offset = if (i % 2 == 0) 7 else -7
                oval(x+(720-x)*f, y+(517-y)*f+offset, 7, 4, 0xd18c41, 103)
            }
        }
        for ((x,y) in listOf(145 to 430, 370 to 240, 519 to 722, 455 to 592, 896 to 235,
            1100 to 495, 1160 to 730, 768 to 855, 1245 to 445, 481 to 291, 865 to 656)) {
            at(x, y, random.nextFloat() * 0.4f + 0.7f, random.nextFloat() * 70) {
                if (x % 2 == 0) {
                    star(0, 3, 19, 0xd59656)
                    star(0, 0, 19, 0xff8b66)
                    star(0, -1, 10, 0xffbe83)
                } else {
                    for (i in -2..2) at(0, 0, angle = i*23f) {
                        oval(0, -8, 5, 11, 0xe5927e)
                        oval(-1, -8, 4, 10, 0xffbcad)
                    }
                }
            }
        }
        for ((x, y) in listOf(178 to 275, 442 to 217, 584 to 164, 1000 to 218, 1270 to 448,
            175 to 751, 469 to 859, 1229 to 778, 510 to 480, 930 to 498)) {
            at(x, y, if (x == 510 || x == 930) 0.83f else 1f) { palm() }
        }
        at(245, 250) { cart() }
        at(1190, 246) { lighthouse() }
        at(1040, 706) { parasol() }
        at(301, 720) { castle() }
        at(720, 488) { deck() }
        for ((x, y) in listOf(334 to 557, 791 to 218, 1158 to 605, 580 to 731, 556 to 255, 403 to 755,
            1255 to 575, 1040 to 273, 208 to 789, 398 to 355, 1033 to 844, 266 to 442)) {
            at(x, y, 0.6f + random.nextFloat() * 0.5f) { grass() }
        }
    }
    return land
}

private fun PierArt.grass() {
    oval(0, 0, 29, 6, 0x724121, 37)
    for (i in -2..2) at(0, 0, angle = i*30f) {
        oval(0, -9, 5, 14, if (i % 2 == 0) 0x7bc555 else 0x36aa75)
    }
    dot(9, -10, 5, CREAM)
    dot(9, -10, 2, GOLD)
}

private fun PierArt.palm() {
    oval(16, 0, 55, 14, 0x6a3818, 47)
    line(0, -6, -10, -67, 24, 0x995634)
    line(-10, -66, 4, -107, 21, 0x995634)
    for (i in 0..7) at(if (i < 5) -i*2 else -10+(i-5)*4, -11-i*13, angle = if (i < 5) -8f else 16f) {
        box(-10,-7, 19,12, 4, 0xcf8344)
        box(-10,-7, 8,12, 4, 0xe69c52)
    }
    at(4,-103) {
        for (i in 0..6) at(0,0,0.92f + (i%3)*0.09f, i*51f) {
            poly(0x13816b, 0,0, 18,-22, 48,-29, 72,-13, 88,13, 62,4, 58,-4,
                55,5, 35,6, 30,-4, 28,8)
            poly(if (i%2==0) 0x45c570 else 0x83d858, 0,0, 17,-24, 49,-32, 72,-17, 88,13, 56,-12, 30,-11)
        }
        dot(0, 3, 14, 0x206e4e)
        for (s in -1..1 step 2) {
            dot(10*s, 6, 11, 0x97512c)
            dot(10*s-3, 2, 6, 0xe5984c)
        }
    }
    grass()
}

private fun PierArt.cart() {
    shadow(82)
    box(-61,-114,122,90,9,0xb94835)
    box(-54,-108,108,60,6,0x68c7c2)
    for (i in -3..3) dot(i*14,-61,11,0xffe986)
    box(-67,-60,134,46,7,0xe24d39)
    box(-70,-66,140,10,5,CREAM)
    for (s in -1..1 step 2) {
        dot(s*44,-9,17,INK)
        dot(s*44,-9,10,WHITE)
        dot(s*44,-9,5,RED)
    }
    for (i in -3..3) {
        val stripe = if (i%2==0) CREAM else RED
        box(i*21-11,-129,22,30,6,stripe)
        dot(i*21,-101,11,stripe)
    }
    star(0,-37,16,GOLD)
}

private fun PierArt.lighthouse() {
    shadow(66)
    poly(0xb74336, -57,0, -32,-154, 32,-154, 57,0)
    poly(0xf4624b, -51,-4, -30,-152, 16,-152, 30,-4)
    for (i in 0..1) {
        val w = 54-i*11
        val y = -20-i*69
        poly(CREAM, -w,y, -w+5,y-33, w-5,y-33, w,y)
    }
    box(-14,-37,28,37,10,INK)
    box(-43,-190,86,48,5,INK)
    box(-31,-186,62,37,5,GOLD)
    dot(0,-166,14,0xfffbab)
    box(-51,-151,102,10,4,INK)
    poly(RED, -50,-190, 0,-224, 50,-190)
    dot(0,-223,7,GOLD)
    grass()
}

private fun PierArt.parasol() {
    oval(12,0,82,28,0x6d3930,48)
    at(-58, -21, 1f, -16f) {
        box(-31,-44,62,98,3,WHITE)
        for (i in 0..4) box(-30,i*19-41,60,10,1,0x46bbc0)
    }
    line(0,6,0,-92,10,0x9c623e)
    at(0,-88) {
        c.scale(1f,0.65f)
        for (i in 0..9) at(0,0,1f,36f*i) {
            val fabric = if (i%2 == 0) 0x10afb1 else CREAM
            poly(fabric, 0,0, -27,-79, 27,-79)
            dot(0,-76,26,fabric)
        }
        dot(0,0,10,GOLD)
    }
}

private fun PierArt.castle() {
    shadow(89)
    for (i in -1..1) at(i*48, if (i==0) -27 else 0) {
        box(-27,-61,54,64,5,0xe59a46)
        box(-24,-61,38,59,4,0xfdb95d)
        for (j in -1..1) box(j*20-7,-72,15,18,2,0xfdb95d)
        box(-7,-48,14,18,6,0xb36b36)
    }
    box(-31,-45,62,49,2,0xffc969)
    box(-16,-32,32,36,16,0xb36b36)
    line(0,-100,0,-151,5,0x914535)
    poly(RED, 0,-148, 50,-137, 0,-123)
}

private fun PierArt.deck() {
    oval(0, -6, 188, 68, 0xa75d30, 64)
    box(-173,-139,346,212,12,0x974f33)
    for (i in 0..10) {
        val x = -172+i*31
        box(x,-142,30,204,4, if (i%2==0) 0xe49458 else 0xf6b069)
        line(x+4,-135,x+4,48,2,0xffcc85)
        dot(x+15,49,2,0x9e6240)
    }
    for (s in -1..1 step 2) {
        box(150*s-12,-184,24,177,6,0x8e4c31)
        box(150*s-8,-182,9,172,5,0xc97740)
        dot(150*s,-184,14,0xfff4bc)
        dot(150*s,-184,9,GOLD)
        for (i in 0..5) {
            val x = s*(150+i*21)
            val y = -176+i*10+i*i*2
            line(x,y,x+s*21,y+12+i*4,3,0x87653e)
            poly(when(i%3){0->RED;1->TEAL;else->GOLD}, x,y, x+s*18,y+10+i*3, x-3,y+28+i*3)
        }
    }
    box(-133,-195,266,160,13,0x75374b)
    box(-125,-187,250,143,8,INK)
    box(-114,-177,228,122,4,CREAM)
    for (s in -1..1 step 2) {
        for (i in 0..2) box(s*(107+i*10)-7,-189,14,147,7, if(i%2==0) 0xd83849 else 0xfa5350)
        line(101*s,-103,133*s,-103,6,GOLD)
        box(117*s-20,-45,40,58,5,INK)
        dot(117*s,-7,14,0x65809a)
        dot(117*s,-7,8,INK)
        dot(117*s,-32,6,0x65809a)
    }
    box(-138,-205,276,27,12,0xca3e44)
    for (i in -7..7) dot(i*17,-192,5,0xffea8e)
}
