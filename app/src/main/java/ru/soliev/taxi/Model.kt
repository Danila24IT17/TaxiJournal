package ru.soliev.taxi

import android.app.Application
import androidx.compose.runtime.*
import androidx.lifecycle.*
import androidx.room.Room
import kotlinx.coroutines.*

data class Snapshot(val shifts:List<Shift>,val rides:List<Ride>,val costs:List<Expense>,
    val types:List<Category>,val cars:List<Car>,val groups:List<Breakdown>){
    val active get()=shifts.firstOrNull{it.status=="OPEN"}
}
class Repository(app:Application){
    private val db=Room.databaseBuilder(app,TaxiDb::class.java,"taxi.db").addCallback(TaxiDb.init).build()
    fun close()=db.close()
    fun load(change:Journal.()->Unit):Snapshot = db.runInTransaction(java.util.concurrent.Callable {
        with(db.journal()){
            change()
            Snapshot(shifts(),rides(),expenses(),types(),cars(),groups())
        }
    })
}
class Model(app:Application):AndroidViewModel(app){
    private val repo=Repository(app)
    var data by mutableStateOf<Snapshot?>(null)
    var page by mutableStateOf(0)
    var selected by mutableLongStateOf(0)
    var error by mutableStateOf("")
    var busy by mutableStateOf(false)
    fun go(dest:Int,id:Long=0){
        error=""
        selected=id
        page=dest
    }
    fun save(dest:Int,action:Journal.()->Unit){
        if(busy)return
        busy=true
        viewModelScope.launch{
            try{
                data=withContext(Dispatchers.IO){repo.load(action)}
                go(dest)
            }catch(e:Exception){
                error=getApplication<Application>().getString(R.string.failed)
            }finally{busy=false}
        }
    }
    init{save(0){}}
    override fun onCleared(){repo.close();super.onCleared()}
}

