package ru.soliev.taxi

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import androidx.room.Room
import android.os.SystemClock
import org.junit.*
import org.junit.rules.*

class TimingTest {
    private val ui=createAndroidComposeRule<MainActivity>()
    private val ctx=InstrumentationRegistry.getInstrumentation().targetContext
    private val sample=object:ExternalResource(){
        override fun before(){
            check(ctx.packageName=="ru.soliev.taxi.testing")
            ctx.deleteDatabase("taxi.db")
            val db=Room.databaseBuilder(ctx,TaxiDb::class.java,"taxi.db").addCallback(TaxiDb.init).build()
            try{
                val dao=db.journal()
                db.runInTransaction{
                    val sid=dao.add(Shift("2026-12-01T08:00",42100))
                    repeat(5000){i->
                        dao.add(Ride(sid,10.0,1.0,"2026-12-01T08:30","Заказ $i"))
                    }
                    dao.add(Expense(1,sid,150.0,"2026-12-01T09:00"))
                }
            }finally{db.close()}
        }
    }
    @get:Rule val rules:RuleChain=RuleChain.outerRule(sample).around(ui)
    private fun waitFor(s:String){
        ui.waitUntil(20000){ui.onAllNodesWithText(s,substring=true).fetchSemanticsNodes().isNotEmpty()}
    }
    private fun tab(s:String){ui.onNodeWithText(s).performClick();ui.waitForIdle()}
    @Test fun responseTime(){
        waitFor("Закрыть смену")
        repeat(11){i->
            tab("Поездки")
            val input=ui.onAllNodes(hasSetTextAction())[0]
            input.performTextReplacement("Заказ 499")
            ui.waitForIdle()
            val start=SystemClock.elapsedRealtime()
            input.performTextReplacement("Заказ 4999")
            waitFor("\nЗаказ 4999")
            ui.waitForIdle()
            val search=SystemClock.elapsedRealtime()-start
            val begin=SystemClock.elapsedRealtime()
            tab("Статистика")
            waitFor("49850,00")
            val report=SystemClock.elapsedRealtime()-begin
            android.util.Log.i("TaxiTiming","run=$i search=$search report=$report")
        }
    }
}


