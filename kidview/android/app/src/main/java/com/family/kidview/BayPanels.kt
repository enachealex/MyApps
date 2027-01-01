package com.family.kidview

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.family.kidview.pier.*

private val Navy = Color(0xff193654)
private val Mint = Color(0xffcceec9)

@Composable
internal fun Venue(bay: BayGame, inside: (Room) -> Unit, onDone: () -> Unit, onRound: (Place) -> Unit) {
    val place = bay.near ?: return
    val painter = remember { PierArt() }
    if (place == Place.HOME) {
        var paint by remember { mutableIntStateOf(bay.paint) }
        Heading("Cedar Cabin  •  ${bay.coins} coins")
        if(bay.life.room==null) Button(onClick={ inside(Room.CABIN) }) { Text("Go inside") }
        Canvas(Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(15.dp))) {
            painter.draw(drawContext.canvas.nativeCanvas) {
                val unit = size.height/340
                box(0,0,size.width,size.height,0,if (bay.evening) 0x5558a4 else 0x9ae4ed)
                dot(size.width*0.8f,size.height*0.22f,unit*42,if (bay.evening) CREAM else GOLD)
                box(0,size.height*0.65f,size.width,size.height*0.35f,0,0x85c465)
                at(size.width/2,size.height*0.82f,unit) {
                    at(-209,0,1.23f) { tree(false) }
                    at(203,0) { tree(false) }
                    cabin(bay.level,roofColors[paint],bay.evening,bay.lanterns)
                    at(-126,45,0.79f) {
                        if (bay.moss) moss(1f) else pip(1f,0f,false,1f,null,false,false)
                    }
                }
            }
        }
        Note("Find a lantern in each district to light up your cabin  •  ${bay.lanterns.countOneBits()}/15")
        Note("Choose a roof color")
        Row(horizontalArrangement=Arrangement.Center) {
            roofColors.forEachIndexed { index, rgb ->
                val name = listOf("Coral","Teal","Purple","Blue","Gold")[index]
                Box(Modifier.size(45.dp).clip(CircleShape).clickable {
                    bay.repaint(index)
                    paint=index
                }.semantics { contentDescription = "$name roof" }.padding(5.dp)
                    .background(Color(0xff000000.toInt() or rgb),CircleShape),
                    contentAlignment=Alignment.Center) {
                    if (index==paint) Text("✓",color=Color.White,fontSize=19.sp,fontWeight=FontWeight.Black)
                }
            }
        }
        val next = bay.nextUpgrade
        if (next == null) Note("Your cabin is fully upgraded!")
        else {
            Button(onClick={ if(bay.life.room!=null) bay.leaveRoom()
                bay.errand(Spot(Place.HOME.point.x,Place.HOME.point.y-171),
                    "Set three supports for the ${next.first.lowercase()}",Stroke.ROW,Item.LOG) {
                        Register.sale(bay,Spot(bay.player.x,bay.player.y-206),next.first,next.second) {
                            bay.nextUpgrade==next && bay.upgrade()
                        }
                    }
                onDone() }, enabled=bay.coins>=next.second) {
                Text("Build ${next.first.lowercase()} • ${next.second} coins")
            }
            if (bay.coins<next.second) Note("Earn ${next.second-bay.coins} more coins at a job on the map.")
        }
        return
    }
    Heading(place.title)
    if(place==Place.LAKE && bay.friends.canFish) {
        Note("${bay.friends.pal?.name} will take the middle turn. Drag the float over the fish. Ease off when the line turns red.")
        Action("Fish with ${bay.friends.pal?.name}") { onRound(place) }
    }
    if(place.east) {
        val gear=Gear.byDistrict.getValue(place)
        val work=bay.field
        Note(place.intro)
        Note("${work.count(gear)}/3  •  ${place.pay} coins")
        if(gear.guarded) Note("Birds hear running. Stop while sneaking, hide in a bush or tap Toss and choose a spot to distract them.")
        if(!work.has(gear)) {
            if(bay.life.room==Room.main(place)) Button(onClick={ bay.field.take(gear); onDone() }) {
                Text("Take ${gear.title.lowercase()}")
            } else Button(onClick={ inside(Room.main(place)) }) { Text("Go inside for ${gear.title.lowercase()}") }
        } else if(work.count(gear)<3) Button(onClick={ work.guide(gear); onDone() }) {
            Text("${gear.verb} the next target")
        } else Note("Finished for today!")
        return
    }
    for(r in Room.entries.filter { it.district==place && it!=Room.SEA && it!=bay.life.room }) {
        OutlinedButton(onClick={ inside(r) }) { Text(r.title) }
    }
    if (place == Place.FERRY) {
        Button(onClick={ bay.ferry(true); onDone() }) { Text("Sail to Pebble Pier") }
        Note("Put on a beach movie for 55 coins.")
        HorizontalDivider()
    }
    if (place == Place.GARAGE) {
        Note("Choose your ride")
        Row(Modifier.fillMaxWidth()) {
            for (ride in Ride.entries) Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                .background(if(ride==bay.selected) Mint else Color.Transparent)
                .clickable { bay.drive(ride); onDone() }.padding(vertical=6.dp),
                horizontalAlignment=Alignment.CenterHorizontally) {
                Canvas(Modifier.fillMaxWidth().height(40.dp)) {
                    painter.draw(drawContext.canvas.nativeCanvas) {
                        at(size.width/2,size.height/2,minOf(size.height/90,size.width/150)) {
                            car(ride,0f,false,false,0f)
                        }
                    }
                }
                Text(ride.title,fontSize=12.sp,color=Navy,fontWeight=FontWeight.Bold)
            }
        }
        if (bay.bestLap>0) Note("Best rally • ${bay.bestLap/1000f} seconds")
    }
    Note(place.intro)
    if (place == Place.LAKE) {
        val caught = fishNames.filterIndexed { index,_ -> bay.fish and (1 shl index) != 0 }
        Note("Field guide • ${caught.size}/6")
        if (caught.isNotEmpty()) Note(caught.joinToString(" · "))
    }
    if (place==Place.LAKE && bay.friends.canFish) return
    if (bay.job==null || place.arcade) {
        Button(onClick={
            if (place.arcade) onRound(place)
            else if (bay.startJob(place)) onDone()
        }) { Text("${place.activity} • +${place.pay} coins") }
    } else {
        Note("Finish ${bay.job?.activity} first or leave it on the map.")
    }
}
