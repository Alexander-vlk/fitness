package com.example.fitness.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [Client::class, Membership::class, Visit::class], version = 1)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): AppDao
}
