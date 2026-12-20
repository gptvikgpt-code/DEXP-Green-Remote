package com.gptvikgpt.dexpremote

import android.content.Context
import android.hardware.ConsumerIrManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

private val DeepGreen = Color(0xFF087A45)
private val BrightGreen = Color(0xFF19B86B)
private val Panel = Color(0xFF202923)
private val Screen = Color(0xFF101713)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { RemoteScreen(this) }
    }
}

@Composable
private fun RemoteScreen(context: Context) {
    var message by remember { mutableStateOf("DEXP U43H8000E") }
    var voiceText by remember { mutableStateOf("") }
    val ir = remember {
        context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager
    }
    val hasIr = ir?.hasIrEmitter() == true

    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            voiceText = spoken
            message = "Распознано: $spoken"
        }
    }

    fun notConfigured(key: String) {
        message = "$key: ИК-профиль этой модели ещё не подтверждён"
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = BrightGreen,
            secondary = BrightGreen,
            background = Screen,
            surface = Panel
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize().background(Screen).padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("DEXP", color = BrightGreen, fontSize = 25.sp, fontWeight = FontWeight.Black)
                    Text("GREEN REMOTE", color = Color.LightGray, fontSize = 11.sp, letterSpacing = 2.sp)
                }
                Surface(color = Panel, shape = RoundedCornerShape(20.dp)) {
                    Text(if (hasIr) "ИК готов" else "ИК не найден", color = if (hasIr) BrightGreen else Color(0xFFFFC56B), modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RemoteButton("⏻", Modifier.weight(1f), true) { notConfigured("Питание") }
                RemoteButton("MUTE", Modifier.weight(1f)) { notConfigured("Звук") }
            }
            Spacer(Modifier.height(18.dp))
            Surface(color = Panel, shape = RoundedCornerShape(34.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    RemoteButton("▲", Modifier.fillMaxWidth(0.34f)) { notConfigured("Вверх") }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        RemoteButton("◀", Modifier.weight(1f)) { notConfigured("Влево") }
                        Spacer(Modifier.width(10.dp))
                        RemoteButton("OK", Modifier.weight(1.15f), true) { notConfigured("OK") }
                        Spacer(Modifier.width(10.dp))
                        RemoteButton("▶", Modifier.weight(1f)) { notConfigured("Вправо") }
                    }
                    RemoteButton("▼", Modifier.fillMaxWidth(0.34f)) { notConfigured("Вниз") }
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RemoteButton("↶  НАЗАД", Modifier.weight(1f)) { notConfigured("Назад") }
                RemoteButton("☰  МЕНЮ", Modifier.weight(1f)) { notConfigured("Меню") }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RemoteButton("TV", Modifier.weight(1f)) { notConfigured("TV") }
                RemoteButton("⌂  HOME", Modifier.weight(1f)) { notConfigured("Домой") }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RemoteButton("SOURCE", Modifier.weight(1f)) { notConfigured("Источник") }
                RemoteButton("▶Ⅱ", Modifier.weight(1f)) { notConfigured("Пауза") }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RemoteButton("－", Modifier.weight(1f)) { notConfigured("Громкость −") }
                RemoteButton("＋", Modifier.weight(1f)) { notConfigured("Громкость +") }
            }
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = {
                    val intent = android.content.Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Команда для телевизора")
                    }
                    try { speechLauncher.launch(intent) } catch (_: Exception) {
                        message = "Голосовой ввод недоступен на устройстве"
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DeepGreen),
                shape = RoundedCornerShape(18.dp)
            ) {
                Icon(Icons.Default.Mic, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("ГОЛОСОВОЙ ВВОД", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
            Text(message, color = Color(0xFFB7C7BD), fontSize = 12.sp)
            if (voiceText.isNotBlank()) Text("«$voiceText»", color = BrightGreen, fontSize = 13.sp)
            Spacer(Modifier.weight(1f))
            Text("ИК-команды будут активированы после проверки кодов", color = Color.Gray, fontSize = 10.sp)
        }
    }
}

@Composable
private fun RemoteButton(
    label: String,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(54.dp),
        shape = RoundedCornerShape(18.dp),
        color = if (accent) DeepGreen else Panel,
        contentColor = Color.White
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        }
    }
}
