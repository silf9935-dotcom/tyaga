package com.example.puffcounter

import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.Build
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
                PuffScreen(
                    storage = storage,
                    onPuff = { vibrate() }
                )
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

    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            events = storage.getEvents()
            delay(1000)
        }
    }

    val last = events.lastOrNull()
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
    val elapsed = if (last == null) 0L else ((now - last).coerceAtLeast(0L) / 1000L)
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    Surface(modifier = Modifier.fillMaxSize(), color = Bg) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("PUFF COUNTER", color = Accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                Spacer(Modifier.height(8.dp))
                Text("Счётчик затяжек", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Затяжек сегодня", color = Muted, fontSize = 16.sp)
                Text(todayCount.toString(), color = Color.White, fontSize = 76.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(18.dp))
                Text("ВРЕМЯ С ПОСЛЕДНЕЙ", color = Muted, fontSize = 11.sp, letterSpacing = 2.sp)
                Text(formatDuration(elapsed), color = Accent, fontSize = 34.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(8.dp))
                Text(
                    if (last == null) "Пока нет затяжек" else "Последняя затяжка в ${timeFormat.format(Date(last))}",
                    color = Muted, fontSize = 14.sp
                )
            }

            Button(
                onClick = {
                    val stamp = System.currentTimeMillis()
                    storage.addEvent(stamp)
                    events = storage.getEvents()
                    now = stamp
                    onPuff()
                },
                modifier = Modifier.size(190.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Color(0xFF06201D))
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("+1", fontSize = 48.sp, fontWeight = FontWeight.Bold)
                    Text("ЗАТЯЖКА", fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard("ВСЕГО", events.size.toString(), Modifier.weight(1f))
                    StatCard("СЕГОДНЯ", todayCount.toString(), Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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
                    ) { Text("↶  Отменить") }

                    OutlinedButton(
                        onClick = { showReset = true },
                        modifier = Modifier.weight(1f),
                        enabled = events.isNotEmpty(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF8A80))
                    ) { Text("Сбросить") }
                }
            }
        }
    }

    if (showReset) {
        AlertDialog(
            onDismissRequest = { showReset = false },
            title = { Text("Сбросить статистику?") },
            text = { Text("Вся история затяжек будет удалена. Это действие нельзя отменить.") },
            confirmButton = {
                TextButton(onClick = {
                    storage.clear()
                    events = emptyList()
                    now = System.currentTimeMillis()
                    showReset = false
                }) { Text("Сбросить", color = Color(0xFFFF8A80)) }
            },
            dismissButton = {
                TextButton(onClick = { showReset = false }) { Text("Отмена") }
            },
            containerColor = Panel,
            titleContentColor = Color.White,
            textContentColor = Muted
        )
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, color = Panel, shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, color = Muted, fontSize = 11.sp, letterSpacing = 1.sp)
            Spacer(Modifier.height(5.dp))
            Text(value, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
    }
}

private fun formatDuration(totalSeconds: Long): String {
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds)
}
