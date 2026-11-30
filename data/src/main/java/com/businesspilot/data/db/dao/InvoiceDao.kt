package com.businesspilot.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.businesspilot.data.db.entity.InvoiceEntity
import com.businesspilot.data.db.entity.InvoiceWithClient
import kotlinx.coroutines.flow.Flow

@Dao
interface InvoiceDao {
    @Transaction
    @Query("SELECT * FROM invoices ORDER BY dueDateEpochMillis ASC")
    fun observeAllInvoices(): Flow<List<InvoiceWithClient>>

    @Transaction
    @Query("SELECT * FROM invoices WHERE clientId = :clientId ORDER BY dueDateEpochMillis ASC")
    fun observeInvoicesForClient(clientId: String): Flow<List<InvoiceWithClient>>

    @Transaction
    @Query("SELECT * FROM invoices WHERE invoiceId = :invoiceId")
    fun observeInvoiceById(invoiceId: String): Flow<InvoiceWithClient?>

    @Query("SELECT * FROM invoices WHERE invoiceId = :invoiceId")
    suspend fun getInvoiceById(invoiceId: String): InvoiceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoice(invoice: InvoiceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoices(invoices: List<InvoiceEntity>)
}
