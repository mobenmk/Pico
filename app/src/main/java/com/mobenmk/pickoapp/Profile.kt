package com.mobenmk.pickoapp

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.json.JSONObject

@Composable
fun ProfileScreen(
    first: Boolean,
    name0: String,
    av0: String,
    bio0: String,
    onSaved: (String, String, String) -> Unit,
    onBack: () -> Unit,
    onLogout: () -> Unit
) {
    var name by remember { mutableStateOf(name0) }
    var bio by remember { mutableStateOf(bio0) }
    val p0 = parseAv(av0)
    var g by remember { mutableStateOf(p0?.first ?: 0) }
    var e by remember { mutableStateOf(p0?.second ?: 0) }
    var picked by remember { mutableStateOf(p0 != null) }
    var msg by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val avStr = if (picked) "$g:$e" else ""
    Column(Modifier.fillMaxSize()) {
        TopBar(if (first) "پروفایل تو" else "ویرایش پروفایل", if (first) null else onBack)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Avatar(name.ifEmpty { "?" }, avStr, 120)
            Spacer(Modifier.height(20.dp))
            Text("رنگ", color = Color(0xFFBBBBBB), modifier = Modifier.align(Alignment.Start))
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                GRADS.forEachIndexed { i, gr ->
                    Box(
                        Modifier.size(34.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(gr))
                            .then(if (g == i && picked) Modifier.border(3.dp, Color.White, CircleShape) else Modifier)
                            .clickable {
                                g = i
                                picked = true
                            }
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Text("شکل", color = Color(0xFFBBBBBB), modifier = Modifier.align(Alignment.Start))
            Spacer(Modifier.height(8.dp))
            EMOJI_CODES.indices.chunked(6).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    row.forEach { i ->
                        Box(
                            Modifier.size(46.dp)
                                .clip(CircleShape)
                                .background(if (e == i && picked) Color(0x44FFFFFF) else Color.Transparent)
                                .clickable {
                                    e = i
                                    picked = true
                                },
                            contentAlignment = Alignment.Center
                        ) { Text(emojiOf(i), fontSize = 26.sp) }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = name, onValueChange = { name = it.take(30) },
                label = { Text("اسم") }, singleLine = true, colors = fc(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = bio, onValueChange = { bio = it.take(120) },
                label = { Text("بیو") }, colors = fc(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
            Button(
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val n = name.trim()
                    if (n.isEmpty()) {
                        msg = "اسم رو بنویس"
                    } else {
                        busy = true
                        msg = ""
                        scope.launch {
                            val r = post(
                                "/me/update",
                                JSONObject().put("token", token).put("name", n).put("bio", bio.trim()).put("avatar", avStr)
                            )
                            if (r.optBoolean("ok")) onSaved(n, avStr, bio.trim()) else msg = r.optString("error", "خطا")
                            busy = false
                        }
                    }
                }
            ) { Text(if (busy) "..." else "ذخیره") }
            Spacer(Modifier.height(8.dp))
            Text(msg, color = Color(0xFFFF8A8A))
            if (!first) {
                Text(
                    "خروج از حساب",
                    color = Color(0xFFFF8A8A),
                    modifier = Modifier.clickable { onLogout() }.padding(16.dp)
                )
            }
            Spacer(Modifier.height(40.dp))
        }
    }
}
// END
