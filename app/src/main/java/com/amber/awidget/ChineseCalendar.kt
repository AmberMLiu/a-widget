package com.amber.awidget

import java.util.Calendar

object ChineseCalendar {

    // 1900～2100 年农历数据
    private val CHINESE_CALENDAR_INFO = intArrayOf(
        0x04bd8, 0x04ae0, 0x0a570, 0x054d5, 0x0d260, 0x0d950,
        0x16554, 0x056a0, 0x09ad0, 0x055d2, 0x04ae0, 0x0a5b6,
        0x0a4d0, 0x0d250, 0x1d255, 0x0b540, 0x0d6a0, 0x0ada2,
        0x095b0, 0x14977, 0x04970, 0x0a4b0, 0x0b4b5, 0x06a50,
        0x06d40, 0x1ab54, 0x02b60, 0x09570, 0x052f2, 0x04970,
        0x06566, 0x0d4a0, 0x0ea50, 0x06e95, 0x05ad0, 0x02b60,
        0x186e3, 0x092e0, 0x1c8d7, 0x0c950, 0x0d4a0, 0x1d8a6,
        0x0b550, 0x056a0, 0x1a5b4, 0x025d0, 0x092d0, 0x0d2b2,
        0x0a950, 0x0b557, 0x06ca0, 0x0b550, 0x15355, 0x04da0,
        0x0a5d0, 0x14573, 0x052d0, 0x0a9a8, 0x0e950, 0x06aa0,
        0x0aea6, 0x0ab50, 0x04b60, 0x0aae4, 0x0a570, 0x05260,
        0x0f263, 0x0d950, 0x05b57, 0x056a0, 0x096d0, 0x04dd5,
        0x04ad0, 0x0a4d0, 0x0d4d4, 0x0d250, 0x0d558, 0x0b540,
        0x0b5a0, 0x195a6, 0x095b0, 0x049b0, 0x0a974, 0x0a4b0,
        0x0b27a, 0x06a50, 0x06d40, 0x0af46, 0x0ab60, 0x09570,
        0x04af5, 0x04970, 0x064b0, 0x074a3, 0x0ea50, 0x06b58,
        0x055c0, 0x0ab60, 0x096d5, 0x092e0, 0x0c960, 0x0d954,
        0x0d4a0, 0x0da50, 0x07552, 0x056a0, 0x0abb7, 0x025d0,
        0x092d0, 0x0cab5, 0x0a950, 0x0b4a0, 0x0baa4, 0x0ad50,
        0x055d9, 0x04ba0, 0x0a5b0, 0x15176, 0x052b0, 0x0a930,
        0x07954, 0x06aa0, 0x0ad50, 0x05b52, 0x04b60, 0x0a6e6,
        0x0a4e0, 0x0d260, 0x0ea65, 0x0d530, 0x05aa0, 0x076a3,
        0x096d0, 0x04bd7, 0x04ad0, 0x0a4d0, 0x1d0b6, 0x0d250,
        0x0d520, 0x0dd45, 0x0b5a0, 0x056d0, 0x055b2, 0x049b0,
        0x0a577, 0x0a4b0, 0x0aa50, 0x1b255, 0x06d20, 0x0ada0,
        0x14b63, 0x09370, 0x049f8, 0x04970, 0x064b0, 0x168a6,
        0x0ea50, 0x06b20, 0x1a6c4, 0x0aae0, 0x0a2e0, 0x0d2e3,
        0x0d950, 0x05aa0, 0x0c6d4, 0x055d0, 0x04ae0, 0x0a5b6,
        0x0a4d0, 0x0d250, 0x1d255, 0x0b540, 0x0d6a0, 0x0ada2,
        0x095b0, 0x14977, 0x04970, 0x0a4b0, 0x0b4b5, 0x06a50,
        0x06d40, 0x1ab54, 0x02b60, 0x09570, 0x052f2, 0x04970,
        0x06566, 0x0d4a0, 0x0ea50, 0x06e95, 0x05ad0, 0x02b60,
        0x186e3, 0x092e0, 0x1c8d7, 0x0c950, 0x0d4a0, 0x1d8a6,
        0x0b550, 0x056a0, 0x1a5b4, 0x025d0, 0x092d0, 0x0d2b2,
        0x0a950, 0x0b557, 0x06ca0, 0x0b550, 0x15355, 0x04da0,
        0x0a5d0, 0x14573, 0x052d0, 0x0a9a8, 0x0e950, 0x06aa0,
        0x0aea6, 0x0ab50, 0x04b60, 0x0aae4, 0x0a570, 0x05260,
        0x0f263, 0x0d950, 0x05b57, 0x056a0, 0x096d0, 0x04dd5,
        0x04ad0, 0x0a4d0, 0x0d4d4, 0x0d250, 0x0d558, 0x0b540,
        0x0b5a0, 0x195a6, 0x095b0, 0x049b0, 0x0a974, 0x0a4b0,
        0x0b27a, 0x06a50, 0x06d40, 0x0af46, 0x0ab60, 0x09570,
        0x04af5, 0x04970, 0x064b0, 0x074a3, 0x0ea50, 0x06b58,
        0x055c0, 0x0ab60, 0x096d5, 0x092e0, 0x0c960, 0x0d954,
        0x0d4a0, 0x0da50, 0x07552, 0x056a0, 0x0abb7, 0x025d0,
        0x092d0, 0x0cab5, 0x0a950, 0x0b4a0, 0x0baa4, 0x0ad50,
        0x055d9, 0x04ba0, 0x0a5b0, 0x15176, 0x052b0, 0x0a930,
        0x07954, 0x06aa0, 0x0ad50, 0x05b52, 0x04b60, 0x0a6e6,
        0x0a4e0, 0x0d260, 0x0ea65, 0x0d530, 0x05aa0, 0x076a3,
        0x096d0, 0x04bd7, 0x04ad0, 0x0a4d0, 0x1d0b6, 0x0d250,
        0x0d520, 0x0dd45, 0x0b5a0, 0x056d0, 0x055b2, 0x049b0,
        0x0a577, 0x0a4b0, 0x0aa50, 0x1b255, 0x06d20, 0x0ada0,
        0x14b63, 0x09370, 0x049f8, 0x04970, 0x064b0, 0x168a6,
        0x0ea50, 0x06b20, 0x1a6c4, 0x0aae0, 0x0a2e0, 0x0d2e3,
        0x0d950, 0x05aa0, 0x0c6d4, 0x055d0, 0x04ae0, 0x0a5b6,
        0x0a4d0, 0x0d250, 0x1d255, 0x0b540, 0x0d6a0, 0x0ada2,
        0x095b0, 0x14977, 0x04970, 0x0a4b0, 0x0b4b5, 0x06a50,
        0x06d40, 0x1ab54, 0x02b60, 0x09570, 0x052f2, 0x04970,
        0x06566, 0x0d4a0, 0x0ea50, 0x06e95, 0x05ad0, 0x02b60,
        0x186e3, 0x092e0, 0x1c8d7, 0x0c950, 0x0d4a0, 0x1d8a6
    )

    private val MONTH_NAMES = arrayOf(
        "正月", "二月", "三月", "四月", "五月", "六月",
        "七月", "八月", "九月", "十月", "冬月", "腊月"
    )

    private val DAY_NAMES = arrayOf(
        "初一", "初二", "初三", "初四", "初五",
        "初六", "初七", "初八", "初九", "初十",
        "十一", "十二", "十三", "十四", "十五",
        "十六", "十七", "十八", "十九", "二十",
        "廿一", "廿二", "廿三", "廿四", "廿五",
        "廿六", "廿七", "廿八", "廿九", "三十"
    )

    private const val BASE_YEAR = 1900

    private fun leapMonth(year: Int): Int {
        return CHINESE_CALENDAR_INFO[year - BASE_YEAR] and 0xF
    }

    private fun leapDays(year: Int): Int {
        return if (leapMonth(year) != 0) {
            if ((CHINESE_CALENDAR_INFO[year - BASE_YEAR] and 0x10000) != 0) 30 else 29
        } else {
            0
        }
    }

    private fun monthDays(year: Int, month: Int): Int {
        return if ((CHINESE_CALENDAR_INFO[year - BASE_YEAR] and (0x10000 shr month)) != 0) 30 else 29
    }

    private fun yearDays(year: Int): Int {
        var days = 348
        var mask = 0x8000

        for (i in 0 until 12) {
            if ((CHINESE_CALENDAR_INFO[year - BASE_YEAR] and mask) != 0) {
                days++
            }
            mask = mask shr 1
        }

        return days + leapDays(year)
    }

    fun getChineseCalendarText(date: Calendar): String {
        val year = date.get(Calendar.YEAR)

        if (year < BASE_YEAR || year > BASE_YEAR + CHINESE_CALENDAR_INFO.size - 1) {
            return ""
        }

        val baseDate = Calendar.getInstance().apply {
            clear()
            set(BASE_YEAR, Calendar.JANUARY, 31)
        }

        val targetDate = Calendar.getInstance().apply {
            clear()
            set(
                date.get(Calendar.YEAR),
                date.get(Calendar.MONTH),
                date.get(Calendar.DAY_OF_MONTH)
            )
        }

        var offset = 0
        val tempDate = baseDate.clone() as Calendar

        while (
            tempDate.get(Calendar.YEAR) != targetDate.get(Calendar.YEAR) ||
            tempDate.get(Calendar.MONTH) != targetDate.get(Calendar.MONTH) ||
            tempDate.get(Calendar.DAY_OF_MONTH) != targetDate.get(Calendar.DAY_OF_MONTH)
        ) {
            tempDate.add(Calendar.DAY_OF_MONTH, 1)
            offset++
        }

        var chineseCalendarYear = BASE_YEAR
        var daysInYear: Int

        while (true) {
            daysInYear = yearDays(chineseCalendarYear)

            if (offset < daysInYear) {
                break
            }

            offset -= daysInYear
            chineseCalendarYear++

            if (chineseCalendarYear > BASE_YEAR + CHINESE_CALENDAR_INFO.size - 1) {
                return ""
            }
        }

        val leap = leapMonth(chineseCalendarYear)

        var chineseCalendarMonth = 1
        var isLeapMonth = false
        var daysInMonth: Int

        while (true) {
            daysInMonth = if (isLeapMonth) {
                leapDays(chineseCalendarYear)
            } else {
                monthDays(chineseCalendarYear, chineseCalendarMonth)
            }

            if (offset < daysInMonth) {
                break
            }

            offset -= daysInMonth

            if (leap != 0 && chineseCalendarMonth == leap && !isLeapMonth) {
                isLeapMonth = true
            } else {
                if (isLeapMonth) {
                    isLeapMonth = false
                }
                chineseCalendarMonth++
            }

            if (chineseCalendarMonth > 12) {
                return ""
            }
        }

        val day = offset + 1

        val monthText = if (isLeapMonth) {
            "闰${MONTH_NAMES[chineseCalendarMonth - 1]}"
        } else {
            MONTH_NAMES[chineseCalendarMonth - 1]
        }

        return monthText + DAY_NAMES[day - 1]
    }
}