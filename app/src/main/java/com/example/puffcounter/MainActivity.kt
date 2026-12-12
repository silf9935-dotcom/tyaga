package com.example.puffcounter

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Calendar

private val Bg = Color(0xFF101418)
private val Panel = Color(0xFF1B242B)
private val Accent = Color(0xFF64D8CB)
private val Muted = Color(0xFF9AAAB4)
private val Danger = Color(0xFFFF8A80)

private enum class AppTab { COUNTER, PROFILE, COACH }

class MainActivity : ComponentActivity() {
    private lateinit var storage: PuffStorage

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        storage = PuffStorage(this)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = Bg, surface = Panel, primary = Accent,
                    onPrimary = Color(0xFF06201D), onBackground = Color.White,
                    onSurface = Color.White, secondary = Muted
                )
            ) {
                PuffScreen(storage = storage, onPuff = { vibrate() })
            }
        }
    }

    private fun vibrate() {
        val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        if (Build.VERSION.SDK_INT >= 26) {
            vibrator.vibrate(VibrationEffect.createOneShot(25, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(25)
        }
    }
}

@Composable
private fun PuffScreen(storage: PuffStorage, onPuff: () -> Unit) {
    var events by remember { mutableStateOf(storage.getEvents()) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showReset by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf(AppTab.COUNTER) }

    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            events = storage.getEvents()
            delay(1000)
        }
    }

    val start = storage.getAbstinenceStart()
    val lastEvent = events.lastOrNull()
    val streakStart = lastEvent ?: start
    val currentStreak = ((now - streakStart).coerceAtLeast(0L) / 1000L)
    val intervals = buildList {
        var previous = start
        events.forEach { event ->
            if (event >= previous) add((event - previous).coerceAtLeast(0L) / 1000L)
            previous = event
        }
        add((now - previous).coerceAtLeast(0L) / 1000L)
    }
    val personalRecord = intervals.maxOrNull() ?: currentStreak
    val todayStart = remember(now) {
        Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val todayCount = events.count { it >= todayStart && it <= now }
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    Surface(modifier = Modifier.fillMaxSize(), color = Bg) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("PUFF COUNTER", color = Accent, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
            Spacer(Modifier.height(6.dp))
            Text("Твой путь без тяги", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TabButton("Счётчик", tab == AppTab.COUNTER, Modifier.weight(1f)) { tab = AppTab.COUNTER }
                TabButton("Профиль", tab == AppTab.PROFILE, Modifier.weight(1f)) { tab = AppTab.PROFILE }
                TabButton("ИИ-коуч", tab == AppTab.COACH, Modifier.weight(1f)) { tab = AppTab.COACH }
            }
            Spacer(Modifier.height(12.dp))

            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (tab) {
                    AppTab.COUNTER -> {
                        Text("Затяжек сегодня", color = Muted, fontSize = 15.sp)
                        Text(todayCount.toString(), color = Color.White, fontSize = 72.sp, fontWeight = FontWeight.Bold)
                        Text("ВРЕМЯ С ПОСЛЕДНЕЙ ЗАТЯЖКИ", color = Muted, fontSize = 10.sp, letterSpacing = 1.5.sp)
                        Text(formatDuration(currentStreak), color = Accent, fontSize = 32.sp, fontWeight = FontWeight.Medium)
                        Text(
                            if (lastEvent == null) "Отсчёт идёт с начала наблюдения" else "Последняя затяжка в ${timeFormat.format(Date(lastEvent))}",
                            color = Muted, fontSize = 13.sp
                        )
                        Button(
                            onClick = {
                                val stamp = System.currentTimeMillis()
                                storage.addEvent(stamp)
                                events = storage.getEvents()
                                now = stamp
                                onPuff()
                            },
                            modifier = Modifier.size(172.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Color(0xFF06201D))
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("+1", fontSize = 44.sp, fontWeight = FontWeight.Bold)
                                Text("ЗАТЯЖКА", fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatCard("ВСЕГО", events.size.toString(), Modifier.weight(1f))
                            StatCard("РЕКОРД БЕЗ ТЯГИ", formatCompact(personalRecord), Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = {
                                    if (storage.undoLast()) {
                                        events = storage.getEvents()
                                        now = System.currentTimeMillis()
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                enabled = events.isNotEmpty(),
                                shape = RoundedCornerShape(14.dp)
                            ) { Text("↶ Отменить") }
                            OutlinedButton(
                                onClick = { showReset = true },
                                modifier = Modifier.weight(1f),
                                enabled = events.isNotEmpty(),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Danger)
                            ) { Text("Сбросить") }
                        }
                    }
                    AppTab.PROFILE -> {
                        ProfileContent(
                            currentStreak = currentStreak,
                            record = personalRecord,
                            total = events.size,
                            today = todayCount,
                            since = start
                        )
                    }
                    AppTab.COACH -> {
                        CoachContent(
                            currentStreak = currentStreak,
                            record = personalRecord,
                            events = events,
                            todayCount = todayCount
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Твои данные хранятся только на устройстве", color = Muted, fontSize = 10.sp)
        }
    }

    if (showReset) {
        AlertDialog(
            onDismissRequest = { showReset = false },
            title = { Text("Сбросить статистику?") },
            text = { Text("История затяжек будет удалена, а новый отсчёт начнётся сейчас.") },
            confirmButton = {
                TextButton(onClick = {
                    storage.clear()
                    events = emptyList()
                    now = System.currentTimeMillis()
                    showReset = false
                }) { Text("Сбросить", color = Danger) }
            },
            dismissButton = { TextButton(onClick = { showReset = false }) { Text("Отмена") } },
            containerColor = Panel,
            titleContentColor = Color.White,
            textContentColor = Muted
        )
    }
}

@Composable
private fun ProfileContent(currentStreak: Long, record: Long, total: Int, today: Int, since: Long) {
    Text("ТВОЙ ПРОФИЛЬ", color = Accent, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
    Surface(color = Panel, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("ЛИЧНЫЙ РЕКОРД БЕЗ ЗАТЯЖЕК", color = Muted, fontSize = 11.sp, letterSpacing = 1.sp)
            Spacer(Modifier.height(8.dp))
            Text(formatDuration(record), color = Accent, fontSize = 34.sp, fontWeight = FontWeight.Bold)
            Text("Текущая серия: ${formatDuration(currentStreak)}", color = Color.White, fontSize = 14.sp)
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatCard("ВСЕГО ЗАТЯЖЕК", total.toString(), Modifier.weight(1f))
        StatCard("СЕГОДНЯ", today.toString(), Modifier.weight(1f))
    }
    Surface(color = Panel, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("Начало отслеживания", color = Muted, fontSize = 12.sp)
            Text(SimpleDateFormat("d MMMM yyyy, HH:mm", Locale.getDefault()).format(Date(since)), color = Color.White, fontSize = 16.sp)
            Spacer(Modifier.height(8.dp))
            Text("Рекорд считается по промежуткам между отмеченными затяжками и текущему времени без них.", color = Muted, fontSize = 12.sp)
        }
    }
    Text("Каждый новый промежуток — шанс превзойти себя. Не обесценивай уже достигнутое.", color = Color.White, fontSize = 14.sp)
}

@Composable
private fun CoachContent(currentStreak: Long, record: Long, events: List<Long>, todayCount: Int) {
    val advice = remember(currentStreak, record, events.size, todayCount) {
        buildCoachAdvice(currentStreak, record, events, todayCount)
    }
    Text("ТВОЙ ИИ-ПОМОЩНИК", color = Accent, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
    Surface(color = Panel, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Привет. Я слежу за твоим прогрессом.", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text(advice.headline, color = Accent, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(advice.body, color = Color.White, fontSize = 14.sp)
        }
    }
    Surface(color = Panel, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("МАЛЕНЬКИЙ ПЛАН НА СЕЙЧАС", color = Muted, fontSize = 11.sp, letterSpacing = 1.sp)
            advice.steps.forEachIndexed { index, step ->
                Text("${index + 1}. $step", color = Color.White, fontSize = 14.sp)
            }
        }
    }
    Text("Помощник анализирует только локальную статистику. Это не медицинский специалист и не заменяет поддержку врача.", color = Muted, fontSize = 11.sp)
}

private data class CoachAdvice(val headline: String, val body: String, val steps: List<String>)

private fun buildCoachAdvice(streak: Long, record: Long, events: List<Long>, today: Int): CoachAdvice {
    val remaining = (record - streak).coerceAtLeast(0L)
    return when {
        streak >= record && streak > 0L -> CoachAdvice(
            "Новый личный рекорд! 🔥",
            "Ты уже держишься дольше всех предыдущих промежутков. Зафиксируй этот момент: прогресс складывается из таких отрезков.",
            listOf("Продолжай ещё 10 минут, не думая обо всём дне.", "Выпей воды и смени обстановку.", "Отметь, что именно помогло справиться с тягой.")
        )
        streak >= 86400L -> CoachAdvice(
            "Уже больше суток — это серьёзный шаг.",
            "Сейчас полезнее удерживать спокойный ритм, чем требовать от себя идеального результата. Твой текущий промежуток уже составляет ${formatCompact(streak)}.",
            listOf("Сосредоточься на ближайшем часе.", "Убери устройство и жидкости для заправки подальше.", "Попроси близкого человека поддержать тебя.")
        )
        streak >= 3600L -> CoachAdvice(
            "Ты уже продержался больше часа.",
            "Попробуй закрепить результат короткой следующей целью. До прошлого рекорда осталось ${formatCompact(remaining)}.",
            listOf("Поставь цель продержаться ещё 15 минут.", "Сделай короткую прогулку или займись руками.", "При сильной тяге медленно подыши и дай импульсу пройти.")
        )
        today >= 5 -> CoachAdvice(
            "Сегодня было немало отметок — без самокритики.",
            "Посмотри, в какие моменты чаще всего тянет. Понимание триггеров помогает выбрать реалистичный следующий шаг.",
            listOf("Отложи следующую затяжку хотя бы на 5 минут.", "Выпей воды или пожуй жвачку.", "Запомни ситуацию, которая вызвала желание.")
        )
        events.isEmpty() -> CoachAdvice(
            "Начинаем с чистого листа.",
            "Отсчёт уже идёт. Не нужно ставить огромную цель — начни с одного небольшого отрезка и постепенно увеличивай его.",
            listOf("Выбери ближайшую цель — 15 минут.", "Убери напоминания о вейпе из поля зрения.", "Когда появится тяга, переключись на короткое действие.")
        )
        else -> CoachAdvice(
            "Давай укрепим текущую серию.",
            "Каждый промежуток даёт информацию о твоих привычках. Текущий результат: ${formatCompact(streak)}. Следующая небольшая цель — добавить 10 минут.",
            listOf("Отложи решение на 10 минут.", "Смени занятие или место, где находишься.", "Отметь для себя, что спровоцировало желание.")
        )
    }
}

@Composable
private fun TabButton(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    if (selected) {
        Button(onClick = onClick, modifier = modifier.height(42.dp), contentPadding = PaddingValues(horizontal = 4.dp)) {
            Text(label, fontSize = 12.sp)
        }
    } else {
        OutlinedButton(onClick = onClick, modifier = modifier.height(42.dp), contentPadding = PaddingValues(horizontal = 4.dp)) {
            Text(label, fontSize = 12.sp)
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, color = Panel, shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, color = Muted, fontSize = 10.sp, letterSpacing = 0.6.sp)
            Spacer(Modifier.height(5.dp))
            Text(value, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        }
    }
}

private fun formatCompact(seconds: Long): String {
    val days = seconds / 86400
    val hours = (seconds % 86400) / 3600
    val minutes = (seconds % 3600) / 60
    return when {
        days > 0 -> "${days}д ${hours}ч"
        hours > 0 -> "${hours}ч ${minutes}м"
        else -> "${minutes}м"
    }
}

private fun formatDuration(totalSeconds: Long): String {
    val days = totalSeconds / 86400
    val hours = (totalSeconds % 86400) / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (days > 0) String.format(Locale.getDefault(), "%dд %02d:%02d:%02d", days, hours, minutes, seconds)
    else String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds)
}
