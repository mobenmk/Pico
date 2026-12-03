package com.mobenmk.pickoapp

import android.content.SharedPreferences
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

const val LINK = "https://raw.githubusercontent.com/mobenmk/Picko-link/main/url2.txt"
var serverUrl = ""
var token = ""

fun pingOk(base: String): Boolean {
    return try {
        val c = URL(base + "/ping").openConnection() as HttpURLConnection
        c.connectTimeout = 4000
        c.readTimeout = 4000
        c.inputStream.bufferedReader().readText().trim() == "ok"
    } catch (e: Exception) {
        false
    }
}

fun readUrl(link: String): String {
    return try {
        val c = URL(link).openConnection() as HttpURLConnection
        c.connectTimeout = 6000
        c.readTimeout = 6000
        c.inputStream.bufferedReader().readText().trim()
    } catch (e: Exception) {
        ""
    }
}

fun findServer(): String {
    val local = "http://127.0.0.1:5001"
    if (pingOk(local)) return local
    val u = readUrl(LINK + "?t=" + System.currentTimeMillis())
    if (u.startsWith("https://") && pingOk(u)) return u
    return ""
}

suspend fun post(path: String, body: JSONObject): JSONObject = withContext(Dispatchers.IO) {
    for (attempt in 0..1) {
        try {
            if (serverUrl.isEmpty()) serverUrl = findServer()
            val c = URL(serverUrl + path).openConnection() as HttpURLConnection
            c.requestMethod = "POST"
            c.connectTimeout = 8000
            c.readTimeout = 25000
            c.setRequestProperty("Content-Type", "application/json")
            c.doOutput = true
            c.outputStream.use { it.write(body.toString().toByteArray()) }
            val st = if (c.responseCode < 400) c.inputStream else c.errorStream
            return@withContext JSONObject(st.bufferedReader().readText())
        } catch (e: Exception) {
            serverUrl = ""
        }
    }
    JSONObject().put("ok", false).put("error", "اتصال به سرور برقرار نشد")
}

val BG = Brush.verticalGradient(listOf(Color(0xFF000000), Color(0xFF1A1030)))
val GLASS = Color(0x22FFFFFF)
val ACCENT = Color(0xFF8E6BFF)

fun Modifier.glass(): Modifier = this
    .clip(RoundedCornerShape(28.dp))
    .background(GLASS)
    .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(28.dp))
    .padding(24.dp)

fun hm(t: Long): String = SimpleDateFormat("HH:mm", Locale.US).format(Date(t * 1000))

@Composable
fun fc() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("picko", MODE_PRIVATE)
        setContent { App(prefs) }
    }
}


@Composable
fun App(prefs: SharedPreferences) {
    var tk by remember { mutableStateOf(prefs.getString("token", "") ?: "") }
    var name by remember { mutableStateOf(prefs.getString("name", "") ?: "") }
    var peer by remember { mutableStateOf<Pair<String, String>?>(null) }
    var picking by remember { mutableStateOf(false) }
    token = tk
    Box(Modifier.fillMaxSize().background(BG)) {
        if (tk.isEmpty()) {
            LoginScreen { t, n ->
                prefs.edit().putString("token", t).putString("name", n).apply()
                tk = t
                name = n
            }
        } else if (name.isEmpty()) {
            NameScreen { n ->
                prefs.edit().putString("name", n).apply()
                name = n
            }
        } else if (peer != null) {
            BackHandler { peer = null }
            ChatScreen(peer!!) { peer = null }
        } else if (picking) {
            BackHandler { picking = false }
            UsersScreen(onPick = { peer = it; picking = false }, onBack = { picking = false })
        } else {
            ChatListScreen(
                name,
                onOpen = { peer = it },
                onNew = { picking = true },
                onLogout = {
                    prefs.edit().clear().apply()
                    tk = ""
                    name = ""
                }
            )
        }
    }
}

@Composable
fun Avatar(label: String, size: Int = 52) {
    Box(
        Modifier.size(size.dp).clip(CircleShape).background(ACCENT),
        contentAlignment = Alignment.Center
    ) {
        Text(label.take(1).uppercase(), color = Color.White, fontSize = (size / 2).sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun TopBar(title: String, onBack: (() -> Unit)? = null, right: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().background(GLASS).padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, null, tint = Color.White) }
        } else {
            Spacer(Modifier.width(12.dp))
        }
        Text(title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        right()
    }
}

@Composable
fun LoginScreen(onDone: (String, String) -> Unit) {
    var step by remember { mutableStateOf(0) }
    var email by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(Modifier.padding(24.dp).glass(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Picko", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(
                if (step == 0) "ورود با جی‌میل" else "کد ۶ رقمی ایمیلت رو بزن",
                color = Color(0xFFBBBBBB)
            )
            Spacer(Modifier.height(20.dp))
            if (step == 0) {
                OutlinedTextField(
                    value = email, onValueChange = { email = it },
                    label = { Text("Gmail") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    colors = fc()
                )
            } else {
                OutlinedTextField(
                    value = code, onValueChange = { code = it.take(6) },
                    label = { Text("Code") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = fc()
                )
            }
            Spacer(Modifier.height(16.dp))
            Button(
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    busy = true
                    msg = ""
                    scope.launch {
                        val e = email.trim().lowercase()
                        if (step == 0) {
                            val r = post("/auth/send", JSONObject().put("email", e))
                            if (r.optBoolean("ok")) { step = 1; msg = "کد فرستاده شد" }
                            else msg = r.optString("error", "خطا")
                        } else {
                            val r = post("/auth/verify", JSONObject().put("email", e).put("code", code.trim()))
                            if (r.optBoolean("ok")) onDone(r.optString("token"), r.optString("name"))
                            else msg = r.optString("error", "خطا")
                        }
                        busy = false
                    }
                }
            ) { Text(if (busy) "..." else if (step == 0) "دریافت کد" else "ورود") }
            Spacer(Modifier.height(12.dp))
            Text(msg, color = Color.White)
        }
    }
}

@Composable
fun NameScreen(onDone: (String) -> Unit) {
    var n by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(Modifier.padding(24.dp).glass(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("اسمت چیه؟", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = n, onValueChange = { n = it.take(30) },
                label = { Text("Name") }, singleLine = true, colors = fc()
            )
            Spacer(Modifier.height(16.dp))
            Button(
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    busy = true
                    scope.launch {
                        val r = post("/me/name", JSONObject().put("token", token).put("name", n.trim()))
                        if (r.optBoolean("ok")) onDone(n.trim()) else msg = r.optString("error", "خطا")
                        busy = false
                    }
                }
            ) { Text("ذخیره") }
            Spacer(Modifier.height(12.dp))
            Text(msg, color = Color.White)
        }
    }
}

@Composable
fun ChatListScreen(
    name: String,
    onOpen: (Pair<String, String>) -> Unit,
    onNew: () -> Unit,
    onLogout: () -> Unit
) {
    var chats by remember { mutableStateOf(listOf<JSONObject>()) }
    var err by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        while (true) {
            val r = post("/chats", JSONObject().put("token", token))
            if (r.optBoolean("ok")) {
                val a = r.getJSONArray("chats")
                chats = (0 until a.length()).map { a.getJSONObject(it) }
                err = ""
            } else {
                err = r.optString("error", "")
            }
            delay(3000)
        }
    }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopBar("Picko") {
                Text(name, color = Color(0xFFBBBBBB))
                Text("خروج", color = Color.White, modifier = Modifier.clickable { onLogout() }.padding(12.dp))
            }
            if (err.isNotEmpty()) Text(err, color = Color(0xFFFF8A8A), modifier = Modifier.padding(12.dp))
            if (chats.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("هنوز چتی نداری، دکمه‌ی + رو بزن", color = Color(0xFFBBBBBB))
                }
            } else {
                LazyColumn(Modifier.fillMaxSize()) {
                    items(chats) { c ->
                        Row(
                            Modifier.fillMaxWidth()
                                .clickable { onOpen(c.getString("email") to c.getString("name")) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Avatar(c.getString("name"))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(c.getString("name"), color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    (if (c.optBoolean("mine")) "تو: " else "") + c.getString("text"),
                                    color = Color(0xFFAAAAAA), maxLines = 1, overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(hm(c.optLong("t")), color = Color(0xFF888888), fontSize = 12.sp)
                        }
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = onNew,
            containerColor = ACCENT,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp)
        ) { Icon(Icons.Filled.Add, null, tint = Color.White) }
    }
}

@Composable
fun UsersScreen(onPick: (Pair<String, String>) -> Unit, onBack: () -> Unit) {
    var list by remember { mutableStateOf(listOf<JSONObject>()) }
    var msg by remember { mutableStateOf("در حال بارگذاری...") }
    LaunchedEffect(Unit) {
        val r = post("/users", JSONObject().put("token", token))
        if (r.optBoolean("ok")) {
            val a = r.getJSONArray("users")
            list = (0 until a.length()).map { a.getJSONObject(it) }
            msg = if (list.isEmpty()) "هنوز کاربر دیگه‌ای ثبت‌نام نکرده" else ""
        } else {
            msg = r.optString("error", "خطا")
        }
    }
    Column(Modifier.fillMaxSize()) {
        TopBar("کاربران", onBack)
        if (msg.isNotEmpty()) Text(msg, color = Color(0xFFBBBBBB), modifier = Modifier.padding(16.dp))
        LazyColumn(Modifier.fillMaxSize()) {
            items(list) { u ->
                Row(
                    Modifier.fillMaxWidth()
                        .clickable { onPick(u.getString("email") to u.getString("name")) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Avatar(u.getString("name"))
                    Spacer(Modifier.width(12.dp))
                    Text(u.getString("name"), color = Color.White, fontSize = 17.sp)
                }
            }
        }
    }
}

@Composable
fun ChatScreen(peer: Pair<String, String>, onBack: () -> Unit) {
    var msgs by remember { mutableStateOf(listOf<JSONObject>()) }
    var text by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    LaunchedEffect(peer.first) {
        var last = 0
        while (true) {
            val r = post("/messages", JSONObject().put("token", token).put("with", peer.first).put("after", last))
            if (r.optBoolean("ok")) {
                val a = r.getJSONArray("messages")
                if (a.length() > 0) {
                    val add = (0 until a.length()).map { a.getJSONObject(it) }
                    msgs = msgs + add
                    last = add.last().getInt("id")
                }
            }
            delay(1500)
        }
    }
    LaunchedEffect(msgs.size) {
        if (msgs.isNotEmpty()) listState.animateScrollToItem(msgs.size - 1)
    }
    Column(Modifier.fillMaxSize()) {
        TopBar(peer.second, onBack)
        LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 10.dp), state = listState) {
            items(msgs) { m ->
                val mine = m.optBoolean("mine")
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start
                ) {
                    Column(
                        Modifier.widthIn(max = 280.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (mine) ACCENT else Color(0x33FFFFFF))
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(m.getString("text"), color = Color.White, fontSize = 16.sp)
                        Text(hm(m.optLong("t")), color = Color(0xCCFFFFFF), fontSize = 10.sp, modifier = Modifier.align(Alignment.End))
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = text, onValueChange = { text = it },
                placeholder = { Text("پیام...", color = Color(0xFF888888)) },
                modifier = Modifier.weight(1f), colors = fc(),
                shape = RoundedCornerShape(24.dp)
            )
            Spacer(Modifier.width(6.dp))
            IconButton(
                onClick = {
                    val t = text.trim()
                    if (t.isNotEmpty()) {
                        text = ""
                        scope.launch {
                            post("/send", JSONObject().put("token", token).put("to", peer.first).put("text", t))
                        }
                    }
                },
                modifier = Modifier.size(48.dp).clip(CircleShape).background(ACCENT)
            ) { Icon(Icons.Filled.Send, null, tint = Color.White) }
        }
    }
}
