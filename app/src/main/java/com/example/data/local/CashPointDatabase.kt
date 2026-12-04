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
    entities = [MvolaTransactionEntity::class, FeeBracketEntity::class],
    version = 2,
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

        fun getInstance(context: Context): CashPointDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CashPointDatabase::class.java,
                    "cash_point_f.db"
                )
                    .addMigrations(MIGRATION_1_2)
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
