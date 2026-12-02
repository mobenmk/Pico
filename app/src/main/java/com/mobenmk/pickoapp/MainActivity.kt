package com.mobenmk.pickoapp

import android.content.SharedPreferences
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

const val LINK = "https://raw.githubusercontent.com/mobenmk/Picko-link/main/url2.txt"
var serverUrl = ""

fun findServer(): String {
    return try {
        val c = URL(LINK + "?t=" + System.currentTimeMillis()).openConnection() as HttpURLConnection
        c.connectTimeout = 6000
        c.readTimeout = 6000
        val u = c.inputStream.bufferedReader().readText().trim()
        if (u.startsWith("https://")) u else "http://127.0.0.1:5001"
    } catch (e: Exception) {
        "http://127.0.0.1:5001"
    }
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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("picko", MODE_PRIVATE)
        setContent { App(prefs) }
    }
}

@Composable
fun App(prefs: SharedPreferences) {
    var user by remember { mutableStateOf(prefs.getString("email", null)) }
    val bg = Brush.verticalGradient(listOf(Color(0xFF000000), Color(0xFF1A1030)))
    if (user == null) {
        LoginScreen { e ->
            prefs.edit().putString("email", e).apply()
            user = e
        }
    } else {
        Box(Modifier.fillMaxSize().background(bg), contentAlignment = Alignment.Center) {
            Text("خوش اومدی\n$user", color = Color.White, fontSize = 22.sp)
        }
    }
}

@Composable
fun LoginScreen(onDone: (String) -> Unit) {
    var step by remember { mutableStateOf(0) }
    var email by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White
    )
    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF000000), Color(0xFF1A1030)))
        ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier.padding(24.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0x22FFFFFF))
                .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(28.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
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
                    colors = fieldColors
                )
            } else {
                OutlinedTextField(
                    value = code, onValueChange = { code = it.take(6) },
                    label = { Text("Code") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = fieldColors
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
                            if (r.optBoolean("ok")) onDone(e)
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
