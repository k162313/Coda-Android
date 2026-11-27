package app.coda.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private val platforms = listOf("网易云音乐", "QQ 音乐", "酷狗音乐", "汽水音乐")

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { CodaApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CodaApp() {
    var selected by remember { mutableStateOf("发现") }
    var query by remember { mutableStateOf("") }
    MaterialTheme(colorScheme = darkColorScheme()) {
        Scaffold(
            topBar = { TopAppBar(title = { Text("Coda") }) },
            bottomBar = {
                NavigationBar {
                    listOf("发现", "搜索", "资料库", "我的").forEach {
                        NavigationBarItem(
                            selected = selected == it,
                            onClick = { selected = it },
                            icon = { Text(when(it) { "发现" -> "⌂"; "搜索" -> "⌕"; "资料库" -> "▤"; else -> "●" }) },
                            label = { Text(it) }
                        )
                    }
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(20.dp)) {
                Text("好的音乐，没有围墙", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(8.dp))
                Text("一个入口，探索多个音乐平台", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(24.dp))
                OutlinedTextField(
                    value = query, onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("搜索歌曲、歌手或专辑") },
                    singleLine = true
                )
                Spacer(Modifier.height(24.dp))
                Text("音乐平台", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(platforms) { platform ->
                        ElevatedCard(
                            onClick = { selected = platform },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(platform, modifier = Modifier.weight(1f))
                                Text("›")
                            }
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                Text("Android 原生移植工程 · 初始界面", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}