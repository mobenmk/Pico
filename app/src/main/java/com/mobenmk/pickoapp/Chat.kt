package com.mobenmk.pickoapp

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject

@Composable
fun ChatScreen(peer: Peer, onBack: () -> Unit) {
    var msgs by remember { mutableStateOf(listOf<JSONObject>()) }
    var text by remember { mutableStateOf("") }
    var readUpto by remember { mutableStateOf(0) }
    var status by remember { mutableStateOf("") }
    var online by remember { mutableStateOf(false) }
    var showInfo by remember { mutableStateOf(false) }
    var lastTyping by remember { mutableStateOf(0L) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    LaunchedEffect(peer.email) {
        var last = 0
        while (true) {
            val r = post("/messages", JSONObject().put("token", token).put("with", peer.email).put("after", last))
            if (r.optBoolean("ok")) {
                readUpto = r.optInt("read_upto")
                online = r.optBoolean("online")
                val seen = r.optLong("seen")
                status = if (r.optBoolean("typing")) {
                    "در حال نوشتن..."
                } else if (online) {
                    "آنلاین"
                } else if (seen > 0) {
                    "آخرین بازدید " + hm(seen)
                } else {
                    ""
                }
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
        TopBar(
            peer.name,
            onBack,
            subtitle = status,
            leading = { Avatar(peer.name, peer.avatar, 40, online) },
            onTitleClick = { showInfo = true }
        )
        LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 10.dp), state = listState) {
            items(msgs) { m ->
                val mine = m.optBoolean("mine")
                val isRead = m.getInt("id") <= readUpto
                val bubble = if (mine) {
                    Modifier.background(Brush.linearGradient(listOf(Color(0xFF8E6BFF), Color(0xFF6A4BE0))))
                } else {
                    Modifier.background(Color(0x33FFFFFF))
                }
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start
                ) {
                    Column(
                        Modifier.widthIn(max = 280.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .then(bubble)
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(m.getString("text"), color = Color.White, fontSize = 16.sp)
                        Row(Modifier.align(Alignment.End)) {
                            Text(hm(m.optLong("t")), color = Color(0xCCFFFFFF), fontSize = 10.sp)
                            if (mine) {
                                Text(
                                    if (isRead) "  \u2713\u2713" else "  \u2713",
                                    color = if (isRead) Color(0xFF7DF9FF) else Color(0xCCFFFFFF),
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = text,
                onValueChange = {
                    text = it
                    val now = System.currentTimeMillis()
                    if (it.isNotBlank() && now - lastTyping > 2500) {
                        lastTyping = now
                        scope.launch { post("/typing", JSONObject().put("token", token).put("to", peer.email)) }
                    }
                },
                placeholder = { Text("پیام...", color = Color(0xFF888888)) },
                modifier = Modifier.weight(1f),
                colors = fc(),
                shape = RoundedCornerShape(24.dp)
            )
            Spacer(Modifier.width(6.dp))
            IconButton(
                onClick = {
                    val t = text.trim()
                    if (t.isNotEmpty()) {
                        text = ""
                        scope.launch {
                            post("/send", JSONObject().put("token", token).put("to", peer.email).put("text", t))
                        }
                    }
                },
                modifier = Modifier.size(48.dp).clip(CircleShape).background(ACCENT)
            ) { Icon(Icons.Filled.Send, null, tint = Color.White) }
        }
    }
    if (showInfo) {
        AlertDialog(
            onDismissRequest = { showInfo = false },
            confirmButton = { TextButton(onClick = { showInfo = false }) { Text("باشه") } },
            title = { Text(peer.name) },
            text = {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Avatar(peer.name, peer.avatar, 96, online)
                    Spacer(Modifier.height(12.dp))
                    Text(if (peer.bio.isEmpty()) "بیو ندارد" else peer.bio)
                }
            }
        )
    }
}
// END
