package com.example.yawmi

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private val Forest = Color(0xFF173B35)
private val Green = Color(0xFF28745D)
private val Pale = Color(0xFFEAF2EE)
private val Page = Color(0xFFF7F9F7)
private val Muted = Color(0xFF71817B)
private fun today() = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
private fun dateLabel() = SimpleDateFormat("EEEE، d MMMM", Locale("ar")).format(Date())

data class Habit(val id: String, val name: String, val doneDate: String = "")
data class Task(val id: String, val name: String, val date: String, val priority: String, val done: Boolean = false)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { YawmiApp() }
    }
}

@Composable
fun YawmiApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("yawmi", Context.MODE_PRIVATE) }
    val habits = remember { mutableStateListOf<Habit>().apply { addAll(loadHabits(prefs)) } }
    val tasks = remember { mutableStateListOf<Task>().apply { addAll(loadTasks(prefs)) } }
    var tab by remember { mutableIntStateOf(0) }
    var dialog by remember { mutableStateOf(false) }
    var addHabit by remember { mutableStateOf(true) }

    fun save() {
        val h = JSONArray()
        habits.forEach { h.put(JSONObject().put("id", it.id).put("name", it.name).put("doneDate", it.doneDate)) }
        val t = JSONArray()
        tasks.forEach { t.put(JSONObject().put("id", it.id).put("name", it.name).put("date", it.date).put("priority", it.priority).put("done", it.done)) }
        prefs.edit().putString("habits", h.toString()).putString("tasks", t.toString()).apply()
    }

    MaterialTheme(colorScheme = lightColorScheme(primary = Green, secondary = Forest, background = Page, surface = Color.White)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Scaffold(
                containerColor = Page,
                topBar = {
                    Column(Modifier.fillMaxWidth().background(Forest).padding(20.dp)) {
                        Text("يومي", color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text("خطوة صغيرة كل يوم تصنع فرقًا كبيرًا", color = Color(0xFFD5E5DE))
                    }
                },
                bottomBar = {
                    NavigationBar(containerColor = Color.White) {
                        NavigationBarItem(tab == 0, { tab = 0 }, icon = { Icon(Icons.Default.Home, null) }, label = { Text("اليوم") })
                        NavigationBarItem(tab == 1, { tab = 1 }, icon = { Icon(Icons.Default.Repeat, null) }, label = { Text("العادات") })
                        NavigationBarItem(tab == 2, { tab = 2 }, icon = { Icon(Icons.Default.CheckCircle, null) }, label = { Text("المهام") })
                    }
                },
                floatingActionButton = {
                    FloatingActionButton(onClick = { addHabit = tab != 2; dialog = true }, containerColor = Green) {
                        Icon(Icons.Default.Add, contentDescription = "إضافة", tint = Color.White)
                    }
                }
            ) { pad ->
                when (tab) {
                    0 -> TodayScreen(habits, tasks, Modifier.padding(pad),
                        onHabit = { item ->
                            val i = habits.indexOfFirst { it.id == item.id }
                            if (i >= 0) habits[i] = item.copy(doneDate = if (item.doneDate == today()) "" else today())
                            save()
                        },
                        onTask = { item ->
                            val i = tasks.indexOfFirst { it.id == item.id }
                            if (i >= 0) tasks[i] = item.copy(done = !item.done)
                            save()
                        })
                    1 -> ListScreen("عاداتي", "عادات تتجدد تلقائيًا كل يوم",
                        habits.map { Triple(it.id, it.name, it.doneDate == today()) }, Modifier.padding(pad),
                        { id ->
                            val i = habits.indexOfFirst { it.id == id }
                            if (i >= 0) habits[i] = habits[i].copy(doneDate = if (habits[i].doneDate == today()) "" else today())
                            save()
                        }, { id -> habits.removeAll { it.id == id }; save() })
                    else -> ListScreen("مهامي", "مهام مرتبطة بتاريخ محدد",
                        tasks.map { Triple(it.id, "${it.name} • ${it.date}", it.done) }, Modifier.padding(pad),
                        { id ->
                            val i = tasks.indexOfFirst { it.id == id }
                            if (i >= 0) tasks[i] = tasks[i].copy(done = !tasks[i].done)
                            save()
                        }, { id -> tasks.removeAll { it.id == id }; save() })
                }
            }
            if (dialog) AddDialog(addHabit, { dialog = false }) { name, date, priority ->
                if (name.isNotBlank()) {
                    if (addHabit) habits.add(Habit(UUID.randomUUID().toString(), name.trim()))
                    else tasks.add(Task(UUID.randomUUID().toString(), name.trim(), date, priority))
                    save()
                }
                dialog = false
            }
        }
    }
}

@Composable
private fun TodayScreen(habits: List<Habit>, tasks: List<Task>, modifier: Modifier, onHabit: (Habit) -> Unit, onTask: (Task) -> Unit) {
    val todayTasks = tasks.filter { it.date == today() }
    val done = habits.count { it.doneDate == today() } + todayTasks.count { it.done }
    val total = habits.size + todayTasks.size
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text(dateLabel(), color = Muted)
            Text("أهلاً بك 👋", color = Forest, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Forest), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("إنجاز اليوم", color = Color.White)
                        Text("$done من $total", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    LinearProgressIndicator(progress = { if (total == 0) 0f else done.toFloat() / total },
                        modifier = Modifier.fillMaxWidth().height(8.dp), color = Color(0xFF80D6AE), trackColor = Color(0xFF47645B))
                    Text(if (total == 0) "أضف عادة أو مهمة وابدأ يومك" else "استمر، أنت على الطريق الصحيح", color = Color(0xFFD5E5DE))
                }
            }
        }
        item { Heading("عادات اليوم") }
        if (habits.isEmpty()) item { Empty("لا توجد عادات بعد. اضغط + لإضافة عادة.") }
        items(habits, key = { "h${it.id}" }) { h -> Entry(h.name, h.doneDate == today(), "عادة يومية") { onHabit(h) } }
        item { Heading("مهام اليوم") }
        if (todayTasks.isEmpty()) item { Empty("لا توجد مهام لهذا اليوم.") }
        items(todayTasks, key = { "t${it.id}" }) { t -> Entry(t.name, t.done, "مهمة • ${t.priority}") { onTask(t) } }
    }
}

@Composable
private fun ListScreen(title: String, subtitle: String, rows: List<Triple<String, String, Boolean>>, modifier: Modifier, toggle: (String) -> Unit, delete: (String) -> Unit) {
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text(title, color = Forest, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Muted)
        }
        if (rows.isEmpty()) item { Empty("لا توجد عناصر حتى الآن. اضغط + للإضافة.") }
        items(rows, key = { it.first }) { row ->
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(row.third, { toggle(row.first) }, colors = CheckboxDefaults.colors(checkedColor = Green))
                    Text(row.second, Modifier.weight(1f), color = if (row.third) Muted else Forest)
                    IconButton(onClick = { delete(row.first) }) { Icon(Icons.Default.DeleteOutline, "حذف", tint = Muted) }
                }
            }
        }
    }
}

@Composable
private fun Entry(name: String, checked: Boolean, subtitle: String, click: () -> Unit) {
    Card(onClick = click, shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).background(if (checked) Pale else Color(0xFFF1F4F2), CircleShape), contentAlignment = Alignment.Center) {
                Icon(if (checked) Icons.Default.Check else Icons.Default.Circle, null, tint = if (checked) Green else Muted)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(name, color = if (checked) Muted else Forest, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = Muted, style = MaterialTheme.typography.labelSmall)
            }
            if (checked) Text("تم", color = Green, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun Heading(text: String) {
    Text(text, color = Forest, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
}

@Composable
private fun Empty(text: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Pale), shape = RoundedCornerShape(14.dp)) {
        Text(text, Modifier.fillMaxWidth().padding(16.dp), color = Forest)
    }
}

@Composable
private fun AddDialog(isHabit: Boolean, dismiss: () -> Unit, save: (String, String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(today()) }
    var priority by remember { mutableStateOf("متوسطة") }
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(if (isHabit) "إضافة عادة يومية" else "إضافة مهمة") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("الاسم") }, singleLine = true)
                if (!isHabit) {
                    OutlinedTextField(date, { date = it }, label = { Text("التاريخ YYYY-MM-DD") }, singleLine = true)
                    Text("الأولوية")
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("منخفضة", "متوسطة", "عالية").forEach {
                            FilterChip(priority == it, { priority = it }, label = { Text(it) })
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { save(name, date, priority) }) { Text("حفظ") } },
        dismissButton = { TextButton(onClick = dismiss) { Text("إلغاء") } }
    )
}

private fun loadHabits(p: android.content.SharedPreferences): List<Habit> = runCatching {
    val a = JSONArray(p.getString("habits", "[]"))
    (0 until a.length()).map { i -> a.getJSONObject(i).let { Habit(it.getString("id"), it.getString("name"), it.optString("doneDate", "")) } }
}.getOrDefault(emptyList())

private fun loadTasks(p: android.content.SharedPreferences): List<Task> = runCatching {
    val a = JSONArray(p.getString("tasks", "[]"))
    (0 until a.length()).map { i -> a.getJSONObject(i).let { Task(it.getString("id"), it.getString("name"), it.getString("date"), it.optString("priority", "متوسطة"), it.optBoolean("done")) } }
}.getOrDefault(emptyList())
