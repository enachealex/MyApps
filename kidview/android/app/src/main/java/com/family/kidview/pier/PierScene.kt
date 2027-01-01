package com.family.kidview.pier

import android.content.Context
import android.graphics.Canvas
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import androidx.core.graphics.withClip
import kotlin.math.*

/** A single finger can tap a destination or steer from anywhere. Releasing a drag hides Pip. */
internal class PierScene(context: Context) : View(context) {
    lateinit var world: BayGame
    private val game get() = world.pier
    private val art = PierArt()
    private val island by lazy { paintIsland() }
    private val scenery = BayScenery()
    private val landscape = ValleyLandscape()
    private val dp = resources.displayMetrics.density
    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private val markers = mutableMapOf<Spot, Spot>()
    private var scale = 1f
    private var tx = 0f
    private var ty = 0f
    private var down = Spot(0f,0f)
    private var finger = down
    private var dragging = false
    private var held = false
    private var workingTouch=false
    private var toolOwner:ShiftPlay?=null
    private var toolSite:WorkSite?=null
    private var activeProp:LocalPlay?=null
    private var talkingOnDown:Speech?=null
    private var usingTool:ToolUse?=null
    private var last = 0L
    var playing = false
        set(value) {
            if (field == value) return
            field = value
            last = 0L
            if (!value) cancelTouch()
            invalidate()
        }
    var onStatus: () -> Unit = {}
    var onSpeaker:(Int,Int)->Unit={ _,_ -> }

    init {
        contentDescription = "Lantern Bay. Tap to move, or drag to steer."
    }

    private fun cancelTouch() {
        talkingOnDown=null
        activeProp?.cancel()
        activeProp=null
        toolOwner?.cancel()
        toolOwner=null
        toolSite=null
        world.wild.course?.cancel()
        dragging = false
        held = false
        workingTouch=false
        usingTool=null
        if(world.play==null) world.stop()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!playing) return false
        finger = Spot(event.x, event.y)
        val course=world.wild.course
        fun local(x:Float,y:Float)=Spot((x-tx)/scale,(y-ty)/scale)
        val here=local(finger.x,finger.y)
        if(event.actionMasked==MotionEvent.ACTION_DOWN) {
            talkingOnDown=world.speaker
            activeProp=if(world.play!=null) world.play?.takeIf { it.press(it.local(here)) }
                else world.town.festivalTouch(here)
            toolOwner=world.wild.duty?.takeIf { it.takes(it.site.here(here)) }
            toolSite=toolOwner?.site
            usingTool=world.field.interaction?.takeIf { here.distance(it.center)<185 }
        }
        activeProp?.let { obj ->
            if(world.play===obj || obj is FairGesture) when(event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    parent.requestDisallowInterceptTouchEvent(true)
                    world.wild.act(Motion.REACH)
                }
                MotionEvent.ACTION_MOVE -> {
                    for(i in 0 until event.historySize)
                        obj.move(obj.local(local(event.getHistoricalX(i),event.getHistoricalY(i))))
                    obj.move(obj.local(here))
                }
                MotionEvent.ACTION_UP -> obj.lift(obj.local(here))
                MotionEvent.ACTION_CANCEL -> obj.cancel()
            }
            if(event.actionMasked==MotionEvent.ACTION_UP || event.actionMasked==MotionEvent.ACTION_CANCEL) activeProp=null
            return true
        }
        usingTool?.let { tool ->
            when(event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    parent.requestDisallowInterceptTouchEvent(true)
                    tool.press(here)
                    world.wild.act(Motion.REACH)
                }
                MotionEvent.ACTION_MOVE -> {
                    for(i in 0 until event.historySize) tool.move(local(event.getHistoricalX(i),event.getHistoricalY(i)))
                    tool.move(here)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { tool.lift(); usingTool=null }
            }
            return true
        }
        val session=toolOwner
        val site=toolSite
        if(session!=null && site!=null) {
            val p=site.here(here)
            if(event.actionMasked==MotionEvent.ACTION_DOWN) {
                parent.requestDisallowInterceptTouchEvent(true)
                world.stop()
                session.press(p)
            } else if(event.actionMasked==MotionEvent.ACTION_MOVE && world.wild.duty===session) {
                for(i in 0 until event.historySize)
                    session.move(site.here(local(event.getHistoricalX(i),event.getHistoricalY(i))))
                session.move(p)
            } else if(event.actionMasked==MotionEvent.ACTION_UP || event.actionMasked==MotionEvent.ACTION_CANCEL) {
                if(event.actionMasked==MotionEvent.ACTION_UP && world.wild.duty===session) session.release(p)
                else session.cancel()
                toolOwner=null
                toolSite=null
            }
            return true
        }
        if(event.actionMasked!=MotionEvent.ACTION_DOWN && workingTouch && course==null) {
            held=false; dragging=false
            return true
        }
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent.requestDisallowInterceptTouchEvent(true)
                down = finger
                workingTouch=course!=null
                held = true
                world.stop()
            }
            MotionEvent.ACTION_MOVE -> if(held) {
                if(finger.distance(down)>slop) {
                    dragging=true
                    course?.control((finger.x-down.x)/scale,(finger.y-down.y)/scale)
                }
            }
            MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_CANCEL -> cancelTouch()
            MotionEvent.ACTION_UP -> {
                if(held && course!=null) {
                    if(dragging && course.aiming) course.control((finger.x-down.x)/scale,(finger.y-down.y)/scale)
                    if(course.release()) world.wild.act(Motion.THROW)
                } else if (held && !dragging) {
                    val pin = markers.minByOrNull { it.key.distance(finger) }
                    val p = Spot((finger.x - tx) / scale, (finger.y - ty) / scale)
                    val facing=when {
                        world.wild.zone!=null -> world.wild.face
                        world.life.room!=null -> world.life.outing.face
                        else -> world.face
                    }
                    val pack=Spot(world.here.x-21*facing,world.here.y-82)
                    if(world.moss && !world.atPier && world.driving==null && world.wild.vehicle==null &&
                        world.life.room!=Room.SEA && !world.field.throwing && !world.wild.challenge && pack.distance(p)<37) {
                        world.openPack(recipient=talkingOnDown)
                    } else if (pin != null && pin.key.distance(finger) < 31 * dp && !world.field.throwing) {
                        if (world.atPier) game.goTo(pin.value)
                        else if(world.wild.zone!=null) world.tap(pin.value)
                        else if(world.life.room!=null) world.followStory()
                        else world.visit(pin.value)
                    } else world.tap(p)
                    performClick()
                } else world.stop()
                dragging = false
                held = false
            }
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    override fun onDraw(canvas: Canvas) {
        // AndroidView can draw outside its bounds, including over the Compose pause button.
        canvas.clipRect(0, 0, width, height)
        val now = System.nanoTime()
        if (playing && last != 0L) {
            if (dragging && world.wild.course==null) {
                val dx = finger.x - down.x
                val dy = finger.y - down.y
                if(hypot(dx,dy)<=slop) world.stop()
                else if(world.wild.zone!=null) world.steer(dx/dp,dy/dp)
                else world.steer(dx,dy)
            }
            toolOwner?.let { it.aimVan((finger.x-tx)/scale,(finger.y-ty)/scale) }
            world.step(((now - last) / 1e9f).coerceIn(0f, 0.05f))
            onStatus()
        }
        last = now
        val w = width.toFloat()
        val h = height.toFloat()
        val area=world.life.room
        scale = max(min(w,h) / 630, min(max(w,h) / 1260, min(w,h) / 470))
        // Keep the camera still near the coast, but leave room for the controls.
        fun camera(p: Float, extent: Float, world: Float): Float {
            val margin = min(world/2, extent/(2*scale) - if(this.world.wild.zone==null) 46 else 0)
            return extent/2 - p.coerceIn(margin, world-margin) * scale
        }
        val wild=world.wild
        val outdoor=if(area==null && !world.atPier && wild.course==null) WorldRoads.land(wild.zone) else null
        if(wild.zone!=null) {
            scale=max(max(w/1800,h/1200),min(w/972,h/650))
            var centerX=wild.pos.x
            var centerY=wild.pos.y-91
            wild.localJob?.let { work ->
                val site=work.site
                val near=((352f-wild.pos.distance(site.stand))/196f).coerceIn(0f,1f)
                val desired=if(work.driving) min(w/800,h/620) else
                    min(w/(1190*site.size),h/(860*site.size))
                scale+=(desired-scale)*near
                val focus=work.focus
                centerX+=(focus.x-centerX)*near
                centerY+=(focus.y-centerY)*near
            }
            wild.course?.let {
                val look=wild.pos.toward(it.target,if(it.aiming) 370f else 135f)
                centerX=look.x
                centerY=look.y-44
                scale=min(w/(if(it.aiming) 1550 else 960),h/(if(it.aiming) 1120 else 765))
            }
            tx=camera(centerX,w,wild.width.toFloat())
            ty=camera(centerY,h,wild.height.toFloat())
        } else if(area!=null) {
            val p=world.life.outing.pos
            if(area==Room.SEA) {
                scale*=0.83f
                tx=camera(p.x,w,area.width)
                ty=camera(p.y,h,area.height)
            } else {
                scale=(w/1230).coerceIn(min(w/620,h/808),h/774)
                val edge=min(600f,w/(2*scale)-12)
                tx=w/2-p.x.coerceIn(edge,1200-edge)*scale
                ty=h/2-395*scale
            }
        } else if (world.atPier) {
            tx = camera(game.player.x, w, 1440f)
            ty = camera(game.player.y - 70, h, 1000f)
        } else {
            scale *= if (world.driving == null) 0.89f else 0.75f
            tx = camera(world.player.x,w,BayMap.WIDTH.toFloat())
            ty = camera(world.player.y-32,h,BayMap.HEIGHT.toFloat())
        }
        if(outdoor!=null && wild.localJob==null) {
            // Keep the same camera on either side, with the same scale for a
            // passenger car in town and on a forest road.
            val p=world.here
            scale=min(w/876,h/656)*(if(world.driving!=null || wild.vehicle!=null) 0.79f else 1f)
            tx=w/2-p.x*scale
            ty=h/2-(p.y-72)*scale
        }
        world.play?.let { prop ->
            if(prop is Speech) {
                // Hold the speaker and the player between the bubble and the replies.
                val p=prop.center
                val actor=world.here
                val head=min(p.y-(if(prop.neighbor!=null) 146 else 159),actor.y-if(world.moss) 164 else 100)
                val feet=max(actor.y,p.y)
                scale=min(min(w/564,h/480),h*0.36f/(feet-head))
                val x=p.x*scale
                tx=(w/2-(p.x+actor.x)*scale/2).coerceIn(w*0.23f-x,w*0.77f-x)
                ty=h*0.414f-head*scale
                onSpeaker((tx+x).roundToInt(),(ty+head*scale).roundToInt())
            } else {
                // Zoom around the current focus before keeping the whole gesture in reach.
                val old=scale
                val roomForHands=(h-124*dp).coerceAtLeast(h*0.52f)
                val fit=min(w/(prop.width+40),roomForHands/prop.height)
                scale=if(prop is PocketPlay) fit else if(prop is Backpack || prop is Register || prop is ServingBoard)
                    min(fit,max(old,min(w/618,h/644))) else min(scale,min(fit,h/(prop.height+241)))
                tx=w/2+(tx-w/2)*scale/old
                ty=h/2+(ty-h/2)*scale/old
                val x=prop.center.x*scale
                val y=prop.center.y*scale
                val mx=min(w/2,prop.width*scale/2+10*dp)
                val my=min(h/2,prop.height*scale/2+62*dp)
                tx=tx.coerceIn(mx-x,w-mx-x)
                ty=ty.coerceIn(my-y,h-my-y)
                if(prop is PocketPlay) { tx=w/2-x;ty=h/2-y }
            }
        }
        canvas.drawColor(0xff30bace.toInt())
        art.draw(canvas) {
            markers.clear()
            if(outdoor!=null) {
                at(tx,ty,scale) {
                    val cx=(w/2-tx)/scale
                    val cy=(h/2-ty)/scale
                    val hw=w/(2*scale)
                    val hh=h/(2*scale)
                    for(tile in WorldRoads.lands) {
                        val dx=tile.x-outdoor.x
                        val dy=tile.y-outdoor.y
                        if(cx+hw<dx || cy+hh<dy || cx-hw>dx+tile.width || cy-hh>dy+tile.height) continue
                        at(dx,dy) {
                            c.withClip(0f,0f,tile.width.toFloat(),tile.height.toFloat()) {
                                val z=tile.zone
                                if(z==null) {
                                    scenery.paint(art,world,cx-dx,cy-dy,hw,hh)
                                } else {
                                    landscape.base(art,wild,z)
                                }
                            }
                        }
                    }
                    at(-outdoor.x,-outdoor.y) { borders(wild) }
                    for(tile in WorldRoads.lands) {
                        val dx=tile.x-outdoor.x
                        val dy=tile.y-outdoor.y
                        if(cx+hw<dx || cy+hh<dy || cx-hw>dx+tile.width || cy-hh>dy+tile.height) continue
                        at(dx,dy) {
                            if(tile.zone==null) roadSigns(world,null)
                            else if(tile!==outdoor) {
                                c.withClip(0f,0f,tile.width.toFloat(),tile.height.toFloat()) {
                                    previewRoads(world,tile.zone)
                                }
                            }
                        }
                    }
                }
            }
            if(wild.zone!=null) {
                at(tx,ty,scale) {
                    if(outdoor==null && wild.zone?.outside==true) landscape.base(this,wild,wild.zone!!)
                    landscape.paint(this,wild)
                }
                if(!wild.challenge && !world.team.playing) wild.objective?.let {
                    val starY=if(wild.jobPos==null) it.y-126 else it.y
                    if(!inFrame(it.x*scale+tx,starY*scale+ty,w,h)) pin(it,null,w,h)
                }
            } else if(area!=null) {
                at(tx,ty,scale) { room(world.life) }
                val next=world.life.goal
                if(area==Room.SEA) pin(world.life.buoy,null,w,h)
                else if(next.room==area && world.life.chapter!=Chapter.DONE) pin(next.pos,null,w,h)
            } else if (!world.atPier) {
                at(tx,ty,scale) {
                    drawBay(world,w/(2*scale),h/(2*scale))
                }
                world.target?.let { pin(it,null,w,h) }
            } else at(tx, ty, scale) {
                for (i in 0..150) {
                    val x = (i*197 % 1840)-200 + 9*sin(i+game.time)
                    val y = (i*83 % 1440)-220
                    line(x,y,x+18+i%25,y,5,WHITE, 62 + (31*sin(i+game.time*2)).toInt())
                }
                c.drawBitmap(island, 0f, 0f, null)
                drawWorld(game,world) { p -> inFrame(p.x * scale + tx, p.y * scale + ty, w, h) }
            }
            if (world.atPier) {
                if (game.worn != null) pin(PierGame.stage, null, w, h)
                else for (item in Prop.entries) if (!game.has(item)) pin(game.location(item), item, w, h)
            }

            at(tx,ty,scale) { family(world) }
            world.team.light?.let { pin(it,null,w,h) }
            world.receipt?.takeIf { world.play==null && world.here.distance(it.position)<225 }?.let { paid ->
                at(tx,ty,scale) { paid.draw(this) }
            }
            (world.play ?: activeProp as? FairGesture)?.let { prop ->
                at(tx+scale*prop.center.x,ty+scale*prop.center.y,scale) { prop.draw(this,world.time) }
            }
            if (dragging && wild.course?.aiming!=true) {
                val knob = down.toward(finger, 39*dp)
                dot(down.x,down.y,45*dp,INK,80)
                ring(down.x,down.y,45*dp,2*dp,WHITE,180)
                dot(knob.x,knob.y,16*dp,WHITE,210)
            }
        }
        if (playing) postInvalidateOnAnimation()
    }

    private fun inFrame(x: Float, y: Float, w: Float, h: Float): Boolean {
        val padding = min(32*dp, min(w,h)/5)
        return x in padding..w-padding && y in padding*1.55f..h-padding
    }

    private fun PierArt.pin(target: Spot, item: Prop?, w: Float, h: Float) {
        if(world.play!=null) return
        val x = target.x * scale + tx
        val y = target.y * scale + ty
        val padding = min(32*dp, min(w,h)/5)
        if (inFrame(x, y, w, h)) return
        val px = x.coerceIn(padding, w-padding)
        val inset=if(world.wild.zone!=null) min(h/2,2.6f*padding) else padding
        val py = y.coerceIn(inset, h-inset)
        markers[Spot(px,py)] = target
        at(px,py,padding/32) {
            val angle = atan2(y - py, x - px) * 180f / PI.toFloat()
            dot(0,3,24,INK,68)
            at(0,0,angle = angle) { poly(INK, 17,-10, 31,0, 17,10) }
            dot(0,0,24,INK)
            dot(0,0,21,CREAM)
            if (!world.atPier) {
                at(0,0,angle=angle) {
                    poly(GOLD,-11,-14,17,0,-11,14,-4,0)
                    poly(INK,-6,-8,10,0,-6,8,0,0)
                }
            } else if (item == null) {
                box(-15,-11,30,21,4,INK)
                poly(GOLD, -4,-7, 7,0, -4,7)
                line(-7,13,7,13,3,INK)
            } else at(0,0,0.52f) { prop(item) }
        }
    }
}

private fun PierArt.drawBay(world: BayGame, hw:Float, hh:Float) = with(world) {
    for(r in Room.doors) at(r.entrance.x,r.entrance.y) {
        doorway(r,time,r==life.goal.room && life.chapter!=Chapter.DONE)
    }
    streetTraffic(world,hw,hh)
    fieldSites(world,hw,hh)
    townSites(world)
    for(f in Friend.entries) {
        val p=life.walker(f)
        if(p.distance(player)>1530) continue
        at(p.x,p.y,0.82f) {
            at(0,-4*abs(sin(time*7))) { resident(f,time) }
            if(!life.met(f) && speaker?.walker!=f) at(0,-180+4*sin(time*3)) {
                dot(0,0,43,CREAM)
                poly(CREAM,-11,34,0,55,11,34)
                snack(f.favorite)
            }
        }
    }
    var prev = player
    for (point in route) {
        line(prev.x,prev.y,point.x,point.y,13,INK,90)
        line(prev.x,prev.y,point.x,point.y,7,GOLD,200)
        prev = point
    }
    route.lastOrNull()?.let { ring(it.x,it.y,24,5,GOLD) }
    for ((ride, position) in rides) if (driving != ride && ride !in parked) at(position.x,position.y) {
        car(ride,0f,false,moss,time)
        if (driving == null && player.distance(position) < 155) {
            at(0,-67 + sin(time*4)*4) {
                box(-48,-26,96,34,14,INK)
                poly(INK,-10,6,10,6,0,16)
                text("Drive",0,0,22,WHITE)
            }
        }
    }
    target?.let { dest ->
        at(dest.x,dest.y) {
            if(job==Place.GARAGE) for(i in listOf(-1,1)) {
                line(i*93,0,i*93,-122,8,INK)
                for(u in 0..2) for(v in 0..1) box(i*93+u*15,-125+v*15,15,15,0,if((u+v)%2==0) INK else WHITE)
            }
            val firefly = job == Place.WOODS
            val radius = if (firefly) 63 else 89
            dot(0,0,radius,GOLD,88)
            ring(0,0,radius,6,GOLD)
            ring(0,0,radius+5,3,CREAM)
            if (firefly) {
                val y = -33+sin(time*6)*9
                oval(-12,y-12,11,7,WHITE)
                oval(12,y-12,11,7,WHITE)
                dot(0,y,16,INK)
                dot(0,y+6,12,0xffff73)
            } else at(0,-79+sin(time*4)*9) {
                poly(INK,-38,-22,0,-6,38,-22,38,-2,0,23,-38,-2)
                poly(GOLD,-33,-15,0,-1,33,-15,33,-4,0,17,-33,-4)
            }
        }
    }
    if (pier.hasBuddy && driving == null) at(buddy.x,buddy.y) {
        buddy(time, buddy.x>player.x, moving)
    }
    if(driving==null) {
        petAndBall(life)
        visitor(world)
    }
    at(player.x,player.y) {
        val ride = driving
        if (ride != null) {
            if (moving) at(0,0,angle = heading) {
                for (i in 0..4) {
                    val step = (time*2+i/5f)%1
                    dot(-65-step*65,if(i%2==0) 19 else -19,5+step*13,CREAM,(118*(1-step)).toInt())
                }
            }
            car(ride,heading,true,moss,time,friends.pal?.person)
            if(job!=Place.FERRY) life.pet?.let { at(0,0,angle=heading) { at(-39,0,0.48f,-heading) { companion(it,time,life.hearts) } } }
            if (job==Place.FERRY) at(0,0,angle=heading) { at(-42,-8,0.55f,-heading) { friend(time,RED,true) } }
            friends.pal?.let { n ->
                val line=town.bubble(n)
                at(0,-109,0.93f) { plaque(line ?: "♥ ${n.name}",line!=null,TEAL) }
            }
        } else if(skiing) Unit else if (moss) moss(time,stride,face,moving,field.quiet,crowned = pier.pearlCount == 9,w=wild,heading=heading)
        else pip(time,stride,moving,face,null,false,pier.pearlCount==9,look)
        if(ride==null && !moss && field.interaction==null) field.equipment?.let { at(46*face,-41,0.65f) { tool(it) } }
        if (job==Place.POST) at(-41,-44) {
            box(-21,-16,42,34,5,0x975832)
            box(-20,-17,40,28,4,0xf4b868)
            line(-17,-3,17,-3,5,CREAM)
            line(0,-17,0,11,6,CREAM)
        }
        if (job==Place.WOODS) for (i in 0 until leg) {
            val x = 72*cos(time*2+i*1.5f)
            val y = -66+49*sin(time*2+i*1.5f)
            dot(x,y,19,GOLD,85)
            dot(x,y,7,0xffff88)
        }
    }
    fieldEffects(world)
    field.interaction?.let { workGesture(it,time) }
}

private fun PierArt.drawWorld(game: PierGame, bay: BayGame, inFrame: (Spot) -> Boolean) = with(game) {
    val t = time
    waypost(quayFerry)
    at(720, 372) {
        if (complete) at(0,0,0.31f) { movie(t) }
        else {
            text("MOVIE NIGHT", 0, -17, 22, 0x89364b)
            for (item in Prop.entries) at((item.ordinal-1)*60, 18, 0.77f) {
                dot(0,0,35,0xffe1a7)
                prop(item)
                if (!has(item)) dot(0,0,36,CREAM,145)
                else {
                    dot(20,18,14,TEAL)
                    line(13,18,19,24,4,WHITE)
                    line(19,24,28,12,4,WHITE)
                }
            }
        }
        for (i in -7..7) if ((i+(t*3).toInt())%3 == 0) dot(i*17,-76,7,WHITE)
    }
    if (worn != null) at(PierGame.stage.x, PierGame.stage.y+9) {
        oval(0, 0, 78, 36, GOLD, 166)
        oval(0, 0, 67, 29, CREAM)
        at(0, 4*sin(t*5)) { poly(TEAL,-18,-15, 0,-3, 18,-15, 18,-3, 0,10, -18,-3) }
    }
    for (gull in gulls) at(gull.pos.x,gull.pos.y) {
        if (gull.fooled <= 0f) {
            val tone = if (gull.alert > 0) RED else 0xf88a47
            dot(0,0,gull.radius,tone, if (gull.alert>0) 72 else 39)
            ring(0,0,gull.radius,3,tone,154)
        }
    }
    for ((i,p) in PierGame.pearls.withIndex()) if (!found(i)) at(p.x,p.y) {
        shadow(14)
        at(0,-13+3*sin(i+t*3)) { pearl() }
    }
    for (item in Prop.entries) if (item != worn && !has(item)) {
        val p = location(item)
        if (!inFrame(p)) continue
        at(p.x,p.y) {
            shadow(36)
            at(0,-26+sin(t*3)*5) {
                dot(0,0,43,0xfff1a0,146)
                dot(0,0,37,CREAM)
                ring(0,0,38,4,GOLD)
                prop(item)
                star(29,-26,9+3*sin(t*4),WHITE,4)
            }
        }
    }
    for (bird in gulls) at(bird.pos.x,bird.pos.y) {
        gull(t,bird.lookingLeft,bird.alert>0)
        if (bird.alert > 0f) {
            dot(12,-94,20,RED)
            text("!",12,-83,31,WHITE)
        } else if (bird.fooled > 0f) text("?", 12,-65,29,INK)
    }
    val hiding = !walking && gulls.any { it.pos.distance(player) < it.radius }
    if (hasBuddy) at(turtle.x,turtle.y) { buddy(t, turtle.x > player.x, walking) }
    goal?.let {
        ring(it.x,it.y,18+sin(t*8)*3,4,TEAL)
        dot(it.x,it.y,6,TEAL)
    }
    at(player.x,player.y) {
        if (shield > 0) ring(0,-30,60,4,WHITE,175)
        if (bay.moss) at(0,0,0.78f) { moss(t,stride,facing,walking,hiding,worn,pearlCount == PierGame.pearls.size,look=bay.look,waveTime=bay.wild.wave) }
        else pip(t,stride,walking,facing,worn,hiding,pearlCount == PierGame.pearls.size,bay.look)
    }
    at(ball.x,ball.y) {
        shadow(26-(height/8).toInt())
        at(0,-24-height,angle = roll*57f) { ball() }
        if (bounces > 0) {
            dot(38,-45-height,18,INK)
            text(bounces.toString(),38,-37-height,22,WHITE)
        }
    }
}

/** The reward is a looping silent cartoon drawn from the same sprites as the game. */
internal fun PierArt.movie(time: Float) = c.withClip(-320f,-180f,320f,180f) {
    box(-320,-180,640,360,0,0xffad79)
    dot(171,-72,72,0xffed95)
    for (i in 0..3) {
        val x = 375 - ((time * 36 + i*200) % 800)
        oval(x,-96+i%2*43,55,11,CREAM)
        oval(x+12,-106+i%2*43,23,13,CREAM)
    }
    box(-320,0,640,180,0,0x118fae)
    val t = time % 8
    val x = -430 + t * 112
    val hop = max(0f, sin((t-3.4f).coerceIn(0f,1.1f) * PI.toFloat()/1.1f)) * 119
    at(x,32+12*sin(t*4)-hop,1.5f, angle = -hop*3.025f) {
        oval(0,2,71,10,RED)
        oval(0,-2,71,7,GOLD)
        at(0,-6) { pip(t,t*3,false,1f,null,false,true) }
    }
    at(x-127, -26+sin(t*5)*13,1.24f) {
        gull(t,false,true)
        if (t > 4.2f) at(13,-55-((5-t).coerceAtLeast(0f)*235),1f,175f) { prop(Prop.POPCORN) }
    }
    for (i in 0..15) {
        val crest = 83 + 8*sin(t*4+i)
        val u = 373 - ((t*120+i*51)%816)
        dot(u,crest,44,CREAM)
        dot(u,crest+7,44,0x31ccd1)
    }
    box(-320,89,640,100,0,0x31ccd1)
    for (i in 1..15) {
        val u = 360 - ((t*140+i*71)%720)
        val v = 85 + i*57 % 88
        line(u,v,u+28,v,4,WHITE,100)
    }
}
