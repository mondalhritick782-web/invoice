package com.businesspilot.domain.repository

import com.businesspilot.domain.model.ClientProfile
import com.businesspilot.domain.model.ClientSummary
import kotlinx.coroutines.flow.Flow

interface ClientRepository {
    fun observeClientProfile(clientId: String): Flow<ClientProfile>
    fun observeClients(): Flow<List<ClientSummary>>
}
