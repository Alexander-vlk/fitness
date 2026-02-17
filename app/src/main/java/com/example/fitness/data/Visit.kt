package com.example.fitness.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "visits",
    foreignKeys = [ForeignKey(
        entity = Membership::class,
        parentColumns = ["id"],
        childColumns = ["membershipId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("membershipId")]
)
data class Visit(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    var date: Long = System.currentTimeMillis(),
    var membershipId: Int = 0
)
