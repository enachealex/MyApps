package com.family.kidview.pier

import kotlin.math.*

internal fun PierArt.snack(food: Food) {
    when(food) {
        Food.APPLE -> {
            oval(-10,1,20,27,0xb93a36)
            oval(9,0,21,27,RED)
            oval(-9,-4,20,23,RED)
            line(0,-19,4,-35,6,0x825031)
            oval(13,-31,14,7,0x509843)
            oval(-15,-12,5,8,0xffb7a0)
        }
        Food.LOAF -> {
            box(-32,-21,64,47,21,0xaa5c2e)
            box(-33,-25,66,45,21,0xf5ac42)
            for(i in -1..1) line(i*14+4,-21,i*14-4,-8,6,0xffdf8b)
        }
        Food.BERRY -> {
            oval(-7,-18,22,11,0x49874e)
            oval(16,-27,15,9,0x69bc48)
            for(i in -1..1) {
                val y=if(i==0) 6 else -7
                dot(i*16,y,16,0x393b84)
                dot(i*16,y-3,14,0x6965ce)
                dot(i*16-3,y-8,4,0xb7b4ff)
            }
        }
        Food.CHEESE -> {
            poly(0xffef88,-33,-10,9,-27,33,-11,-11,3)
            poly(GOLD,-33,-10,-11,3,33,-11,33,13,-11,28,-33,16)
            for(i in -1..1) dot(17*i,10-i*4,5,0xe59320)
        }
        else -> {
            oval(1,9,43,23,0x87b9ba)
            oval(0,5,45,24,WHITE)
            box(-32,-18,64,39,12,0xa05233)
            box(-33,-24,66,36,11,0xffcb76)
            box(-26,-20,52,26,7,0xffe7a0)
            if(food==Food.MELT) {
                poly(GOLD,-29,-19,30,-16,19,14,-22,0)
                box(-31,-31,62,28,9,0xe99942)
                for(i in -1..1) line(i*14+4,-27,i*14-3,-11,4,0xb06327)
            } else for(i in -1..1) at(i*14,-7,0.32f) {
                snack(if(food==Food.TOAST) Food.APPLE else Food.BERRY)
            }
        }
    }
}

internal fun PierArt.resident(f: Friend,t: Float) {
    shadow(42)
    val coat = when(f) {
        Friend.JUNE -> 0xffedbf
        Friend.BO -> 0x975035
        Friend.KIT -> 0xe17838
        Friend.NORI -> 0x86503e
    }
    for(s in -1..1 step 2) oval(s*17,-8,15,9,0x633b30)
    at(0,-39+3*sin(t*3+f.ordinal)) {
        for (s in -1..1 step 2) {
            oval(s*30,8,12,18,coat)
            oval(s*30,16,10,9,0xffddac)
        }
        box(-29,-16,58,47,16,f.color)
        if(f==Friend.BO || f==Friend.JUNE) box(-19,-8,38,38,7,CREAM)
        for(i in 0..1) dot(0,8+i*13,4,GOLD)
        at(0,-39) {
            for(s in -1..1 step 2) at(29*s,-25) {
                when(f) {
                    Friend.KIT -> {
                        poly(coat,-16,7,10*s,-33,17,14)
                        poly(0x743435,-9,0,9*s,-27,12,4)
                    }
                    Friend.JUNE -> {
                        oval(0,-13,12,30,coat)
                        oval(0,-15,6,22,0xfaada1)
                    }
                    else -> {
                        dot(0,0,15,coat)
                        dot(0,0,9,0x713d36)
                    }
                }
            }
            oval(0,0,43,35,coat)
            if(f==Friend.KIT) for(s in -1..1 step 2) poly(CREAM,0,15,49*s,-3,37*s,22,0,31)
            oval(0,13,26,16,0xffe0b4)
            for(s in -1..1 step 2) {
                dot(18*s,-3,6,INK)
                dot(18*s-2,-5,2,WHITE)
                oval(s*30,7,6,4,0xeb8575)
            }
            oval(0,7,8,5,INK)
            line(0,14,4,18,3,INK)
            line(4,18,11,14,3,INK)
            when(f) {
                Friend.BO -> {
                    box(-26,-59,52,35,6,WHITE)
                    for(i in -1..1) dot(22*i,if(i==0) -62 else -56,18,WHITE)
                    line(-23,-32,23,-32,4,0xd4dbed)
                }
                Friend.JUNE -> {
                    for(i in 0..4) dot(-26+11*sin(i*1.26f),-27+11*cos(i*1.26f),8,RED)
                    dot(-26,-27,7,GOLD)
                }
                Friend.NORI -> {
                    box(-33,-50,68,29,12,WHITE)
                    box(-35,-35,70,17,8,INK)
                    star(0,-34,10,GOLD)
                }
                Friend.KIT -> {
                    box(-29,-40,58,21,10,TEAL)
                    box(-36,-27,75,11,5,0x105d58)
                }
            }
        }
    }
}

internal fun PierArt.companion(pet: Pet,t: Float,hearts: Int) {
    shadow(32)
    at(-21,-17,angle=sin(t*9)*23) {
        line(0,0,-25,-21,12,pet.coat)
        dot(-26,-22,6,CREAM)
    }
    for(s in -1..1 step 2) oval(s*14,-4,10,6,CREAM)
    at(0,-24+sin(t*6)*1.7f) {
        oval(0,4,23,17,pet.coat)
        box(-23,-5,46,12,6,if(hearts==5) GOLD else RED)
        dot(0,8,5,if(hearts==5) RED else GOLD)
        at(0,-20) {
            val cat=pet==Pet.CAT
            for(s in -1..1 step 2) at(s*21,-13,angle=s*15f) {
                if(cat) {
                    poly(pet.coat,-15,5,0,-23,13,7)
                    poly(0xed939b,-7,0,0,-16,8,0)
                } else oval(s*5,10,13,25,0x8c5233)
            }
            oval(0,0,30,25,pet.coat)
            if(cat) for(i in -1..1) line(8*i,-19,7*i,-12,5,0x595e81)
            oval(0,11,16,11,CREAM)
            oval(0,5,6,4,INK)
            for(s in -1..1 step 2) {
                dot(s*12,-1,5,INK)
                dot(s*12+1,-3,1.8f,WHITE)
                if(cat) line(s*18,10,s*33,7,2,INK)
            }
            if(!cat) box(-5,11,10,10,5,0xed7a71)
        }
    }
}

internal fun PierArt.petAndBall(l: BayLife) {
    val animal=l.pet ?: return
    val p=l.petPos
    at(p.x,p.y) { companion(animal,l.time,l.hearts) }
    l.ball?.let {
        val b=if(l.fetched) Spot(p.x,p.y-32) else it
        at(b.x,b.y-6) {
            dot(0,0,14,RED)
            line(-11,-5,11,5,5,WHITE)
        }
    }
}

internal fun PierArt.outfit(hat: Int, moss: Boolean) {
    at(0,if(moss) -119 else -61,if(moss) 1f else 0.83f) {
        when(hat) {
            1 -> {
                oval(0,-9,35,27,0x259a80)
                box(-36,-9,84,14,7,0x075b62)
                star(0,-19,12,GOLD)
            }
            2 -> {
                box(-31,-36,62,34,9,WHITE)
                for(i in -1..1) dot(23*i,-37,19,WHITE)
                line(-25,-10,25,-10,5,0xccd3ee)
            }
            3 -> {
                oval(0,-10,32,30,0xf26440)
                box(-38,-13,76,17,7,0xb93946)
                dot(0,-43,12,CREAM)
            }
            4 -> {
                box(-27,-38,54,34,12,0xcd8134)
                box(-29,-18,58,12,4,0x82432b)
                oval(0,-6,48,9,0x9d542b)
                line(-43,-11,-33,-6,8,0xf1b856);line(43,-11,33,-6,8,0xf1b856)
                star(0,-16,9,GOLD)
            }
            5 -> {
                oval(0,-10,33,20,0x2d8c60)
                for(i in -1..1) at(i*21,-19+abs(i)*5,0.93f) {
                    for(j in 0..4) at(0,0,angle=j*72f) { oval(0,-8,5,8,CREAM) }
                    dot(0,0,6,GOLD)
                }
            }
            6 -> {
                poly(GOLD,-28,0,-34,-33,-14,-19,0,-41,15,-20,33,-33,28,0)
                box(-30,-7,60,10,4,0xee9721)
                dot(0,-16,6,0xcc2955)
            }
        }
    }
}

internal fun PierArt.plaque(label: String,active: Boolean=false,tone: Int=INK) {
    val w=(label.length*14+40).coerceAtLeast(90)
    box(-w/2,-23,w,45,17,INK,67)
    box(-w/2,-26,w,43,16,if(active) GOLD else tone)
    poly(if(active) GOLD else tone,-10,13,0,27,10,13)
    text(label,0,4,23,if(active) INK else WHITE)
}
