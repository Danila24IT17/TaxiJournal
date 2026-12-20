package ru.soliev.taxi

import android.os.Bundle
import androidx.activity.*
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.*

val ink=Color(0xff142638)
val mint=Color(0xff006857)
val yellow=Color(0xffffd354)
val paper=Color(0xfff1f4f6)
val full=Modifier.fillMaxWidth()
val shape=RoundedCornerShape(16.dp)

class MainActivity:ComponentActivity(){
    private val vm:Model by viewModels()
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent{
            MaterialTheme(colorScheme=lightColorScheme(primary=mint,background=paper,surface=Color.White)){
                Dashboard(vm)
            }
        }
    }

    @Composable fun Action(label:String,alt:Boolean=false,click:()->Unit){
        Button(onClick=click,modifier=full.heightIn(min=50.dp),shape=shape,
            colors=ButtonDefaults.buttonColors(if(alt)Color.White else yellow,ink)){
            Text(label,fontWeight=FontWeight.Bold,fontSize=16.sp)
        }
    }
    @Composable fun Panel(head:String,body:String,click:()->Unit){
        Column(full.background(Color.White,shape).clickable(onClick=click).padding(17.dp)){
            Text(head,color=ink,fontWeight=FontWeight.Bold,fontSize=17.sp)
            Spacer(Modifier.height(5.dp))
            Text(body,color=Color(0xff485c68),fontSize=14.sp)
        }
    }
    @Composable fun Field(label:String,s:String,set:(String)->Unit){
        OutlinedTextField(s,{set(it);vm.error=""},modifier=full,label={Text(label)},singleLine=true,shape=shape)
    }
    @Composable fun Pick(label:String,items:List<Pair<Long,String>>,value:Long,set:(Long)->Unit){
        var expanded by remember{mutableStateOf(false)}
        Box{
            Action(label+"  ·  "+items.find{it.first==value}?.second+"  ▾",true){expanded=true}
            DropdownMenu(expanded,{expanded=false}){
                items.forEach{(id,title)-> DropdownMenuItem({Text(title)},{set(id);expanded=false})}
            }
        }
    }
    @Composable fun Summary(t:Totals,title:String){
        Column(full.background(ink,shape).padding(20.dp)){
            Text(title,color=Color.White,fontSize=15.sp)
            Text(money(t.net)+" ₽",color=yellow,fontWeight=FontWeight.Bold,fontSize=34.sp)
            Text(getString(R.string.label_2).fmt(money(t.gross),money(t.spent)),color=Color.White,fontSize=14.sp)
            Spacer(Modifier.height(14.dp))
            Text(getString(R.string.label_3).fmt(t.count,money(t.average)),color=Color.White,fontSize=14.sp)
        }
    }
    fun String.fmt(vararg a:Any)=format(*a)
    @Composable fun Dashboard(m:Model){
        val d=m.data
        if(d==null){Box(Modifier.safeDrawingPadding()){Text(m.error.ifEmpty{getString(R.string.label_4)})};return}
        val p=m.page
        val id=m.selected
        val active=d.active
        val tabs=listOf(getString(R.string.label_5),getString(R.string.label_6),getString(R.string.label_7),getString(R.string.label_8))
        val titles=tabs+listOf(getString(R.string.label_9),getString(R.string.label_10),getString(R.string.label_11).fmt(id),
            getString(R.string.label_12),getString(R.string.label_13),getString(R.string.label_14),getString(R.string.label_15),getString(R.string.label_16),getString(R.string.label_17),
            getString(R.string.label_18),getString(R.string.label_19),getString(R.string.label_20))
        val tab=when(p){in 7..9->1;in 10..13,15->2;3->3;else->0}
        val parent=if(p==15)13 else tab
        BackHandler(p!=0){m.go(if(p<4)0 else parent)}
        Scaffold(modifier=Modifier.safeDrawingPadding().imePadding(),bottomBar={
            Row(full.background(Color.White).padding(vertical=6.dp)){
                tabs.forEachIndexed{i,s->
                    Column(Modifier.weight(1f).clickable{m.go(i)}.padding(vertical=6.dp),
                        horizontalAlignment=androidx.compose.ui.Alignment.CenterHorizontally){
                        Text(listOf("▤","↗","−","▥")[i],color=ink,fontSize=21.sp,
                            modifier=Modifier.background(if(tab==i)yellow else Color.White,shape).padding(horizontal=18.dp))
                        Text(s,fontSize=12.sp,color=ink,fontWeight=FontWeight.Bold)
                    }
                }
            }
        }){pad->
          key(p,id){
            var confirm by rememberSaveable{mutableStateOf(false)}
            var query by rememberSaveable{mutableStateOf("")}
            var from by rememberSaveable{mutableStateOf("")}
            var to by rememberSaveable{mutableStateOf("")}
            var min by rememberSaveable{mutableStateOf("")}
            var sid by rememberSaveable{mutableLongStateOf(0)}
            var cat by rememberSaveable{mutableLongStateOf(0)}
            var sort by rememberSaveable{mutableStateOf(false)}
            var filters by rememberSaveable{mutableStateOf(false)}
            val shifts=d.shifts.map{it.id to "№"+it.id+" · "+it.started_at.take(10)}
            val types=d.types.map{it.id to it.name}
            val shift=d.shifts.find{it.id==id}
            val r=d.rides.find{it.id==id}
            val e=d.costs.find{it.id==id}
            val type=d.types.find{it.id==id}
            fun category(n:Long)=d.types.first{it.id==n}.name
            val noShift=getString(R.string.label_21)
            fun ref(n:Long?)=if(n==null)noShift else getString(R.string.label_11).fmt(n)
            val filterId=sid.takeIf{it!=0L}
            val rides=remember(d,query,filterId,from,to,min,sort){
                search(d.rides,query,filterId,from,to,positive(min)?:0.0,sort)
            }
            val costs=d.costs.filter{(cat==0L || cat==it.expense_type_id) && (sid==0L || sid==it.shift_id)
                && it.spent_at.take(10)>=from && (to.isBlank() || it.spent_at.take(10)<=to)}
            val t=totals(rides,costs)
            var csv by rememberSaveable{mutableStateOf("")}
            val export=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")){uri->
                if(uri!=null)lifecycleScope.launch{
                    runCatching{withContext(Dispatchers.IO){checkNotNull(contentResolver.openOutputStream(uri)).bufferedWriter().use{it.write(csv)}}}
                        .onFailure{m.error=getString(R.string.label_22)}
                }
            }
            Column(Modifier.padding(pad).padding(horizontal=16.dp)){
                Row(full.padding(vertical=12.dp),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){
                    if(p>=4)TextButton({m.go(parent)}){Text(getString(R.string.label_23))}
                    Text(titles[p],fontSize=24.sp,fontWeight=FontWeight.Bold,color=ink,modifier=Modifier.weight(1f))
                    if(p==0)TextButton({m.go(14)}){Text(getString(R.string.label_19))}
                }
                if(m.error!="")Text(m.error,color=Color(0xffa01b18),modifier=full.padding(bottom=8.dp))
                LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp),contentPadding=PaddingValues(bottom=18.dp)){
                    if(p==0){
                        item{
                            if(active==null){
                                Panel(getString(R.string.label_24),getString(R.string.label_25)){m.go(4)}
                            }else{
                                Summary(totals(d.rides.filter{it.shift_id==active.id},d.costs.filter{it.shift_id==active.id}),
                                    getString(R.string.label_26).fmt(active.id))
                            }
                        }
                        if(active==null)item{Action(getString(R.string.label_9)){m.go(4)}}
                        else item{Action(getString(R.string.label_27)){m.go(7)}}
                        item{Action(getString(R.string.label_28),true){m.go(10)}}
                        if(active!=null)item{Action(getString(R.string.label_10),true){m.go(5)}}
                        item{Text(getString(R.string.label_29),fontSize=19.sp,fontWeight=FontWeight.Bold)}
                        items(d.shifts){s->Panel(ref(s.id)+"   ·   "+if(s.ended_at==null)getString(R.string.label_30) else getString(R.string.label_31),
                            s.started_at.replace('T',' ')+"    /    "+s.start_odometer+getString(R.string.label_32)){m.go(6,s.id)}}
                    }
                    if(p==6 && shift!=null){
                        item{Summary(totals(d.rides.filter{it.shift_id==id},d.costs.filter{it.shift_id==id}),getString(R.string.label_33))}
                        item{Panel(shift.started_at.replace('T',' ')+" — "+(shift.ended_at?.replace('T',' ')?: getString(R.string.label_30)),
                            getString(R.string.label_34)+shift.start_odometer+" → "+(shift.end_odometer?:"…")+getString(R.string.label_35)+
                            getString(R.string.label_36)+(shift.end_odometer?.minus(shift.start_odometer)?:"…")+getString(R.string.label_35)+shift.note){}}
                        if(shift==active)item{Action(getString(R.string.label_10)){m.go(5)}}
                        item{Action(getString(R.string.label_37),true){confirm=true}}
                    }

                    if(p in 1..3){
                        if(p==1){
                            item{Action(if(active==null)getString(R.string.label_9) else getString(R.string.label_27)){m.go(if(active==null)4 else 7)}}
                            item{Field(getString(R.string.label_38),query){query=it}}
                        }
                        if(p==2){
                            item{Action(getString(R.string.label_28)){m.go(10)}}
                            item{Action(getString(R.string.label_18),true){m.go(13)}}
                        }
                        item{Action(if(filters)getString(R.string.label_39) else getString(R.string.label_40),true){filters=!filters}}
                        if(filters){
                            if(p==1 && rides.isEmpty())item{Text(getString(R.string.label_50))}
                            item{Pick(getString(R.string.label_41),listOf(0L to getString(R.string.label_42))+shifts,sid){sid=it}}
                            if(p==2)item{Pick(getString(R.string.label_20),listOf(0L to getString(R.string.label_42))+types,cat){cat=it}}
                            item{Field(getString(R.string.label_43),from){from=it}}
                            item{Field(getString(R.string.label_44),to){to=it}}
                            if(p==1){
                                item{Field(getString(R.string.label_45),min){min=it}}
                                item{Action(if(sort)getString(R.string.label_46) else getString(R.string.label_47),true){sort=!sort}}
                            }
                            item{TextButton({sid=0;cat=0;from="";to="";min="";query="";sort=false}){Text(getString(R.string.label_48))}}
                        }
                        if((from!=""&&!validDate(from))||(to!=""&&(!validDate(to)||from>to))||(min!=""&&positive(min)==null)){
                            item{Text(getString(R.string.label_49),color=Color.Red)}
                        }else when(p){
                            1->{
                                if(!filters && rides.isEmpty())item{Text(getString(R.string.label_50))}
                                items(rides){x->Panel(money(x.amount)+" ₽    /    "+x.distance_km+getString(R.string.label_32),
                                    x.ride_at.replace('T',' ')+"   ·   "+ref(x.shift_id)+"\n"+x.note){m.go(8,x.id)}}
                            }
                            2->{
                                if(costs.isEmpty())item{Text(getString(R.string.label_51))}
                                items(costs){x->Panel(category(x.expense_type_id)+"    /    "+money(x.amount)+" ₽",
                                    x.spent_at.replace('T',' ')+"   ·   "+ref(x.shift_id)+"\n"+x.note){m.go(11,x.id)}}
                            }
                            else->{
                                item{Summary(t,if(sid==0L)getString(R.string.label_52) else ref(sid))}
                                item{Text(getString(R.string.label_53),fontSize=19.sp,fontWeight=FontWeight.Bold)}
                                val groups=if(sid==0L&&from==""&&to=="")d.groups else costs.groupBy{it.expense_type_id}.map{(n,g)->
                                    Breakdown(category(n),g.sumOf{it.amount},g.size,g.map{it.amount}.average())}
                                if(groups.isEmpty())item{Text(getString(R.string.label_54))}
                                items(groups){g->Panel(g.name+"    "+money(g.total)+" ₽",
                                    money(100*g.total/t.spent)+" %    /    "+g.count+" × "+money(g.average)+" ₽"){}}
                                item{Action(getString(R.string.label_55)){
                                    csv="\uFEFF"+getString(R.string.label_56)+"\r\n"+
                                        listOf(t.count,money(t.gross),money(t.spent),money(t.net),money(t.average)).joinToString(";")
                                    export.launch("taxi.csv")
                                }}
                            }
                        }
                    }
                    if(p==8&&r!=null || p==11&&e!=null){
                        item{if(p==8&&r!=null)Panel(money(r.amount)+" ₽  /  "+r.distance_km+getString(R.string.label_32),
                            ref(r.shift_id)+"\n"+r.ride_at.replace('T',' ')+"\n"+r.note){}
                        else if(e!=null)Panel(category(e.expense_type_id)+"  /  "+money(e.amount)+" ₽",
                            ref(e.shift_id)+"\n"+e.spent_at.replace('T',' ')+"\n"+e.note){}}
                        item{Action(getString(R.string.label_57)){m.go(p+1,id)}}
                        item{Action(getString(R.string.label_58),true){confirm=true}}
                    }
                    if(p==13){
                        item{Action(getString(R.string.label_59)){m.go(15)}}
                        items(d.types){x->Panel(x.name,getString(R.string.label_60)){m.go(15,x.id)}}
                    }
                    if(p==14)items(d.cars.reversed()){x->Panel(x.brand+" "+x.model,x.plate){}}
                    if(p in listOf(4,5,7,9,10,12,14,15))item(key=if(p==14)d.cars.size else -1){
                        val ride=p==7||p==9
                        val cost=p==10||p==12
                        var a by rememberSaveable{mutableStateOf(when(p){
                            9->money(r!!.amount);12->money(e!!.amount);15->type?.name.orEmpty();else->""})}
                        var b by rememberSaveable{mutableStateOf(if(p==9)money(r!!.distance_km) else "")}
                        var note by rememberSaveable{mutableStateOf(when(p){9->r!!.note;12->e!!.note;else->""})}
                        var time by rememberSaveable{mutableStateOf(when(p){9->r!!.ride_at;12->e!!.spent_at;else->now()}.replace('T',' '))}
                        var group by rememberSaveable{mutableLongStateOf(if(p==12)e!!.expense_type_id else types.firstOrNull()?.first?:0L)}
                        var link by rememberSaveable{mutableLongStateOf(if(p==12)e!!.shift_id?:0L else active?.id?:0L)}
                        Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
                            if(p==5)Text(getString(R.string.label_61)+active!!.start_odometer+getString(R.string.label_32))
                            if(cost){
                                if(types.isEmpty())Action(getString(R.string.label_59)){m.go(15)}
                                else Pick(getString(R.string.label_62),types,group){group=it}
                                Pick(getString(R.string.label_41),listOf(0L to noShift)+shifts,link){link=it}
                            }
                            Field(when(p){4,5->getString(R.string.label_63);14->getString(R.string.label_64);15->getString(R.string.label_65);else->getString(R.string.label_66)},a){a=it}
                            if(ride||p==14)Field(if(ride)getString(R.string.label_67) else getString(R.string.label_68),b){b=it}
                            if(p<14)Field(getString(R.string.label_69),time){time=it}
                            if(p!=15&&p!=5)Field(if(p==14)getString(R.string.label_70) else getString(R.string.label_71),note){note=it}
                            Action(getString(R.string.label_72)){
                                val at=time.replace(' ','T')
                                val n=meter(a)
                                val amount=positive(a)
                                val km=positive(b)
                                val number=plate(note)
                                val name=a.trim()
                                when{
                                    p<14&&!validTime(time)->m.error=getString(R.string.label_73)
                                    p<=5&&n==null->m.error=getString(R.string.label_74)
                                    p==4->m.save(0){add(Shift(at,n!!,note))}
                                    p==5&&n!!<active!!.start_odometer->m.error=getString(R.string.label_75)
                                    p==5&&at<active!!.started_at->m.error=getString(R.string.label_76)
                                    p==5->m.save(0){update(active!!.copy(ended_at=at,end_odometer=n,status="CLOSED"))}
                                    (ride||cost)&&amount==null->m.error=getString(R.string.label_77)
                                    ride&&km==null->m.error=getString(R.string.label_78)
                                    p==7->m.save(1){add(Ride(active!!.id,amount!!,km!!,at,note))}
                                    p==9->m.save(1){update(r!!.copy(amount=amount!!,distance_km=km!!,ride_at=at,note=note))}
                                    cost&&group==0L->m.error=getString(R.string.label_79)
                                    cost->m.save(2){
                                        val row=Expense(group,link.takeIf{it!=0L},amount!!,at,note,id)
                                        if(p==10)add(row) else update(row)
                                    }
                                    name.isEmpty()->m.error=getString(R.string.label_80)
                                    p==14&&(number==null||b.isBlank())->m.error=getString(R.string.label_81)
                                    p==14&&d.cars.any{it.plate==number}->m.error=getString(R.string.label_82)
                                    p==14->m.save(14){add(Car(name,b.trim(),number!!))}
                                    d.types.any{it.id!=id&&it.name.equals(name,true)}->m.error=getString(R.string.label_83)
                                    else->m.save(13){if(id==0L)add(Category(name)) else update(Category(name,id))}
                                }
                            }
                            if(p==15&&id!=0L)Action(getString(R.string.label_58),true){confirm=true}
                        }
                    }
                }
            }
            if(confirm)AlertDialog(onDismissRequest={confirm=false},title={Text(getString(R.string.label_84))},
                text={Text(if(p==6)getString(R.string.label_85) else getString(R.string.label_86))},
                dismissButton={TextButton({confirm=false}){Text(getString(R.string.label_87))}},
                confirmButton={TextButton({
                    confirm=false
                    when(p){
                        6->m.save(0){remove(shift!!)}
                        8->m.save(1){remove(r!!)}
                        11->m.save(2){remove(e!!)}
                        15->if(d.costs.any{it.expense_type_id==id})m.error=getString(R.string.label_88)
                            else m.save(13){remove(type!!)}
                    }
                }){Text(getString(R.string.label_89))}})
          }
        }
    }
}

