package app.coda.android

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.delay

private enum class AppTab(val title: String) {
    DISCOVER("发现"), SEARCH("搜索"), LIBRARY("资料库"), SETTINGS("设置")
}
private data class LocalTrack(val uri: Uri, val title: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { CodaApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CodaApp() {
    val context = LocalContext.current
    val player = remember { ExoPlayer.Builder(context).build() }
    var tracks by remember { mutableStateOf(listOf<LocalTrack>()) }
    var currentIndex by remember { mutableIntStateOf(-1) }
    var isPlaying by remember { mutableStateOf(false) }
    var duration by remember { mutableLongStateOf(0L) }
    var position by remember { mutableLongStateOf(0L) }
    var query by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf(AppTab.DISCOVER) }
    var repeatOne by remember { mutableStateOf(false) }
    var showNowPlaying by remember { mutableStateOf(false) }

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            val additions = uris.map { uri ->
                try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                catch (_: Exception) { }
                val title = context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val column = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (cursor.moveToFirst() && column >= 0) cursor.getString(column) else null
                } ?: uri.lastPathSegment?.substringAfterLast('/') ?: "未知音频"
                LocalTrack(uri, title)
            }
            val existingUris = tracks.map { it.uri }.toSet()
            val newTracks = additions.filter { it.uri !in existingUris }
            tracks = tracks + newTracks
            val newMediaItems = newTracks.map { track ->
                MediaItem.Builder().setUri(track.uri)
                    .setMediaMetadata(MediaMetadata.Builder().setTitle(track.title).build()).build()
            }
            if (player.mediaItemCount == 0 && newMediaItems.isNotEmpty()) {
                player.setMediaItems(newMediaItems)
                player.prepare()
                currentIndex = 0
            } else if (newMediaItems.isNotEmpty()) {
                player.addMediaItems(newMediaItems)
            }
        }
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) { isPlaying = playing }
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                currentIndex = player.currentMediaItemIndex
                duration = player.duration.coerceAtLeast(0L)
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                duration = player.duration.coerceAtLeast(0L)
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener); player.release() }
    }
    LaunchedEffect(player) {
        while (true) {
            position = player.currentPosition.coerceAtLeast(0L)
            duration = player.duration.coerceAtLeast(0L)
            delay(500)
        }
    }

    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Coda", style = MaterialTheme.typography.headlineSmall) },
                    actions = { TextButton(onClick = { audioPicker.launch(arrayOf("audio/*")) }) { Text("＋ 导入音乐") } }
                )
            },
            bottomBar = {
                Column {
                    if (currentIndex in tracks.indices) {
                        MiniPlayer(tracks[currentIndex].title, isPlaying,
                            { if (player.isPlaying) player.pause() else player.play() },
                            { showNowPlaying = true })
                    }
                    NavigationBar {
                        AppTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = selectedTab == tab,
                                onClick = { selectedTab = tab; showNowPlaying = false },
                                icon = { Text(when (tab) {
                                    AppTab.DISCOVER -> "⌂"; AppTab.SEARCH -> "⌕"
                                    AppTab.LIBRARY -> "▤"; AppTab.SETTINGS -> "⚙"
                                }) },
                                label = { Text(tab.title) }
                            )
                        }
                    }
                }
            }
        ) { padding ->
            if (showNowPlaying && currentIndex in tracks.indices) {
                NowPlayingScreen(
                    title = tracks[currentIndex].title, playing = isPlaying,
                    position = position, duration = duration, repeatOne = repeatOne,
                    onBack = { showNowPlaying = false },
                    onPlayPause = { if (player.isPlaying) player.pause() else player.play() },
                    onPrevious = { player.seekToPreviousMediaItem() },
                    onNext = { player.seekToNextMediaItem() },
                    onSeek = { player.seekTo(it) },
                    onRepeat = {
                        repeatOne = !repeatOne
                        player.repeatMode = if (repeatOne) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
                    }
                )
            } else when (selectedTab) {
                AppTab.DISCOVER -> DiscoverScreen(padding, tracks.size,
                    { audioPicker.launch(arrayOf("audio/*")) }, { selectedTab = AppTab.LIBRARY })
                AppTab.SEARCH -> SearchScreen(padding, query, { query = it }, tracks) { index ->
                    player.seekTo(index, 0L); player.play(); currentIndex = index
                }
                AppTab.LIBRARY -> LibraryScreen(padding, tracks, currentIndex,
                    { audioPicker.launch(arrayOf("audio/*")) }) { index ->
                    player.seekTo(index, 0L); player.play(); currentIndex = index
                }
                AppTab.SETTINGS -> SettingsScreen(padding)
            }
        }
    }
}

@Composable
private fun DiscoverScreen(padding: PaddingValues, trackCount: Int, onImport: () -> Unit, onOpenLibrary: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(padding).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("好的音乐，没有围墙", style = MaterialTheme.typography.headlineMedium)
        Text("你的音乐，集中管理。", color = MaterialTheme.colorScheme.onSurfaceVariant)
        ElevatedCard(onClick = onImport, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("导入本地音乐", style = MaterialTheme.typography.titleLarge)
                Text("从手机或云盘选择音频文件，立即建立个人曲库。")
                Text("选择音频  ›", color = MaterialTheme.colorScheme.primary)
            }
        }
        ElevatedCard(onClick = onOpenLibrary, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("我的音乐库", style = MaterialTheme.typography.titleLarge)
                Text("$trackCount 首已导入歌曲")
                Text("打开资料库  ›", color = MaterialTheme.colorScheme.primary)
            }
        }
        Text("音乐平台接入", style = MaterialTheme.typography.titleLarge)
        listOf("网易云音乐", "QQ 音乐", "酷狗音乐", "汽水音乐").forEach { name ->
            ListItem(headlineContent = { Text(name) },
                supportingContent = { Text("平台服务尚未接入") },
                trailingContent = { Text("即将支持", color = MaterialTheme.colorScheme.onSurfaceVariant) })
        }
    }
}

@Composable
private fun SearchScreen(padding: PaddingValues, query: String, onQueryChange: (String) -> Unit,
                         tracks: List<LocalTrack>, onPlay: (Int) -> Unit) {
    val filtered = tracks.mapIndexedNotNull { index, track ->
        if (query.isBlank() || track.title.contains(query, ignoreCase = true)) index to track else null
    }
    Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
        Text("搜索", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(query, onQueryChange, Modifier.fillMaxWidth(), singleLine = true,
            label = { Text("搜索本地歌曲") })
        Spacer(Modifier.height(12.dp))
        if (filtered.isEmpty()) {
            Text(if (tracks.isEmpty()) "先从手机导入音乐，即可搜索本地曲库。" else "没有找到匹配的歌曲。",
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else LazyColumn {
            itemsIndexed(filtered) { _, item ->
                ListItem(headlineContent = { Text(item.second.title, maxLines = 1) },
                    supportingContent = { Text("本地音乐") },
                    modifier = Modifier.clickable { onPlay(item.first) },
                    trailingContent = { Text("▶") })
            }
        }
    }
}

@Composable
private fun LibraryScreen(padding: PaddingValues, tracks: List<LocalTrack>, currentIndex: Int,
                          onImport: () -> Unit, onPlay: (Int) -> Unit) {
    Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("资料库", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            TextButton(onClick = onImport) { Text("＋ 添加") }
        }
        Text("${tracks.size} 首歌曲", color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (tracks.isEmpty()) {
            Spacer(Modifier.height(24.dp))
            Text("曲库还是空的。点击右上角“添加”，从设备中导入音频文件。")
        } else LazyColumn {
            itemsIndexed(tracks) { index, track ->
                ListItem(headlineContent = { Text(track.title, maxLines = 1) },
                    supportingContent = { Text(if (index == currentIndex) "正在播放" else "本地音乐") },
                    modifier = Modifier.clickable { onPlay(index) },
                    trailingContent = { Text(if (index == currentIndex) "♫" else "▶") })
            }
        }
    }
}

@Composable
private fun SettingsScreen(padding: PaddingValues) {
    Column(Modifier.fillMaxSize().padding(padding).padding(20.dp)) {
        Text("设置", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(16.dp))
        ListItem(headlineContent = { Text("外观") }, supportingContent = { Text("自动跟随系统深色 / 浅色模式") })
        HorizontalDivider()
        ListItem(headlineContent = { Text("音源管理") }, supportingContent = { Text("自定义在线音源配置功能正在开发") })
        HorizontalDivider()
        ListItem(headlineContent = { Text("关于 Coda") }, supportingContent = { Text("Android 移植版 · 0.1.1") })
        Spacer(Modifier.height(20.dp))
        Text("在线音乐平台登录、搜索和播放服务尚未接入。本版本可播放你有权访问的本地音频文件。",
            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun MiniPlayer(title: String, playing: Boolean, onPlayPause: () -> Unit, onOpen: () -> Unit) {
    Surface(tonalElevation = 3.dp) {
        Row(Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) { Text("♫") }
            }
            Spacer(Modifier.width(12.dp))
            Text(title, modifier = Modifier.weight(1f), maxLines = 1)
            TextButton(onClick = onPlayPause) { Text(if (playing) "暂停" else "播放") }
        }
    }
}

@Composable
private fun NowPlayingScreen(title: String, playing: Boolean, position: Long, duration: Long, repeatOne: Boolean,
                             onBack: () -> Unit, onPlayPause: () -> Unit, onPrevious: () -> Unit,
                             onNext: () -> Unit, onSeek: (Long) -> Unit, onRepeat: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center) {
        Row(Modifier.fillMaxWidth()) { TextButton(onClick = onBack) { Text("‹ 返回") } }
        Spacer(Modifier.weight(1f))
        Surface(Modifier.size(240.dp), shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.secondaryContainer) {
            Box(contentAlignment = Alignment.Center) { Text("♫", style = MaterialTheme.typography.displayLarge) }
        }
        Spacer(Modifier.height(32.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 2)
        Text("本地音乐", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(24.dp))
        Slider(value = if (duration > 0) position.coerceAtMost(duration).toFloat() else 0f,
            onValueChange = { onSeek(it.toLong()) }, valueRange = 0f..duration.coerceAtLeast(1L).toFloat())
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatTime(position)); Text(formatTime(duration))
        }
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onRepeat) { Text(if (repeatOne) "单曲循环" else "循环关") }
            TextButton(onClick = onPrevious) { Text("上一首") }
            FilledTonalButton(onClick = onPlayPause) { Text(if (playing) "暂停" else "播放") }
            TextButton(onClick = onNext) { Text("下一首") }
        }
        Spacer(Modifier.weight(1f))
    }
}

private fun formatTime(milliseconds: Long): String {
    val seconds = (milliseconds / 1000).coerceAtLeast(0)
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
