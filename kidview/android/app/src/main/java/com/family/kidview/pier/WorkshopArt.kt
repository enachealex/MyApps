package com.family.kidview.pier

import kotlin.math.*

internal fun PierArt.eastBuilding(g: Gear) {
    val tone=g.color
    oval(0,-2,163,33,INK,51)
    if(g==Gear.TORCH) {
        poly(WHITE,-103,0,-61,-197,61,-197,103,0)
        for(i in 0..1) {
            val y=-164+80*i
            val w=70+17*i
            poly(RED,-w,y,w,y,w+8,y+39,-w-8,y+39)
        }
        box(-65,-237,130,62,6,INK)
        box(-54,-230,108,46,5,0xffdf83)
        for(i in listOf(-1,1)) box(i*18-4,-234,8,59,2,INK)
        poly(RED,-82,-229,0,-277,82,-229)
        box(-30,-68,60,70,8,TEAL)
        dot(13,-36,5,GOLD)
        return
    }
    val roof=when(g) {
        Gear.CAN -> 0x2b815a
        Gear.WRENCH -> 0x293f68
        Gear.SPADE -> 0xba5138
        Gear.CAMERA -> 0x496eaf
        else -> 0x765790
    }
    box(-139,-150,278,149,6,if(g==Gear.SPADE) 0xb56947 else 0xffd494)
    if(g==Gear.CAN || g==Gear.NET) {
        poly(roof,-157,-126,0,-218,157,-126)
        poly(0x80e1cf,-126,-137,0,-202,126,-137)
        line(-62,-134,0,-202,7,roof)
        line(62,-134,0,-202,7,roof)
        for(i in -3..3) box(i*38-17,-124,34,111,3,0xa2eed9)
        for(i in listOf(-112,-65,68,108)) at(i,-14,0.67f) { plant() }
    } else {
        box(-153,-185,306,55,7,roof)
        for(i in -5..5) box(i*26-12,-156,24,34,11,if(i%2==0) CREAM else tone)
        for(i in -1..1 step 2) {
            box(i*83-31,-111,62,77,7,WHITE)
            box(i*83-26,-105,52,66,4,0x87d3df)
            line(i*83,-105,i*83,-39,6,WHITE)
            box(i*83-37,-38,74,11,3,roof)
        }
    }
    box(-39,-102,78,106,6,CREAM)
    box(-31,-96,62,98,4,roof)
    box(-22,-87,44,37,4,0x96d4dc)
    dot(18,-30,5,GOLD)
    at(0,-181) {
        dot(0,0,54,roof)
        dot(0,0,46,CREAM)
        at(0,0,0.82f) { tool(g) }
    }
}

private fun PierArt.displayItem(place:Place,t:Float) {
    when(place) {
        Place.RIDGE -> for(s in listOf(-1,1)) {
            line(42*s,-48,-42*s,54,17,RED)
            line(24*s,-25,33*s,-37,12,WHITE)
        }
        Place.STARS -> {
            for(i in listOf(-1,1)) line(0,0,i*40,51,7,INK)
            line(-44,11,46,-44,34,0x665697)
            line(34,-59,54,-27,14,GOLD)
            star(-49,-34,15,GOLD)
        }
        Place.FARM -> for(i in -1..1) at(38*i,10-abs(i)*12,0.82f) { snack(Food.APPLE) }
        Place.GARAGE -> car(Ride.RACER,0f,false,false,t)
        Place.FERRY -> at(0,0,0.76f) { vessel(Boat.SKIFF,t) }
        Place.LAKE -> at(0,0,1.42f) { fish(0xff8664) }
        Place.WOODS -> { dot(0,0,62,GOLD,100); tool(Gear.TORCH) }
        Place.POST -> {
            box(-55,-35,110,74,7,WHITE)
            line(-51,-32,0,5,7,RED)
            line(51,-32,0,5,7,RED)
        }
        else -> Gear.byDistrict[place]?.let { tool(it) }
    }
}

internal fun PierArt.workroom(l:BayLife) {
    val room=l.room ?: return
    val place=room.district
    val gear=Gear.byDistrict[place]
    val person=l.outing.employee ?: return
    val accent=person.shirt
    val bay=l.bay
    val owns=gear!=null && bay.field.has(gear)
    box(12,38,1176,29,6,accent)
    for(x in listOf(87,364,821,1106)) at(x,306,0.85f) { plant() }
    at(215,280) {
        box(-112,-60,224,102,10,0x955439)
        box(-121,-69,242,33,9,0xffc678)
        for(i in -3..3) box(i*30-12,-29,24,56,3,0xc67c4e)
        at(0,-110) {
            if(gear!=null && !owns) {
                dot(0,0,65,GOLD,99)
                ring(0,0,60,6,GOLD)
            }
            displayItem(place,l.time)
        }
        at(0,-188,0.96f) { plaque(when {
            gear==null -> place.activity
            owns -> "Pack / equip"
            else -> "Take ${gear.title}"
        },gear!=null && !owns) }
    }
    at(600,268) {
        box(-161,-160,322,112,9,0x92492b)
        box(-151,-151,302,95,7,0x1e5354)
        text(place.activity,0,-113,27,CREAM)
        text(if(gear!=null) "${bay.field.count(gear)}/3   ★   ${place.pay} coins" else "${place.pay} coins",0,-77,21,GOLD)
        box(-168,-22,336,89,14,accent)
        box(-176,-39,352,43,12,0xf5bb78)
        box(-153,12,306,44,9,CREAM)
        text("Job desk",0,43,26,INK)
        box(-119,-83,82,51,7,INK)
        box(-111,-76,66,35,4,0x77d2d1)
        star(-78,-59,13,GOLD)
        oval(104,-42,28,17,GOLD)
        box(81,-37,46,8,3,INK)
    }
    at(981,302) {
        box(-97,-163,194,133,4,0x905031)
        box(-88,-154,176,116,3,if(bay.evening) 0x36447a else 0x81d8ec)
        dot(43,-124,19,if(bay.evening) CREAM else GOLD)
        for(i in -2..2) at(i*32,-42,0.42f) { tree(place.row==0) }
        line(0,-156,0,-38,9,CREAM)
        if(person.working) person(person,l.time,true,talking=(bay.play as? Speech)?.neighbor?.person===person)
        else {
            box(-60,-81,120,80,21,0xa16745)
            box(-50,-73,99,67,18,accent)
        }
        if(bay.speaker==null) {
            at(0,-200) { plaque(if(person.working) person.name else "Off shift") }
            if(person.working) at(99,-198) { relationship(bay.town[place],bay.town) }
        }
    }
    for(i in -1..1 step 2) at(600+i*366,662) {
        box(-132,-66,264,90,14,0x89432d)
        box(-136,-83,272,87,14,0xeaa65e)
        for(n in -1..1) at(79*n,-51,0.46f) { displayItem(place,l.time) }
    }
    box(439,684,322,76,13,INK)
    text("EXIT",600,731,28,CREAM)
    for(s in listOf(-1,1)) poly(GOLD,600+s*106,742,600+s*106-13,718,600+s*106+13,718)
}
