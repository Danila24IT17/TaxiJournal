package ru.soliev.taxi
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.*
import org.junit.Assert.*

class DataTest{
    val db=Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext,TaxiDb::class.java).addCallback(TaxiDb.init).build()
    val dao=db.journal()
    val start=Shift(now(),100)
    @After fun close(){db.close()}
    private fun reject(block:()->Unit){
        try{block();fail("constraint missing")}catch(_:android.database.sqlite.SQLiteConstraintException){}
    }
    @Test fun initial(){assertEquals(6,dao.types().size)}
    @Test fun unique(){reject{dao.add(Category("Мойка"))}}
    @Test fun emptyName(){reject{dao.add(Category("  "))}}
    @Test fun onlyOpen(){dao.add(start);reject{dao.add(start)}}
    @Test fun odometer(){reject{dao.add(start.copy(start_odometer=-1))}}
    @Test fun closeShift(){dao.add(start);dao.update(dao.shifts().first().copy(ended_at=now(),end_odometer=100,status="CLOSED"));dao.add(start);assertEquals(2,dao.shifts().size)}
    @Test fun invalidForeignKey(){reject{dao.add(Ride(999,100.0,1.0,now()))}}
    @Test fun cascade(){
        val sid=dao.add(start)
        dao.add(Ride(sid,130.0,1.0,now()))
        dao.add(Expense(1,sid,10.0,now()))
        dao.remove(dao.shifts().first())
        assertTrue(dao.rides().isEmpty())
        assertNull(dao.expenses().single().shift_id)
    }
    @Test fun restrict(){dao.add(Expense(1,null,10.0,now()));reject{dao.remove(dao.types().first())}}
    @Test fun invalidCost(){reject{dao.add(Expense(1,null,0.0,now()))}}
    @Test fun category(){
        val key=dao.add(Category("Шины"))
        dao.update(Category("Колёса",key))
        assertEquals("Колёса",dao.types().last().name)
        dao.remove(dao.types().last())
        assertEquals(6,dao.types().size)
    }
    @Test fun groups(){
        repeat(2){dao.add(Expense(1,null,150.0,now()))}
        assertEquals(Breakdown("Топливо",300.0,2,150.0),dao.groups().single())
    }
    @Test fun performance(){
        val key=dao.add(start)
        db.runInTransaction{repeat(5000){dao.add(Ride(key,450.0,12.0,"2026-12-10T12:00","Вокзал $it"))}}
        val elapsed=kotlin.system.measureTimeMillis{
            assertEquals(5000,search(dao.rides(),"вокзал",key,"2026-12-01","2026-12-31",300.0,true).size)
        }
        android.util.Log.i("TaxiPerf","Search: $elapsed ms")
        assertTrue("Search $elapsed ms",elapsed<=1000)
    }
}
