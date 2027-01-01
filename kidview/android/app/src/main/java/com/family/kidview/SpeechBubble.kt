package com.family.kidview

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.family.kidview.pier.*

/** No scrim or full-screen pointer handler. Only the replies intercept world input. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BoxWithConstraintsScope.ConversationInScene(
    talk:Speech,head:IntOffset,depart:(()->Unit)->Unit
) {
    val paper=Color(0xfffffae9)
    val ink=Color(0xff193e43)
    val compact=maxHeight<400.dp
    val bubbleHeight=maxHeight*0.33f
    Layout(modifier=Modifier.fillMaxSize(),content={
        Column(Modifier.widthIn(max=if(compact) 416.dp else 366.dp).heightIn(max=bubbleHeight)
            .shadow(3.dp,RoundedCornerShape(21.dp)).clip(RoundedCornerShape(21.dp)).background(paper)
            .verticalScroll(rememberScrollState()).padding(horizontal=17.dp,vertical=if(compact) 6.dp else 10.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Text(talk.name,color=Color(0xffad4d23),fontWeight=FontWeight.Black,fontSize=15.sp,lineHeight=18.sp)
                talk.neighbor?.let { n ->
                    Spacer(Modifier.width(10.dp))
                    Canvas(Modifier.size(87.dp,16.dp)) {
                        val a=PierArt(drawContext.canvas.nativeCanvas)
                        for(i in 0..4) a.at((i+0.5f)*size.width/5,size.height/2,size.width/225) {
                            a.heart(if(i<n.hearts) 0xed695d else 0xe4d8c3)
                        }
                    }
                }
            }
            Text(talk.words,color=ink,fontWeight=FontWeight.SemiBold,fontSize=if(compact) 14.sp else 16.sp,
                lineHeight=if(compact) 17.sp else 20.sp)
        }
        Canvas(Modifier.size(25.dp,15.dp)) {
            drawPath(Path().apply {
                moveTo(0f,0f);lineTo(size.width,0f);lineTo(size.width*0.5f,size.height);close()
            },paper)
        }
    }) { measurables,c ->
        val inset=8.dp.roundToPx()
        val gap=if(compact) 48.dp.roundToPx() else 58.dp.roundToPx()
        val content=c.copy(minWidth=0,minHeight=0,maxWidth=c.maxWidth-2*inset)
        val bubble=measurables[0].measure(content)
        val tail=measurables[1].measure(content)
        layout(c.maxWidth,c.maxHeight) {
            val x=(head.x-bubble.width/2).coerceIn(inset,c.maxWidth-bubble.width-inset)
            val y=(head.y-bubble.height-tail.height).coerceAtLeast(gap)
            bubble.place(x,y)
            tail.place((head.x-tail.width/2).coerceIn(x+inset,maxOf(x+inset,x+bubble.width-tail.width-inset)),y+bubble.height-2)
        }
    }
    FlowRow(Modifier.align(Alignment.BottomCenter).padding(horizontal=9.dp,vertical=7.dp)
        .widthIn(max=840.dp).heightIn(max=maxHeight*0.32f).verticalScroll(rememberScrollState()),
        horizontalArrangement=Arrangement.spacedBy(7.dp,Alignment.CenterHorizontally),
        verticalArrangement=Arrangement.spacedBy(6.dp)) {
        talk.replies.forEachIndexed { i,reply ->
            Row(Modifier.shadow(2.dp,RoundedCornerShape(24.dp)).clip(RoundedCornerShape(24.dp))
                .background(when(i%3) { 0 -> Color(0xffffd677);1 -> Color(0xffc4f3de);else -> paper })
                .clickable { depart(reply.choose) }.heightIn(min=if(compact) 41.dp else 47.dp)
                .padding(horizontal=15.dp,vertical=7.dp),verticalAlignment=Alignment.CenterVertically) {
                reply.icon?.let { f ->
                    Canvas(Modifier.size(29.dp)) {
                        val a=PierArt(drawContext.canvas.nativeCanvas)
                        a.at(size.width/2,size.height/2,size.width/75) { a.snack(f) }
                    }
                    Spacer(Modifier.width(7.dp))
                }
                Text(reply.words,color=ink,fontWeight=FontWeight.Bold,textAlign=TextAlign.Center,
                    fontSize=if(compact) 14.sp else 15.sp,lineHeight=18.sp)
            }
        }
    }
}
