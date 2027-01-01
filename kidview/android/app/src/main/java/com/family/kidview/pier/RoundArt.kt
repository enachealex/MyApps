package com.family.kidview.pier

import kotlin.math.*

/** Activity props stay beside their landmarks. No second view or clock. */
internal class LocalRound(val bay:BayGame,val round:BayRound,at:Spot):LocalPlay(at,560f,330f) {
    private var pressed:Spot?=null
    private var starDrag:Spot?=null
    override val hint get()="${round.hint}  •  ${round.score}/${round.count}"
    override fun press(p:Spot):Boolean {
        if(abs(p.x)>301 || abs(p.y)>190) return false
        if(round.place==Place.STARS && !round.showing && abs(p.y+100)<65 && abs(p.x)<100) starDrag=p
        pressed=p
        return true
    }
    override fun move(p:Spot) {
        val a=pressed ?: return
        if(starDrag!=null) starDrag=p
        if(a.distance(p)>5 || round.gripping) round.drag(p.x/560+0.5f)
    }
    override fun lift(p:Spot) {
        if(starDrag!=null && abs(p.y-26)<60 && abs(p.x)<282) round.tap(p.x/560+0.5f)
        cancel()
    }
    override fun cancel() { pressed=null;starDrag=null;round.letGo() }
    override fun tick(dt:Float) {
        val score=round.score
        round.step(dt)
        if(round.won) {
            bay.play=null
            bay.claimRound(round)
            bay.wild.act(Motion.CHEER)
        } else if(score<round.score) bay.cue?.invoke(Cue.PEARL)
    }
    override fun draw(a:PierArt,t:Float)=with(a) {
        val r=round
        when(r.place) {
            Place.STARS -> {
                for(i in 0..3) at(140*i-210,26) {
                    val lit=r.light==i
                    line(0,0,0,66,10,0x643d30)
                    dot(0,0,58,INK)
                    if(lit) dot(0,0,69,GOLD,155)
                    star(0,0,if(lit) 57 else 45,if(lit) WHITE else 0xae98ec)
                    text((i+1).toString(),0,10,28,INK)
                }
                if(!r.showing) {
                    val p=starDrag ?: Spot(0f,-100f)
                    ring(0,-100,41,5,CREAM)
                    star(p.x,p.y,38,GOLD)
                }
            }
            Place.LAKE -> {
                val x=r.fishX*560-280
                val y=r.fishY-168
                val bob=r.hook*560-280
                val rod=if(r.partnerTurn) 115 else -86
                val shore=if(r.partnerTurn) 138 else 23
                line(shore,155,rod,43,9,INK)
                line(shore,155,rod,43,4,GOLD)
                line(rod,43,bob,109,3,CREAM)
                at(x,y,1.53f,angle=sin(t*6)*12) {
                    fish(listOf(0xffa23e,RED,0x6270d8,GOLD,0x8a6cc3,0xd3e8eb)[r.species])
                }
                if(r.hooked) line(bob,109,x,y,3,if(r.tension>0.75f) RED else CREAM)
                at(bob,109+sin(t*9)*4) {
                    dot(0,0,21,WHITE);box(-22,0,44,16,8,RED);line(0,15,0,32,5,INK)
                }
                box(-105,-152,210,57,14,INK)
                for(i in 0..1) box(-94,-141+i*22,188,13,6,0x475873)
                box(-94,-141,188*r.tension,13,6,if(r.tension>0.75) RED else GOLD)
                box(-94,-119,188*r.reeled,13,6,0x67dab3)
            }
            else -> {
                val ski=r.place==Place.RIDGE
                if(!ski) for(i in -1..1) at(i*182,-93,0.88f) { tree(false,true) }
                val x=r.obstacle*182-182
                val y=r.progress*320-144
                if(ski) {
                    for(i in -1..1) line(i*186,-145,i*186,145,53,WHITE,83)
                    for(s in listOf(-1,1)) {
                        line(x+s*70,y-53,x+s*70,y+7,8,INK)
                        poly(RED,x+s*70,y-53,x+s*32,y-36,x+s*70,y-23)
                    }
                } else if(r.cone) {
                    oval(x,y,23,29,0x70452c)
                    for(i in -1..1) line(x-11,y+i*12,x+11,y+i*12,5,0xcd8654)
                } else at(x,y) { snack(Food.APPLE) }
                at(560*r.across-280,119) {
                    if(ski) {
                        for(i in listOf(-1,1)) line(22*i,-33,22*i,24,12,RED)
                        if(bay.moss) moss(t,t*7,1f,true,w=bay.wild) else pip(t,t*7,true,1f,null,false,false)
                    } else {
                        poly(0xad5734,-56,-34,56,-34,44,19,-44,19)
                        for(i in -2..2) box(i*17-6,-32,12,48,3,0xda8944)
                        box(-58,-36,116,9,2,GOLD)
                        for(i in 0 until r.score) dot(-39+i*15,-35,10,RED)
                    }
                }
            }
        }
    }
}

internal fun BayGame.startRound(place:Place) {
    if(!place.arcade || atPier) return
    val alpine=place==Place.RIDGE && wild.zone==Zone.ALPINE
    if(!alpine && (near!=place && !(place==Place.LAKE && onBank) || wild.zone!=null)) return
    val angler=if(place==Place.LAKE && friends.canFish) friends.pal?.person else null
    val r=BayRound(place,jobs*71+pier.night,angler)
    if(alpine) {
        begin(LocalRound(this,r,Spot(wild.pos.x,wild.pos.y-119)))
        return
    }
    val c=place.point
    val center=when(place) {
        Place.LAKE -> Spot(c.x-453,c.y-323)
        Place.RIDGE -> Spot(c.x-472,c.y-186)
        Place.FARM -> Spot(c.x+422,c.y+226)
        else -> Spot(c.x-320,c.y+210)
    }
    val foot=when(place) {
        Place.RIDGE -> Spot(center.x,center.y+119)
        Place.LAKE -> Spot(center.x,center.y+220)
        else -> Spot(center.x+(if(place==Place.FARM) -282 else 282),center.y+127)
    }
    town.walkTo(foot) {
        if(player.distance(foot)<40 && life.room==null) begin(LocalRound(this,r,center))
    }
}
