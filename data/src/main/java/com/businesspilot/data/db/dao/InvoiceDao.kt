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

    @Query("SELECT * FROM invoices")
    suspend fun getAllInvoices(): List<InvoiceEntity>

    @Transaction
    @Query("SELECT * FROM invoices WHERE clientId = :clientId ORDER BY dueDateEpochMillis ASC")
    fun observeInvoicesForClient(clientId: String): Flow<List<InvoiceWithClient>>

    @Transaction
    @Query("SELECT * FROM invoices WHERE invoiceId = :invoiceId")
    fun observeInvoiceById(invoiceId: String): Flow<InvoiceWithClient?>

    @Query("SELECT * FROM invoices WHERE invoiceId = :invoiceId")
    suspend fun getInvoiceById(invoiceId: String): InvoiceEntity?

    @Query("SELECT COUNT(*) FROM invoices WHERE lower(trim(invoiceNumber)) = lower(trim(:invoiceNumber)) AND (:excludeInvoiceId IS NULL OR invoiceId != :excludeInvoiceId)")
    suspend fun countInvoiceNumber(invoiceNumber: String, excludeInvoiceId: String? = null): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoice(invoice: InvoiceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoices(invoices: List<InvoiceEntity>)

    @Query("UPDATE invoices SET isPaid = :isPaid WHERE invoiceId = :invoiceId")
    suspend fun updateInvoicePaidStatus(invoiceId: String, isPaid: Boolean)

    @Query("DELETE FROM invoices WHERE clientId = :clientId")
    suspend fun deleteInvoicesForClient(clientId: String)

    @Query("DELETE FROM invoices")
    suspend fun deleteAllInvoices()
}
