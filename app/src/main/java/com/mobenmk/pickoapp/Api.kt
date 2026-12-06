package com.mobenmk.pickoapp

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

const val APP_NAME = "Herat Gram"
const val LINK = "https://raw.githubusercontent.com/mobenmk/Picko-link/main/url2.txt"
var serverUrl = ""
var token = ""

data class Peer(val email: String, val name: String, val avatar: String, val bio: String)

fun pingOk(base: String): Boolean {
    return try {
        val c = URL(base + "/ping").openConnection() as HttpURLConnection
        c.connectTimeout = 6000
        c.readTimeout = 8000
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
            if (serverUrl.isNotEmpty()) {
                val c = URL(serverUrl + path).openConnection() as HttpURLConnection
                c.requestMethod = "POST"
                c.connectTimeout = 8000
                c.readTimeout = 25000
                c.setRequestProperty("Content-Type", "application/json")
                c.doOutput = true
                c.outputStream.use { it.write(body.toString().toByteArray()) }
                val st = if (c.responseCode < 400) c.inputStream else c.errorStream
                return@withContext JSONObject(st.bufferedReader().readText())
            }
        } catch (e: Exception) {
            serverUrl = ""
        }
    }
    JSONObject().put("ok", false).put("error", "اتصال به سرور برقرار نشد")
}

val BG = Brush.verticalGradient(listOf(Color(0xFF000000), Color(0xFF1A1030)))
val GLASS = Color(0x22FFFFFF)
val ACCENT = Color(0xFF8E6BFF)
val GREEN = Color(0xFF3DDC84)

val GRADS = listOf(
    listOf(Color(0xFF8E6BFF), Color(0xFF4B2BD1)),
    listOf(Color(0xFFFF6B9A), Color(0xFFD1245C)),
    listOf(Color(0xFF4FACFE), Color(0xFF0066CC)),
    listOf(Color(0xFF43E97B), Color(0xFF0A9D58)),
    listOf(Color(0xFFFFB347), Color(0xFFE0620D)),
    listOf(Color(0xFF00F2FE), Color(0xFF0077B6)),
    listOf(Color(0xFFFF5E62), Color(0xFF9B0F1E)),
    listOf(Color(0xFFB993FF), Color(0xFFFF7EB3))
)

val EMOJI_CODES = listOf(
    0x1F98A, 0x1F43C, 0x1F981, 0x1F42F, 0x1F438, 0x1F435,
    0x1F984, 0x1F43A, 0x1F985, 0x1F989, 0x1F409, 0x1F420,
    0x1F680, 0x2B50, 0x1F525, 0x1F48E, 0x1F451, 0x1F3AE,
    0x1F3B5, 0x1F319, 0x26A1, 0x1F340, 0x1F338, 0x1F608
)

fun emojiOf(i: Int): String {
    return String(Character.toChars(EMOJI_CODES[i.coerceIn(0, EMOJI_CODES.size - 1)]))
}

fun parseAv(av: String): Pair<Int, Int>? {
    val p = av.split(":")
    if (p.size != 2) return null
    val g = p[0].toIntOrNull() ?: return null
    val e = p[1].toIntOrNull() ?: return null
    return Pair(g.coerceIn(0, GRADS.size - 1), e.coerceIn(0, EMOJI_CODES.size - 1))
}

fun hm(t: Long): String = SimpleDateFormat("HH:mm", Locale.US).format(Date(t * 1000))

fun Modifier.glass(): Modifier = this
    .clip(RoundedCornerShape(28.dp))
    .background(GLASS)
    .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(28.dp))
    .padding(24.dp)

@Composable
fun fc() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White
)

@Composable
fun Avatar(name: String, av: String, size: Int = 52, online: Boolean = false) {
    val parsed = parseAv(av)
    val g = parsed?.first ?: ((name.hashCode() and 0x7fffffff) % GRADS.size)
    val label = if (parsed != null) emojiOf(parsed.second) else name.take(1).uppercase()
    Box(Modifier.size(size.dp)) {
        Box(
            Modifier.fillMaxSize()
                .clip(CircleShape)
                .background(Brush.linearGradient(GRADS[g]))
                .border(1.dp, Color(0x66FFFFFF), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0f to Color(0x55FFFFFF),
                        0.5f to Color(0x00FFFFFF),
                        1f to Color(0x33000000)
                    )
                )
            )
            Text(label, color = Color.White, fontSize = (size * 0.46f).sp, fontWeight = FontWeight.Bold)
        }
        if (online) {
            Box(
                Modifier.size((size / 4).dp)
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(GREEN)
                    .border(2.dp, Color(0xFF1A1030), CircleShape)
            )
        }
    }
}

@Composable
fun TopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    subtitle: String = "",
    leading: @Composable () -> Unit = {},
    onTitleClick: (() -> Unit)? = null,
    right: @Composable () -> Unit = {}
) {
    Row(
        Modifier.fillMaxWidth().background(GLASS).padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, null, tint = Color.White) }
        } else {
            Spacer(Modifier.width(8.dp))
        }
        leading()
        Spacer(Modifier.width(8.dp))
        val titleMod = if (onTitleClick != null) {
            Modifier.weight(1f).clickable { onTitleClick() }
        } else {
            Modifier.weight(1f)
        }
        Column(titleMod) {
            Text(title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            if (subtitle.isNotEmpty()) Text(subtitle, color = Color(0xFFBBBBBB), fontSize = 12.sp)
        }
        right()
    }
}
// END
