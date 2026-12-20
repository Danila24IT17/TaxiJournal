package ru.soliev.taxi
import org.junit.Test
import org.junit.Assert.*

class RulesTest{
    val ride=Ride(1,450.0,12.0,"2026-12-10T10:00","Вокзал")
    val rows=listOf(ride,ride.copy(shift_id=2,amount=300.0,ride_at="2026-12-11T12:00",note="Центр"))
    @Test fun zero(){assertNull(positive("0"))}
    @Test fun negative(){assertNull(positive("-1"))}
    @Test fun comma(){assertEquals(1.25,positive("1,25")!!,0.0)}
    @Test fun penny(){assertEquals(0.01,positive("0.01")!!,0.0)}
    @Test fun precision(){assertNull(positive("1.234"))}
    @Test fun infinite(){assertNull(positive("Infinity"))}
    @Test fun start(){assertEquals(0,meter("0"))}
    @Test fun invalidMeter(){assertNull(meter("-1"))}
    @Test fun date(){assertFalse(validDate("2026-02-29"))}
    @Test fun time(){assertTrue(validTime("2026-12-10 15:23"))}
    @Test fun badTime(){assertFalse(validTime("2026-12-10 25:23"))}
    @Test fun number(){assertEquals("А123ВС58",plate("а123 вс58"))}
    @Test fun badNumber(){assertNull(plate("123"))}
    @Test fun empty(){assertEquals(0.0,totals(emptyList(),emptyList()).average,0.0)}
    @Test fun balance(){assertEquals(550.0,totals(rows,listOf(Expense(1,null,200.0,now()))).net,0.0)}
    @Test fun mean(){assertEquals(375.0,totals(rows,emptyList()).average,0.0)}
    @Test fun caseInsensitive(){assertEquals(listOf(ride),search(rows,"вОК"))}
    @Test fun range(){assertEquals(listOf(ride),search(rows,from="2026-12-10",to="2026-12-10"))}
    @Test fun shift(){assertEquals(listOf(ride),search(rows,sid=1))}
    @Test fun amount(){assertEquals(listOf(ride),search(rows,min=450.0))}
    @Test fun sort(){assertEquals(ride,search(rows,byAmount=true).first())}
}
