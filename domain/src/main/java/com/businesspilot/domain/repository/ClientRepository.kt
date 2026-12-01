package com.businesspilot.domain.repository

import com.businesspilot.domain.model.ClientProfile
import com.businesspilot.domain.model.ClientSummary
import kotlinx.coroutines.flow.Flow

interface ClientRepository {
    fun observeClientProfile(clientId: String): Flow<ClientProfile>
    fun observeClients(): Flow<List<ClientSummary>>
    suspend fun addClient(name: String, phone: String, email: String = ""): Result<String>
    suspend fun updateClient(clientId: String, companyName: String, phone: String, email: String = ""): Result<Unit>
    suspend fun deleteClient(clientId: String): Result<Unit>
}
