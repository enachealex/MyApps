package com.family.kidview.pier

/** Uniform markers beside their equipment, separate from entrances. */
internal class JobSign(val job:Shift,x:Int,y:Int) {
    val at=Spot(x.toFloat(),y.toFloat())
    fun badge(a:PierArt)=with(a) {
        when(job) {
            Shift.POLICE -> star(0,-2,22,GOLD)
            Shift.FIRE -> { poly(GOLD,-16,8,-4,-23,16,6);dot(0,5,13,GOLD);dot(0,7,8,CREAM) }
            Shift.MEDIC,Shift.DOCTOR -> {
                val ink=if(job==Shift.MEDIC) CREAM else RED
                line(-15,-2,15,-2,10,ink);line(0,-17,0,13,10,ink)
            }
            Shift.CRANE -> { line(3,-24,3,-1,6,CREAM);ring(0,6,10,5,CREAM) }
            Shift.COURIER -> { box(-18,-15,36,28,4,0xe9a95a);box(-4,-15,8,28,1,CREAM) }
            Shift.PHOTO -> { box(-20,-14,40,26,6,CREAM);dot(0,-1,11,INK);dot(0,-1,6,TEAL) }
            Shift.EXEC -> { box(-12,-19,24,34,4,CREAM);for(i in -1..1) line(-7,-2+i*8,7,-2+i*8,3,INK) }
        }
    }
}
internal val shiftSigns=listOf(
    JobSign(Shift.POLICE,862,496),JobSign(Shift.DOCTOR,656,298),JobSign(Shift.FIRE,1271,841),
    JobSign(Shift.MEDIC,1288,397),JobSign(Shift.EXEC,185,406),JobSign(Shift.COURIER,1519,293),
    JobSign(Shift.PHOTO,406,475),JobSign(Shift.CRANE,938,712)
)
