package com.family.kidview.pier

import kotlin.math.abs

/** The first four hat numbers also occur in older cabin saves. */
internal enum class Piece(val title:String,vararg val choices:String) {
    HAT("Hat","No hat","Trail cap","Chef hat","Wool hat","Cowboy","Daisy","Crown"),
    TOP("Top","Fur","Sea stripes","Sun hoodie","Berry plaid","Night star","Leaf vest","Cloud tee"),
    LEGS("Bottoms","Bare","Jeans","Trail shorts","Purple pants","Overalls","Beach shorts"),
    FEET("Shoes","Bare feet","Red sneakers","Rain boots","High tops","Hiking boots","Mint sneakers"),
    EYES("Glasses","None","Sunglasses","Round specs","Pink shades","Goggles"),
    NECK("Scarf","Red scarf","None","Ocean","Buttercup","Lilac","Mint"),
    PACK("Bag","Tangerine","Sky blue","Honey","Berry","Lilac","Forest")
}

internal data class Look(val parts:List<Int> = List(Piece.entries.size) { 0 }) {
    val hat get()=parts[0]
    val top get()=parts[1]
    val legs get()=parts[2]
    val shoes get()=parts[3]
    val eyes get()=parts[4]
    val scarf get()=parts[5]
    val bag get()=parts[6]
    fun change(piece:Piece,n:Int)=Look(parts.toMutableList().apply { set(piece.ordinal,n) })
    fun save()=parts.joinToString(",")
    companion object {
        val basic=Look()
        fun load(raw:String?,hat:Int=0):Look {
            val words=raw?.split(',')
            return Look(Piece.entries.map { piece ->
                words?.getOrNull(piece.ordinal)?.toIntOrNull()?.takeIf { it in piece.choices.indices }
                    ?: if(piece==Piece.HAT && hat in piece.choices.indices) hat else 0
            })
        }
    }
}

internal val shirts=intArrayOf(0x844529,0x197aa2,0xf39b26,0xd43d60,0x5b4099,0x238769,0xeee7c9)
internal val trousers=intArrayOf(0x703822,0x315889,0xa06b36,0x693cb2,0x235478,0x128b99)
internal val sneakers=intArrayOf(0xbc794d,0xd93a3d,0xffc02d,0x6047bd,0x82442e,0x36ba91)
internal val scarves=intArrayOf(0xdf5230,0,0x1e98d1,0xffcb31,0xb074d6,0x3bc99f)
internal val bags=intArrayOf(0xcd5b2c,0x2966af,0xbc7420,0xb13561,0x7342a4,0x22644d)
internal val flaps=intArrayOf(0xffab47,0x68cbf2,0xffd04c,0xff7797,0xc699f3,0x75c47c)

internal fun PierArt.specs(i:Int) {
    if(i==0) return
    val color=when(i) { 3->0xff5576;4->0xffc237;else->0x182637 }
    line(-4,0,4,0,3,color)
    for(s in listOf(-1,1)) {
        val x=s*11
        line(s*19,0,s*27,-2,3,color)
        if(i==2) ring(x,0,9,2.5,color)
        else {
            box(x-11,-9,22,18,7,color)
            box(x-8,-6,16,12,5,if(i==4) 0x349ccb else 0x263753)
            line(x-5,-1,x-1,-4,2,WHITE,217)
        }
    }
}

internal fun PierArt.shoe(i:Int) {
    val tint=sneakers[i]
    if(i==2 || i==4) {
        box(-11,-22,21,21,3,tint)
        box(-12,-23,23,6,2,if(i==2) 0xee8e2c else 0x5b3226)
    }
    box(-12,-11,30,15,6,tint)
    oval(14,-3,8,7,tint)
    line(-10,4,19,4,5,if(i==4) INK else CREAM)
    if(i!=2) for(j in 0..1) line(3+j*5,-10,2+j*5,-6,2,CREAM)
}

internal fun PierArt.shirt(i:Int,lean:Float,shoulder:Float,hip:Float,rear:Boolean) {
    val mid=lean*0.5f
    val y=shoulder+21
    when(i) {
        1 -> for(j in 0..2) {
            val x=lean*(1-j*0.33f)
            line(x-20,shoulder+10+j*13,x+20,shoulder+10+j*13,6,CREAM)
        }
        2 -> {
            oval(lean,shoulder-3,32,13,0xe67220)
            line(mid-10,y+10,mid+10,y+10,8,0xe7771c)
            if(!rear) for(s in listOf(-1,1)) line(lean+s*6,shoulder+4,mid+s*9,y,3,CREAM)
        }
        3 -> {
            for(k in -1..1) line(lean+k*15,shoulder+3,k*15,hip,5,0x872746)
            for(k in 0..2) line(mid-20,y+13*k-12,mid+20,y+13*k-12,4,0xff9978)
        }
        4 -> star(mid+5,y,15,GOLD)
        5 -> {
            line(lean,shoulder+3,0,hip,5,CREAM)
            for(k in listOf(-1,1)) box(mid+k*13-7,y,14,13,3,0x155b47)
        }
        6 -> { for(j in -1..1) dot(mid+4+j*7,y+4*abs(j),7,0x66b1dc) }
    }
}
