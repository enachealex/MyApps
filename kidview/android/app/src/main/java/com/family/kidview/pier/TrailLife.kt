package com.family.kidview.pier

import kotlin.math.*

/** A building's roof may overhang the footpath. Only the foundation blocks feet. */
internal class Foundation(thing:Thing) {
    private val p=thing.pos
    private val half=if(thing.icon==Shape.TENT) 112f else 135f
    private val height=if(thing.icon==Shape.TENT) 74f else 116f
    private val left=p.x-half
    private val right=p.x+half
    private val top=p.y-height
    private val bottom=p.y+17
    fun contains(a:Spot)=a.x>left && a.x<right && a.y>top && a.y<bottom
    val corners=listOf(Spot(left-10,top-10),Spot(right+10,top-10),Spot(right+10,bottom+10),Spot(left-10,bottom+10))
    fun crosses(a:Spot,b:Spot):Boolean {
        var start=0f
        var end=1f
        fun interval(lo:Float,hi:Float,x:Float,dx:Float):Boolean {
            if(dx==0f) return x in lo..hi
            val u=(lo-x)/dx
            val v=(hi-x)/dx
            start=max(start,min(u,v))
            end=min(end,max(u,v))
            return start<end
        }
        return interval(left,right,a.x,b.x-a.x) && interval(top,bottom,a.y,b.y-a.y)
    }
}

/** Plan only on a new walk request, never while the player is steering. */
internal fun Zone.detour(from:Spot,to:Spot):List<Spot> {
    fun clear(a:Spot,b:Spot)=walls.none { it.crosses(a,b) }
    if(clear(from,to)) return emptyList()
    val nodes=listOf(from,to)+walls.flatMap { it.corners }
    val previous=IntArray(nodes.size){ -1 }
    val cost=FloatArray(nodes.size){ Float.POSITIVE_INFINITY }
    val visited=BooleanArray(nodes.size)
    cost[0]=0f
    repeat(nodes.size) {
        val i=nodes.indices.filterNot { visited[it] }.minBy { cost[it] }
        visited[i]=true
        for(j in nodes.indices) {
            if(visited[j]) continue
            val d=cost[i]+nodes[i].distance(nodes[j])
            if(d<cost[j] && clear(nodes[i],nodes[j])) { previous[j]=i; cost[j]=d }
        }
    }
    val result=mutableListOf<Spot>()
    var i=previous[1]
    while(i>0) { result.add(nodes[i]); i=previous[i] }
    return result.asReversed()
}

internal fun stream(x:Float)=764f+65*sin(x/194f)+39*cos(x/117f)
internal fun inCreek(p:Spot)=p.x in 515f..1009f && abs(p.y-stream(p.x))<36f && p.x !in 669f..780f

internal class TrailLife {
    class Track {
        var at=Spot(0f,0f)
        var angle=0f
        var age=10f
        var kind=0
    }
    val tracks=List(23){Track()}
    private var foot=0
    private var distance=0f
    var rabbit=Spot(680f,714f)
    var bolt=0f
    var rain=false
    var ripple=0f
    var wet=false
    var deer=Spot(1305f,831f)
    private var lastZone:Zone?=null
    fun advance(w:Wilderness,before:Spot,dt:Float) {
        val z=w.zone
        if(z!=lastZone) {
            lastZone=z; wet=false; distance=0f
            for(track in tracks) track.age=10f
        }
        val p=w.pos
        val t=w.bay.time
        rain=!w.winter && z!=null && !z.indoors && !z.water && w.bay.life.day%4==3
        val inWater=z==Zone.PINES && inCreek(p) || w.swimming
        if(inWater && !wet) ripple=0.9f
        wet=inWater
        ripple=max(0f,ripple-dt)
        for(track in tracks) track.age+=dt
        distance+=before.distance(p)
        if(distance>if(w.vehicle!=null) 21 else 28) {
            distance=0f
            val trace=tracks[foot++%tracks.size]
            val angle=w.heading*PI.toFloat()/180f
            val side=if(foot%2==0) 11 else -11
            trace.at=if(w.vehicle!=null || wet) p else Spot(p.x-sin(angle)*side,p.y+cos(angle)*side)
            trace.age=0f; trace.angle=w.heading
            trace.kind=when { wet -> 1; w.vehicle!=null -> 2; w.winter -> 3; else -> 0 }
        }
        if(z==Zone.PINES || z==Zone.MEADOW) {
            val startled=p.distance(rabbit)<(if(w.bay.field.quiet) 87 else 196) && w.moving
            if(startled) bolt=1.35f
            bolt=max(0f,bolt-dt)
            val home=Spot(704+147*cos(t*0.29f),668+54*sin(t*0.55f))
            val burrow=if(p.x>rabbit.x) Spot(246f,765f) else Spot(1107f,925f)
            rabbit=rabbit.toward(if(bolt>0) burrow else home,dt*(if(bolt>0) 289 else 44))
            deer=deer.toward(if(p.distance(deer)<204 && !w.bay.field.quiet) Spot(1690f,290f)
                else Spot(1154f+179*cos(t*0.18f),841f+104*sin(t*0.32f)),dt*102)
        }
    }
}

internal fun PierArt.creek() {
    for((width,col) in listOf(116 to 0x718a50,101 to 0xe7bd81,81 to 0x78d1c1,60 to 0x409e9b)) {
        for(x in 510..1000 step 10) line(x,stream(x.toFloat()),x+10,stream(x+10f),width,col)
    }
    for(i in 0..28) {
        val x=516+i*17
        val y=stream(x.toFloat())+if(i%2==0) 39 else -39
        oval(x,y,14+i%7,9,0x556b53);oval(x-2,y-4,10+i%6,7,0xaaa88a)
        if(i%3==0) { line(x,y,x-6,y-27,5,LEAF_TONE);line(x,y,x+8,y-21,5,LEAF_TONE) }
    }
    at(726,stream(726f),angle=-6f) {
        box(-58,-84,116,173,5,0x633d2e)
        for(i in 0..7) box(-56,-81+i*21,112,19,3,if(i%2==0) 0xca8647 else 0xda9958)
        for(x in listOf(-56,56)) {
            line(x,-80,x,76,9,0x844b2d)
            for(y in listOf(-79,78)) { dot(x,y,12,0x68432e);dot(x-1,y-5,11,0xebbb78) }
        }
    }
}
private const val LEAF_TONE=0x4d783e

internal fun PierArt.groundLife(w:Wilderness,z:Zone) {
    val t=w.bay.time
    val life=w.trails
    if(z==Zone.PINES) for(i in 0..33) {
        val x=510f+(i*116+t*64)%486
        if(x !in 644f..793f) {
            val y=stream(x)+11*sin(i*3.7f+t)
            line(x,y,x+10+i%10,stream(x+10)+y-stream(x),3,CREAM,151)
        }
    }
    if(life.ripple>0f) at(w.pos.x,w.pos.y) {
        c.scale(1f,0.49f)
        ring(0,0,103-89*life.ripple,6,WHITE,(154*life.ripple).toInt())
    }
    if(!z.indoors && !z.water) {
        for(i in 0..3) {
            val x=(t*24+i*632)%2610-371
            val y=385+i*255
            oval(x,y,270,111,0x284542,21)
            oval(x+153,y-51,132,89,0x284542,16)
        }
        if(life.rain) for(i in 0..17) {
            val x=i*229%1711+26
            val y=i*157%1030+113
            oval(x,y,58,19,0x558889,128)
            oval(x+12,y-2,14+(t*17+i*4)%33,6,0xbddbd8,138)
        }
    }
    for(track in life.tracks) if(track.age<2.4f) {
        val f=1f-track.age/2.4f
        at(track.at.x,track.at.y,angle=track.angle) {
            when(track.kind) {
                1 -> { c.scale(1f,0.55f);ring(0,0,17+track.age*28,4,WHITE,(144*f).toInt()) }
                2 -> for(i in listOf(-1,1)) line(-16,i*17,16,i*17,7,0x4c392e,(109*f).toInt())
                else -> {
                    oval(0,0,12,6,if(track.kind==3) 0x567d97 else 0x5a381c,(91*f).toInt())
                    if(track.age<0.41f) dot(-6,-track.age*87,5+track.age*16,CREAM,(91*(1-track.age/0.41f)).toInt())
                }
            }
        }
    }
    if(z==Zone.MEADOW || z==Zone.PINES) {
        val a=life.rabbit
        val jump=abs(sin(t*if(life.bolt>0) 12 else 5))
        at(a.x,a.y) {
            shadow(25)
            at(0,-15-jump*17,angle=sin(t*6)*9) {
                c.scale(if(w.pos.x<a.x) 1f else -1f,1f)
                dot(-23,-7,11,CREAM);oval(0,0,25,18,0xad7850)
                for(i in listOf(-1,1)) {
                    oval(11*i,-4+jump*16,12,6,0x79503b)
                    at(18+6*i,-26,angle=i*19-14-jump*21) { oval(0,-12,7,23,0xb27c52);oval(0,-14,3,15,0xe5aa91) }
                }
                dot(18,-14,16,0xc28b61);dot(25,-17,4,INK);dot(32,-9,3,WALNUT_TONE)
            }
        }
        at(life.deer.x,life.deer.y,1.07f) {
            shadow(51)
            c.scale(if(w.pos.x<life.deer.x) 1f else -1f,1f)
            for(i in listOf(-1,1)) for(j in listOf(-1,1))
                line(i*23+j*4,-43,i*24+j*9+sin(t*8+j*i)*8,-6,7,WALNUT_TONE)
            oval(0,-46,44,25,0xb16c35);oval(-31,-41,13,15,0xe7bc81)
            for(i in 0..6) dot(i*7-27,-59+i%2*9,3,CREAM)
            at(27,-49,angle=14+cos(t*2)*13) {
                line(0,0,5,-45,19,0xb16c35)
                oval(11,-46,23,17,0xc48b53)
                for(i in listOf(-1,1)) at(3,-54,angle=i*44f) { oval(0,-12,7,18,0x965028) }
                dot(18,-49,4,INK);dot(33,-43,5,WALNUT_TONE)
            }
        }
    }
    if(z==Zone.TOWN && w.trades and (1 shl Shift.EXEC.ordinal)!=0) {
        at(222,423,0.75f) {
            oval(0,0,157,71,0x6a963f)
            for(i in 0..2) at(i*98-97,0,0.8f) { parkItem(i) }
        }
    }
}
private const val WALNUT_TONE=0x55392e

internal fun PierArt.overstory(w:Wilderness,z:Zone) {
    val t=w.bay.time
    val p=w.pos
    if(z==Zone.PINES || z==Zone.MEADOW || z==Zone.ALPINE) {
        for(i in 0..8) {
            val x=when(i){0->98;1->333;2->529;3->894;4->1036;5->1243;6->1383;7->1598;else->1757}+(900-p.x)*0.025f
            val y=when(i){0->520f;1->1188f;2->212f;3->163f;4->1125f;5->539f;6->1179f;7->211f;else->606f}
            if(z.objects.any { abs(it.pos.x-x)<125 && y-it.pos.y in -42f..235f }) continue
            val fade=(hypot(p.x-x,p.y-y+65)/175).coerceIn(0.1f,1f)
            val autumn=w.season==Season.LEAVES && !w.winter
            at(x,y+(600-p.y)*0.024f,0.94f,2*sin(t+i)) {
                oval(0,1,85,25,0x1f382a,(56*fade).toInt())
                line(0,0,-4,-144,26,WALNUT_TONE,(255*fade).toInt())
                for(s in listOf(-1,1)) line(0,-39,58*s,-113,14,WALNUT_TONE,(255*fade).toInt())
                for(j in -2..2) {
                    val u=34*j+sin(t*1.4f+j)*5
                    val v=-152+abs(j)*16
                    dot(u,v,46,if(autumn) 0x934728 else 0x264d3a,(255*fade).toInt())
                    dot(u-6,v-15,42,if(w.winter) 0xdce9ea else if(autumn) 0xc7732b else 0x38704c,(255*fade).toInt())
                    oval(u-14,v-41,21,10,if(w.winter) WHITE else if(autumn) 0xe7a238 else 0x609549,(255*fade).toInt())
                }
            }
        }
        for(i in 0..6) {
            val x=647+i*54+42*cos(t*0.53f+i)
            val y=549+87*sin(t*0.64f+i*2.31f)
            if(abs(x-p.x)<74 && y in p.y-193..p.y+12) continue
            val flap=3+6*abs(sin(t*13+i))
            for(j in listOf(-1,1)) oval(x+j*flap,y,flap,6,if(i%2==0) GOLD else 0xfff3d3,204)
            line(x,y-2,x,y+5,3,WALNUT_TONE)
        }
    }
    if(w.trails.rain) {
        box(0,0,1800,1200,0,0x27385b,48)
        for(i in 0..147) {
            val x=(i*127+1860-t*146%1860)%1860
            val y=(i*229+t*622)%1230
            line(x,y,x-6,y+26,2,WHITE,127)
        }
    }
    if(z==Zone.REEF || z==Zone.GROTTO || z==Zone.CANAL) {
        for(i in 0..6) {
            val x=i*298+sin(t*0.5f+i)*22
            line(x,0,x-242,1192,108,0xc9f6ef,14)
        }
        if(z!=Zone.REEF) {
            for(j in 0..2) dot(p.x,p.y-42,87+j*58,0xffdf75,17)
            for(i in 0..18) dot((73*i)%1780,641+458*cos(i+t*0.32f),2+i%3,0xe9e6ac,124)
        }
    }
}
