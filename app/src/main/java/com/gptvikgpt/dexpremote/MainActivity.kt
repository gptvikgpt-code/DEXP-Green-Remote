package com.gptvikgpt.dexpremote

import android.content.Context
import android.hardware.ConsumerIrManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Green = Color(0xFF19B86B)
private val DeepGreen = Color(0xFF087A45)
private val Panel = Color(0xFF202923)
private val Screen = Color(0xFF101713)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { DexpRemote(this) }
    }
}

private data class Candidate(val address: Int, val command: Int) {
    override fun toString() = "NEC · адрес 0x%02X · команда 0x%02X".format(address, command)
}

@Composable
private fun DexpRemote(context: Context) {
    val ir = remember { context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager }
    val hasIr = ir?.hasIrEmitter() == true
    val prefs = remember { context.getSharedPreferences("dexp_remote", Context.MODE_PRIVATE) }
    var tab by remember { mutableStateOf(0) }
    var index by remember { mutableIntStateOf(0) }
    var current by remember { mutableStateOf<Candidate?>(null) }
    var saved by remember {
        mutableStateOf(if (prefs.contains("address") && prefs.contains("command"))
            Candidate(prefs.getInt("address", 0), prefs.getInt("command", 0x0C)) else null)
    }
    var status by remember { mutableStateOf(if (hasIr) "ИК-передатчик обнаружен" else "ИК-передатчик не обнаружен") }
    var log by remember { mutableStateOf(listOf<String>()) }

    val powerCandidates = remember { intArrayOf(0x0C, 0x45, 0x40, 0x18, 0x08, 0x0D, 0x46, 0x47, 0x44, 0x43) }
    fun candidateAt(n: Int) = Candidate((n / powerCandidates.size) % 256, powerCandidates[n % powerCandidates.size])
    fun pattern(address: Int, command: Int): IntArray {
        val out = ArrayList<Int>()
        out.add(9000); out.add(4500)
        val bytes = intArrayOf(address, address.inv() and 0xFF, command, command.inv() and 0xFF)
        for (byte in bytes) for (bit in 0..7) {
            out.add(560); out.add(if (((byte shr bit) and 1) == 1) 1690 else 560)
        }
        out.add(560)
        return out.toIntArray()
    }
    fun send(address: Int, command: Int, label: String): Boolean {
        if (!hasIr || ir == null) {
            status = "ИК-передатчик не обнаружен"
            return false
        }
        return try {
            ir.transmit(38000, pattern(address, command))
            status = "Отправлена команда: $label (NEC 0x%02X)".format(command)
            log = (listOf("№${log.size + 1} · $label · адрес 0x%02X · команда 0x%02X".format(address, command)) + log).take(100)
            true
        } catch (e: SecurityException) {
            status = "Android запретил ИК-передачу: ${e.message}"
            false
        } catch (e: Exception) {
            status = "Ошибка ИК: ${e.message ?: "неизвестно"}"
            false
        }
    }
    fun remoteSend(command: Int, label: String) {
        val address = saved?.address ?: current?.address
        if (address == null) status = "Сначала найди и сохрани адрес телевизора в разделе «Подбор»"
        else send(address, command, label)
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = Green, secondary = Green, background = Screen, surface = Panel)) {
        Column(Modifier.fillMaxSize().background(Screen).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("DEXP", color = Green, fontSize = 26.sp, fontWeight = FontWeight.Black)
                    Text("GREEN REMOTE · U43H8000E", color = Color.LightGray, fontSize = 11.sp)
                }
                Text(if (hasIr) "ИК ГОТОВ" else "НЕТ ИК", color = if (hasIr) Green else Color(0xFFFFB45C), fontSize = 12.sp)
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { tab = 0 }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = if (tab == 0) DeepGreen else Panel)) { Text("ПУЛЬТ") }
                Button(onClick = { tab = 1 }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = if (tab == 1) DeepGreen else Panel)) { Text("ПОДБОР ИК") }
            }
            Spacer(Modifier.height(12.dp))
            if (tab == 0) {
                Text("Сохранённый профиль: ${saved ?: "не найден"}", color = Color.LightGray, fontSize = 11.sp)
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    RemoteKey("⏻\nПИТАНИЕ", Modifier.weight(1f), true) { remoteSend(saved?.command ?: 0x0C, "Питание") }
                    RemoteKey("MUTE", Modifier.weight(1f)) { remoteSend(0x0D, "Без звука") }
                }
                Spacer(Modifier.height(12.dp))
                Surface(color = Panel, shape = RoundedCornerShape(28.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        RemoteKey("▲", Modifier.fillMaxWidth(0.34f)) { remoteSend(0x18, "Вверх") }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RemoteKey("◀", Modifier.weight(1f)) { remoteSend(0x08, "Влево") }
                            RemoteKey("OK", Modifier.weight(1.2f), true) { remoteSend(0x1C, "OK") }
                            RemoteKey("▶", Modifier.weight(1f)) { remoteSend(0x5A, "Вправо") }
                        }
                        RemoteKey("▼", Modifier.fillMaxWidth(0.34f)) { remoteSend(0x52, "Вниз") }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RemoteKey("↶  НАЗАД", Modifier.weight(1f)) { remoteSend(0x1B, "Назад") }
                    RemoteKey("☰  МЕНЮ", Modifier.weight(1f)) { remoteSend(0x43, "Меню") }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RemoteKey("TV", Modifier.weight(1f)) { remoteSend(0x46, "TV") }
                    RemoteKey("⌂  HOME", Modifier.weight(1f)) { remoteSend(0x47, "Домой") }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RemoteKey("SOURCE", Modifier.weight(1f)) { remoteSend(0x0F, "Источник") }
                    RemoteKey("▶Ⅱ", Modifier.weight(1f)) { remoteSend(0x4A, "Пауза") }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RemoteKey("－  ГРОМКОСТЬ", Modifier.weight(1f)) { remoteSend(0x16, "Громкость −") }
                    RemoteKey("＋  ГРОМКОСТЬ", Modifier.weight(1f)) { remoteSend(0x15, "Громкость +") }
                }
                Spacer(Modifier.height(12.dp))
                Button(onClick = { tab = 1 }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = DeepGreen)) { Text("ОТКРЫТЬ ПОДБОР ИК-КОДА") }
            } else {
                Surface(color = Panel, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Text("Подбор ИК-кода", color = Green, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        Text("Перебор NEC: 256 адресов и 10 распространённых команд. Направь телефон на телевизор.", color = Color.LightGray, fontSize = 12.sp)
                        Text("Кандидат: ${current ?: "ещё не выбран"}", color = Color.White, fontSize = 13.sp)
                        Button(onClick = {
                            val c = candidateAt(index++)
                            current = c
                            send(c.address, c.command, "Подбор №$index")
                        }, enabled = hasIr, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = DeepGreen)) { Text("СЛЕДУЮЩИЙ КОД") }
                        OutlinedButton(onClick = {
                            val c = current
                            if (c != null) {
                                saved = c
                                prefs.edit().putInt("address", c.address).putInt("command", c.command).apply()
                                status = "Сохранено: $c"
                            } else status = "Сначала отправь и проверь код"
                        }, enabled = current != null, modifier = Modifier.fillMaxWidth()) { Text("СОХРАНИТЬ НАЙДЕННЫЙ КОД") }
                        OutlinedButton(onClick = { index = 0; current = null; status = "Перебор сброшен" }, modifier = Modifier.fillMaxWidth()) { Text("СБРОСИТЬ ПОДБОР") }
                        Text("Сохранённый код: ${saved ?: "нет"}", color = Green, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Журнал отправленных кодов", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("${log.size} записей", color = Green, fontSize = 11.sp)
                }
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    items(log) { entry ->
                        Surface(color = Panel, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(entry, color = Color(0xFFDCE8DF), fontSize = 12.sp, modifier = Modifier.padding(10.dp))
                        }
                    }
                }
                OutlinedButton(onClick = { log = emptyList() }, modifier = Modifier.fillMaxWidth()) { Text("ОЧИСТИТЬ ЖУРНАЛ") }
            }
            Spacer(Modifier.height(8.dp))
            Text(status, color = Color(0xFFB7C7BD), fontSize = 11.sp, modifier = Modifier.fillMaxWidth())
            Text("ИК-коды кнопок пока предварительные: проверь реакцию телевизора и сохрани подходящий адрес.", color = Color.Gray, fontSize = 10.sp, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun RemoteKey(label: String, modifier: Modifier = Modifier, accent: Boolean = false, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = modifier.height(52.dp), shape = RoundedCornerShape(16.dp), color = if (accent) DeepGreen else Panel, contentColor = Color.White) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}
