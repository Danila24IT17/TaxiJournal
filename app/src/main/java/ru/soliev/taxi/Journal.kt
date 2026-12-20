package ru.soliev.taxi

import androidx.room.*
import androidx.sqlite.db.SupportSQLiteDatabase

@Dao
interface Journal {
    @Query("SELECT * FROM shift ORDER BY id DESC") fun shifts():List<Shift>
    @Query("SELECT * FROM ride ORDER BY ride_at DESC,id DESC") fun rides():List<Ride>
    @Query("SELECT * FROM expense ORDER BY spent_at DESC,id DESC") fun expenses():List<Expense>
    @Query("SELECT * FROM expense_type ORDER BY id") fun types():List<Category>
    @Query("SELECT * FROM car") fun cars():List<Car>
    @Insert fun add(row:Shift):Long
    @Insert fun add(row:Ride):Long
    @Insert fun add(row:Expense):Long
    @Insert fun add(row:Category):Long
    @Insert fun add(row:Car)
    @Update fun update(row:Shift)
    @Update fun update(row:Ride)
    @Update fun update(row:Expense)
    @Update fun update(row:Category)
    @Delete fun remove(row:Category)
    @Delete fun remove(row:Ride)
    @Delete fun remove(row:Expense)
    @Delete fun remove(row:Shift)
    @Query("""SELECT t.name, SUM(e.amount) AS total, COUNT(*) AS count, AVG(e.amount) AS average
        FROM expense e JOIN expense_type t ON t.id=e.expense_type_id
        WHERE (:sid IS NULL OR e.shift_id=:sid) AND substr(e.spent_at,1,10) BETWEEN :a AND :b
        GROUP BY t.id ORDER BY total DESC""")
    fun groups(sid:Long?=null,a:String="",b:String="9999-12-31"):List<Breakdown>
}

@Database(entities=[Shift::class,Ride::class,Expense::class,Category::class,Car::class],version=1,exportSchema=false)
abstract class TaxiDb:RoomDatabase(){
    abstract fun journal():Journal
    companion object {
        val init=object:Callback(){
            override fun onCreate(db:SupportSQLiteDatabase){
                db.execSQL("INSERT INTO expense_type(name) VALUES ('Топливо'),('Мойка'),('Комиссия агрегатора'),('Связь'),('ТО и ремонт'),('Прочее')")
                db.execSQL("CREATE UNIQUE INDEX one_open ON shift(status) WHERE status='OPEN'")
                val checks=mapOf(
                    "shift" to "NEW.start_odometer<0 OR NEW.status NOT IN ('OPEN','CLOSED') OR NEW.end_odometer<NEW.start_odometer OR NEW.ended_at<NEW.started_at OR (NEW.status='CLOSED' AND (NEW.end_odometer IS NULL OR NEW.ended_at IS NULL))",
                    "ride" to "NEW.amount<=0 OR NEW.distance_km<=0",
                    "expense" to "NEW.amount<=0",
                    "expense_type" to "length(trim(NEW.name))=0")
                for((table,condition) in checks) for(op in listOf("INSERT","UPDATE")){
                    db.execSQL("CREATE TRIGGER check_${table}_$op BEFORE $op ON $table WHEN $condition BEGIN SELECT RAISE(ABORT,'invalid'); END")
                }
                db.execSQL("CREATE TRIGGER active_ride BEFORE INSERT ON ride WHEN (SELECT status FROM shift WHERE id=NEW.shift_id)='CLOSED' BEGIN SELECT RAISE(ABORT,'closed'); END")
            }
        }
    }
}
