package com.amber.awidget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.provider.CalendarContract
import android.widget.RemoteViews
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/* ============================================================
 *
 *                     日历事件数据
 *
 * ============================================================ */

data class CourseEvent(
    val id: Long,
    val title: String,
    val begin: Long,
    val end: Long,
    val location: String,
    val isAllDay: Boolean,
    val calendarColor: Int
)

class CalendarWidget : AppWidgetProvider() {

    companion object {
        private const val DEFAULT_DAY_COUNT = 7

        // 默认课程表时间范围
        private const val DEFAULT_START_MINUTES = 8 * 60
        private const val DEFAULT_END_MINUTES = 24 * 60

        // 最小开始时间：06:00
        private const val MIN_START_MINUTES = 0 * 60

        // 最大结束时间：24:00
        private const val MAX_END_MINUTES = (24.5 * 60).toInt()

        // 读取用户设置的开始时间
        private fun getStartMinutes(context: Context): Int {

            val preferences = context.getSharedPreferences(
                "calendar_widget_settings",
                Context.MODE_PRIVATE
            )

            /*
             * 新版本使用 start_minutes。
             *
             * 如果以前版本存在 start_hour，
             * 则自动转换成分钟。
             */
            val oldStartHour = preferences.getInt(
                "start_hour",
                8
            )

            return preferences.getInt(
                "start_minutes",
                oldStartHour * 60
            ).coerceIn(
                MIN_START_MINUTES,
                MAX_END_MINUTES - 30
            )
        }


        // 读取用户设置的结束时间
        private fun getEndMinutes(
            context: Context,
            startMinutes: Int
        ): Int {

            val preferences = context.getSharedPreferences(
                "calendar_widget_settings",
                Context.MODE_PRIVATE
            )

            val oldEndHour = preferences.getInt(
                "end_hour",
                24
            )

            return preferences.getInt(
                "end_minutes",
                oldEndHour * 60
            ).coerceIn(
                startMinutes + 30,
                MAX_END_MINUTES
            )
        }

        // 读取用户设置的显示天数
        private fun getDayCount(context: Context): Int {
            return context
                .getSharedPreferences(
                    "calendar_widget_settings",
                    Context.MODE_PRIVATE
                )
                .getInt(
                    "day_count",
                    DEFAULT_DAY_COUNT
                )
                .coerceIn(1, 14)
        }

        private fun getTitleTextSize(context: Context): Float {
            return context
                .getSharedPreferences(
                    "calendar_widget_settings",
                    Context.MODE_PRIVATE
                )
                .getInt(
                    "title_text_size",
                    6
                )
                .coerceIn(4, 10)
                .toFloat()
        }

        private fun getTimeTextSize(context: Context): Float {
            return context
                .getSharedPreferences(
                    "calendar_widget_settings",
                    Context.MODE_PRIVATE
                )
                .getInt(
                    "time_text_size",
                    4
                )
                .coerceIn(3, 8)
                .toFloat()
        }

        private fun getLocationTextSize(context: Context): Float {
            return context
                .getSharedPreferences(
                    "calendar_widget_settings",
                    Context.MODE_PRIVATE
                )
                .getInt(
                    "location_text_size",
                    4
                )
                .coerceIn(3, 8)
                .toFloat()
        }

        private fun getDateTextSize(context: Context): Float {
            val preferences = context.getSharedPreferences(
                "calendar_widget_settings",
                Context.MODE_PRIVATE
            )

            return preferences.getInt(
                "date_text_size",
                6
            ).toFloat()
        }

        private fun getSecondLineTextSize(context: Context): Float {
            val preferences = context.getSharedPreferences(
                "calendar_widget_settings",
                Context.MODE_PRIVATE
            )

            return preferences.getInt(
                "second_line_text_size",
                4
            ).toFloat()
        }

        private fun getShowTime(context: Context): Boolean {
            return context
                .getSharedPreferences(
                    "calendar_widget_settings",
                    Context.MODE_PRIVATE
                )
                .getBoolean(
                    "show_time",
                    true
                )
        }

        private fun getShowLocation(context: Context): Boolean {
            return context
                .getSharedPreferences(
                    "calendar_widget_settings",
                    Context.MODE_PRIVATE
                )
                .getBoolean(
                    "show_location",
                    true
                )
        }

        private fun getShowChineseCalendar(context: Context): Boolean {
            val preferences = context.getSharedPreferences(
                "calendar_widget_settings",
                Context.MODE_PRIVATE
            )

            return preferences.getBoolean(
                "show_chinese_calendar",
                false
            )
        }

        private fun getShowSecondLine(context: Context): Boolean {
            val preferences = context.getSharedPreferences(
                "calendar_widget_settings",
                Context.MODE_PRIVATE
            )

            return preferences.getBoolean(
                "show_second_line",
                true
            )
        }

        private fun getShowWeekday(context: Context): Boolean {
            val preferences = context.getSharedPreferences(
                "calendar_widget_settings",
                Context.MODE_PRIVATE
            )

            return preferences.getBoolean(
                "show_weekday",
                true
            )
        }

        private fun getSelectedCalendarIds(
            context: Context
        ): Set<Long>? {

            val preferences =
                context.getSharedPreferences(
                    "calendar_widget_settings",
                    Context.MODE_PRIVATE
                )

            val saved =
                preferences.getStringSet(
                    "selected_calendar_ids",
                    null
                )

            /*
             * null 表示：
             * 这是第一次使用日历选择功能。
             *
             * 为了兼容旧版本，
             * null 时显示所有日历。
             */
            if (saved == null) {
                return null
            }

            return saved
                .mapNotNull {
                    it.toLongOrNull()
                }
                .toSet()
        }

        // 左侧时间栏
        private const val TIME_WIDTH_DP = 42f

        // 顶部日期栏
        private const val DATE_HEIGHT_DP = 40f

        // 全天课程
        private const val ALL_DAY_HEIGHT_DP = 15f

        // 课程卡片内部边距
        private const val COURSE_PADDING_DP = 2f

        // 网格线
        private const val HOUR_LINE_WIDTH_DP = 1.5f
        private const val HALF_HOUR_LINE_WIDTH_DP = 1f
    }

    private var currentDayCount = DEFAULT_DAY_COUNT
    private var currentStartMinutes = DEFAULT_START_MINUTES
    private var currentEndMinutes = DEFAULT_END_MINUTES

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {

            val bitmap = createTimetableBitmap(
                context = context,
                appWidgetManager = appWidgetManager,
                appWidgetId = appWidgetId
            )

            val views = RemoteViews(
                context.packageName,
                R.layout.widget_calendar
            )

            views.setImageViewBitmap(
                R.id.widget_image,
                bitmap
            )

            val calendarIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_APP_CALENDAR)
            }

            val pendingIntent = android.app.PendingIntent.getActivity(
                context,
                appWidgetId,
                calendarIntent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or
                        android.app.PendingIntent.FLAG_IMMUTABLE
            )

            views.setOnClickPendingIntent(
                R.id.widget_image,
                pendingIntent
            )

            appWidgetManager.updateAppWidget(
                appWidgetId,
                views
            )
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle
    ) {
        super.onAppWidgetOptionsChanged(
            context,
            appWidgetManager,
            appWidgetId,
            newOptions
        )

        val bitmap = createTimetableBitmap(
            context = context,
            appWidgetManager = appWidgetManager,
            appWidgetId = appWidgetId
        )

        val views = RemoteViews(
            context.packageName,
            R.layout.widget_calendar
        )

        views.setImageViewBitmap(
            R.id.widget_image,
            bitmap
        )

        appWidgetManager.updateAppWidget(
            appWidgetId,
            views
        )
    }

    private fun createTimetableBitmap(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int
    ): Bitmap {

        val density = context.resources.displayMetrics.density

        val options = appWidgetManager.getAppWidgetOptions(appWidgetId)

        var widthDp = options.getInt(
            AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH
        )

        var heightDp = options.getInt(
            AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT
        )

        // 某些桌面第一次创建 Widget 时可能没有提供尺寸
        if (widthDp <= 0) {
            widthDp = 360
        }

        if (heightDp <= 0) {
            heightDp = 280
        }

        val widthPx = max(
            1,
            (widthDp * density).toInt()
        )

        val heightPx = max(
            1,
            (heightDp * density).toInt()
        )

        val bitmap = Bitmap.createBitmap(
            widthPx,
            heightPx,
            Bitmap.Config.ARGB_8888
        )

        val canvas = Canvas(bitmap)

        // 完全透明背景
        canvas.drawColor(android.graphics.Color.TRANSPARENT)

        currentDayCount = getDayCount(context)

        currentStartMinutes = getStartMinutes(context)

        currentEndMinutes = getEndMinutes(
            context,
            currentStartMinutes
        )

        val events = readCalendarEvents(context)

        drawTimetable(
            context = context,
            canvas = canvas,
            widthPx = widthPx,
            heightPx = heightPx,
            events = events
        )

        return bitmap
    }

    private fun readCalendarEvents(
        context: Context
    ): List<CourseEvent> {

        val startCalendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val endCalendar = Calendar.getInstance().apply {
            timeInMillis = startCalendar.timeInMillis
            add(Calendar.DAY_OF_YEAR, currentDayCount)
        }

        val startMillis = startCalendar.timeInMillis
        val endMillis = endCalendar.timeInMillis

        val uri = CalendarContract.Instances.CONTENT_URI
            .buildUpon()
            .appendPath(startMillis.toString())
            .appendPath(endMillis.toString())
            .build()

        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.EVENT_LOCATION,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.DISPLAY_COLOR
        )

        val result = mutableListOf<CourseEvent>()

        val selectedCalendarIds =
            getSelectedCalendarIds(context)

        val selection: String?
        val selectionArgs: Array<String>?

        when {

            // 第一次使用日历选择功能
            selectedCalendarIds == null -> {
                selection = null
                selectionArgs = null
            }

            // 用户关闭了所有日历
            selectedCalendarIds.isEmpty() -> {
                return emptyList()
            }

            // 用户选择了部分日历
            else -> {

                val placeholders =
                    selectedCalendarIds
                        .joinToString(",") {
                            "?"
                        }

                selection =
                    "${CalendarContract.Instances.CALENDAR_ID} IN ($placeholders)"

                selectionArgs =
                    selectedCalendarIds
                        .map {
                            it.toString()
                        }
                        .toTypedArray()
            }
        }

        try {

            val cursor = context.contentResolver.query(
                uri,
                projection,
                selection,
                selectionArgs,
                "${CalendarContract.Instances.BEGIN} ASC"
            )

            cursor?.use {

                while (it.moveToNext()) {

                    val id = it.getLong(0)

                    val title =
                        it.getString(1) ?: "无标题"

                    val begin =
                        it.getLong(2)

                    val end =
                        it.getLong(3)

                    val location =
                        it.getString(4) ?: ""

                    val isAllDay =
                        it.getInt(5) != 0

                    val color =
                        it.getInt(6)

                    if (end > begin) {

                        result.add(
                            CourseEvent(
                                id = id,
                                title = title,
                                begin = begin,
                                end = end,
                                location = location,
                                isAllDay = isAllDay,
                                calendarColor = color
                            )
                        )
                    }
                }
            }

        } catch (_: SecurityException) {

            // 日历权限不存在时，返回空列表
        }

        return result
    }

    private fun drawTimetable(
        context: Context,
        canvas: Canvas,
        widthPx: Int,
        heightPx: Int,
        events: List<CourseEvent>
    ) {

        val density =
            context.resources.displayMetrics.density

        val scaledDensity =
            context.resources.displayMetrics.scaledDensity

        val timeWidth =
            TIME_WIDTH_DP * density

        val dateHeight =
            DATE_HEIGHT_DP * density

        val allDayHeight =
            ALL_DAY_HEIGHT_DP * density

        val coursePadding =
            COURSE_PADDING_DP * density

        val dayWidth =
            (widthPx - timeWidth) / currentDayCount

        val darkMode =
            (context.resources.configuration.uiMode
                    and Configuration.UI_MODE_NIGHT_MASK) ==
                    Configuration.UI_MODE_NIGHT_YES

        val textColor =
            if (darkMode) {
                android.graphics.Color.WHITE
            } else {
                android.graphics.Color.BLACK
            }

        val today =
            Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

        // ------------------------------------------------
        // 1. 顶部日期
        // ------------------------------------------------

        drawDateHeader(
            context = context,
            canvas = canvas,
            today = today,
            timeWidth = timeWidth,
            dayWidth = dayWidth,
            dateHeight = dateHeight,
            textColor = textColor,
            scaledDensity = scaledDensity
        )

        // ------------------------------------------------
        // 2. 计算全天课程区域高度
        // ------------------------------------------------

        val allDayEventsByDay =
            Array(currentDayCount) {
                mutableListOf<CourseEvent>()
            }

        for (event in events) {

            if (!event.isAllDay) {
                continue
            }

            val dayIndex =
                getDayIndex(
                    event.begin,
                    today
                )

            if (dayIndex in 0 until currentDayCount) {
                allDayEventsByDay[dayIndex].add(event)
            }
        }

        val maxAllDayCount =
            allDayEventsByDay.maxOfOrNull {
                it.size
            } ?: 0

        val allDayAreaHeight =
            maxAllDayCount * allDayHeight

        // ------------------------------------------------
        // 3. 课程表区域
        // ------------------------------------------------

        val scheduleTop =
            dateHeight + allDayAreaHeight

        val scheduleHeight =
            heightPx - scheduleTop

        if (scheduleHeight <= 0) {
            return
        }

        val totalMinutes =
            currentEndMinutes - currentStartMinutes

        val hourHeight =
            scheduleHeight /
                    (totalMinutes / 60f)

        // ------------------------------------------------
        // 4. 全天课程
        // ------------------------------------------------

        drawAllDayEvents(
            canvas = canvas,
            eventsByDay = allDayEventsByDay,
            timeWidth = timeWidth,
            dayWidth = dayWidth,
            dateHeight = dateHeight,
            allDayHeight = allDayHeight,
            textColor = textColor,
            scaledDensity = scaledDensity
        )

        // ------------------------------------------------
        // 5. 左侧时间
        // ------------------------------------------------

        drawTimeColumn(
            canvas = canvas,
            timeWidth = timeWidth,
            scheduleTop = scheduleTop,
            scheduleHeight = scheduleHeight,
            hourHeight = hourHeight,
            textColor = textColor,
            scaledDensity = scaledDensity
        )

        // ------------------------------------------------
        // 6. 网格
        // ------------------------------------------------

        drawGrid(
            canvas = canvas,
            timeWidth = timeWidth,
            dayWidth = dayWidth,
            scheduleTop = scheduleTop,
            scheduleHeight = scheduleHeight,
            hourHeight = hourHeight,
            textColor = textColor
        )

        // ------------------------------------------------
        // 7. 普通课程
        // ------------------------------------------------

        val timedEventsByDay =
            Array(currentDayCount) {
                mutableListOf<CourseEvent>()
            }

        for (event in events) {

            if (event.isAllDay) {
                continue
            }

            val dayIndex =
                getDayIndex(
                    event.begin,
                    today
                )

            if (dayIndex in 0 until currentDayCount) {

                timedEventsByDay[dayIndex].add(
                    event
                )
            }
        }

        for (dayIndex in 0 until currentDayCount) {

            val dayEvents =
                timedEventsByDay[dayIndex]

            if (dayEvents.isEmpty()) {
                continue
            }

            val positioned =
                calculateWidgetCourseLayout(
                    dayEvents
                )

            for (course in positioned) {

                drawCourse(
                    context = context,
                    canvas = canvas,
                    course = course,
                    dayIndex = dayIndex,
                    timeWidth = timeWidth,
                    dayWidth = dayWidth,
                    scheduleTop = scheduleTop,
                    scheduleHeight = scheduleHeight,
                    hourHeight = hourHeight,
                    coursePadding = coursePadding,
                    textColor = textColor,
                    scaledDensity = scaledDensity
                )
            }
        }

        // ------------------------------------------------
        // 8. 当前时间红线
        // ------------------------------------------------

        drawCurrentTimeLine(
            canvas = canvas,
            today = today,
            timeWidth = timeWidth,
            dayWidth = dayWidth,
            scheduleTop = scheduleTop,
            scheduleHeight = scheduleHeight,
            hourHeight = hourHeight
        )
    }

    private fun drawDateHeader(
        context: Context,
        canvas: Canvas,
        today: Calendar,
        timeWidth: Float,
        dayWidth: Float,
        dateHeight: Float,
        textColor: Int,
        scaledDensity: Float
    ) {

        val dateTextSize = getDateTextSize(context)
        val secondLineTextSize = getSecondLineTextSize(context)

        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = dateTextSize * scaledDensity
            textAlign = Paint.Align.CENTER
        }

        val weekPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            alpha = 150
            textSize = secondLineTextSize * scaledDensity
            textAlign = Paint.Align.CENTER
        }

        val dateFormat =
            SimpleDateFormat(
                "M月d日",
                Locale.CHINA
            )

        val weekFormat =
            SimpleDateFormat(
                "EEEE",
                Locale.CHINA
            )

        val showSecondLine =
            getShowSecondLine(context)

        val showWeekday =
            getShowWeekday(context)

        val showChineseCalendar =
            getShowChineseCalendar(context)

        for (i in 0 until currentDayCount) {

            val x =
                timeWidth +
                        dayWidth * i +
                        dayWidth / 2f

            val day =
                Calendar.getInstance().apply {
                    timeInMillis = today.timeInMillis
                    add(Calendar.DAY_OF_YEAR, i)
                }

            val dateText =
                if (i == 0) {
                    "今天"
                } else {
                    dateFormat.format(
                        Date(day.timeInMillis)
                    )
                }

            val weekText =
                weekFormat.format(
                    Date(day.timeInMillis)
                )

            val secondLineParts =
                mutableListOf<String>()

            if (showWeekday) {
                secondLineParts.add(weekText)
            }

            if (showChineseCalendar) {
                secondLineParts.add(
                    ChineseCalendar.getChineseCalendarText(day)
                )
            }

            val secondLineText =
                secondLineParts.joinToString("  ")

            canvas.drawText(
                dateText,
                x,
                17f * scaledDensity,
                datePaint
            )

            if (showSecondLine && secondLineText.isNotEmpty()) {
                canvas.drawText(
                    secondLineText,
                    x,
                    32f * scaledDensity,
                    weekPaint
                )
            }
        }
    }

    private fun drawTimeColumn(
        canvas: Canvas,
        timeWidth: Float,
        scheduleTop: Float,
        scheduleHeight: Float,
        hourHeight: Float,
        textColor: Int,
        scaledDensity: Float
    ) {

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            alpha = 150
            textSize = 7f * scaledDensity
            textAlign = Paint.Align.RIGHT
        }

        /*
         * 从开始时间所在的半小时开始，
         * 一直画到结束时间。
         *
         * 例如：
         *
         * 08:30 → 24:00
         *
         * 会经过：
         *
         * 08:30
         * 09:00
         * 09:30
         * 10:00
         * ...
         *
         * 但是只有 minute == 0 时显示文字。
         */
        var minutes =
            currentStartMinutes

        while (minutes <= currentEndMinutes) {

            val minutesFromStart =
                minutes - currentStartMinutes

            val y =
                scheduleTop +
                        minutesFromStart / 60f *
                        hourHeight


            /*
             * 只有整点显示时间文字。
             *
             * :30 不显示任何文字。
             */
            if (minutes % 60 == 0) {

                val hour =
                    (minutes / 60) % 24

                val label =
                    String.format(
                        Locale.getDefault(),
                        "%02d:00",
                        hour
                    )

                val textCenterOffset =
                    -(paint.ascent() + paint.descent()) / 2f

                val textY =
                    if (minutes == currentEndMinutes) {
                        y - textCenterOffset
                    } else {
                        y + textCenterOffset
                    }

                canvas.drawText(
                    label,
                    timeWidth - 4f * scaledDensity,
                    textY,
                    paint
                )
            }

            minutes += 30
        }
    }

    private fun drawGrid(
        canvas: Canvas,
        timeWidth: Float,
        dayWidth: Float,
        scheduleTop: Float,
        scheduleHeight: Float,
        hourHeight: Float,
        textColor: Int
    ) {

        val hourPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textColor
                alpha = 45
                strokeWidth =
                    HOUR_LINE_WIDTH_DP
            }

        val halfHourPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textColor
                alpha = 20
                strokeWidth =
                    HALF_HOUR_LINE_WIDTH_DP
            }

        // 横线
        for (hour in currentStartMinutes..currentEndMinutes) {

            val y =
                scheduleTop +
                        (hour - currentStartMinutes) *
                        hourHeight

            canvas.drawLine(
                timeWidth,
                y,
                timeWidth +
                        dayWidth * currentDayCount,
                y,
                hourPaint
            )
        }

        // 半小时线
        for (hour in currentStartMinutes until currentEndMinutes) {

            val y =
                scheduleTop +
                        (hour - currentStartMinutes + 0.5f) *
                        hourHeight

            canvas.drawLine(
                timeWidth,
                y,
                timeWidth +
                        dayWidth * currentDayCount,
                y,
                halfHourPaint
            )
        }

//        // 竖线
//        for (i in 0..currentDayCount) {
//
//            val x =
//                timeWidth +
//                        dayWidth * i
//
//            canvas.drawLine(
//                x,
//                scheduleTop,
//                x,
//                scheduleTop + scheduleHeight,
//                hourPaint
//            )
//        }
    }

    private fun drawAllDayEvents(
        canvas: Canvas,
        eventsByDay: Array<MutableList<CourseEvent>>,
        timeWidth: Float,
        dayWidth: Float,
        dateHeight: Float,
        allDayHeight: Float,
        textColor: Int,
        scaledDensity: Float
    ) {

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        val textPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textColor
                textSize = 6f * scaledDensity
            }

        for (dayIndex in 0 until currentDayCount) {

            val events =
                eventsByDay[dayIndex]

            for (index in events.indices) {

                val event =
                    events[index]

                val left =
                    timeWidth +
                            dayWidth * dayIndex

                val top =
                    dateHeight +
                            index * allDayHeight

                val right =
                    left + dayWidth

                val bottom =
                    top + allDayHeight

                paint.color =
                    event.calendarColor

                paint.alpha = 115

                canvas.drawRoundRect(
                    RectF(
                        left + 1f,
                        top + 1f,
                        right - 1f,
                        bottom - 1f
                    ),
                    6f,
                    6f,
                    paint
                )

                canvas.save()

                canvas.clipRect(
                    left + 3f,
                    top,
                    right - 3f,
                    bottom
                )

                canvas.drawText(
                    event.title,
                    left + 3f,
                    top +
                            allDayHeight / 2f -
                            (textPaint.ascent() +
                                    textPaint.descent()) / 2f,
                    textPaint
                )

                canvas.restore()
            }
        }
    }

    private fun drawCourse(
        context: Context,
        canvas: Canvas,
        course: PositionedWidgetCourse,
        dayIndex: Int,
        timeWidth: Float,
        dayWidth: Float,
        scheduleTop: Float,
        scheduleHeight: Float,
        hourHeight: Float,
        coursePadding: Float,
        textColor: Int,
        scaledDensity: Float
    ) {

        val event =
            course.event

        // =========================================================
        // 日期列之间留 1dp 空隙
        // =========================================================

        val dayGap =
            1f * scaledDensity

        val dayLeft =
            timeWidth +
                    dayWidth * dayIndex +
                    if (dayIndex > 0) {
                        dayGap / 2f
                    } else {
                        0f
                    }

        val dayRight =
            timeWidth +
                    dayWidth * (dayIndex + 1) -
                    if (dayIndex < currentDayCount - 1) {
                        dayGap / 2f
                    } else {
                        0f
                    }

        val actualDayWidth =
            dayRight -
                    dayLeft

        val columnWidth =
            actualDayWidth /
                    course.totalColumns.toFloat()

        // =========================================================
        // 课程方块之间的空隙：1dp
        // =========================================================

        val gap =
            1f * scaledDensity

        // 左右列之间留 1dp 空隙
        // 最左侧和最右侧不增加额外外边距
        val left =
            dayLeft +
                    columnWidth *
                    course.column +
                    if (course.column > 0) {
                        gap / 2f
                    } else {
                        0f
                    }

        val right =
            dayLeft +
                    columnWidth *
                    (course.column + 1) -
                    if (course.column < course.totalColumns - 1) {
                        gap / 2f
                    } else {
                        0f
                    }

        val dayStart =
            getDayStart(event.begin)

        val scheduleStart =
            Calendar.getInstance().apply {

                timeInMillis = dayStart

                val startHour =
                    currentStartMinutes / 60

                val startMinute =
                    currentStartMinutes % 60

                set(
                    Calendar.HOUR_OF_DAY,
                    startHour
                )

                set(
                    Calendar.MINUTE,
                    startMinute
                )

                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)

            }.timeInMillis

        val scheduleEnd =
            Calendar.getInstance().apply {

                timeInMillis = dayStart

                if (currentEndMinutes == 24 * 60) {

                    add(
                        Calendar.DAY_OF_YEAR,
                        1
                    )

                } else {

                    val endHour =
                        currentEndMinutes / 60

                    val endMinute =
                        currentEndMinutes % 60

                    set(
                        Calendar.HOUR_OF_DAY,
                        endHour
                    )

                    set(
                        Calendar.MINUTE,
                        endMinute
                    )

                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }

            }.timeInMillis

        val begin =
            max(
                event.begin,
                scheduleStart
            )

        val end =
            min(
                event.end,
                scheduleEnd
            )

        if (end <= begin) {
            return
        }

        val minutesFromStart =
            (begin - scheduleStart) /
                    60_000f

        val durationMinutes =
            (end - begin) /
                    60_000f

        // =========================================================
        // 原始的课程上下位置
        // =========================================================

        val rawTop =
            scheduleTop +
                    minutesFromStart /
                    60f *
                    hourHeight

        val rawBottom =
            rawTop +
                    durationMinutes /
                    60f *
                    hourHeight

        // =========================================================
        // 上下课程之间留 1dp 空隙
        // 每个课程上下各缩进 0.5dp
        // =========================================================

        val verticalGap =
            gap / 2f

        val top =
            rawTop +
                    verticalGap

        val bottom =
            rawBottom -
                    verticalGap

        val rect =
            RectF(
                left,
                top,
                right,
                bottom
            )

        // =========================================================
        // 课程颜色
        // =========================================================

        val backgroundPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = event.calendarColor
                alpha = 140
            }

        canvas.drawRoundRect(
            rect,
            8f,
            8f,
            backgroundPaint
        )

        // =========================================================
        // 课程内部区域
        // =========================================================

        val innerLeft =
            left + coursePadding

        val innerTop =
            top + coursePadding

        val innerRight =
            right - coursePadding

        val innerBottom =
            bottom - coursePadding

        // =========================================================
        // 标题
        // =========================================================

        val titleTextSize =
            getTitleTextSize(context)

        val timeTextSize =
            getTimeTextSize(context)

        val locationTextSize =
            getLocationTextSize(context)

        val showTime =
            getShowTime(context)

        val showLocation =
            getShowLocation(context)

        val titlePaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textColor
                textSize = titleTextSize * scaledDensity
                typeface =
                    android.graphics.Typeface.DEFAULT_BOLD
            }

        // =========================================================
        // 时间
        // =========================================================

        val timePaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textColor
                textSize = timeTextSize * scaledDensity
            }

        // =========================================================
        // 地点
        // =========================================================

        val locationPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textColor
                textSize = locationTextSize * scaledDensity
            }

        canvas.save()

        canvas.clipRect(
            innerLeft,
            innerTop,
            innerRight,
            innerBottom
        )

        var currentY =
            innerTop -
                    titlePaint.ascent()

        // =========================================================
        // 标题最多两行
        // =========================================================

        val titleLines =
            wrapText(
                event.title,
                titlePaint,
                innerRight - innerLeft,
                2
            )

        for (line in titleLines) {

            if (currentY + titlePaint.descent()
                > innerBottom
            ) {
                break
            }

            canvas.drawText(
                line,
                innerLeft,
                currentY,
                titlePaint
            )

            currentY +=
                titlePaint.fontSpacing
        }

        // =========================================================
        // 地点
        // =========================================================

        if (showLocation &&
            event.location.isNotBlank() &&
            currentY + locationPaint.descent()
            <= innerBottom
        ) {

            canvas.drawText(
                event.location,
                innerLeft,
                currentY,
                locationPaint
            )

            currentY +=
                locationPaint.fontSpacing
        }

        // =========================================================
        // 时间
        // =========================================================

        if (showTime &&
            event.location.isNotBlank() &&
            currentY + timePaint.descent()
            <= innerBottom
        ) {

            val timeText =
                formatCourseTime(
                    event.begin,
                    event.end
                )

            canvas.drawText(
                timeText,
                innerLeft,
                currentY,
                timePaint
            )
        }

        canvas.restore()
    }

    private fun drawCurrentTimeLine(
        canvas: Canvas,
        today: Calendar,
        timeWidth: Float,
        dayWidth: Float,
        scheduleTop: Float,
        scheduleHeight: Float,
        hourHeight: Float
    ) {

        val now =
            Calendar.getInstance()

        val todayStart =
            today.timeInMillis

        val currentDayStart =
            getDayStart(
                now.timeInMillis
            )

        if (currentDayStart != todayStart) {
            return
        }

        val hour =
            now.get(Calendar.HOUR_OF_DAY)

        val minute =
            now.get(Calendar.MINUTE)

        val second =
            now.get(Calendar.SECOND)

        val totalMinutes =
            hour * 60 +
                    minute +
                    second / 60f

        val startMinutes =
            currentStartMinutes

        val endMinutes =
            currentEndMinutes

        if (totalMinutes < startMinutes ||
            totalMinutes > endMinutes
        ) {
            return
        }

        val y =
            scheduleTop +
                    (totalMinutes - startMinutes) /
                    60f *
                    hourHeight

        val paint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.RED
                strokeWidth = 2f
            }

        canvas.drawLine(
            timeWidth,
            y,
            timeWidth +
                    dayWidth * currentDayCount,
            y,
            paint
        )
    }

    private fun calculateWidgetCourseLayout(
        events: List<CourseEvent>
    ): List<PositionedWidgetCourse> {

        if (events.isEmpty()) {
            return emptyList()
        }

        val sorted =
            events.sortedBy {
                it.begin
            }

        val result =
            mutableListOf<PositionedWidgetCourse>()

        var index = 0

        while (index < sorted.size) {

            val group =
                mutableListOf<CourseEvent>()

            var groupEnd =
                sorted[index].end

            var j = index

            while (j < sorted.size) {

                val event =
                    sorted[j]

                if (group.isEmpty() ||
                    event.begin < groupEnd
                ) {

                    group.add(event)

                    groupEnd =
                        max(
                            groupEnd,
                            event.end
                        )

                    j++

                } else {
                    break
                }
            }

            if (group.size == 1) {

                result.add(
                    PositionedWidgetCourse(
                        event = group[0],
                        column = 0,
                        totalColumns = 1,
                        isConflict = false
                    )
                )

            } else {

                val columnEnds =
                    mutableListOf<Long>()

                for (event in group) {

                    var column = -1

                    for (c in columnEnds.indices) {

                        if (columnEnds[c] <= event.begin) {

                            column = c
                            break
                        }
                    }

                    if (column == -1) {

                        column =
                            columnEnds.size

                        columnEnds.add(
                            event.end
                        )

                    } else {

                        columnEnds[column] =
                            event.end
                    }

                    result.add(
                        PositionedWidgetCourse(
                            event = event,
                            column = column,
                            totalColumns =
                                group.size,
                            isConflict = true
                        )
                    )
                }

                // 修正 totalColumns
                val totalColumns =
                    columnEnds.size

                val start =
                    result.size - group.size

                for (k in start until result.size) {

                    result[k] =
                        result[k].copy(
                            totalColumns =
                                totalColumns
                        )
                }
            }

            index = j
        }

        return result
    }

    private fun wrapText(
        text: String,
        paint: Paint,
        maxWidth: Float,
        maxLines: Int
    ): List<String> {

        if (text.isEmpty()) {
            return listOf("")
        }

        val lines =
            mutableListOf<String>()

        var remaining = text

        while (
            remaining.isNotEmpty() &&
            lines.size < maxLines
        ) {

            val count =
                paint.breakText(
                    remaining,
                    true,
                    maxWidth,
                    null
                )

            if (count <= 0) {
                break
            }

            lines.add(
                remaining.substring(
                    0,
                    count
                )
            )

            remaining =
                remaining.substring(count)
        }

        return lines
    }

    private fun formatCourseTime(
        begin: Long,
        end: Long
    ): String {

        val format =
            SimpleDateFormat(
                "HH:mm",
                Locale.getDefault()
            )

        return format.format(
            Date(begin)
        ) + "-" +
                format.format(
                    Date(end)
                )
    }

    private fun getDayIndex(
        millis: Long,
        today: Calendar
    ): Int {

        val eventDay =
            Calendar.getInstance().apply {
                timeInMillis = millis
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

        val diff =
            eventDay.timeInMillis -
                    today.timeInMillis

        return (
                diff /
                        (24L * 60L * 60L * 1000L)
                ).toInt()
    }

    private fun getDayStart(
        millis: Long
    ): Long {

        return Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}

data class PositionedWidgetCourse(
    val event: CourseEvent,
    val column: Int,
    val totalColumns: Int,
    val isConflict: Boolean
)