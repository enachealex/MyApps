package com.family.kidview.pier

import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.LruCache
import androidx.core.graphics.createBitmap
import kotlin.math.*
import kotlin.random.Random

/** Keep only the tiles around the camera, never a full-resolution bitmap of the whole bay. */
internal class BayScenery {
    private val tiles = object : LruCache<Place, Bitmap>(6) {
        override fun create(key: Place): Bitmap {
            val tile = createBitmap(1520,1080)
            val art = PierArt(Canvas(tile))
            with(art) { at(760,600) { terrain(key) } }
            return tile
        }
    }

    fun paint(art: PierArt, game: BayGame, cx: Float, cy: Float, halfWidth: Float, halfHeight: Float) = with(art) {
        box(-55,-55,BayMap.WIDTH+110,142,0,0xb5e6f5)
        for (place in Place.entries) {
            val p = place.point
            if (abs(p.x-cx) > 760+halfWidth+1 || abs(p.y-60-cy) > 540+halfHeight+1) continue
            c.drawBitmap(tiles.get(place),p.x-760,p.y-600,null)
        }
        if (game.evening) box(0,0,BayMap.WIDTH,BayMap.HEIGHT,0,0x191451,111)
        for (place in Place.entries) {
            val p = place.point
            if (!game.foundLantern(place) && abs(place.lantern.x-cx)<halfWidth+80 &&
                abs(place.lantern.y-cy)<halfHeight+110) {
                at(place.lantern.x,place.lantern.y) {
                    shadow(23)
                    at(0,-35+sin(game.time*3)*6) {
                        dot(0,0,53+sin(game.time*4)*6,GOLD,99)
                        ring(0,-22,13,5,INK)
                        box(-16,-29,32,60,7,INK)
                        box(-24,-22,48,44,14,RED)
                        oval(0,0,16,22,GOLD)
                        star(0,0,14,CREAM)
                        star(32,-23,9+sin(game.time*5)*4,WHITE,4)
                    }
                }
            }
            if (abs(p.x-cx) > halfWidth+500 || abs(p.y-cy) > halfHeight+500) continue
            at(p.x,p.y) { landmark(place,game) }
        }
    }
}

private fun PierArt.terrain(place: Place) {
    val random = Random(40+place.ordinal)
    val snow = place == Place.RIDGE || place == Place.STARS || place==Place.KITE
    val city = place == Place.POST || place == Place.GARAGE || place==Place.CLOCK
    val ground = when {
        snow -> 0xd5f2f5
        city -> 0xd4bf94
        place == Place.FARM -> 0xc9c571
        place == Place.WOODS -> 0x96b66a
        place == Place.BLOOM -> 0xbbdf80
        place == Place.MOTH -> 0x79bd91
        place == Place.YARD -> 0xe0c39f
        place == Place.BEACON -> 0x85cdba
        else -> 0xafc375
    }
    box(-760,-600,1520,1080,0,ground)
    if(!city) {
        for(i in -10..10) {
            val x=i*79
            val y=275+57*sin(i*0.75f+place.ordinal)
            line(x,y,x+80,275+57*sin((i+1)*0.75f+place.ordinal),73,if(snow) WHITE else 0xe2cb8c,190)
            if(i%3!=0 && abs(x-344)>175 && abs(x)>185)
                at(x+random.nextInt(-30,31),y-65,0.5f+random.nextFloat()*0.51f) { tree(snow,place==Place.FARM) }
        }
    }
    repeat(74) {
        val x = random.nextInt(-696,697)
        val y = random.nextInt(-536,410)
        oval(x,y,random.nextInt(16,105),random.nextInt(14,59),WHITE,36)
    }
    if (city) {
        for (i in -9..9) for (j in -7..5)
            box(i*80,j*80,76,76,9,0xffeacd,113)
    }
    if (place.row == 2) {
        box(-760,368,1520,112,0,0xffd38e)
        box(-760,397,1520,83,0,CREAM)
        box(-760,408,1520,72,0,0x4ad6cc)
        repeat(32) {
            val x = random.nextInt(-750,740)
            val y = random.nextInt(418,476)
            line(x,y,x+25,y,5,WHITE,105)
        }
    }
    if (place.row == 0) {
        box(-760,-600,1520,180,0,0xb5e6f5)
        for (i in -4..4) {
            val x = i * 190
            val y = -532 - random.nextInt(56)
            poly(0x86abab,x-155,-420,x,y,x+155,-420)
            poly(0x557b92,x+18,-420,x,y,x+155,-420)
            poly(WHITE,x-50,y+55,x,y,x+50,y+54,x+9,y+40,x-17,y+55,x-32,y+39)
        }
        for (i in -7..7) {
            val x = i*110
            oval(x,-413,122,30,ground)
            at(x,-396,0.42f) { tree(snow) }
        }
    }
    repeat(235) {
        val x = random.nextInt(-740,740)
        val y = random.nextInt(if(place.row==0) -389 else -545,353)
        if (snow || city) dot(x,y,random.nextInt(2,6),WHITE,171)
        else {
            line(x-5,y-7,x,y,4,0x3a9b62,148)
            line(x,y,x+5,y-10,4,0x3a9b62,148)
            if (it%5==0) dot(x+4,y-9,6,if (it%2==0) GOLD else CREAM)
        }
    }

    // Through streets meet at the same offsets used by the route planner.
    val north = if (place.row==0) -390 else -600
    val south = if (place.row==2) 257 else 480
    for ((width,color) in listOf(190 to 0xdacba5,166 to 0x63605d,148 to 0x7f7c73)) {
        line(344,north,344,south,width,color)
        line(if (place.col==0) -595 else -760,0,if(place.col==4) 578 else 760,0,width,color)
    }
    for (i in -7..6) if (i*100 in north..south && i !in -1..0)
        line(344,i*100,344,i*100+44,5,CREAM,190)
    for (i in -8..7) {
        val x=i*100 + 42
        if ((place.col==0 && x < -600) || (place.col==4 && x>570) || i in 2..4) continue
        line(x,0,x+43,0,5,CREAM,190)
    }
    for (i in -3..3) box(198,i*21-6,39,11,2,CREAM,185)
    blockDetails(place)
    box(-180,-284,361,194,26,if(snow) WHITE else 0xf3bf72)
    for (i in -3..3) box(i*47-22,-133,41,34,4,0xffe7b7)

    if (place == Place.LAKE) {
        oval(-453,-323,286,214,0xffedbc)
        oval(-453,-323,270,201,0x40c3c6)
        oval(-453,-324,240,169,0x29a1c4)
        repeat(37) {
            val x = random.nextInt(-635,-271)
            val y = random.nextInt(-440,-205)
            if (it%6 == 0) {
                oval(x,y,28,13,0x2c8e67)
                star(x,y-5,12,0xfaaacc)
            } else line(x,y,x+23,y,5,0xb7f2f1)
        }
        for (i in 0..8) box(-478+i*28,-337,26,66,4,0xc8884f)
    }
    for (i in 0..36) {
        val x = random.nextInt(-718,718)
        val y = random.nextInt(-475,344)
        if(y>148 && x in -680..130) continue
        if(place.east && (y>100 || x< -180 && y> -328)) continue
        if (place.row==0 && y< -316 || abs(x)<240 && y<208 || abs(x-344)<131 || abs(y)<159 ||
            place==Place.LAKE && x<0 && y<0 || place==Place.FERRY && abs(x)<162) continue
        at(x,y,random.nextFloat()*0.45f+0.59f) { tree(snow,place==Place.FARM) }
    }
    for (x in listOf(-333,-247,535,640)) {
        if (place==Place.LAKE && x<0 || place.east && x<0) continue
        at(x,-187,if(x%2==0) 0.81f else 1.12f) { tree(snow,place==Place.FARM) }
    }
    if (place==Place.FERRY) for (i in 0..14) box(-81,125+i*24,162,22,3,0xba754d)
    if (place==Place.WOODS) for (x in -4..4) {
        at(x*134,281 + 32*cos(x.toFloat())) {
            box(-6,-19,12,22,4,CREAM)
            oval(0,-20,16,9,RED)
            dot(3,-24,3,WHITE)
        }
    }
}

private fun PierArt.landmark(p: Place, game: BayGame) {
    val t = game.time
    signal(p,t)
    if (p == Place.HOME) {
        at(0,-165) { cabin(game.level,roofColors[game.paint],game.evening,game.lanterns) }
        line(-182,-114,-182,-160,9,0x884733)
        box(-202,-181,41,29,7,RED)
        line(-191,-170,-175,-170,4,CREAM)
    } else {
        at(0,-165) { shop(p) }
    }
    // Lamps frame the way in.
    for (s in -1..1 step 2) {
        at(194*s,-103) {
            line(0,0,0,-82,7,INK)
            if (game.evening) dot(0,-84,48+sin(t*3)*3,GOLD,70)
            box(-13,-103,26,31,5,INK)
            box(-9,-99,18,21,4,if (game.evening) GOLD else CREAM)
            poly(INK,-18,-102,0,-116,18,-102)
        }
    }
    at(0,-90) {
        val close=game.player.distance(p.point)<285 && game.driving==null
        box(-44,-23,88,25,6,if(close) GOLD else CREAM)
        poly(INK,-11,-5,0,-18,11,-5)
    }
    val label = p.title
    val width = label.length*13+48
    at(0,138) {
        box(-width/2,-18,width,39,12,0x704128)
        box(-width/2,-23,width,39,12,CREAM)
        text(label,0,5,23,INK)
        if(!p.east && p!=Place.HOME && game.job==null && game.play==null) {
            box(-93,18,186,39,12,INK)
            text(p.activity,0,45,21,GOLD)
        }
        if (game.badges and p.badge != 0) star(width/2,-6,21,GOLD)
    }
    if (p==Place.STARS || p==Place.WOODS || p==Place.RIDGE) {
        for (i in 0..27) {
            val x = (i*233%1160)-580
            val y = if (p==Place.RIDGE) ((i*95+t*48)%750)-440 else (i*153%750)-440+sin(t+i)*9
            dot(x,y,3+sin(t*3+i),if(p==Place.WOODS) 0xfffd83 else WHITE)
        }
    }
}

internal fun PierArt.shop(place: Place) {
    Gear.byDistrict[place]?.let { return eastBuilding(it) }
    val roof = when(place) {
        Place.RIDGE -> 0x148a96
        Place.FARM -> 0x874036
        Place.STARS -> 0x5954a4
        Place.WOODS,Place.LAKE -> 0x277e63
        Place.GARAGE -> 0xe3484f
        Place.POST -> 0x346ab1
        else -> 0x1688af
    }
    oval(0,4,152,31,INK,50)
    box(-123,-143,246,145,9,if(place==Place.FARM) 0xd75044 else 0xffd79c)
    box(-122,-20,244,22,3,0xb97155)
    if (place==Place.GARAGE) {
        box(-96,-103,192,105,5,INK)
        repeat(4) { box(-91,-96+it*19,182,16,1,0x94b4c5) }
        for (i in -5..5) for (j in 0..1)
            box(i*20-10,-124+j*10,20,10,0,if((i+j)%2 == 0) WHITE else INK)
        for (x in listOf(-123,122)) dot(x,-6,23,INK)
    } else {
        for (s in -1..1 step 2) {
            box(81*s-27,-99,54,63,4,CREAM)
            box(81*s-22,-94,44,52,4,0x65c1c8)
            line(81*s,-93,81*s,-42,4,WHITE)
            line(81*s-22,-66,81*s+22,-66,4,WHITE)
        }
        box(-41,-94,82,96,7,CREAM)
        box(-35,-89,70,91,4,roof)
        if (place == Place.FARM) {
            line(-29,-82,29,-8,8,CREAM)
            line(-29,-8,29,-82,8,CREAM)
        } else {
            box(-23,-78,46,35,4,0x93dce0)
            dot(23,-26,4,GOLD)
        }
    }
    when (place) {
        Place.STARS -> {
            oval(0,-142,115,92,0x514996)
            oval(-8,-150,100,82,0x827dd0)
            line(0,-174,91,-252,39,INK)
            line(0,-177,90,-253,28,0x8399b6)
            line(76,-269,107,-236,12,GOLD)
            star(-47,-184,24,GOLD)
        }
        Place.FARM,Place.RIDGE,Place.WOODS -> {
            poly(roof,-150,-126,-86,-208,0,-240,86,-208,150,-126)
            if (place==Place.RIDGE) {
                poly(WHITE,-150,-126,-86,-211,0,-250,86,-211,150,-126,35,-181,0,-171,-39,-191)
                for (s in -1..1 step 2) line(-21*s,-201,21*s,-137,9,RED)
            } else if (place==Place.FARM) {
                dot(0,-174,22,RED)
                oval(11,-199,14,7,0x81d16a)
            } else at(0,-142,0.54f) { tree(false) }
        }
        else -> {
            box(-140,-173,280,50,8,roof)
            box(-141,-130,282,9,4,CREAM)
            if (place==Place.POST) {
                box(-55,-196,110,64,7,CREAM)
                line(-52,-192,0,-153,6,RED)
                line(52,-192,0,-153,6,RED)
            } else if (place == Place.LAKE) at(0,-153,1.2f) { fish(0xf58640) }
            else if (place == Place.GARAGE) text("PIT LANE",0,-139,30,WHITE)
            else {
                ring(0,-165,29,16,WHITE)
                for (i in 0..3) at(0,-165,angle=i*90f) { box(-9,-38,18,17,3,RED) }
            }
        }
    }
}

internal fun PierArt.fish(color: Int) {
    poly(color,-19,0,-45,-18,-45,18)
    oval(0,0,31,19,color)
    oval(0,9,22,8,CREAM,155)
    dot(16,-4,6,WHITE)
    dot(17,-4,4,INK)
    line(-8,-12,-8,1,5,WHITE,160)
}
