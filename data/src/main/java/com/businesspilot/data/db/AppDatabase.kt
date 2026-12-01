package com.businesspilot.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.businesspilot.data.db.dao.ClientDao
import com.businesspilot.data.db.dao.CommunicationEventDao
import com.businesspilot.data.db.dao.InvoiceDao
import com.businesspilot.data.db.dao.UserProfileDao
import com.businesspilot.data.db.entity.ClientEntity
import com.businesspilot.data.db.entity.CommunicationEventEntity
import com.businesspilot.data.db.entity.InvoiceEntity
import com.businesspilot.data.db.entity.UserProfileEntity

@Database(
    entities = [
        ClientEntity::class,
        InvoiceEntity::class,
        CommunicationEventEntity::class,
        UserProfileEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun clientDao(): ClientDao
    abstract fun invoiceDao(): InvoiceDao
    abstract fun communicationEventDao(): CommunicationEventDao
    abstract fun userProfileDao(): UserProfileDao

    companion object {
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `clients` ADD COLUMN `phone` TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_communication_events_invoiceId` ON `communication_events` (`invoiceId`)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `communication_events_new` (
                        `eventId` TEXT NOT NULL,
                        `invoiceId` TEXT NOT NULL,
                        `clientId` TEXT NOT NULL,
                        `tone` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `messageBody` TEXT NOT NULL,
                        `timestampMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`eventId`),
                        FOREIGN KEY(`invoiceId`) REFERENCES `invoices`(`invoiceId`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """)
                db.execSQL("""
                    INSERT INTO `communication_events_new` (`eventId`, `invoiceId`, `clientId`, `tone`, `title`, `messageBody`, `timestampMillis`)
                    SELECT `eventId`, `invoiceId`, `clientId`, `tone`, `title`, `messageBody`, `timestampMillis` FROM `communication_events`
                """)
                db.execSQL("DROP TABLE `communication_events`")
                db.execSQL("ALTER TABLE `communication_events_new` RENAME TO `communication_events`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_communication_events_invoiceId` ON `communication_events` (`invoiceId`)")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `invoices` ADD COLUMN `currency` TEXT NOT NULL DEFAULT 'USD'")
            }
        }
    }
}
