package com.example.fitness.data

import androidx.room.*

@Dao
interface AppDao {
    @Insert suspend fun insertMembership(membership: Membership)
    @Update suspend fun updateMembership(membership: Membership)
    @Delete suspend fun deleteMembership(membership: Membership)
    @Query("SELECT * FROM memberships WHERE clientId = :clientId")
    suspend fun getMembershipsByClientId(clientId: Int): List<Membership>
    @Insert suspend fun insertClient(client: Client)
    @Update suspend fun updateClient(client: Client)
    @Delete suspend fun deleteClient(client: Client)
    @Query("SELECT * FROM clients ORDER BY surname ASC")
    suspend fun getAllClients(): List<Client>
    @Query("SELECT * FROM clients WHERE id = :clientId")
    suspend fun getClientById(clientId: Int): Client?
}
