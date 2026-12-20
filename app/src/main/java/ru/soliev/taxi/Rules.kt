package ru.soliev.taxi

import java.time.LocalDateTime
import java.time.LocalDate
import java.util.Locale

fun positive(s:String)=s.trim().replace(',','.').takeIf { it.matches(Regex("""\d{1,8}(\.\d{1,2})?""")) }?.toDoubleOrNull()?.takeIf{it>0}
fun meter(s:String)=s.toIntOrNull()?.takeIf{it>=0}
fun validDate(s:String)=runCatching{ LocalDate.parse(s) }.isSuccess
fun validTime(s:String)=s.length==16 && runCatching{LocalDateTime.parse(s.replace(' ','T'))}.isSuccess
fun plate(s:String)=s.uppercase().replace(" ","").takeIf{it.matches(Regex("[АВЕКМНОРСТУХ][0-9]{3}[АВЕКМНОРСТУХ]{2}[0-9]{2,3}"))}
fun money(n:Double)=String.format(Locale.forLanguageTag("ru"),"%.2f",n)
fun now()=LocalDateTime.now().withSecond(0).withNano(0).toString()
data class Totals(val gross:Double,val spent:Double,val count:Int){
    val net get()=gross-spent
    val average get()=if(count==0) 0.0 else gross/count
}
fun totals(r:List<Ride>,e:List<Expense>)=Totals(r.sumOf{it.amount},e.sumOf{it.amount},r.size)
fun search(rows:List<Ride>,q:String="",sid:Long?=null,from:String="",to:String="",min:Double=0.0,byAmount:Boolean=false)=
    rows.filter{it.note.contains(q.trim(),true) && (sid==null || it.shift_id==sid) &&
        it.ride_at.take(10)>=from && (to.isBlank() || it.ride_at.take(10)<=to) && it.amount>=min}
        .let{if(byAmount) it.sortedByDescending{r->r.amount} else it.sortedByDescending{r->r.ride_at}}


