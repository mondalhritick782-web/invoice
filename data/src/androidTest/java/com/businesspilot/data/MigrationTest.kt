package com.businesspilot.data

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.businesspilot.data.db.AppDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class MigrationTest {

    private val TEST_DB = "migration-test.db"

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java.canonicalName,
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    @Throws(IOException::class)
    fun migrate4To5() {
        var db: SupportSQLiteDatabase = helper.createDatabase(TEST_DB, 4).apply {
            execSQL("""
                INSERT INTO invoices (invoiceId, invoiceNumber, clientId, amount, dueDateEpochMillis, isPaid, notes, createdAtMillis)
                VALUES ('inv_1', 'INV-001', 'client_1', 1000.0, 1735689600000, 0, 'Test notes', 1735000000000)
            """)
            close()
        }

        db = helper.runMigrationsAndValidate(TEST_DB, 5, true, AppDatabase.MIGRATION_4_5)

        val cursor = db.query("SELECT invoiceId, amount, currency FROM invoices WHERE invoiceId = 'inv_1'")
        assertTrue(cursor.moveToFirst())
        assertEquals("inv_1", cursor.getString(0))
        assertEquals(1000.0, cursor.getDouble(1), 0.001)
        assertEquals("USD", cursor.getString(2))
        cursor.close()
    }
}
