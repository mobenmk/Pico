package com.mobenmk.pickoapp

import android.content.SharedPreferences
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier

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
    var av by remember { mutableStateOf(prefs.getString("av", "") ?: "") }
    var bio by remember { mutableStateOf(prefs.getString("bio", "") ?: "") }
    var peer by remember { mutableStateOf<Peer?>(null) }
    var screen by remember { mutableStateOf("list") }
    token = tk
    Box(Modifier.fillMaxSize().background(BG)) {
        if (tk.isEmpty()) {
            LoginScreen { r ->
                prefs.edit()
                    .putString("token", r.optString("token"))
                    .putString("name", r.optString("name"))
                    .putString("av", r.optString("avatar"))
                    .putString("bio", r.optString("bio"))
                    .apply()
                name = r.optString("name")
                av = r.optString("avatar")
                bio = r.optString("bio")
                tk = r.optString("token")
            }
        } else if (name.isEmpty() || screen == "profile") {
            val first = name.isEmpty()
            BackHandler(enabled = !first) { screen = "list" }
            ProfileScreen(
                first, name, av, bio,
                onSaved = { n, a, b ->
                    prefs.edit().putString("name", n).putString("av", a).putString("bio", b).apply()
                    name = n
                    av = a
                    bio = b
                    screen = "list"
                },
                onBack = { screen = "list" },
                onLogout = {
                    prefs.edit().clear().apply()
                    tk = ""
                    name = ""
                    av = ""
                    bio = ""
                    peer = null
                    screen = "list"
                }
            )
        } else if (peer != null) {
            val p = peer!!
            BackHandler { peer = null }
            ChatScreen(p) { peer = null }
        } else if (screen == "users") {
            BackHandler { screen = "list" }
            UsersScreen(
                onPick = {
                    peer = it
                    screen = "list"
                },
                onBack = { screen = "list" }
            )
        } else {
            ChatListScreen(
                name, av,
                onOpen = { peer = it },
                onNew = { screen = "users" },
                onProfile = { screen = "profile" }
            )
        }
    }
}
// END
