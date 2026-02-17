package com.example.fitness.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "clients")
data class Client(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    var surname: String = "",
    var name: String = "",
    var patronymic: String = "",
    var phone: String = ""
) {
    val fullName: String
        get() = "$surname $name $patronymic"
}
