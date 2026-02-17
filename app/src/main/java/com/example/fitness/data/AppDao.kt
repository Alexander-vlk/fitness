package com.example.fitness.data

import androidx.room.*

@Dao
interface AppDao {
    @Insert suspend fun insertClient(client: Client)
    @Update suspend fun updateClient(client: Client)
    @Delete suspend fun deleteClient(client: Client)
    @Query("SELECT * FROM clients ORDER BY surname ASC")
    suspend fun getAllClients(): List<Client>
}
