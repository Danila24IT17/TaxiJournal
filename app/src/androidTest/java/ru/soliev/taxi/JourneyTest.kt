package ru.soliev.taxi

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.*
import org.junit.rules.*
import android.graphics.Bitmap
import java.io.File

class JourneyTest {
    private val ui=createAndroidComposeRule<MainActivity>()
    private val ins=InstrumentationRegistry.getInstrumentation()
    private val ctx=ins.targetContext
    private val fresh=object:ExternalResource(){
        override fun before(){
            check(ctx.packageName=="ru.soliev.taxi.testing")
            ctx.deleteDatabase("taxi.db")
        }
    }
    @get:Rule val rules:RuleChain=RuleChain.outerRule(fresh).around(ui)
    // Each final query must yield a single value equal to 1.
    private fun verifySql(id:String, query:String){
        ui.waitForIdle()
        val path=ctx.getDatabasePath("taxi.db").path
        val mode=android.database.sqlite.SQLiteDatabase.OPEN_READONLY
        android.database.sqlite.SQLiteDatabase.openDatabase(path,null,mode).use { db ->
            db.rawQuery(query,null).use { cursor ->
                check(cursor.moveToFirst())
                val result=cursor.getInt(0)
                android.util.Log.i("TaxiSQL","$id result=$result")
                Assert.assertEquals(id,1,result)
            }
        }
    }
    private fun see(s:String){
        ui.waitUntil(20000){ui.onAllNodesWithText(s,substring=true).fetchSemanticsNodes().isNotEmpty()}
    }
    private fun tap(s:String){see(s);ui.onAllNodesWithText(s).onLast().performClick();ui.waitForIdle()}
    private fun fill(i:Int,s:String){ui.onAllNodes(hasSetTextAction())[i].performTextReplacement(s)}
    private fun shot(name:String){
        ui.waitForIdle()
        if(android.os.Build.VERSION.SDK_INT!=34)return
        Thread.sleep(420)
        File(ctx.filesDir,"$name.png").outputStream().use{ins.uiAutomation.takeScreenshot().compress(Bitmap.CompressFormat.PNG,100,it)}
    }
    private fun open(){
        tap("Открыть смену");fill(0,"42100");fill(2,"Утро");shot("open")
        tap("Сохранить");see("Закрыть смену")
    }
    private fun ride(){
        open();tap("Добавить поездку");fill(0,"450");fill(1,"12");fill(3,"Вокзал");shot("ride")
        tap("Сохранить");see("Вокзал");shot("rides")
    }
    @Test fun shift(){
        see("Открыть смену");shot("empty");open()
        tap("Смена №1   ·   Открыта");shot("shift")
        tap("Закрыть смену");fill(0,"42000");tap("Сохранить");see("Пробег меньше начального");shot("error")
        fill(0,"42150");shot("close");tap("Сохранить");see("Закрыта")
        verifySql("IT-01", "SELECT COUNT(*) FROM Shift WHERE status='CLOSED' AND end_odometer-start_odometer=50")
    }
    @Test fun trips(){
        ride();tap("450,00 ₽    /    12.0 км");shot("detail");tap("Изменить")
        fill(0,"500");shot("edit");tap("Сохранить");see("500,00")
        tap("500,00 ₽    /    12.0 км");tap("Удалить");shot("delete");tap("Отмена")
        tap("Удалить");tap("Подтвердить");see("Нет поездок")
        verifySql("IT-02", "SELECT COUNT(*) FROM Shift WHERE status='OPEN' AND NOT EXISTS (SELECT 1 FROM Ride)")
    }
    @Test fun summary(){
        ride();tap("Смены");tap("Добавить расход");fill(0,"150");fill(2,"АЗС");shot("cost")
        tap("Сохранить");see("АЗС");shot("costs");tap("Смены");shot("home")
        tap("Статистика");see("300,00");see("100,00");shot("stats")
        tap("Поездки");fill(0,"вок");see("Вокзал");tap("Фильтры");shot("filter")
        fill(0,"парк");see("Нет поездок")
        verifySql("IT-03", "SELECT COUNT(*) FROM Ride r JOIN Expense e ON e.shift_id=r.shift_id WHERE r.amount=450 AND e.amount=150 AND r.note='Вокзал'")
    }
    @Test fun standalone(){
        tap("Добавить расход");fill(0,"240");tap("Сохранить");see("Без смены")
        tap("Топливо    /    240,00 ₽");shot("costdetail");tap("Изменить");fill(0,"270");shot("costedit")
        tap("Сохранить");see("270,00");tap("Топливо    /    270,00 ₽")
        tap("Удалить");tap("Подтвердить");see("Расходов пока нет")
        verifySql("IT-04", "SELECT NOT EXISTS(SELECT 1 FROM Expense) AND NOT EXISTS(SELECT 1 FROM Shift)")
    }
    @Test fun types(){
        tap("Расходы");tap("Типы расходов");shot("types");tap("Добавить категорию")
        fill(0,"Мойка");tap("Сохранить");see("Категория уже существует")
        fill(0,"Шины");shot("type");tap("Сохранить");see("Шины")
        verifySql("IT-05", "SELECT COUNT(*)=2 AND COUNT(DISTINCT name)=2 FROM expense_type WHERE name IN ('Мойка','Шины')")
    }
    @Test fun car(){
        tap("Мой автомобиль");fill(0,"Lada");fill(1,"Vesta");fill(2,"123");tap("Сохранить")
        see("Укажите модель");fill(2,"А123ВС58");tap("Сохранить");see("Lada Vesta");shot("car");ui.onNodeWithText("Lada").assertDoesNotExist()
        verifySql("IT-06", "SELECT COUNT(*) FROM Car WHERE plate='А123ВС58' AND brand='Lada' AND model='Vesta'")
    }
    @Test fun largeAmount(){
        open();tap("Добавить поездку");fill(0,"10000000");fill(1,"10");tap("Сохранить")
        tap("10000000,00 ₽    /    10.0 км");tap("Изменить");tap("Сохранить");see("Добавить поездку")
        verifySql("IT-07", "SELECT COUNT(*) FROM Ride WHERE amount=10000000 AND distance_km=10")
    }
    @Test fun protectedType(){
        tap("Добавить расход");fill(0,"100");tap("Сохранить");see("Без смены")
        tap("Типы расходов");tap("Топливо");tap("Удалить");tap("Подтвердить");see("Категория используется")
        verifySql("IT-08", "SELECT COUNT(*) FROM Expense e JOIN expense_type t ON t.id=e.expense_type_id WHERE t.name='Топливо' AND e.amount=100")
    }
    @Test fun restart(){
        ride();ui.activityRule.scenario.recreate();see("Вокзал");tap("Смены");see("Закрыть смену")
        verifySql("IT-09", "SELECT COUNT(*) FROM Shift s JOIN Ride r ON s.id=r.shift_id WHERE s.status='OPEN' AND r.amount=450 AND r.note='Вокзал'")
    }
}

