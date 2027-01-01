package com.family.kidview

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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

private val Ink=Color(0xff193654)
private val Green=Color(0xff0c675c)
private val Mint=Color(0xffd2eee1)
@Composable
internal fun Action(label:String, enabled:Boolean=true, go:()->Unit) {
    Button(onClick=go,enabled=enabled,colors=ButtonDefaults.buttonColors(containerColor=Green)) {
        Text(label,fontWeight=FontWeight.Bold)
    }
}

private typealias Depart=(() -> Unit) -> Unit

@Composable
internal fun Hearts(n:Neighbor) {
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        Canvas(Modifier.size(96.dp,20.dp).semantics { contentDescription="${n.hearts} of 5 friendship hearts" }) {
            val art=PierArt(drawContext.canvas.nativeCanvas)
            for(i in 0..4) art.at((i+0.5f)*size.width/5,size.height/2,size.width/224) {
                art.heart(if(i<n.hearts) 0xdc365a else 0xc9c7b9)
            }
        }
        Text(n.bond,color=Green,fontSize=13.sp,fontWeight=FontWeight.Bold)
    }
}

@Composable
private fun CardTitle(title:String) {
    Text(title,fontSize=17.sp,lineHeight=20.sp,fontWeight=FontWeight.Black,color=Ink,textAlign=TextAlign.Center)
}

@Composable
private fun BoardCard(tint:Color,content:@Composable ColumnScope.()->Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(tint).padding(12.dp),
        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(6.dp),content=content)
}

@Composable
private fun QuestAction(bay:BayGame,n:Neighbor,leave:Depart) {
    val person=bay.town.nextPerson(n)
    if(person!=null && !person.awake) {
        Note("${person.name} is asleep. Try in the morning.")
        return
    }
    val action=when {
        person!=null -> "Find ${person.name}"
        n.step==QuestStep.SEARCH -> "Look for the ${n.story.item}"
        n.place.east && !bay.field.has(Gear.byDistrict.getValue(n.place)) -> "Find the tool"
        n.place==Place.HOME && !bay.field.has(Gear.CAN) -> "Get the watering can"
        else -> "Go to the next step"
    }
    Action(action) { leave { bay.town.guide(n) } }
}

@Composable
private fun PlanAction(bay:BayGame,s:Conversation,leave:Depart) {
    val next=s.nextSpeaker
    if(next!=null && !next.awake) {
        Note("${next.name} is asleep. Try again in the morning.")
        return
    }
    val button=when {
        next!=null -> "Find ${next.name}"
        s.material!=null -> "Find the ${s.material}"
        s.fair!=null -> "Go to ${s.fair?.place?.title}"
        else -> return
    }
    Action(button) { leave { bay.town.chats.guide(s) } }
}

@Composable
internal fun TownBoard(bay:BayGame,leave:Depart,hangOut:(Neighbor)->Unit) {
    val town=bay.town
    val tracked=town.tracked
    val plans=town.chats.active
    var page by remember { mutableIntStateOf(if(tracked!=null || plans.isNotEmpty()) 1 else 0) }
    Heading("Around town • Day ${town.day}")
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
        for((i,s) in listOf("Today","Quests","People").withIndex()) Text(s,
            color=if(page==i) Color.White else Ink,fontWeight=FontWeight.Black,fontSize=14.sp,
            modifier=Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                .background(if(page==i) Ink else Mint).clickable { page=i }.padding(vertical=10.dp),
            textAlign=TextAlign.Center)
    }
    when(page) {
        0 -> {
            for(fair in town.chats.parties+town.fairs.reversed()) BoardCard(if(fair.complete) Mint else Color(0xffffeab8)) {
                plans.find { it.fair===fair }?.let { CardTitle("Planned with ${it.owner.name}") }
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
                    horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    Canvas(Modifier.size(55.dp)) {
                        val a=PierArt(drawContext.canvas.nativeCanvas)
                        a.at(size.width/2,size.height/2,size.width/124) {
                            a.dot(0,0,61,fair.kind.tint)
                            a.at(0,if(fair.kind==Happening.KITES) -10 else 5,1.1f) { a.fairIcon(fair.kind) }
                        }
                    }
                    Column {
                        CardTitle(fair.kind.title)
                        Text(fair.place.title,color=Green,fontWeight=FontWeight.Bold)
                    }
                }
                if(fair.complete) Note("Stamp earned • ${town[fair.place].name} remembers!")
                else {
                    Note(fair.kind.hint)
                    Action("Visit • ${fair.count}/${fair.kind.goal} • ${fair.pay} coins") { leave { town.attend(fair) } }
                }
            }
            if(town.fairs.size<3) Note(if(town.fairs.size==1) "More surprises at lunch and sunset." else "Another surprise at sunset.")
            CardTitle("Event stamps • ${town.stamps.countOneBits()}/6")
            Canvas(Modifier.fillMaxWidth().height(48.dp)) {
                val a=PierArt(drawContext.canvas.nativeCanvas)
                for(k in Happening.entries) a.at((k.ordinal+0.5f)*size.width/6,size.height/2,minOf(size.height,size.width/6)/131) {
                    val earned=town.stamps and (1 shl k.ordinal)!=0
                    a.dot(0,0,60,if(earned) k.tint else 0xdddccf)
                    if(earned) a.fairIcon(k) else a.text("?",0,17,54,INK)
                }
            }
            Note("Daily events change at bedtime. Parties you plan with friends stay until you finish them.")
        }
        1 -> {
            if(town.active.isEmpty() && plans.isEmpty()) {
                Note("Talk to a neighbor to make a plan or ask “Can I help?” for a favor. Quests stay open overnight.")
                Action("Meet the neighbors") { page=2 }
            }
            for(s in plans) BoardCard(Color(0xffcbe9f2)) {
                CardTitle("${s.owner.name} • ${s.title}")
                Note(s.clue)
                PlanAction(bay,s,leave)
            }
            for(n in town.active.sortedBy { it!=tracked }) BoardCard(if(n==tracked) Color(0xffffe8b1) else Mint) {
                CardTitle("${n.name} • ${n.title}")
                Note(town.clue(n))
                QuestAction(bay,n,leave)
            }
            val count=town.neighbors.values.map { if(it.step==QuestStep.COMPLETE) 2 else if(it.step>=QuestStep.FOLLOW_UP) 1 else 0 }.sum()
            Note("$count of 30 favors • ${town.chats.stories.values.sumOf { it.total }} of 30 plans")
        }
        2 -> {
            Note("Walk over to someone and choose what to say. Make a plan together or invite someone else along.")
            for(n in town.neighbors.values.sortedBy { if(it.place==bay.district) -1 else it.place.ordinal }) {
                BoardCard(if(n.firstDay==0) Color(0xffffe8b1) else Mint) {
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
                        horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                        Canvas(Modifier.size(49.dp)) {
                            val a=PierArt(drawContext.canvas.nativeCanvas)
                            a.at(size.width/2,size.height*0.90f,size.height/139) { a.person(n.person,bay.time,true) }
                        }
                        Column {
                            CardTitle("${n.name} • ${n.person.job}")
                            Hearts(n)
                        }
                    }
                    Note(when {
                        n.person.visiting -> "Hanging out with you"
                        n.person.working -> "Working at ${n.place.title}"
                        else -> "${n.place.title} • ${n.person.activity}"
                    })
                    if(n.firstDay>0) {
                        Note("Met day ${n.firstDay} • ${if(n.metDays==1) "First visit" else "${n.metDays} days together"}")
                        town.chats[n].memory?.let { Note(it) }
                        n.recall()?.let { Note("“$it”") }
                    }
                    val task=when {
                        !n.awake -> "Back tomorrow"
                        town.chats.invitation(n)!=null -> "Invite ${n.name}"
                        town.chats[n].beat==Beat.REPORT -> "Tell ${n.name}"
                        town.forRecipient(n)!=null -> "Deliver to ${n.name}"
                        n.step==QuestStep.OFFER || n.step==QuestStep.FOLLOW_UP -> "Chat with ${n.name}"
                        else -> "Visit ${n.name}"
                    }
                    Action(task,n.awake) { leave { bay.findNeighbor(n.person) } }
                    if(n.isFriend && (bay.friends.pal==null || n.person.visiting))
                        OutlinedButton(onClick={ hangOut(n) }) { Text(if(n.person.visiting) "Our outing" else "Call") }
                }
            }
        }
    }
}
