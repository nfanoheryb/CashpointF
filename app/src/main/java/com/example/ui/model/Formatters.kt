package com.example.ui.model

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

enum class PeriodMode(val label: String) {
    DAILY("Isan'andro"),
    WEEKLY("Isan-kerinandro"),
    MONTHLY("Isan-bolana"),
    YEARLY("Isan-taona")
}

object Formatters {
    private val spaceSymbols = DecimalFormatSymbols(Locale.FRANCE).apply {
        groupingSeparator = ' '
    }

    private val numberFormat = DecimalFormat("#,##0", spaceSymbols)

    fun formatNumber(value: Long): String = numberFormat.format(value)

    fun formatAr(value: Long): String = "${formatNumber(value)} Ar"

    fun formatSignedPercent(percent: Double): String {
        val absVal = abs(percent)
        val formattedAbs = if (absVal % 1.0 < 0.05 || absVal % 1.0 > 0.95) {
            String.format(Locale.US, "%.0f", absVal)
        } else {
            String.format(Locale.US, "%.1f", absVal)
        }
        return when {
            percent > 0.0001 -> "+$formattedAbs%"
            percent < -0.0001 -> "-$formattedAbs%"
            else -> "0%"
        }
    }

    fun utcPickerMillisToLocalDayStart(utcMillis: Long): Long {
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMillis
        }
        return Calendar.getInstance().apply {
            set(
                utcCal.get(Calendar.YEAR),
                utcCal.get(Calendar.MONTH),
                utcCal.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0
            )
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun localDayStartToUtcPickerMillis(localDayStart: Long): Long {
        val localCal = Calendar.getInstance().apply {
            timeInMillis = localDayStart
        }
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(
                localCal.get(Calendar.YEAR),
                localCal.get(Calendar.MONTH),
                localCal.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0
            )
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun dayEndFromStart(localDayStart: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = localDayStart
            add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis
    }

    fun formatShortDate(millis: Long): String {
        return SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE).format(Date(millis))
    }

    fun formatCompactDate(millis: Long): String {
        return SimpleDateFormat("dd/MM", Locale.FRANCE).format(Date(millis))
    }

    fun periodBounds(mode: PeriodMode, offset: Int, nowMillis: Long = System.currentTimeMillis()): Pair<Long, Long> {
        val start = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val end = Calendar.getInstance()

        when (mode) {
            PeriodMode.DAILY -> {
                start.add(Calendar.DAY_OF_YEAR, offset)
                end.timeInMillis = start.timeInMillis
                end.add(Calendar.DAY_OF_YEAR, 1)
            }

            PeriodMode.WEEKLY -> {
                start.firstDayOfWeek = Calendar.MONDAY
                start.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
                start.add(Calendar.WEEK_OF_YEAR, offset)
                end.timeInMillis = start.timeInMillis
                end.add(Calendar.WEEK_OF_YEAR, 1)
            }

            PeriodMode.MONTHLY -> {
                start.set(Calendar.DAY_OF_MONTH, 1)
                start.add(Calendar.MONTH, offset)
                end.timeInMillis = start.timeInMillis
                end.add(Calendar.MONTH, 1)
            }

            PeriodMode.YEARLY -> {
                start.set(Calendar.MONTH, Calendar.JANUARY)
                start.set(Calendar.DAY_OF_MONTH, 1)
                start.add(Calendar.YEAR, offset)
                end.timeInMillis = start.timeInMillis
                end.add(Calendar.YEAR, 1)
            }
        }
        return start.timeInMillis to end.timeInMillis
    }

    fun periodDisplayLabel(mode: PeriodMode, offset: Int, nowMillis: Long = System.currentTimeMillis()): String {
        val (startMillis, endMillis) = periodBounds(mode, offset, nowMillis)
        return when (mode) {
            PeriodMode.DAILY -> {
                val dateFmt = SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE).format(Date(startMillis))
                when (offset) {
                    0 -> "Androany • $dateFmt"
                    -1 -> "Omaly • $dateFmt"
                    else -> dateFmt
                }
            }

            PeriodMode.WEEKLY -> {
                val shortFmt = SimpleDateFormat("dd/MM", Locale.FRANCE)
                val endInclusive = Date(endMillis - 1L)
                val prefix = if (offset == 0) "Ity herinandro ity • " else ""
                "$prefix${shortFmt.format(Date(startMillis))} – ${shortFmt.format(endInclusive)}"
            }

            PeriodMode.MONTHLY -> {
                val cal = Calendar.getInstance().apply { timeInMillis = startMillis }
                val malagasyMonths = listOf(
                    "Janoary", "Febroary", "Martsa", "Aprily", "Mey", "Jona",
                    "Jolay", "Aogositra", "Septambra", "Oktobra", "Novambra", "Desambra"
                )
                val monthName = malagasyMonths[cal.get(Calendar.MONTH)]
                val year = cal.get(Calendar.YEAR)
                "$monthName $year"
            }

            PeriodMode.YEARLY -> {
                val cal = Calendar.getInstance().apply { timeInMillis = startMillis }
                val year = cal.get(Calendar.YEAR)
                if (offset == 0) "Taona $year (Ity taona ity)" else "Taona $year"
            }
        }
    }
}
