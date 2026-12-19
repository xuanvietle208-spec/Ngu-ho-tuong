package com.example.myapp.domain

import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale

object FinanceDate {
    // Lấy ngày hiện tại theo thiết bị
    fun today(): Int {
        val calendar = GregorianCalendar()

        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH) + 1
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        return year * 10000 + month * 100 + day
    }

    // Lấy năm
    fun year(date: Int): Int {
        return date / 10000
    }

    // Lấy tháng
    fun month(date: Int): Int {
        return date / 100 % 100
    }

    // Lấy ngày trong tháng
    fun day(date: Int): Int {
        return date % 100
    }

    // Định dạng ngày để hiển thị
    fun format(date: Int): String {
        return "%02d/%02d/%04d".format(
            Locale.ROOT,
            day(date),
            month(date),
            year(date)
        )
    }

    // Kiểm tra hai ngày có cùng tháng và năm
    fun sameMonth(date1: Int, date2: Int): Boolean {
        return date1 / 100 == date2 / 100
    }

    // Kiểm tra hai ngày có cùng năm
    fun sameYear(date1: Int, date2: Int): Boolean {
        return year(date1) == year(date2)
    }

    // Kiểm tra ngày hợp lệ
    fun isValid(date: Int): Boolean {
        if (date !in 10000101..99991231) return false

        return try {
            val calendar = GregorianCalendar()

            calendar.clear()
            calendar.isLenient = false

            calendar.set(
                year(date),
                month(date) - 1,
                day(date),
                12,
                0
            )

            calendar.timeInMillis

            true
        } catch (e: IllegalArgumentException) {
            false
        }
    }

    fun transactionDayError(day: Int): String? {
        return when {
            !isValid(day) ->
                "Ngày giao dịch không hợp lệ"

            day > today() ->
                "Không được nhập ngày trong tương lai"

            else -> null
        }
    }

    // Lấy thứ trong tuần
    fun dayOfWeek(date: Int): String {
        require(isValid(date)) {
            "Ngày không hợp lệ"
        }

        val calendar = GregorianCalendar()

        calendar.clear()

        calendar.set(
            year(date),
            month(date) - 1,
            day(date),
            12,
            0
        )

        return when (calendar.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "Thứ hai"
            Calendar.TUESDAY -> "Thứ ba"
            Calendar.WEDNESDAY -> "Thứ tư"
            Calendar.THURSDAY -> "Thứ năm"
            Calendar.FRIDAY -> "Thứ sáu"
            Calendar.SATURDAY -> "Thứ bảy"
            Calendar.SUNDAY -> "Chủ nhật"
            else -> ""
        }
    }

    // Hiển thị ngày giao dịch
    fun label(date: Int): String {
        if (!isValid(date)) return "Ngày không hợp lệ"

        return if (date == today()) {
            "Hôm nay · ${format(date)}"
        } else {
            "${dayOfWeek(date)} · ${format(date)}"
        }
    }

    // Chuyển dữ liệu cũ sang định dạng mới
    fun fromStoredDate(value: Int): Int {
        return if (value in 1..31) {
            20261200 + value
        } else {
            value
        }
    }
}