package com.amber.awidget

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import android.os.Bundle
import android.widget.NumberPicker
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import java.util.Locale


/*
 * ============================================================
 * 时间设置常量
 * ============================================================
 *
 * 所有时间统一使用“分钟数”保存：
 *
 * 06:00 = 360
 * 06:30 = 390
 * 08:00 = 480
 * 23:30 = 1410
 * 24:00 = 1440
 *
 * 这样可以避免之前“8 到底代表 08:00 还是第 8 个半小时格”的混乱。
 */
private const val MIN_START_MINUTES = 0 * 60
private const val MAX_END_MINUTES = (24.5 * 60).toInt()

private const val DEFAULT_START_MINUTES = 8 * 60
private const val DEFAULT_END_MINUTES = 24 * 60

private const val TIME_STEP_MINUTES = 30

private const val DEFAULT_TITLE_TEXT_SIZE = 6
private const val DEFAULT_TIME_TEXT_SIZE = 4
private const val DEFAULT_LOCATION_TEXT_SIZE = 4

private const val DEFAULT_DATE_TEXT_SIZE = 10
private const val DEFAULT_SECOND_LINE_TEXT_SIZE = 8

private const val MIN_TITLE_TEXT_SIZE = 4
private const val MAX_TITLE_TEXT_SIZE = 10

private const val MIN_TIME_TEXT_SIZE = 3
private const val MAX_TIME_TEXT_SIZE = 8

private const val MIN_LOCATION_TEXT_SIZE = 3
private const val MAX_LOCATION_TEXT_SIZE = 8

private const val MIN_DATE_TEXT_SIZE = 3
private const val MAX_DATE_TEXT_SIZE = 20

private const val MIN_SECOND_LINE_TEXT_SIZE = 3
private const val MAX_SECOND_LINE_TEXT_SIZE = 20


class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                CalendarApp()
            }
        }
    }
}

@Composable
fun CalendarApp() {

    val context = LocalContext.current

    val permissionLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { granted ->

            if (granted) {

                // 权限获得后，立即刷新桌面 Widget
                val appWidgetManager =
                    AppWidgetManager.getInstance(context)

                val componentName =
                    ComponentName(
                        context,
                        CalendarWidget::class.java
                    )

                val appWidgetIds =
                    appWidgetManager.getAppWidgetIds(
                        componentName
                    )

                if (appWidgetIds.isNotEmpty()) {
                    CalendarWidget().onUpdate(
                        context,
                        appWidgetManager,
                        appWidgetIds
                    )
                }
            }
        }

    LaunchedEffect(Unit) {

        val hasPermission =
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_CALENDAR
            ) == PackageManager.PERMISSION_GRANTED

        if (!hasPermission) {
            permissionLauncher.launch(
                Manifest.permission.READ_CALENDAR
            )
        }
    }

    var showSettings by remember {
        mutableStateOf(false)
    }

    BackHandler(enabled = showSettings) {
        showSettings = false
    }

    if (showSettings) {

        CalendarWidgetSettings(
            onBack = {
                showSettings = false
            }
        )

    } else {

        HomePage(
            onCalendarWidgetClick = {
                showSettings = true
            }
        )
    }
}


/*
 * ============================================================
 * 首页
 * ============================================================
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun HomePage(
    onCalendarWidgetClick: () -> Unit
) {

    Scaffold(
        topBar = {

            TopAppBar(
                title = {
                    Text("A Widget")
                }
            )
        }

    ) { innerPadding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),

            horizontalAlignment = Alignment.CenterHorizontally,

            verticalArrangement = Arrangement.Top
        ) {

            Spacer(
                modifier = Modifier.height(40.dp)
            )

            Button(
                onClick = onCalendarWidgetClick,
                modifier = Modifier.fillMaxWidth()
            ) {

                Text("日历小组件")
            }
        }
    }
}


/*
 * ============================================================
 * 日历小组件设置页
 * ============================================================
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun CalendarWidgetSettings(
    onBack: () -> Unit
) {

    val context = LocalContext.current

    /*
     * 使用和 CalendarWidget.kt 完全相同的 SharedPreferences。
     */
    val preferences = remember {

        context.getSharedPreferences(
            "calendar_widget_settings",
            Context.MODE_PRIVATE
        )
    }

    val calendarList = remember {
        val result = mutableListOf<Pair<Long, String>>()

        if (
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_CALENDAR
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            val projection = arrayOf(
                CalendarContract.Calendars._ID,
                CalendarContract.Calendars.CALENDAR_DISPLAY_NAME
            )

            context.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                projection,
                null,
                null,
                CalendarContract.Calendars.CALENDAR_DISPLAY_NAME + " ASC"
            )?.use { cursor ->

                val idIndex =
                    cursor.getColumnIndexOrThrow(
                        CalendarContract.Calendars._ID
                    )

                val nameIndex =
                    cursor.getColumnIndexOrThrow(
                        CalendarContract.Calendars.CALENDAR_DISPLAY_NAME
                    )

                while (cursor.moveToNext()) {
                    result.add(
                        Pair(
                            cursor.getLong(idIndex),
                            cursor.getString(nameIndex)
                        )
                    )
                }
            }
        }

        result
    }

    var selectedCalendarIds by remember {
        mutableStateOf(
            preferences
                .getStringSet("selected_calendar_ids", null)
                ?.mapNotNull { it.toLongOrNull() }
                ?.toSet()
                ?: calendarList.map { it.first }.toSet()
        )
    }


    /*
     * ========================================================
     * 显示天数
     * ========================================================
     */
    var dayCount by remember {

        mutableStateOf(
            preferences
                .getInt(
                    "day_count",
                    7
                )
                .coerceIn(1, 14)
        )
    }


    /*
     * ========================================================
     * 开始时间
     * ========================================================
     *
     * 新版本使用：
     *
     * "start_minutes"
     *
     * 如果之前测试版本保存过：
     *
     * "start_hour"
     *
     * 则自动转换成分钟数。
     */
    val oldStartHour = preferences.getInt(
        "start_hour",
        8
    )

    val initialStartMinutes = preferences.getInt(
        "start_minutes",
        oldStartHour * 60
    ).coerceIn(
        MIN_START_MINUTES,
        MAX_END_MINUTES - TIME_STEP_MINUTES
    )


    /*
     * ========================================================
     * 结束时间
     * ========================================================
     */
    val oldEndHour = preferences.getInt(
        "end_hour",
        24
    )

    val initialEndMinutesRaw = preferences.getInt(
        "end_minutes",
        oldEndHour * 60
    )

    val initialEndMinutes = initialEndMinutesRaw.coerceIn(
        initialStartMinutes + TIME_STEP_MINUTES,
        MAX_END_MINUTES
    )


    var startMinutes by remember {

        mutableStateOf(
            initialStartMinutes
        )
    }


    var endMinutes by remember {

        mutableStateOf(
            initialEndMinutes
        )
    }

    var titleTextSize by remember {
        mutableStateOf(
            preferences.getInt(
                "title_text_size",
                DEFAULT_TITLE_TEXT_SIZE
            )
        )
    }

    var timeTextSize by remember {
        mutableStateOf(
            preferences.getInt(
                "time_text_size",
                DEFAULT_TIME_TEXT_SIZE
            )
        )
    }

    var locationTextSize by remember {
        mutableStateOf(
            preferences.getInt(
                "location_text_size",
                DEFAULT_LOCATION_TEXT_SIZE
            )
        )
    }

    var dateTextSize by remember {
        mutableStateOf(
            preferences.getInt(
                "date_text_size",
                DEFAULT_DATE_TEXT_SIZE
            )
        )
    }

    var secondLineTextSize by remember {
        mutableStateOf(
            preferences.getInt(
                "second_line_text_size",
                DEFAULT_SECOND_LINE_TEXT_SIZE
            )
        )
    }

    /*
     * ========================================================
     * 对话框状态
     * ========================================================
     */
    var showDayPicker by remember {
        mutableStateOf(false)
    }

    var showTimePicker by remember {
        mutableStateOf(false)
    }

    var showFontSizePicker by remember {
        mutableStateOf(false)
    }

    var editingFontSize by remember {
        mutableStateOf("title")
    }

    var pickerFontSize by remember {
        mutableStateOf(DEFAULT_TITLE_TEXT_SIZE)
    }

    var showTime by remember {
        mutableStateOf(
            preferences.getBoolean("show_time", true)
        )
    }

    var showLocation by remember {
        mutableStateOf(
            preferences.getBoolean("show_location", true)
        )
    }

    var showChineseCalendar by remember {
        mutableStateOf(
            preferences.getBoolean("show_chinese_calendar", false)
        )
    }

    var showSecondLine by remember {
        mutableStateOf(
            preferences.getBoolean("show_second_line", true)
        )
    }

    var showWeekday by remember {
        mutableStateOf(
            preferences.getBoolean("show_weekday", true)
        )
    }

    /*
     * true  = 正在修改开始时间
     * false = 正在修改结束时间
     */
    var editingStartTime by remember {
        mutableStateOf(true)
    }


    /*
     * 时间滚轮的临时值。
     *
     * 非常重要：
     *
     * 用户滚动 NumberPicker 时，
     * 不直接修改真正的 startMinutes / endMinutes。
     *
     * 只有点击“完成”才真正保存。
     *
     * 因此点击“取消”可以真正取消修改。
     */
    var pickerMinutes by remember {
        mutableStateOf(DEFAULT_START_MINUTES)
    }


    /*
     * ========================================================
     * 保存并刷新 Widget
     * ========================================================
     */
    fun saveAndRefreshWidget() {

        /*
         * 保存设置
         */
        preferences
            .edit()
            .putInt(
                "day_count",
                dayCount
            )
            .putInt(
                "start_minutes",
                startMinutes
            )
            .putInt(
                "end_minutes",
                endMinutes
            )
            .putInt(
                "title_text_size",
                titleTextSize
            )
            .putInt(
                "time_text_size",
                timeTextSize
            )
            .putInt(
                "location_text_size",
                locationTextSize
            )
            .putBoolean(
                "show_time",
                showTime
            )
            .putBoolean(
                "show_location",
                showLocation
            )
            .putBoolean(
                "show_chinese_calendar",
                showChineseCalendar
            )
            .putBoolean(
                "show_second_line",
                showSecondLine
            )
            .putBoolean(
                "show_weekday",
                showWeekday
            )
            .putInt(
                "date_text_size",
                dateTextSize
            )
            .putInt(
                "second_line_text_size",
                secondLineTextSize
            )
            .putStringSet(
                "selected_calendar_ids",
                selectedCalendarIds
                    .map { it.toString() }
                    .toSet()
            )
            .apply()


        /*
         * 获取 Widget 管理器
         */
        val appWidgetManager =
            AppWidgetManager.getInstance(context)


        /*
         * 找到 CalendarWidget
         */
        val componentName =
            ComponentName(
                context,
                CalendarWidget::class.java
            )


        /*
         * 获取桌面上所有本应用的 CalendarWidget
         */
        val appWidgetIds =
            appWidgetManager.getAppWidgetIds(
                componentName
            )


        /*
         * 如果桌面上存在 Widget，
         * 立即刷新。
         */
        if (appWidgetIds.isNotEmpty()) {

            CalendarWidget().onUpdate(
                context,
                appWidgetManager,
                appWidgetIds
            )
        }
    }


    /*
     * ========================================================
     * 设置页面
     * ========================================================
     */
    Scaffold(

        topBar = {

            TopAppBar(

                title = {
                    Text("日历小组件设置")
                },

                navigationIcon = {

                    Text(
                        text = "‹",

                        style =
                            MaterialTheme.typography.headlineMedium,

                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .clickable {

                                onBack()
                            }
                    )
                }
            )
        }

    ) { innerPadding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp)
                .verticalScroll(rememberScrollState())
        ) {

            Text(
                text = "日历选择",
                style = MaterialTheme.typography.titleLarge
            )

            Spacer(
                modifier = Modifier.height(16.dp)
            )

            if (calendarList.isEmpty()) {

                Text(
                    text = "没有找到可用日历",
                    style = MaterialTheme.typography.bodyMedium
                )

            } else {

                calendarList.forEach { (calendarId, calendarName) ->

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        Text(
                            text = calendarName,
                            modifier = Modifier.weight(1f)
                        )

                        Switch(
                            checked = calendarId in selectedCalendarIds,
                            onCheckedChange = { checked ->

                                selectedCalendarIds =
                                    if (checked) {
                                        selectedCalendarIds + calendarId
                                    } else {
                                        selectedCalendarIds - calendarId
                                    }

                                saveAndRefreshWidget()
                            }
                        )
                    }
                }
            }

            Spacer(
                modifier = Modifier.height(32.dp)
            )


            /*
             * =================================================
             * 显示范围
             * =================================================
             */
            Text(
                text = "显示范围",
                style = MaterialTheme.typography.titleLarge
            )


            Spacer(
                modifier = Modifier.height(16.dp)
            )


            /*
             * =================================================
             * 显示天数
             * =================================================
             */
            SettingRow(

                name = "显示天数",

                value = "$dayCount 天",

                onClick = {
                    showDayPicker = true
                }
            )


            /*
             * =================================================
             * 开始时间
             * =================================================
             */
            SettingRow(

                name = "开始时间",

                value = formatMinutes(startMinutes),

                onClick = {

                    editingStartTime = true

                    /*
                     * 打开滚轮时，
                     * 先把当前真正的开始时间复制到临时变量。
                     */
                    pickerMinutes = startMinutes

                    showTimePicker = true
                }
            )


            /*
             * =================================================
             * 结束时间
             * =================================================
             */
            SettingRow(

                name = "结束时间",

                value = formatMinutes(endMinutes),

                onClick = {

                    editingStartTime = false

                    /*
                     * 打开滚轮时，
                     * 先把当前真正的结束时间复制到临时变量。
                     */
                    pickerMinutes = endMinutes

                    showTimePicker = true
                }
            )


            Spacer(
                modifier = Modifier.height(32.dp)
            )


            /*
             * =================================================
             * 外观
             * =================================================
             */
            Text(
                text = "事件显示",
                style = MaterialTheme.typography.titleLarge
            )


            Spacer(
                modifier = Modifier.height(16.dp)
            )


            SettingRow(
                name = "标题字号",
                value = "$titleTextSize dp",
                onClick = {
                    editingFontSize = "title"
                    pickerFontSize = titleTextSize
                    showFontSizePicker = true
                }
            )

            SettingRow(
                name = "时间字号",
                value = "$timeTextSize dp",
                onClick = {
                    editingFontSize = "time"
                    pickerFontSize = timeTextSize
                    showFontSizePicker = true
                }
            )

            SettingRow(
                name = "地点字号",
                value = "$locationTextSize dp",
                onClick = {
                    editingFontSize = "location"
                    pickerFontSize = locationTextSize
                    showFontSizePicker = true
                }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "显示时间",
                    modifier = Modifier.weight(1f)
                )

                Switch(
                    checked = showTime,
                    onCheckedChange = {
                        showTime = it
                        saveAndRefreshWidget()
                    }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "显示地点",
                    modifier = Modifier.weight(1f)
                )

                Switch(
                    checked = showLocation,
                    onCheckedChange = {
                        showLocation = it
                        saveAndRefreshWidget()
                    }
                )
            }

            Spacer(
                modifier = Modifier.height(32.dp)
            )

            Text(
                text = "日期显示",
                style = MaterialTheme.typography.titleLarge
            )

            Spacer(
                modifier = Modifier.height(16.dp)
            )

            SettingRow(
                name = "首行字号",
                value = "$dateTextSize dp",
                onClick = {
                    editingFontSize = "date"
                    pickerFontSize = dateTextSize
                    showFontSizePicker = true
                }
            )

            SettingRow(
                name = "副行字号",
                value = "$secondLineTextSize dp",
                onClick = {
                    editingFontSize = "second_line"
                    pickerFontSize = secondLineTextSize
                    showFontSizePicker = true
                }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "显示副行",
                    modifier = Modifier.weight(1f)
                )

                Switch(
                    checked = showSecondLine,
                    onCheckedChange = {
                        showSecondLine = it
                        saveAndRefreshWidget()
                    }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "显示星期",
                    modifier = Modifier.weight(1f)
                )

                Switch(
                    checked = showWeekday,
                    onCheckedChange = {
                        showWeekday = it
                        saveAndRefreshWidget()
                    }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "显示农历",
                    modifier = Modifier.weight(1f)
                )

                Switch(
                    checked = showChineseCalendar,
                    onCheckedChange = {
                        showChineseCalendar = it
                        saveAndRefreshWidget()
                    }
                )
            }
        }
    }


    /*
     * ========================================================
     * 显示天数 NumberPicker
     * ========================================================
     */
    if (showDayPicker) {

        AlertDialog(

            onDismissRequest = {
                showDayPicker = false
            },

            title = {
                Text("显示天数")
            },

            text = {

                AndroidView(

                    factory = { ctx ->

                        NumberPicker(ctx).apply {

                            minValue = 1

                            maxValue = 14

                            value = dayCount

                            wrapSelectorWheel = true


                            /*
                             * 滚轮变化时：
                             *
                             * 只改变页面上的临时状态。
                             *
                             * 不立即刷新 Widget。
                             */
                            setOnValueChangedListener {

                                    _,
                                    _,
                                    newValue ->

                                dayCount = newValue
                            }
                        }
                    },

                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                )
            },

            /*
             * =================================================
             * 取消
             * =================================================
             */
            dismissButton = {

                TextButton(

                    onClick = {

                        /*
                         * 不保存。
                         */
                        showDayPicker = false
                    }

                ) {

                    Text("取消")
                }
            },


            /*
             * =================================================
             * 完成
             * =================================================
             */
            confirmButton = {

                TextButton(

                    onClick = {

                        saveAndRefreshWidget()

                        showDayPicker = false
                    }

                ) {

                    Text("完成")
                }
            }
        )
    }


    /*
     * ========================================================
     * 开始/结束时间 NumberPicker
     * ========================================================
     */
    if (showTimePicker) {

        /*
         * 如果正在编辑开始时间：
         *
         * 最小 06:00
         * 最大 = 当前结束时间 - 30 分钟
         *
         *
         * 如果正在编辑结束时间：
         *
         * 最小 = 当前开始时间 + 30 分钟
         * 最大 = 24:00
         */
        val minMinutes = if (editingStartTime) {

            MIN_START_MINUTES

        } else {

            startMinutes + TIME_STEP_MINUTES
        }


        val maxMinutes = if (editingStartTime) {

            endMinutes - TIME_STEP_MINUTES

        } else {

            MAX_END_MINUTES
        }


        /*
         * 理论上不会出现，
         * 但为了防止极端情况下 NumberPicker 崩溃，
         * 做一次保护。
         */
        val safeMinMinutes =
            minMinutes.coerceAtMost(maxMinutes)


        val safeMaxMinutes =
            maxMinutes.coerceAtLeast(safeMinMinutes)


        /*
         * =====================================================
         * 时间滚轮显示列表
         * =====================================================
         *
         * 例如：
         *
         * 06:00
         * 06:30
         * 07:00
         * 07:30
         * ...
         * 23:30
         * 24:00
         */
        val minIndex =
            safeMinMinutes / TIME_STEP_MINUTES

        val maxIndex =
            safeMaxMinutes / TIME_STEP_MINUTES


        val displayValues =
            (minIndex..maxIndex)
                .map {
                    formatMinutes(
                        it * TIME_STEP_MINUTES
                    )
                }
                .toTypedArray()


        /*
         * 当前临时选择值对应的滚轮位置。
         */
        val selectedIndex =
            (
                    pickerMinutes / TIME_STEP_MINUTES
                            - minIndex
                    )
                .coerceIn(
                    0,
                    displayValues.lastIndex
                )


        AlertDialog(

            onDismissRequest = {

                /*
                 * 取消：
                 *
                 * 不把 pickerMinutes 写回
                 * startMinutes / endMinutes。
                 */
                showTimePicker = false
            },


            title = {

                Text(
                    if (editingStartTime) {
                        "开始时间"
                    } else {
                        "结束时间"
                    }
                )
            },


            text = {

                AndroidView(

                    factory = { ctx ->

                        NumberPicker(ctx).apply {

                            /*
                             * NumberPicker 本身使用 0...N-1。
                             *
                             * 真正显示的内容由 displayedValues 决定。
                             */
                            minValue = 0

                            maxValue =
                                displayValues.lastIndex

                            displayedValues =
                                displayValues

                            value =
                                selectedIndex

                            /*
                             * 时间不能无限循环。
                             *
                             * 例如滚到 24:00 后，
                             * 不应该又跳回 06:00。
                             */
                            wrapSelectorWheel = false


                            /*
                             * 滚轮变化：
                             *
                             * 只改变 pickerMinutes。
                             *
                             * 不立即保存。
                             */
                            setOnValueChangedListener {

                                    _,
                                    _,
                                    newValue ->

                                pickerMinutes =
                                    (
                                            minIndex + newValue
                                            ) * TIME_STEP_MINUTES
                            }
                        }
                    },

                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                )
            },


            /*
             * =================================================
             * 取消
             * =================================================
             */
            dismissButton = {

                TextButton(

                    onClick = {

                        /*
                         * 不保存。
                         */
                        showTimePicker = false
                    }

                ) {

                    Text("取消")
                }
            },


            /*
             * =================================================
             * 完成
             * =================================================
             */
            confirmButton = {

                TextButton(

                    onClick = {

                        /*
                         * 只有点击“完成”，
                         * 才把临时选择真正写入设置。
                         */
                        if (editingStartTime) {

                            startMinutes =
                                pickerMinutes

                        } else {

                            endMinutes =
                                pickerMinutes
                        }


                        /*
                         * 保存 + 刷新 Widget
                         */
                        saveAndRefreshWidget()


                        /*
                         * 关闭对话框
                         */
                        showTimePicker = false
                    }

                ) {

                    Text("完成")
                }
            }
        )
    }

    if (showFontSizePicker) {

        val minSize: Int
        val maxSize: Int

        when (editingFontSize) {

            "title" -> {
                minSize = MIN_TITLE_TEXT_SIZE
                maxSize = MAX_TITLE_TEXT_SIZE
            }

            "time" -> {
                minSize = MIN_TIME_TEXT_SIZE
                maxSize = MAX_TIME_TEXT_SIZE
            }

            "location" -> {
                minSize = MIN_LOCATION_TEXT_SIZE
                maxSize = MAX_LOCATION_TEXT_SIZE
            }

            "date" -> {
                minSize = MIN_DATE_TEXT_SIZE
                maxSize = MAX_DATE_TEXT_SIZE
            }

            "second_line" -> {
                minSize = MIN_SECOND_LINE_TEXT_SIZE
                maxSize = MAX_SECOND_LINE_TEXT_SIZE
            }

            else -> {
                minSize = MIN_LOCATION_TEXT_SIZE
                maxSize = MAX_LOCATION_TEXT_SIZE
            }
        }

        val safeValue =
            pickerFontSize.coerceIn(
                minSize,
                maxSize
            )

        AlertDialog(

            onDismissRequest = {
                showFontSizePicker = false
            },

            title = {
                Text(
                    when (editingFontSize) {
                        "title" -> "标题字号"
                        "time" -> "时间字号"
                        "location" -> "地点字号"
                        "date" -> "首行字号"
                        "second_line" -> "副行字号"
                        else -> "地点字号"
                    }
                )
            },

            text = {

                AndroidView(

                    factory = { ctx ->

                        NumberPicker(ctx).apply {

                            minValue = minSize
                            maxValue = maxSize

                            value = safeValue

                            wrapSelectorWheel = false

                            setOnValueChangedListener {
                                    _,
                                    _,
                                    newValue ->

                                pickerFontSize = newValue
                            }
                        }
                    },

                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                )
            },

            dismissButton = {

                TextButton(
                    onClick = {
                        showFontSizePicker = false
                    }
                ) {
                    Text("取消")
                }
            },

            confirmButton = {

                TextButton(
                    onClick = {

                        when (editingFontSize) {

                            "title" -> {
                                titleTextSize =
                                    pickerFontSize
                            }

                            "time" -> {
                                timeTextSize =
                                    pickerFontSize
                            }

                            "location" -> {
                                locationTextSize =
                                    pickerFontSize
                            }

                            "date" -> {
                                dateTextSize =
                                    pickerFontSize
                            }

                            "second_line" -> {
                                secondLineTextSize =
                                    pickerFontSize
                            }
                        }

                        saveAndRefreshWidget()

                        showFontSizePicker = false
                    }
                ) {
                    Text("完成")
                }
            }
        )
    }
}


/*
 * ============================================================
 * 分钟数 -> HH:mm
 * ============================================================
 *
 * 例如：
 *
 * 360  -> 06:00
 * 390  -> 06:30
 * 480  -> 08:00
 * 1410 -> 23:30
 * 1440 -> 24:00
 */
fun formatMinutes(minutes: Int): String {

    val safeMinutes =
        minutes.coerceIn(0, (24.5 * 60).toInt())

    val hour =
        safeMinutes / 60

    val minute =
        safeMinutes % 60

    return String.format(
        Locale.getDefault(),
        "%02d:%02d",
        hour,
        minute
    )
}


/*
 * ============================================================
 * 设置行
 * ============================================================
 */
@Composable
fun SettingRow(
    name: String,
    value: String,
    onClick: (() -> Unit)? = null
) {

    Row(

        modifier = Modifier
            .fillMaxWidth()

            .clickable(
                enabled = onClick != null
            ) {

                onClick?.invoke()
            }

            .padding(
                vertical = 14.dp
            ),

        verticalAlignment =
            Alignment.CenterVertically
    ) {


        Text(

            text = name,

            modifier =
                Modifier.weight(1f)
        )


        Text(

            text = value,

            color =
                MaterialTheme.colorScheme.primary
        )
    }
}