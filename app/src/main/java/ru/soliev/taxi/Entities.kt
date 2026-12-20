package ru.soliev.taxi

import androidx.room.*

@Entity
data class Shift(val started_at:String, val start_odometer:Int, val note:String="",
    val ended_at:String?=null, val end_odometer:Int?=null, val status:String="OPEN",
    @PrimaryKey(autoGenerate=true) val id:Long=0)

@Entity(indices=[Index("shift_id","ride_at")], foreignKeys=[
    ForeignKey(entity=Shift::class,parentColumns=["id"],childColumns=["shift_id"],onDelete=ForeignKey.CASCADE)])
data class Ride(val shift_id:Long, val amount:Double, val distance_km:Double,
    val ride_at:String, val note:String="", @PrimaryKey(autoGenerate=true) val id:Long=0)

@Entity(tableName="expense_type", indices=[Index("name",unique=true)])
data class Category(val name:String, @PrimaryKey(autoGenerate=true) val id:Long=0)

@Entity(indices=[Index("expense_type_id","spent_at"),Index("shift_id")],foreignKeys=[
    ForeignKey(entity=Shift::class,parentColumns=["id"],childColumns=["shift_id"],onDelete=ForeignKey.SET_NULL),
    ForeignKey(entity=Category::class,parentColumns=["id"],childColumns=["expense_type_id"],onDelete=ForeignKey.RESTRICT)])
data class Expense(val expense_type_id:Long, val shift_id:Long?, val amount:Double,
    val spent_at:String, val note:String="", @PrimaryKey(autoGenerate=true) val id:Long=0)

@Entity
data class Car(val brand:String,val model:String,@PrimaryKey val plate:String)

data class Breakdown(val name:String,val total:Double,val count:Int,val average:Double)
