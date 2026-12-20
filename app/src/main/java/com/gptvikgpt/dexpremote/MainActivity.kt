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
    var index by remember { mutableIntStateOf(0) }
    var current by remember { mutableStateOf<Candidate?>(null) }
    var saved by remember {
        mutableStateOf(
            if (prefs.contains("address") && prefs.contains("command"))
                Candidate(prefs.getInt("address", 0), prefs.getInt("command", 0x0C)) else null
        )
    }
    var status by remember { mutableStateOf(if (hasIr) "ИК-передатчик обнаружен" else "ИК-передатчик не обнаружен") }
    var log by remember { mutableStateOf(listOf<String>()) }
    var scanRunning by remember { mutableStateOf(false) }

    val commands = remember { intArrayOf(0x0C, 0x45, 0x40, 0x18, 0x08, 0x0D, 0x46, 0x47, 0x44, 0x43) }
    fun candidateAt(n: Int): Candidate {
        val address = (n / commands.size) % 256
        val command = commands[n % commands.size]
        return Candidate(address, command)
    }
    fun necPattern(address: Int, command: Int): IntArray {
        val out = ArrayList<Int>()
        out.add(9000); out.add(4500)
        val bytes = intArrayOf(address, address.inv() and 0xFF, command, command.inv() and 0xFF)
        for (byte in bytes) {
            for (bit in 0..7) {
                out.add(560)
                out.add(if (((byte shr bit) and 1) == 1) 1690 else 560)
            }
        }
        out.add(560)
        return out.toIntArray()
    }
    fun send(c: Candidate): Boolean {
        if (!hasIr || ir == null) {
            status = "Телефон не сообщает о наличии ИК-передатчика"
            return false
        }
        return try {
            ir.transmit(38000, necPattern(c.address, c.command))
            status = "Отправлено: $c"
            log = (listOf("№${index + 1}: $c") + log).take(100)
            true
        } catch (e: Exception) {
            status = "Ошибка ИК-передачи: ${e.message ?: "неизвестная ошибка"}"
            false
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = Green, secondary = Green, background = Screen, surface = Panel)) {
        Column(
            Modifier.fillMaxSize().background(Screen).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("DEXP", color = Green, fontSize = 26.sp, fontWeight = FontWeight.Black)
                    Text("GREEN REMOTE · U43H8000E", color = Color.LightGray, fontSize = 11.sp)
                }
                Text(if (hasIr) "ИК ГОТОВ" else "НЕТ ИК", color = if (hasIr) Green else Color(0xFFFFB45C), fontSize = 12.sp)
            }
            Spacer(Modifier.height(14.dp))
            Surface(color = Panel, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Подбор ИК-кода", color = Green, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text("Перебор NEC: 256 адресов и 10 распространённых команд питания. Направь телефон на телевизор.", color = Color.LightGray, fontSize = 12.sp)
                    Text("Кандидат: ${current ?: "ещё не выбран"}", color = Color.White, fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                val c = candidateAt(index)
                                current = c
                                send(c)
                                scanRunning = true
                                index++
                            },
                            enabled = hasIr,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = DeepGreen)
                        ) { Text("Следующий код") }
                        OutlinedButton(
                            onClick = {
                                val c = current
                                if (c != null && send(c)) {
                                    saved = c
                                    prefs.edit().putInt("address", c.address).putInt("command", c.command).apply()
                                    status = "Сохранён рабочий кандидат: $c"
                                } else status = "Сначала отправь и проверь код"
                            },
                            enabled = current != null
                        ) { Text("Сохранить") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { index = 0; current = null; scanRunning = false; status = "Перебор сброшен" }, modifier = Modifier.weight(1f)) { Text("Сбросить") }
                        OutlinedButton(onClick = { log = emptyList() }, modifier = Modifier.weight(1f)) { Text("Очистить журнал") }
                    }
                    Text("Сохранённый код: ${saved ?: "нет"}", color = Green, fontSize = 12.sp)
                    if (saved != null) {
                        Button(onClick = { send(saved!!) }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = DeepGreen)) {
                            Text("Проверить сохранённый код")
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(status, color = Color(0xFFB7C7BD), fontSize = 12.sp, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Журнал отправленных кодов", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("${log.size} записей", color = Green, fontSize = 11.sp)
            }
            LazyColumn(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                items(log) { entry ->
                    Surface(color = Panel, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(entry, color = Color(0xFFDCE8DF), fontSize = 12.sp, modifier = Modifier.padding(10.dp))
                    }
                }
            }
            Text("Важно: телефон не принимает ИК-ответ от ТВ. После каждого кода смотри, отреагировал ли телевизор, и только тогда сохраняй.", color = Color.Gray, fontSize = 10.sp)
        }
    }
}
