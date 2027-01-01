package com.family.kidview

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.family.kidview.pier.*
import kotlinx.coroutines.delay

private val Ocean = Color(0xff193654)
private val Foam = Color(0xfffff7d9)

@Composable
internal fun PlayTab(vm: KidViewModel, api: Api) {
    val context = LocalContext.current
    val prefs = remember { Prefs(context) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var active by remember { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, _ ->
            active = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    // Keep the local clock authoritative between server checks, including after a device wakes up.
    val home = vm.home
    val offline = vm.offline
    var paused by remember(active, home, api) { mutableStateOf(Watching.pausedNow(context)) }
    var connected by remember(active, home, api, offline) {
        mutableStateOf(api.token == prefs.token && (!offline || Watching.offlineTimeLeft(context)))
    }
    LaunchedEffect(active, api, offline, home) {
        while (active) {
            paused = Watching.pausedNow(context)
            connected = api.token == prefs.token && (!offline || Watching.offlineTimeLeft(context))
            delay(1000)
        }
    }
    when {
        home == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        home.paused || paused -> BigMessage("🌙", "Play time is over for now",
            Watching.backText(home.backAt ?: Watching.backAt(context)))
        !connected -> BigMessage("📡", "Connect to play", "Connect to your home Wi-Fi to check play time.",
            "Back to videos" to { vm.tab=Tab.Home })
        else -> key(api) {
            val videos = { vm.tab=Tab.Home }
            GameTime(api, active, videos) { together, seconds ->
                LanternBay(api, active, together, seconds, videos)
            }
        }
    }
}

private enum class Panel { MENU, PLACE, MOVIE, TOWN, JOBS, WARDROBE }

@Composable
private fun LanternBay(api: Api, active: Boolean, together: Boolean, seconds: Int, onVideos:()->Unit) {
    val context = LocalContext.current
    // Pairing clears this same preferences file, so a new child starts with a clean bay.
    val store = remember { context.getSharedPreferences("kidview", Context.MODE_PRIVATE) }
    val game = remember { PierGame(store.getString("pier_save", null)) }
    val bay = remember {
        val data=store.getString("lantern_bay",null)
        BayGame(game,data).also {
            if(data==null) it.wild.enter(Zone.PINES)
        }
    }
    val wild=bay.wild
    var zone by remember { mutableStateOf(wild.zone) }
    var wildSite by remember { mutableStateOf<WildSite?>(null) }
    var course by remember { mutableStateOf(wild.course) }
    var ride by remember { mutableStateOf(wild.vehicle) }
    var hearts by remember { mutableIntStateOf(wild.health) }
    var fullness by remember { mutableIntStateOf(wild.hunger.toInt()/20) }
    var online by remember(together) { mutableStateOf(false) }
    var teamLabel by remember { mutableStateOf("Connecting…") }
    val team=bay.team
    var dialogue by remember { mutableStateOf("") }
    var challenge by remember { mutableStateOf(false) }
    val life = bay.life
    var room by remember { mutableStateOf(life.room) }
    var task by remember { mutableStateOf(life.goal) }
    var clock by remember { mutableStateOf(life.clock) }
    var energy by remember { mutableIntStateOf(life.energy) }
    var speakerAnchor by remember { mutableStateOf(androidx.compose.ui.unit.IntOffset.Zero) }
    var news by remember { mutableStateOf(bay.town.news) }
    val h=bay.friends
    var companion by remember { mutableStateOf(h.pal) }
    var invitation by remember { mutableStateOf(h.invite) }
    var finished by remember { mutableStateOf(h.complete) }
    var pairTime by remember { mutableStateOf(h.canPlay) }
    var rideProgress by remember { mutableIntStateOf(-1) }
    var quest by remember { mutableStateOf(bay.town.tracked?.name) }
    var fairHint by remember { mutableStateOf<String?>(null) }
    var sneaking by remember { mutableStateOf(bay.field.quiet) }
    var tossing by remember { mutableStateOf(false) }
    var hand by remember { mutableStateOf(bay.field.equipment) }
    var sites by remember { mutableIntStateOf(0) }
    var panel by remember { mutableStateOf<Panel?>(null) }
    var sound by remember { mutableStateOf(store.getBoolean("pier_sound", true)) }
    var hands by remember { mutableStateOf<LocalPlay?>(null) }
    var hint by remember { mutableStateOf("") }
    var district by remember { mutableStateOf(bay.district) }
    var near by remember { mutableStateOf(bay.near) }
    var car by remember { mutableStateOf(bay.carNearby) }
    var driving by remember { mutableStateOf(bay.driving) }
    var job by remember { mutableStateOf(bay.job) }
    var beach by remember { mutableStateOf(bay.atPier) }
    var coins by remember { mutableIntStateOf(bay.coins) }
    var pearls by remember { mutableIntStateOf(game.pearlCount) }
    var deliveries by remember { mutableIntStateOf(game.delivered.countOneBits()) }
    fun updateHud() {
        dialogue=if(wild.dialogueTime>0 && wild.zone!=null) wild.dialogue else ""
        hands=bay.play
        challenge=wild.challenge
        zone=wild.zone
        wildSite=if(zone==Zone.WILDS) wild.wilds.current else null
        course=wild.course
        ride=wild.vehicle
        fullness=wild.hunger.toInt()/20
        hearts=wild.health
        companion=h.pal
        invitation=h.invite
        finished=h.complete
        pairTime=h.canPlay
        rideProgress=if(h.traveling && h.plan==Hangout.RIDE && !h.complete) h.progress else -1
        news=bay.town.news
        quest=bay.town.chats.stories.values.firstOrNull { it.beat.active }?.owner?.name ?: bay.town.tracked?.name
        fairHint=bay.town.eventAt(bay.district)?.takeIf { !it.complete && it.inReach(bay) }?.kind?.hint
        sneaking=bay.field.quiet
        tossing=bay.field.throwing
        hand=bay.field.equipment
        sites=Gear.byDistrict[bay.district]?.let { bay.field.count(it) } ?: 0
        room=life.room
        task=life.goal
        clock=life.clock
        energy=life.energy
        hint = bay.play?.hint ?: team.hint ?: if (bay.atPier) game.hint() else if(challenge || course!=null) wild.hint else bay.hint()
        coins = bay.coins
        near = bay.near
        district = bay.district
        car = if(zone==null) bay.carNearby else bay.trailCarNearby
        driving = bay.driving
        job = bay.job
        beach = bay.atPier
        pearls = game.pearlCount
        deliveries = game.delivered.countOneBits()
    }
    fun save() {
        if (api.token == store.getString("token", null)) store.edit {
            putString("pier_save", game.snapshot())
            putString("lantern_bay", bay.snapshot())
            putBoolean("pier_sound", sound)
        }
    }
    fun show(next: Panel?) {
        if(next==Panel.TOWN) bay.town.readBoard()
        updateHud()
        save()
        panel = next
    }
    fun depart(action:()->Unit) {
        show(null)
        action()
        updateHud()
        save()
    }
    fun openPack() { depart { bay.openPack() } }
    fun newRound(place:Place) {
        depart { bay.startRound(place) }
    }
    val audio=remember(bay) { PierSounds(context) }
    LaunchedEffect(online,active,panel) {
        if(!online || !active) {
            team.disconnect()
            if(!online) team.leave()
            return@LaunchedEffect
        }
        if(panel!=null) return@LaunchedEffect
        team.disconnect()
        teamLabel="Connecting…"
        while(true) {
            try {
                val frame=api.together(team.pose())
                team.receive(frame)
                val count=frame.peers.size
                teamLabel=when {
                    count==0 -> "Waiting • ${aliases[frame.slot]}"
                    else -> "Wave • $count"
                }
                delay(185)
            } catch(e:Exception) {
                if(e is kotlinx.coroutines.CancellationException) throw e
                team.disconnect()
                teamLabel=when((e as? ApiException)?.code) {
                    403 -> "Play paused"
                    404 -> "Update server"
                    409 -> "Group full"
                    else -> "Reconnecting…"
                }
                delay(1800)
            }
        }
    }
    LaunchedEffect(active,panel,sound) {
        if(!active || panel!=null || !sound) { audio.pause(); return@LaunchedEffect }
        audio.start()
        while(true) {
            audio.move(bay)
            delay(320)
        }
    }
    DisposableEffect(bay) {
        bay.wardrobe={ show(Panel.WARDROBE) }
        wild.workBoard={ show(Panel.JOBS) }
        wild.playSki={ newRound(Place.RIDGE) }
        bay.cue = { cue ->
            if (sound) audio.play(cue)
            if (bay.atPier && cue == Cue.DELIVERY && game.complete) panel = Panel.MOVIE
            if (cue != Cue.KICK) save()
        }
        bay.arrived = { show(Panel.PLACE) }
        bay.counter = { show(Panel.PLACE) }
        onDispose {
            save()
            bay.cue = null
            bay.wardrobe=null
            bay.arrived = null
            bay.counter = null
            audio.release()
        }
    }
    LaunchedEffect(active) { if (!active) save() }
    fun goRoom(r: Room) {
        bay.goInside(r)
        show(null)
    }
    fun leave() {
        if(room==Room.SEA) life.dock() else bay.leaveRoom()
        show(null)
    }
    BackHandler(panel!=null || room!=null || challenge || course!=null || hands!=null) {
        when {
            panel!=null -> show(null)
            hands is PocketPlay -> openPack()
            hands!=null -> depart { bay.putAway() }
            challenge -> depart { wild.pauseDuty() }
            course!=null -> depart { wild.quitCourse() }
            else -> leave()
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(Ocean)) {
        val talk=hands as? Speech
        val narrow=maxWidth<550.dp
        val street=!beach && zone==null && room==null
        val woods=zone!=null
        val panelColor=Color(0xf02a4039)
        AndroidView(
            factory={ ctx -> PierScene(ctx).also { scene ->
                scene.world=bay
                scene.onStatus={ updateHud() }
                scene.onSpeaker={ x,y -> speakerAnchor=androidx.compose.ui.unit.IntOffset(x,y) }
            } },
            update={ it.playing=active && panel==null },
            modifier=Modifier.fillMaxSize()
        )
        Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(8.dp),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) {
            if(talk==null) Column(Modifier.widthIn(max=if(narrow) 116.dp else 225.dp).clip(RoundedCornerShape(19.dp)).background(panelColor)
                .clickable(enabled=!beach && hands==null && course==null) { if(challenge) show(Panel.JOBS) else openPack() }
                .padding(horizontal=14.dp,vertical=6.dp)) {
                Text(if(challenge) wild.shift?.title.orEmpty() else if(beach) "Pebble Pier" else course?.sport?.title ?: wildSite?.title ?: zone?.title ?: room?.title ?: district.title,
                    color=Foam,fontSize=16.sp,lineHeight=18.sp,fontWeight=FontWeight.Black,
                    maxLines=1,overflow=TextOverflow.Ellipsis)
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    Text(if(challenge) "Step ${wild.stage+1} of 3" else if(beach) "$deliveries/3  •  $pearls/9" else clock,
                        fontSize=12.sp,lineHeight=15.sp,fontWeight=FontWeight.Bold,color=Sunny,maxLines=1)
                    if(!beach && !narrow && !challenge) {
                        Canvas(Modifier.size(44.dp,9.dp)) {
                            val p=PierArt(drawContext.canvas.nativeCanvas)
                            val unit=size.width/5
                            for(i in 0..4) p.box(i*unit,0,unit*0.8f,size.height,3,
                                if(i<(if(woods) fullness else energy)) 0xb6d562 else 0x53655e)
                        }
                        if(woods) Text("♥".repeat(hearts),color=Color(0xffff9066),fontSize=12.sp,lineHeight=14.sp)
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            if(!beach && !challenge && course==null) Row(Modifier.clip(RoundedCornerShape(32.dp)).background(panelColor)
                .clickable(enabled=hands==null || talk!=null || hands is Backpack || hands is PocketPlay) {
                    depart { if(hands is Backpack) bay.putAway() else bay.openPack() }
                }.padding(horizontal=10.dp,vertical=8.dp),
                verticalAlignment=Alignment.CenterVertically) {
                Canvas(Modifier.size(24.dp)) {
                    val a=PierArt(drawContext.canvas.nativeCanvas)
                    a.at(size.width/2,size.height/2,size.width/37) { a.coin() }
                }
                Text(" $coins  ",color=Foam,fontSize=15.sp,fontWeight=FontWeight.Black)
                if(!narrow && hands==null) Text("Pack ",color=Foam,fontSize=15.sp,fontWeight=FontWeight.Bold)
                Canvas(Modifier.size(25.dp).semantics { contentDescription="Open backpack for map, journal and phone" }) {
                    val a=PierArt(drawContext.canvas.nativeCanvas)
                    a.at(size.width/2,size.height/2,size.width/49) {
                        a.ring(0,-12,10,4,CREAM)
                        a.box(-18,-14,36,37,9,0xef8847)
                        a.box(-13,1,26,17,6,GOLD)
                        a.line(-8,6,8,6,3,INK)
                        a.dot(0,-7,4,CREAM)
                    }
                }
            }
            if(hands!=null) FieldButton(when(hands) {
                is Speech -> "Bye!"
                is Backpack -> "Close"
                is PocketPlay -> "Put away"
                is Register -> "Leave"
                else -> "Put down"
            },false) { depart { bay.putAway() } }
            else if(challenge) FieldButton("Step out",false) { depart { wild.pauseDuty() } }
            IconButton(onClick={show(Panel.MENU)},modifier=Modifier.semantics { contentDescription="Pause and help" }) {
                Canvas(Modifier.size(40.dp)) {
                    val a=PierArt(drawContext.canvas.nativeCanvas)
                    a.at(size.width/2,size.height/2,size.width/40) {
                        a.dot(0,0,20,0x2a4039);a.dot(0,0,17,GOLD)
                        for(i in listOf(-1,1)) a.box(i*5-2.5,-8,5,16,2,INK)
                    }
                }
            }
        }
        if(online && hands==null && !challenge && course==null) FieldButtonAtLeft(teamLabel) { wild.waveHello() }
        if(!beach && !challenge && hands==null && course==null && room==null) Row(Modifier.align(Alignment.TopEnd).padding(end=9.dp,top=62.dp),
            horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            if(!woods) {
                FieldButton(if(news) "● Town" else quest ?: "Town",news) { show(Panel.TOWN) }
            }
            if(companion!=null || invitation!=null) FieldButton(
                if(companion!=null) (if(finished) "✓ " else "♥ ")+companion?.name+(if(rideProgress>=0) " $rideProgress%" else "")
                else invitation?.let { "${it.from.name} calling" } ?: "Phone",true) { openPack() }
        }
        if(dialogue.isNotEmpty() && hands==null) Text(dialogue,color=Ocean,fontSize=16.sp,lineHeight=20.sp,fontWeight=FontWeight.Bold,
            textAlign=TextAlign.Center,modifier=Modifier.align(Alignment.TopCenter).padding(top=68.dp).padding(horizontal=14.dp)
                .widthIn(max=380.dp).clip(RoundedCornerShape(18.dp)).background(Foam)
                .clickable { wild.dialogueTime=0f }.padding(15.dp))
        if(talk!=null) key(talk) {
            ConversationInScene(talk,speakerAnchor,::depart)
        } else Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal=9.dp,vertical=7.dp),
            horizontalAlignment=Alignment.CenterHorizontally) {
            if(seconds in 1..60) Text("$seconds seconds left • Game saves automatically",
                fontSize=13.sp,color=Ocean,fontWeight=FontWeight.Bold,
                modifier=Modifier.clip(RoundedCornerShape(18.dp)).background(Sunny).padding(horizontal=10.dp,vertical=3.dp))
            if(street && hands==null) Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                if(driving==null) {
                    FieldButton(if(sneaking) "Walk" else "Sneak",sneaking) { bay.field.toggleQuiet(); updateHud() }
                    if(bay.field.watch) FieldButton(if(tossing) "Cancel" else "Toss",tossing) { bay.field.aim(); updateHud() }
                }
                Spacer(Modifier.weight(1f))
                FieldButton(hand?.title ?: "Tools",hand!=null) { depart { bay.openPack(tools=true) } }
            }
            if(!beach && !challenge && hands==null && pairTime) FieldButton("Play Snack Pairs",true) { depart { bay.continueOuting() } }
            if(room==Room.CAMP && hands==null) FieldButton(if(sneaking) "Walk" else "Sneak",sneaking) { bay.field.toggleQuiet(); updateHud() }
            Text(if(street && hands==null && bay.field.interaction==null) fairHint ?: hint else hint,fontSize=14.sp,lineHeight=17.sp,fontWeight=FontWeight.Bold,
                color=Foam,maxLines=2,overflow=TextOverflow.Ellipsis,textAlign=TextAlign.Center,
                modifier=Modifier.clip(RoundedCornerShape(20.dp)).background(panelColor.copy(alpha=0.84f))
                    .padding(horizontal=14.dp,vertical=6.dp))
            if(!challenge && hands==null) Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                when {
                    course!=null -> FieldButton("Finish early",false) { depart { wild.quitCourse() } }
                    woods -> {
                        if(driving!=null) FieldButton("Park",false) { depart { bay.park() } }
                        else if(ride!=null) FieldButton("Park",false) { depart { wild.vehicle=null } }
                        else FieldButton(if(sneaking) "Walk" else "Sneak",sneaking) { bay.field.toggleQuiet(); updateHud() }
                        if(zone?.outside==true && ride==null && driving==null)
                            FieldButton(if(car==null) "Call car" else "Drive",false) { depart { bay.toggleRide() } }
                        if(zone==Zone.WILDS && ride==null && driving==null && wild.license && wild.fuel>0)
                            FieldButton("Ride",false) { depart { wild.stop();wild.vehicle=Vehicle.BIKE } }
                        Spacer(Modifier.weight(1f))
                        if(!challenge) DockButton(if(zone==Zone.WILDS) if(wild.wilds.count==64) "Gate" else "★  Trail" else if(wild.shift!=null) "Work" else if(wild.goal!=null) "★  Clue" else "Journal") {
                            if(zone==Zone.WILDS || wild.shift!=null || wild.goal!=null) wild.follow() else openPack()
                        }
                    }
                    beach -> DockButton("To town") { bay.ferry(false); show(null) }
                    room!=null -> DockButton(if(room==Room.SEA) "Moor" else "Exit") { leave() }
                    else -> DockButton(if(driving!=null) "Park" else if(car!=null) "Drive" else "Call car") { bay.toggleRide(); show(null) }
                }
                if(!woods) {
                    Spacer(Modifier.weight(1f))
                    when {
                        beach && game.complete -> DockButton("Movie") { show(Panel.MOVIE) }
                        room?.workplace==true -> DockButton("Job desk") { show(Panel.PLACE) }
                        room!=null -> DockButton(if(room==Room.SEA) "Pilot" else if(room==task.room) task.label else "Pack") {
                            if(room==Room.SEA || room==task.room) bay.followStory() else openPack()
                        }
                        street && job!=null -> DockButton(if(job==Place.GARAGE) "Route" else "Go") {
                            bay.target?.let { p ->
                                if(job==Place.GARAGE) bay.visit(p.toward(bay.player,175f)) else bay.visit(p)
                            }
                        }
                        street && district.east && sites<3 -> {
                            val g=Gear.byDistrict.getValue(district)
                            DockButton(if(!bay.field.has(g)) "Go inside" else g.verb) {
                                if(bay.field.has(g)) bay.field.guide(g) else goRoom(Room.main(district))
                            }
                        }
                        street && near!=null -> DockButton(if(near==Place.HOME) "Cabin" else "Visit") {
                            if(near==Place.HOME) goRoom(Room.CABIN) else show(Panel.PLACE)
                        }
                    }
                }
            }
        }
    }
    val open = panel ?: return
    if(open==Panel.WARDROBE) {
        DressingRoom(bay) { worn -> if(worn) wild.waveHello();show(null) }
        return
    }
    Dialog(onDismissRequest = { show(null) }) {
        HideDialogPhoneControls()
        Surface(shape = RoundedCornerShape(24.dp), color = Foam) {
            key(open) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(9.dp)) {
                when (open) {
                    Panel.WARDROBE -> Unit
                    Panel.JOBS -> {
                        Heading("Old Mill jobs")
                        Note("Choose a uniform here or touch a gold badge by a work site. Walk away anytime and follow Work to return.")
                        for(j in Shift.entries) {
                            DockButton((if(wild.trades and (1 shl j.ordinal)!=0) "✓ " else "")+j.title+
                                (if(j==wild.shift) " • ${wild.stage}/3" else "")) { depart { wild.hire(j) } }
                        }
                        if(wild.shift!=null) TextButton(onClick={ depart { wild.resign() } }) { Text("End shift") }
                    }
                    Panel.TOWN -> TownBoard(bay,::depart,{ n -> depart { bay.begin(BayPhone(bay,n)) } })
                    Panel.PLACE -> Venue(bay, inside=::goRoom, onDone = { show(null) }, onRound=::newRound)
                    Panel.MOVIE -> {
                        Heading("Movie night!")
                        PierMovie(active)
                        Text("Night ${game.night}  •  $pearls of 9 pearls", color = Ocean, fontWeight = FontWeight.Bold)
                        Button(onClick = { game.nextNight(); show(null) }) { Text("Play next night") }
                    }
                    Panel.MENU -> {
                        Heading(if (beach) "Pebble Pier" else "Lantern Bay")
                        if(seconds>=0) Note("Play time left • ${seconds/60}m ${seconds%60}s")
                        DockButton("Back to KidView videos") { save(); onVideos() }
                        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                            DockButton("Wardrobe") { show(Panel.WARDROBE) }
                            DockButton("Resume") { show(null) }
                        }
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            Text(if(together) "Play together  " else "Solo play only  ",color=Ocean,fontWeight=FontWeight.Bold)
                            Switch(online,onCheckedChange={ online=it },enabled=together)
                        }
                        if(online) {
                            val me=team.slot
                            if(me>=0) Note("You’re ${aliases[me]} • ${team.members.size} friends online")
                            for((id,peer) in team.members)
                                Note("${aliases[id]} • ${peer.pose.place}"+if(peer.pose.relay) " • Relay" else "")
                            if(team.playing) DockButton("Leave relay") { depart { team.leave() } }
                            else DockButton("Join Firefly Relay") { depart { team.join() } }
                            Note("Join on two or more devices to meet in Cedar Hollow. Take turns running to the glowing firefly. Catch six together!")
                        }
                        Note("Only kids paired to this home server can see your game location, outfit and waves. Sharing stops when you leave Play.")
                        if(!beach) {
                            Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                                DockButton("Pack") { openPack() }
                                DockButton("Jobs") { show(Panel.JOBS) }
                                DockButton("Town") { show(Panel.TOWN) }
                            }
                        }
                        if (beach) {
                            Note("Bring three props to the screen for 55 coins. Stop to hide from gulls. Nine pearls earn a crown.")
                            Note("Bounce the ball three times to meet a turtle. Your best is ${game.record}.")
                        } else {
                            Note(if (bay.moss) "Playing as Moss the sasquatch" else "Playing as Pip the crab")
                            Note("Follow road signs on foot or by car. From Cedar Hollow, head east for Old Mill and the Wilds, south for town, north for snow and west for the island.")
                            Note("Tap a gold badge or a district’s activity sign to work. Drag to steer. Go guides you to a stop. You handle the tools.")
                            Note("Open the orange pack and drag out the map, journal or phone. Drag a snack to your character or pet. Tap the wrench for tools.")
                            Note("Drag the pin to a destination. Swipe the map to switch regions. Turn the journal pages for story clues, projects and collectibles.")
                            Note("At checkout slide groceries over the scanner or up to return them. Drag coins to the green tray to pay.")
                            Note("Visit June for home upgrades. Catch the ferry at Harbor for Pebble Pier.")
                            Note("Tap a building to enter or walk up to its arrow. East Bay has six tools to collect. Watch the birds, sneak into bushes or toss a pine cone to distract them.")
                            Note("Tap Town for events and quests. Look for a gold ! to meet someone or a green check to finish a favor. Sleep to start a new day.")
                            Note("Tap a neighbor and choose a reply. Ask “Can I help?” for errands. Open your pack while talking to share their favorite food.")
                            Note("At three hearts, pull out the phone and tap a friend to call. Pick an activity and confirm your plan. You can answer incoming calls or decline and call back later.")
                        }
                        Note("$coins coins  •  ${bay.jobs} jobs  •  ${bay.badges.countOneBits()}/15 badges")
                        DockButton(if (bay.moss) "Play as Pip the crab" else "Play as Moss the sasquatch") {
                            bay.moss = !bay.moss
                            show(null)
                        }
                        if (!beach) DockButton(if (bay.evening) "Morning" else "Sunset") {
                            life.setEvening(!bay.evening)
                            show(null)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Music and sounds", color = Ocean, modifier = Modifier.padding(end = 12.dp))
                            Switch(checked = sound, onCheckedChange = { sound = it; save() })
                        }
                        if (!beach && bay.job != null) TextButton(onClick = { bay.cancelJob(); show(null) }) {
                            Text("Leave job")
                        }
                    }
                }
                TextButton(onClick = { show(null) }) {
                    Text(when (open) {
                        Panel.MENU -> "Keep playing"
                        Panel.MOVIE -> "Explore the beach"
                        else -> "Back"
                    })
                }
            }
            }
        }
    }
}

@Composable
private fun BoxScope.FieldButtonAtLeft(label:String,onWave:()->Unit) {
    Box(Modifier.align(Alignment.TopStart).padding(start=8.dp,top=65.dp)) {
        FieldButton(label,true,onWave)
    }
}

@Composable
private fun FieldButton(label:String,active:Boolean,click:()->Unit) {
    Button(onClick=click,colors=ButtonDefaults.buttonColors(
        containerColor=if(active) Color(0xff146851) else Ocean,
        contentColor=if(active) Sunny else Foam),
        contentPadding=PaddingValues(horizontal=13.dp,vertical=5.dp)) {
        Text(label,fontWeight=FontWeight.Black,fontSize=14.sp,maxLines=1)
    }
}

@Composable
private fun DockButton(label: String, click: () -> Unit) {
    Button(onClick = click, colors = ButtonDefaults.buttonColors(containerColor=Sunny,contentColor=Ocean),
        contentPadding=PaddingValues(horizontal=14.dp,vertical=6.dp)) {
        Text(label, fontWeight=FontWeight.Black, maxLines=1)
    }
}

@Composable
internal fun Heading(label: String) {
    Text(label, color=Ocean, fontSize=21.sp, fontWeight=FontWeight.Black, textAlign=TextAlign.Center)
}

@Composable
internal fun Note(text: String) {
    Text(text, color=Ocean, fontSize=15.sp, lineHeight=19.sp, textAlign=TextAlign.Center)
}
private fun PierGame.hint() = when {
    gulls.any { it.alert > 0f } -> "Stop moving to hide!"
    bounces in 1..2 -> "Tap the ball again as it falls!"
    messageTime > 0f -> message
    complete && pearlCount == 9 -> "Tap pause to watch your movie again"
    complete -> "Find the pearls for a crown!"
    worn != null -> "Tap the movie screen to deliver"
    delivered == 0 && time < 7f -> "Tap a picture or drag to move"
    !hasBuddy && player.distance(ball) < 250 && time % 18 in 8f..13f -> "Bounce the ball 3 times for a friend!"
    else -> "Find the movie props  •  Stop to hide"
}

@Composable
private fun PierMovie(active: Boolean) {
    var t by remember { mutableFloatStateOf(0f) }
    val painter = remember { PierArt() }
    LaunchedEffect(active) {
        if (active) {
            val start = withFrameNanos { it }
            while (true) withFrameNanos { t = (it - start) / 1e9f }
        }
    }
    Canvas(Modifier.fillMaxWidth().aspectRatio(16 / 9f)) {
        painter.draw(drawContext.canvas.nativeCanvas) {
            at(size.width/2, size.height/2, size.width / 640) { movie(t) }
        }
    }
}

private class PierSounds(context: Context) {
    private val pool = SoundPool.Builder().setMaxStreams(3).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    ).build()
    private val pop = pool.load(context, R.raw.pier_pop, 1)
    private val sparkle = pool.load(context, R.raw.pier_sparkle, 1)
    fun play(cue: Cue) {
        val rate = when (cue) {
            Cue.BUMP -> 0.55f
            Cue.KICK -> 0.78f
            Cue.PEARL -> 1.25f
            Cue.PICKUP -> 1.45f
            Cue.DELIVERY -> 1f
        }
        val id = if (cue == Cue.DELIVERY || cue == Cue.PICKUP) sparkle else pop
        pool.play(id, 0.6f, 0.6f, 1, 0, rate)
    }
    private val music=android.media.MediaPlayer.create(context,R.raw.bay_theme)?.apply {
        isLooping=true
        setVolume(0.26f,0.26f)
    }
    private val forest=pool.load(context,R.raw.bay_forest,1)
    private val footsteps=pool.load(context,R.raw.bay_step,1)
    private val splash=pool.load(context,R.raw.bay_splash,1)
    private val engine=pool.load(context,R.raw.bay_motor,1)
    private var loop=0
    private var sound=0
    private var wet=false
    fun start() { music?.start() }
    fun move(b:BayGame) {
        val w=b.wild
        val inside=b.life.room
        val moving=when { w.zone!=null -> w.moving; inside!=null -> b.life.outing.moving; else -> b.moving }
        val driving=b.driving!=null || w.vehicle!=null
        val next=when {
            driving && moving -> engine
            w.zone==Zone.PINES || w.zone==Zone.WILDS || inside==Room.CAMP -> forest
            else -> 0
        }
        if(sound!=next || loop==0 && next!=0) {
            pool.stop(loop)
            sound=next
            loop=if(next==0) 0 else pool.play(next,0.19f,0.19f,1,-1,1f)
        }
        val inWater=w.zone!=null && w.course==null && w.trails.wet
        if(inWater && !wet) pool.play(splash,0.42f,0.42f,2,0,1f)
        wet=inWater
        if(moving && !wet && !driving && !b.atPier && !b.field.quiet && inside!=Room.SEA)
            pool.play(footsteps,0.1f,0.1f,1,0,1f)
    }
    fun pause() {
        if(music?.isPlaying==true) music.pause()
        pool.autoPause()
        pool.stop(loop)
        sound=0; loop=0
    }
    fun release() { music?.release(); pool.release() }
}
