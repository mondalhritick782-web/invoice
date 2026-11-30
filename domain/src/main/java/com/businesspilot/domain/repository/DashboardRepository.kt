package com.businesspilot.domain.repository

import com.businesspilot.domain.model.DashboardSummary
import kotlinx.coroutines.flow.Flow

interface DashboardRepository {
    fun getDashboardSummary(): Flow<DashboardSummary>
}
