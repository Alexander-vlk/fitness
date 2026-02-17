package com.example.fitness.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "memberships",
    foreignKeys = [ForeignKey(
        entity = Client::class,
        parentColumns = ["id"],
        childColumns = ["clientId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("clientId")]
)
data class Membership(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    var name: String = "",
    var dateStart: Long = System.currentTimeMillis(),
    var dateEnd: Long = System.currentTimeMillis(),
    var clientId: Int = 0
)
