package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import java.util.concurrent.Executors

@Database(
    entities = [MvolaTransactionEntity::class, FeeBracketEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(MvolaConverters::class)
abstract class CashPointDatabase : RoomDatabase() {
    abstract fun mvolaDao(): MvolaDao

    companion object {
        @Volatile
        private var INSTANCE: CashPointDatabase? = null

        fun getInstance(context: Context): CashPointDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CashPointDatabase::class.java,
                    "cash_point_f.db"
                )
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
