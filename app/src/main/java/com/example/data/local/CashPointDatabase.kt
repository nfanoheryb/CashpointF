package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.util.concurrent.Executors

@Database(
    entities = [MvolaTransactionEntity::class, FeeBracketEntity::class, FactureBracketEntity::class],
    version = 5,
    exportSchema = false
)
@TypeConverters(MvolaConverters::class)
abstract class CashPointDatabase : RoomDatabase() {
    abstract fun mvolaDao(): MvolaDao

    companion object {
        @Volatile
        private var INSTANCE: CashPointDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE mvola_transactions ADD COLUMN operator TEXT NOT NULL DEFAULT 'MVOLA'"
                )
                db.execSQL(
                    "ALTER TABLE mvola_transactions ADD COLUMN needsValidation INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `facture_brackets` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `minAmount` INTEGER NOT NULL,
                        `maxAmount` INTEGER NOT NULL,
                        `bonusI` INTEGER NOT NULL,
                        `vidinyMandefaJ` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                DefaultFactureBrackets.ALL.forEach { bracket ->
                    db.execSQL(
                        "INSERT INTO facture_brackets (minAmount, maxAmount, bonusI, vidinyMandefaJ) VALUES (?, ?, ?, ?)",
                        arrayOf<Any>(bracket.minAmount, bracket.maxAmount, bracket.bonusI, bracket.vidinyMandefaJ)
                    )
                }
            }
        }

        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE mvola_transactions ADD COLUMN manualOverride INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        val MIGRATION_4_5: Migration = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE facture_brackets ADD COLUMN saranyK INTEGER NOT NULL DEFAULT 600"
                )
            }
        }

        fun getInstance(context: Context): CashPointDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CashPointDatabase::class.java,
                    "cash_point_f.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            Executors.newSingleThreadExecutor().execute {
                                val instance = INSTANCE ?: return@execute
                                val dao = instance.mvolaDao()
                                kotlinx.coroutines.runBlocking {
                                    if (dao.countFeeBrackets() == 0) {
                                        dao.insertFeeBrackets(DefaultFeeBrackets.ALL)
                                    }
                                    if (dao.countFactureBrackets() == 0) {
                                        dao.insertFactureBrackets(DefaultFactureBrackets.ALL)
                                    }
                                }
                            }
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
