package com.family.kidview

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.family.kidview.pier.*

private val navy=Color(0xff16384a)
private val gold=Color(0xffffc343)
private val paper=Color(0xfffff6dc)

@Composable
internal fun DressingRoom(bay:BayGame,finish:(Boolean)->Unit) {
    var look by remember { mutableStateOf(bay.look) }
    var coat by remember { mutableStateOf(bay.wild.coat) }
    var piece by remember { mutableIntStateOf(1) }
    fun cycle(step:Int) {
        if(piece==7) coat=Coat.entries[(coat.ordinal+step+Coat.entries.size)%Coat.entries.size]
        else {
            val part=Piece.entries[piece]
            val n=part.choices.size
            look=look.change(part,(look.parts[piece]+n+step)%n)
            if(part==Piece.TOP) coat=Coat.WILD
        }
    }
    Dialog(onDismissRequest={ finish(false) },properties=DialogProperties(usePlatformDefaultWidth=false)) {
        HideDialogPhoneControls()
        BackHandler { finish(false) }
        BoxWithConstraints(Modifier.fillMaxSize().padding(10.dp),contentAlignment=Alignment.Center) {
            val wide=maxWidth>maxHeight
            val preview=@Composable { modifier:Modifier ->
                Mirror(bay.moss,look,coat,modifier)
            }
            val choices=@Composable { modifier:Modifier ->
                Column(modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.SpaceEvenly,horizontalAlignment=Alignment.CenterHorizontally) {
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
                        Text(if(bay.moss) "Moss’s wardrobe" else "Pip’s wardrobe",color=navy,fontSize=19.sp,fontWeight=FontWeight.Black)
                        TextButton(onClick={finish(false)}) { Text("Cancel",color=navy) }
                    }
                    val labels=Piece.entries.map { it.title }+"Uniform"
                    for(row in 0..1) Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                        for(col in 0..3) {
                            val i=row*4+col
                            val selected=piece==i
                            Button(onClick={piece=i},modifier=Modifier.weight(1f).heightIn(min=42.dp),
                                shape=RoundedCornerShape(13.dp),contentPadding=PaddingValues(0.dp),
                                colors=ButtonDefaults.buttonColors(if(selected) navy else Color(0xffeadcb8),
                                    if(selected) Color.White else navy)) {
                                Text(labels[i],fontSize=13.sp,fontWeight=FontWeight.Bold,maxLines=1)
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
                        Button(onClick={cycle(-1)},contentPadding=PaddingValues(0.dp),modifier=Modifier.size(50.dp),
                            colors=ButtonDefaults.buttonColors(navy)) { Text("◀",fontSize=19.sp) }
                        val label=when {
                            piece==7 -> if(coat==Coat.WILD) "No uniform" else coat.title
                            piece==1 && coat!=Coat.WILD -> coat.title
                            else -> Piece.entries[piece].choices[look.parts[piece]]
                        }
                        Text(label,color=navy,fontSize=18.sp,fontWeight=FontWeight.Bold)
                        Button(onClick={cycle(1)},contentPadding=PaddingValues(0.dp),modifier=Modifier.size(50.dp),
                            colors=ButtonDefaults.buttonColors(navy)) { Text("▶",fontSize=19.sp) }
                    }
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        Button(onClick={
                            look=Look(Piece.entries.map { it.choices.indices.random() })
                            coat=Coat.WILD
                        },modifier=Modifier.weight(1f),colors=ButtonDefaults.buttonColors(Color(0xff1b7466))) { Text("Mix it up") }
                        Button(onClick={bay.dress(look,coat);finish(true)},modifier=Modifier.weight(1f),
                            colors=ButtonDefaults.buttonColors(gold,navy)) { Text("Wear it",fontWeight=FontWeight.Black) }
                    }
                }
            }
            Surface(shape=RoundedCornerShape(28.dp),color=paper,modifier=Modifier
                .widthIn(max=if(wide) 840.dp else 465.dp).heightIn(max=if(wide) 430.dp else 730.dp).fillMaxSize()) {
                if(wide) Row(Modifier.padding(12.dp),horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                    preview(Modifier.weight(0.85f).fillMaxHeight())
                    choices(Modifier.weight(1.15f).fillMaxHeight())
                } else Column(Modifier.padding(12.dp)) {
                    preview(Modifier.weight(1f).fillMaxWidth())
                    choices(Modifier.weight(0.9f).fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun Mirror(asMoss:Boolean,look:Look,coat:Coat,modifier:Modifier) {
    val art=remember { PierArt() }
    val t by rememberInfiniteTransition(label="Walk").animateFloat(0f,6.283185f,
        infiniteRepeatable(tween(6283,easing=LinearEasing)),label="Stride")
    Canvas(modifier.clip(RoundedCornerShape(19.dp)).background(Color(0xff28655c))) {
        val wide=size.width
        val tall=size.height
        val zoom=minOf(wide/204,tall/258)
        art.draw(drawContext.canvas.nativeCanvas) {
            at(wide/2,tall*0.52f,zoom) {
                oval(0,0,102,120,0x144740)
                oval(0,-3,97,116,0xf8cb77)
                oval(0,-3,91,110,0xaaddcb)
                oval(0,83,86,20,0x73ad91)
                for(s in listOf(-1,1)) {
                    star(70*s,-44,9,GOLD);star(82*s,-27,4,CREAM)
                    dot(s*83,26,5,CREAM)
                }
                if(asMoss) at(0,84,0.94f) { moss(t,t*4,1f,true,look=look,disguise=coat) }
                else at(0,57,1.42f) { pip(t,t*3,true,1f,null,false,false,look) }
            }
        }
    }
}
