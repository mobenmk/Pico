package com.mobenmk.pickoapp

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.draw.scale
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Image

@Composable
fun LoginScreen(onDone: (JSONObject) -> Unit) {
    var step by remember { mutableStateOf(0) }
    var email by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(Modifier.padding(24.dp).glass(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(96.dp).clip(RoundedCornerShape(22.dp))) {
                Image(painterResource(R.drawable.ic_launcher_background), null, Modifier.fillMaxSize())
                Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.fillMaxSize().scale(1.22f))
            }
            Spacer(Modifier.height(12.dp))
            Text(APP_NAME, color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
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
                            if (r.optBoolean("ok")) {
                                step = 1
                                msg = "کد فرستاده شد"
                            } else {
                                msg = r.optString("error", "خطا")
                            }
                        } else {
                            val r = post("/auth/verify", JSONObject().put("email", e).put("code", code.trim()))
                            if (r.optBoolean("ok")) onDone(r) else msg = r.optString("error", "خطا")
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
fun ChatListScreen(
    name: String,
    av: String,
    onOpen: (Peer) -> Unit,
    onNew: () -> Unit,
    onProfile: () -> Unit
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
            TopBar(
                APP_NAME,
                subtitle = name,
                leading = {
                    Box(Modifier.clip(CircleShape).clickable { onProfile() }) { Avatar(name, av, 40) }
                }
            )
            if (err.isNotEmpty()) Text(err, color = Color(0xFFFF8A8A), modifier = Modifier.padding(12.dp))
            if (chats.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("هنوز چتی نداری، دکمه‌ی + رو بزن", color = Color(0xFFBBBBBB))
                }
            } else {
                LazyColumn(Modifier.fillMaxSize()) {
                    items(chats) { c ->
                        val p = Peer(c.getString("email"), c.getString("name"), c.optString("avatar"), c.optString("bio"))
                        Row(
                            Modifier.fillMaxWidth().clickable { onOpen(p) }.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Avatar(p.name, p.avatar, 54, c.optBoolean("online"))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(p.name, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    (if (c.optBoolean("mine")) "تو: " else "") + c.getString("text"),
                                    color = Color(0xFFAAAAAA), maxLines = 1, overflow = TextOverflow.Ellipsis
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(hm(c.optLong("t")), color = Color(0xFF888888), fontSize = 12.sp)
                                val un = c.optInt("unread")
                                if (un > 0) {
                                    Spacer(Modifier.height(4.dp))
                                    Box(
                                        Modifier.defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
                                            .clip(CircleShape)
                                            .background(ACCENT)
                                            .padding(horizontal = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(un.toString(), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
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
fun UsersScreen(onPick: (Peer) -> Unit, onBack: () -> Unit) {
    var list by remember { mutableStateOf(listOf<JSONObject>()) }
    var msg by remember { mutableStateOf("در حال بارگذاری...") }
    var q by remember { mutableStateOf("") }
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
        OutlinedTextField(
            value = q, onValueChange = { q = it },
            placeholder = { Text("جستجو...", color = Color(0xFF888888)) },
            singleLine = true, colors = fc(),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)
        )
        if (msg.isNotEmpty()) Text(msg, color = Color(0xFFBBBBBB), modifier = Modifier.padding(16.dp))
        LazyColumn(Modifier.fillMaxSize()) {
            items(list.filter { it.getString("name").contains(q.trim(), ignoreCase = true) }) { u ->
                val p = Peer(u.getString("email"), u.getString("name"), u.optString("avatar"), u.optString("bio"))
                Row(
                    Modifier.fillMaxWidth().clickable { onPick(p) }.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Avatar(p.name, p.avatar, 50, u.optBoolean("online"))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(p.name, color = Color.White, fontSize = 17.sp)
                        if (u.optBoolean("online")) Text("آنلاین", color = GREEN, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
// END
