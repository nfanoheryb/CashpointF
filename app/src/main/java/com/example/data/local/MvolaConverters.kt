package com.example.data.local

import androidx.room.TypeConverter

class MvolaConverters {
    @TypeConverter
    fun fromOperatorType(operator: OperatorType): String = operator.name

    @TypeConverter
    fun toOperatorType(value: String): OperatorType =
        OperatorType.entries.firstOrNull { it.name == value } ?: OperatorType.MVOLA

    @TypeConverter
    fun fromTransactionType(type: TransactionType): String = type.name

    @TypeConverter
    fun toTransactionType(value: String): TransactionType =
        TransactionType.entries.firstOrNull { it.name == value } ?: TransactionType.DEPOT
}
