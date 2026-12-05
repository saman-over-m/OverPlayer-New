package com.overplayer.app

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.Context
import android.app.Activity
import android.provider.MediaStore
import android.content.ContentValues
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.content.pm.PackageManager
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.IntentSenderRequest
import androidx.compose.foundation.*
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import androidx.lifecycle.lifecycleScope
import com.google.common.util.concurrent.ListenableFuture
import coil.compose.AsyncImage

private data class ThemePack(
    val name: String, val bg: Color, val surface: Color, val card: Color,
    val accent: Color, val second: Color, val text: Color = Color(0xFFF4F5FC),
    val muted: Color = Color(0xFFA6ADC2)
)
private val themes = listOf(
    ThemePack("Aurora", Color(0xFF090B18), Color(0xFF11172A), Color(0xFF19243A), Color(0xFF9B6BFF), Color(0xFF22D3EE)),
    ThemePack("Ocean", Color(0xFF07131B), Color(0xFF102630), Color(0xFF183744), Color(0xFF21C7C9), Color(0xFF3287D8)),
    ThemePack("Sunset", Color(0xFF190D12), Color(0xFF2A171D), Color(0xFF39202A), Color(0xFFFF8066), Color(0xFFFFB45F)),
    ThemePack("Rose", Color(0xFF180D19), Color(0xFF29172B), Color(0xFF3A2140), Color(0xFFEC69B7), Color(0xFF9C69E8)),
    ThemePack("Emerald", Color(0xFF091710), Color(0xFF14271D), Color(0xFF1D3829), Color(0xFF36C98B), Color(0xFFA5D65A)),
    ThemePack("Midnight", Color(0xFF090D1C), Color(0xFF151C32), Color(0xFF202B48), Color(0xFF718BFF), Color(0xFF9C7BFF)),
    ThemePack("Amber", Color(0xFF191208), Color(0xFF2B2112), Color(0xFF3A2D19), Color(0xFFE5A33D), Color(0xFFF0CF68)),
    ThemePack("Arctic", Color(0xFF09151D), Color(0xFF142630), Color(0xFF1E3542), Color(0xFF62B8F4), Color(0xFF9CE6F2)),
    ThemePack("Cyberpunk", Color(0xFF100918), Color(0xFF21142B), Color(0xFF321D40), Color(0xFFFF4FD8), Color(0xFF39E7FF)),
    ThemePack("Crimson", Color(0xFF180B11), Color(0xFF2A141D), Color(0xFF3A1B28), Color(0xFFFF657A), Color(0xFFFFAD75)),
    ThemePack("Ultraviolet", Color(0xFF100B1D), Color(0xFF201632), Color(0xFF30214A), Color(0xFFBD8CFF), Color(0xFF6E7BFF)),
    ThemePack("Graphite", Color(0xFF10151C), Color(0xFF1D2631), Color(0xFF2A3644), Color(0xFFB9C7D8), Color(0xFF718BA5)),
    ThemePack("Sapphire", Color(0xFF081326), Color(0xFF12233D), Color(0xFF1B3151), Color(0xFF5DA9FF), Color(0xFF45E0E8)),
    ThemePack("Toxic", Color(0xFF0D170D), Color(0xFF1B2918), Color(0xFF293B22), Color(0xFFB7F34A), Color(0xFF28D6A0)),
    ThemePack("Plasma", Color(0xFF170D20), Color(0xFF291633), Color(0xFF3A2148), Color(0xFFFF75A8), Color(0xFFA77BFF)),
    ThemePack("Copper", Color(0xFF21150F), Color(0xFF302017), Color(0xFF432C20), Color(0xFFF0A36B), Color(0xFFD76D54))
)

class MainActivity : ComponentActivity() {
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController by mutableStateOf<MediaController?>(null)
    private var tracks by mutableStateOf<List<AudioTrack>>(emptyList())
    private var libraryLoadJob: Job? = null
    @Volatile private var hasLoadedLibrary = false
    private var audioPermission by mutableStateOf(false)
    private var micPermission by mutableStateOf(false)
    private var outputName by mutableStateOf("Phone speaker")
    private var bluetoothOutput by mutableStateOf(false)
    private var recognitionHistory by mutableStateOf<List<RecognitionRecord>>(emptyList())
    private var recognitionStatus by mutableStateOf("Tap the microphone to identify music playing nearby")
    private var recognitionShareVersion by mutableIntStateOf(0)
    private var externalRecognitionPending = false
    private var pendingDeleteTrackId: Long? = null
    private var pendingEditTrack: AudioTrack? = null
    private var pendingEditValues: Triple<String, String, String>? = null
    private var mediaObserverJob: Job? = null
    private val mediaObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            super.onChange(selfChange)
            mediaObserverJob?.cancel()
            mediaObserverJob = lifecycleScope.launch {
                delay(500)
                if (audioPermission) loadTracks(forceRefresh = true)
            }
        }
    }

    // Android displays its own confirmation sheet. The media item is not deleted
    // unless the user explicitly confirms it in that system UI.
    private val deleteMediaLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val deletedId = pendingDeleteTrackId
        pendingDeleteTrackId = null
        if (result.resultCode == Activity.RESULT_OK && deletedId != null) {
            mediaController?.let { player ->
                for (index in player.mediaItemCount - 1 downTo 0) {
                    if (player.getMediaItemAt(index).mediaId == deletedId.toString()) {
                        player.removeMediaItem(index)
                    }
                }
            }
            loadTracks(forceRefresh = true)
        }
    }
    private val editMediaLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val track = pendingEditTrack
        val values = pendingEditValues
        pendingEditTrack = null
        pendingEditValues = null
        if (result.resultCode == Activity.RESULT_OK && track != null && values != null) {
            val update = ContentValues().apply {
                put(MediaStore.Audio.Media.TITLE, values.first)
                put(MediaStore.Audio.Media.ARTIST, values.second)
                put(MediaStore.Audio.Media.ALBUM, values.third)
            }
            runCatching { contentResolver.update(track.uri, update, null, null) }
                .onSuccess { changed ->
                    if (changed > 0) loadTracks(forceRefresh = true)
                    else android.widget.Toast.makeText(this, "This file provider did not accept metadata changes", android.widget.Toast.LENGTH_LONG).show()
                }
                .onFailure {
                    android.widget.Toast.makeText(this, "Could not update this audio file", android.widget.Toast.LENGTH_LONG).show()
                }
        }
    }
    private lateinit var audioManager: AudioManager

    private val audioPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        audioPermission = granted
        if (granted) loadTracks()
    }
    private val micPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        micPermission = granted
        if (granted) launchRecognitionProvider()
        else recognitionStatus = "Microphone permission was denied. Allow it in Android Settings to identify nearby music."
    }
    private val routeCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) = refreshOutput()
        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) = refreshOutput()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val permission = Manifest.permission.READ_MEDIA_AUDIO
        audioPermission = ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
        if (audioPermission) loadTracks() else audioPermissionLauncher.launch(permission)
        micPermission = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        recognitionHistory = PlayerDataStore(this).recognitionHistory()
        consumeRecognitionShare(intent)
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        refreshOutput()
        audioManager.registerAudioDeviceCallback(routeCallback, null)
        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        controllerFuture = MediaController.Builder(this, token).buildAsync()
        controllerFuture?.addListener({ runCatching { mediaController = controllerFuture?.get() } }, ContextCompat.getMainExecutor(this))
        setContent {
            OverPlayerRoot(
                tracks = tracks, controller = mediaController, audioPermission = audioPermission,
                requestAudio = { audioPermissionLauncher.launch(permission) },
                micPermission = micPermission,
                requestMic = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                launchRecognition = { launchRecognitionProvider() },
                recognitionStatus = recognitionStatus, recognitionHistory = recognitionHistory,
                recognitionShareVersion = recognitionShareVersion,
                clearRecognitionHistory = { PlayerDataStore(this).clearRecognitionHistory(); recognitionHistory = emptyList() },
                outputName = outputName, bluetoothOutput = bluetoothOutput,
                refreshTracks = { loadTracks(forceRefresh = true) },
                requestDeleteTrack = { requestDeleteTrack(it) },
                requestEditMetadata = { track, title, artist, album -> requestEditMetadata(track, title, artist, album) }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeRecognitionShare(intent)
    }

    private fun consumeRecognitionShare(source: Intent?) {
        if (source?.action != Intent.ACTION_SEND || source.type != "text/plain") return
        val shared = source.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val subject = source.getStringExtra(Intent.EXTRA_SUBJECT)
        if (shared.isNotBlank()) {
            externalRecognitionPending = false
            PlayerDataStore(this).addRecognition(shared, subject)
            recognitionHistory = PlayerDataStore(this).recognitionHistory()
            recognitionShareVersion += 1
            recognitionStatus = "Recognition result saved to OverPlayer history."
            source.action = null
        }
    }

    private fun launchRecognitionProvider() {
        val pm = packageManager
        val candidates = listOf(
            "com.shazam.android" to "Shazam",
            "com.google.android.googlequicksearchbox" to "Google"
        )
        var lastError: Exception? = null
        for ((packageName, label) in candidates) {
            val target = pm.getLaunchIntentForPackage(packageName) ?: continue
            try {
                externalRecognitionPending = true
                recognitionStatus = if (label == "Shazam") "Shazam opened. Let it identify the nearby song, then Share the result to OverPlayer." else "Google opened. Tap its microphone, choose Search a song, then Share the result to OverPlayer if available."
                startActivity(target)
                return
            } catch (e: Exception) {
                lastError = e
                externalRecognitionPending = false
            }
        }
        recognitionStatus = if (lastError != null) "Could not launch the installed recognition app. Try opening it manually." else
            "No supported recognition app found. Install Shazam or Google to identify nearby music."
    }

    private fun requestDeleteTrack(track: AudioTrack) {
        // Requires no broad storage-write permission on Android 13+.
        // createDeleteRequest delegates the final decision to Android's consent UI.
        runCatching {
            val request = MediaStore.createDeleteRequest(contentResolver, listOf(track.uri))
            pendingDeleteTrackId = track.id
            deleteMediaLauncher.launch(IntentSenderRequest.Builder(request.intentSender).build())
        }.onFailure {
            pendingDeleteTrackId = null
            android.widget.Toast.makeText(
                this,
                "Could not request permission to delete this song",
                android.widget.Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun requestEditMetadata(track: AudioTrack, title: String, artist: String, album: String) {
        runCatching {
            val request = MediaStore.createWriteRequest(contentResolver, listOf(track.uri))
            pendingEditTrack = track
            pendingEditValues = Triple(title.trim(), artist.trim(), album.trim())
            editMediaLauncher.launch(IntentSenderRequest.Builder(request.intentSender).build())
        }.onFailure {
            pendingEditTrack = null
            pendingEditValues = null
            android.widget.Toast.makeText(this, "Could not request permission to edit this song", android.widget.Toast.LENGTH_LONG).show()
        }
    }

    private fun loadTracks(forceRefresh: Boolean = false) {
        if (!audioPermission) return
        // Do not rescan the entire MediaStore on every onResume or while a scan is active.
        if (!forceRefresh && (hasLoadedLibrary || libraryLoadJob?.isActive == true)) return
        if (forceRefresh) libraryLoadJob?.cancel()
        libraryLoadJob = lifecycleScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                runCatching { AudioLibrary.load(this@MainActivity) }.getOrDefault(emptyList())
            }
            tracks = loaded
            hasLoadedLibrary = true
        }
    }
    private fun refreshOutput() {
        val devices = runCatching { audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS) }.getOrDefault(emptyArray())
        val bluetoothTypes = buildSet {
            add(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP)
            add(AudioDeviceInfo.TYPE_BLUETOOTH_SCO)
            if (Build.VERSION.SDK_INT >= 31) {
                add(AudioDeviceInfo.TYPE_BLE_HEADSET)
                add(AudioDeviceInfo.TYPE_BLE_SPEAKER)
            }
        }
        val bt = devices.firstOrNull { it.type in bluetoothTypes }
        bluetoothOutput = bt != null
        outputName = if (bt == null) "Phone speaker" else runCatching { bt.productName.toString().takeIf { it.isNotBlank() } }.getOrNull() ?: "Bluetooth audio"
    }
    override fun onStart() {
        super.onStart()
        runCatching { contentResolver.registerContentObserver(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, true, mediaObserver) }
    }
    override fun onStop() {
        runCatching { contentResolver.unregisterContentObserver(mediaObserver) }
        mediaObserverJob?.cancel()
        super.onStop()
    }
    override fun onResume() {
        super.onResume()
        audioPermission = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_AUDIO) == PackageManager.PERMISSION_GRANTED
        micPermission = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (::audioManager.isInitialized) refreshOutput()
        if (audioPermission && !hasLoadedLibrary && libraryLoadJob?.isActive != true) loadTracks()
        if (externalRecognitionPending) {
            externalRecognitionPending = false
            recognitionStatus = "Back in OverPlayer. If the song was identified, share its result to OverPlayer to add it to Recognition History."
        }
    }
    override fun onDestroy() {
        libraryLoadJob?.cancel()
        if (::audioManager.isInitialized) audioManager.unregisterAudioDeviceCallback(routeCallback)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        super.onDestroy()
    }
}

private enum class Screen { LIBRARY, FOLDER_CONTENTS, NOW_PLAYING, LYRICS, QUEUE, EQUALIZER, RECOGNITION, HISTORY, SEARCH, THEMES, FOLDERS, PLAYLISTS }

@Composable
private fun OverPlayerRoot(
    tracks: List<AudioTrack>, controller: MediaController?, audioPermission: Boolean,
    requestAudio: () -> Unit, micPermission: Boolean, requestMic: () -> Unit,
    launchRecognition: () -> Unit, recognitionStatus: String, recognitionHistory: List<RecognitionRecord>,
    recognitionShareVersion: Int, clearRecognitionHistory: () -> Unit,
    outputName: String, bluetoothOutput: Boolean, refreshTracks: () -> Unit, requestDeleteTrack: (AudioTrack) -> Unit,
    requestEditMetadata: (AudioTrack, String, String, String) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("overplayer_preferences", Context.MODE_PRIVATE) }
    var paletteName by remember { mutableStateOf(prefs.getString("theme", "Aurora") ?: "Aurora") }
    val targetPalette = themes.firstOrNull { it.name == paletteName } ?: themes.first()
    val palette = targetPalette.copy(
        bg = animateColorAsState(targetPalette.bg, tween(420, easing = FastOutSlowInEasing), label = "theme_bg").value,
        surface = animateColorAsState(targetPalette.surface, tween(420, easing = FastOutSlowInEasing), label = "theme_surface").value,
        card = animateColorAsState(targetPalette.card, tween(420, easing = FastOutSlowInEasing), label = "theme_card").value,
        accent = animateColorAsState(targetPalette.accent, tween(420, easing = FastOutSlowInEasing), label = "theme_accent").value,
        second = animateColorAsState(targetPalette.second, tween(420, easing = FastOutSlowInEasing), label = "theme_second").value,
        text = animateColorAsState(targetPalette.text, tween(420, easing = FastOutSlowInEasing), label = "theme_text").value,
        muted = animateColorAsState(targetPalette.muted, tween(420, easing = FastOutSlowInEasing), label = "theme_muted").value
    )
    var screen by remember { mutableStateOf(Screen.LIBRARY) }
    var drawer by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var libraryTab by remember { mutableStateOf("Songs") }
    var selectedFolder by remember { mutableStateOf("") }
    var librarySort by remember { mutableStateOf(prefs.getString("library_sort", "Title A-Z") ?: "Title A-Z") }
    var currentIndex by remember { mutableIntStateOf(0) }
    var hasSelectedTrack by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var favorites by remember { mutableStateOf(PlayerDataStore(context).favorites()) }
    val playerData = remember { PlayerDataStore(context) }
    var playCounts by remember { mutableStateOf(playerData.playCounts()) }
    var recentIds by remember { mutableStateOf(playerData.recentTrackIds()) }
    val latestTracks = rememberUpdatedState(tracks)
    // Survives Library refreshes/recomposition; initialized from durable state on controller reconnect.
    val playbackStartGuard = remember { PlaybackStartGuard(playerData.lastCountedTrackId()) }
    var nowPlayingLayout by remember { mutableIntStateOf(prefs.getInt("now_playing_layout", 0).coerceIn(0, 2)) }
    var shuffleEnabled by remember { mutableStateOf(controller?.shuffleModeEnabled ?: false) }
    var repeatMode by remember { mutableIntStateOf(controller?.repeatMode ?: Player.REPEAT_MODE_OFF) }
    var queue by remember { mutableStateOf(tracks) }
    var recognitionStarted by remember { mutableStateOf(false) }
    var recognitionMessage by remember { mutableStateOf("Tap the microphone to identify music playing nearby") }
    var eqOn by remember { mutableStateOf(prefs.getBoolean("eq_enabled", false)) }
    var advancedEq by remember { mutableStateOf(prefs.getBoolean("eq_advanced", false)) }
    var bass by remember { mutableFloatStateOf(prefs.getFloat("eq_bass", 50f)) }
    var volume by remember { mutableFloatStateOf(prefs.getFloat("eq_volume", 100f)) }
    var eqValues by remember { mutableStateOf(prefs.getString("eq_curve", null)?.split(",")?.mapNotNull { it.toFloatOrNull() }?.takeIf { it.size == 31 } ?: List(31) { 0f }) }
    var searchQuery by remember { mutableStateOf("") }
    LaunchedEffect(recognitionShareVersion) {
        if (recognitionShareVersion > 0) screen = Screen.HISTORY
    }
    LaunchedEffect(controller) {
        // Re-attach persisted DSP settings when the playback service/controller reconnects.
        PlaybackService.setEffectsEnabled(eqOn)
        if (eqOn) PlaybackService.applyCustomBands(eqValues, bass.toInt())
        PlaybackService.setVolumeBoost(volume.toInt())
    }

    // Build the ID index once per library update. A linear firstOrNull() here ran
    // on every root recomposition (including the 500 ms playback-position tick).
    val trackById = remember(tracks) { tracks.associateBy { it.id } }
    val activeTrack = controller?.currentMediaItem?.mediaId?.toLongOrNull()?.let(trackById::get)
        ?: if (hasSelectedTrack) tracks.getOrNull(currentIndex) else null
    val trackTitle = controller?.mediaMetadata?.title?.toString()?.takeIf { it.isNotBlank() } ?: activeTrack?.title ?: "Nothing playing"
    val trackArtist = controller?.mediaMetadata?.artist?.toString()?.takeIf { it.isNotBlank() } ?: activeTrack?.artist ?: "Choose a song from Library"
    val playingNow = controller?.isPlaying ?: isPlaying
    LaunchedEffect(controller) {
        while (true) {
            controller?.let {
                position = it.currentPosition.coerceAtLeast(0L)
                duration = it.duration.takeIf { d -> d > 0 } ?: activeTrack?.duration ?: 0L
                isPlaying = it.isPlaying
            }
            delay(500)
        }
    }
    DisposableEffect(controller) {
        fun recordIfActuallyPlaying() {
            val c = controller ?: return
            if (!c.isPlaying) return
            val mediaId = c.currentMediaItem?.mediaId ?: return
            val id = mediaId.toLongOrNull() ?: return
            if (!playbackStartGuard.shouldRecordStart(mediaId, c.isPlaying)) return
            val stats = playerData.recordPlaybackStart(id, mediaId)
            playCounts = stats.counts
            recentIds = stats.recentIds
        }
        val listener = object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val mediaId = mediaItem?.mediaId ?: return
                // A real media-item transition is a new listening turn, including repeat-one.
                playbackStartGuard.onMediaItemTransition()
                playerData.setLastCountedTrackId(null)
                val id = mediaId.toLongOrNull() ?: return
                hasSelectedTrack = true
                currentIndex = latestTracks.value.indexOfFirst { it.id == id }.coerceAtLeast(0)
                val restoredQueue = controller?.let { c ->
                    (0 until c.mediaItemCount).mapNotNull { index ->
                        val queueId = c.getMediaItemAt(index).mediaId
                        latestTracks.value.firstOrNull { it.id.toString() == queueId }
                    }
                }.orEmpty()
                if (restoredQueue.isNotEmpty()) queue = restoredQueue
                recordIfActuallyPlaying()
            }
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) recordIfActuallyPlaying()
            }
            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                shuffleEnabled = shuffleModeEnabled
            }
            override fun onRepeatModeChanged(repeatModeValue: Int) {
                repeatMode = repeatModeValue
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                // A completed item may be deliberately replayed from its beginning later.
                if (playbackState == Player.STATE_ENDED) {
                    playbackStartGuard.onPlaybackEnded()
                    playerData.setLastCountedTrackId(null)
                }
            }
        }
        controller?.addListener(listener)
        shuffleEnabled = controller?.shuffleModeEnabled ?: false
        repeatMode = controller?.repeatMode ?: Player.REPEAT_MODE_OFF
        recordIfActuallyPlaying()
        onDispose { controller?.removeListener(listener) }
    }
    LaunchedEffect(tracks, controller) {
        val restoredQueue = controller?.let { c ->
            (0 until c.mediaItemCount).mapNotNull { index ->
                val id = c.getMediaItemAt(index).mediaId
                tracks.firstOrNull { it.id.toString() == id }
            }
        }.orEmpty()
        queue = restoredQueue.ifEmpty { tracks }
        if (controller?.currentMediaItem != null) {
            hasSelectedTrack = true
            val activeId = controller.currentMediaItem?.mediaId
            currentIndex = tracks.indexOfFirst { it.id.toString() == activeId }.coerceAtLeast(0)
        }
    }

    fun toggleFavorite(id: Long) {
        val next = if (favorites.contains(id)) favorites - id else favorites + id
        favorites = next
        playerData.setFavorite(id, next.contains(id))
    }

    fun playTrack(index: Int, source: List<AudioTrack> = tracks) {
        if (source.isEmpty()) return
        val safeIndex = index.coerceIn(0, source.lastIndex)
        val chosen = source[safeIndex]
        currentIndex = tracks.indexOf(chosen).coerceAtLeast(0)
        hasSelectedTrack = true
        queue = source
        val c = controller
        if (c != null) {
            val mediaItems = source.map { t ->
                MediaItem.Builder().setMediaId(t.id.toString()).setUri(t.uri)
                    .setMediaMetadata(MediaMetadata.Builder().setTitle(t.title).setArtist(t.artist)
                        .setAlbumTitle(t.album).setArtworkUri(t.albumArtUri).build()).build()
            }
            c.setMediaItems(mediaItems, safeIndex, 0L)
            c.prepare()
            c.play()
        }
        screen = Screen.NOW_PLAYING
    }

    fun navigate(target: Screen) { screen = target; drawer = false }

    BackHandler(enabled = drawer) { drawer = false }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(palette.bg, palette.surface, palette.bg)))) {
        Column(Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = screen,
                transitionSpec = {
                    (fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 12 }) togetherWith
                        (fadeOut(tween(160)) + slideOutHorizontally(tween(200)) { -it / 16 })
                },
                label = "overplayer_screen_transition"
            ) { targetScreen ->
            when (targetScreen) {
                Screen.LIBRARY -> LibraryScreen(tracks, libraryTab, { libraryTab = it }, query, { query = it }, palette,
                    favorites, playCounts, recentIds, librarySort, { mode -> librarySort = mode; prefs.edit().putString("library_sort", mode).apply() },
                    { id -> toggleFavorite(id) }, { index, source -> playTrack(index, source) }, { navigate(Screen.SEARCH) },
                    { folder -> selectedFolder = folder; navigate(Screen.FOLDER_CONTENTS) },
                    { drawer = true }, refreshTracks, audioPermission, requestAudio, requestDeleteTrack, requestEditMetadata)
                Screen.FOLDER_CONTENTS -> FolderContentsScreen(
                    folder = selectedFolder,
                    allTracks = tracks,
                    p = palette,
                    favorites = favorites,
                    onBack = { navigate(Screen.LIBRARY) },
                    onFavorite = { id -> toggleFavorite(id) },
                    onPlay = { index -> playTrack(index, tracks) },
                    onDelete = requestDeleteTrack,
                    onEditMetadata = requestEditMetadata
                )
                Screen.NOW_PLAYING -> NowPlayingScreen(trackTitle, trackArtist, activeTrack?.albumArtUri, playingNow, position, duration, palette,
                    onBack = { navigate(Screen.LIBRARY) }, onPlay = { if (playingNow) controller?.pause() else controller?.play() },
                    onNext = { controller?.seekToNextMediaItem() }, onPrevious = { controller?.seekToPreviousMediaItem() },
                    onSeek = { controller?.seekTo(it) }, onLyrics = { navigate(Screen.LYRICS) }, onQueue = { navigate(Screen.QUEUE) },
                    onEq = { navigate(Screen.EQUALIZER) }, favorite = activeTrack?.id?.let { favorites.contains(it) } == true,
                    onFavorite = { activeTrack?.id?.let { id -> toggleFavorite(id) } },
                    layoutMode = nowPlayingLayout, onLayoutMode = { mode -> nowPlayingLayout = mode; prefs.edit().putInt("now_playing_layout", mode).apply() },
                    shuffleEnabled = shuffleEnabled, onShuffle = { enabled -> shuffleEnabled = enabled; controller?.shuffleModeEnabled = enabled },
                    repeatMode = repeatMode, onRepeat = { mode -> repeatMode = mode; controller?.repeatMode = mode })
                Screen.LYRICS -> LyricsScreen(trackTitle, trackArtist, activeTrack?.album.orEmpty(), activeTrack?.duration ?: duration, position, palette, { navigate(Screen.NOW_PLAYING) })
                Screen.QUEUE -> QueueScreen(queue, activeTrack, palette,
                    { controller?.clearMediaItems(); queue = emptyList(); hasSelectedTrack = false; isPlaying = false; position = 0L; duration = 0L },
                    { playTrack(it, queue) }, { from, to ->
                        if (from in queue.indices && to in queue.indices && from != to) {
                            controller?.moveMediaItem(from, to)
                            queue = queue.toMutableList().apply { add(to, removeAt(from)) }
                        }
                    }, { navigate(Screen.NOW_PLAYING) })
                Screen.EQUALIZER -> EqualizerScreen(trackTitle, trackArtist, activeTrack?.albumArtUri, playingNow, palette, outputName, bluetoothOutput, eqOn, { enabled ->
                    eqOn = enabled
                    prefs.edit().putBoolean("eq_enabled", enabled).apply()
                    PlaybackService.setEffectsEnabled(enabled)
                    if (enabled) PlaybackService.applyCustomBands(eqValues, bass.toInt())
                }, advancedEq, { advancedEq = it; prefs.edit().putBoolean("eq_advanced", it).apply() },
                    bass, { bass = it; prefs.edit().putFloat("eq_bass", it).apply(); if (eqOn) PlaybackService.applyCustomBands(eqValues, it.toInt()) },
                    volume, { volume = it; prefs.edit().putFloat("eq_volume", it).apply(); PlaybackService.setVolumeBoost(it.toInt()) }, eqValues, { values ->
                        eqValues = values
                        prefs.edit().putString("eq_curve", values.joinToString(",")).apply()
                        if (eqOn) PlaybackService.applyCustomBands(values, bass.toInt())
                    }, { navigate(Screen.NOW_PLAYING) }, { if (playingNow) controller?.pause() else controller?.play() })
                Screen.RECOGNITION -> RecognitionScreen(palette, recognitionStatus, micPermission, requestMic, launchRecognition, { navigate(Screen.HISTORY) })
                Screen.HISTORY -> HistoryScreen(palette, recognitionHistory, clearRecognitionHistory, { navigate(Screen.RECOGNITION) })
                Screen.SEARCH -> SearchScreen(tracks, searchQuery, { searchQuery = it }, palette, { playTrack(it) }, { navigate(Screen.LIBRARY) }, requestDeleteTrack)
                Screen.THEMES -> ThemeScreen(palette, paletteName, { name -> paletteName = name; prefs.edit().putString("theme", name).apply() }, { navigate(Screen.LIBRARY) })
                Screen.FOLDERS -> SimpleCollectionScreen("Folders", tracks.map { it.folderPath.ifBlank { "Unknown folder" } }.distinct().sorted(), palette, { navigate(Screen.LIBRARY) })
                Screen.PLAYLISTS -> PlaylistManagerScreen(tracks, palette, { source, index -> playTrack(index, source) }, { navigate(Screen.LIBRARY) })
            }
            }
        }
        AnimatedVisibility(
            visible = screen != Screen.NOW_PLAYING,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(animationSpec = tween(320, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(220)),
            exit = slideOutVertically(animationSpec = tween(220, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(160))
        ) {
            MiniPlayer(trackTitle, trackArtist, activeTrack?.albumArtUri, playingNow, position, duration, palette,
                { navigate(Screen.NOW_PLAYING) }, { if (playingNow) controller?.pause() else controller?.play() })
        }
        AnimatedVisibility(
            visible = drawer,
            modifier = Modifier.fillMaxSize(),
            enter = fadeIn(tween(180)), exit = fadeOut(tween(160))
        ) {
            NavigationDrawer(palette, onClose = { drawer = false }, onNavigate = ::navigate)
        }
    }
}

@Composable
private fun ScreenHeader(title: String, palette: ThemePack, onMenu: (() -> Unit)? = null, onBack: (() -> Unit)? = null, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onMenu != null) IconButton(onClick = onMenu) { Icon(Icons.Default.Menu, "Menu", tint = palette.text) }
        if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back", tint = palette.text) }
        Text(title, color = palette.text, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        trailing()
    }
}

@Composable
private fun LibraryScreen(
    tracks: List<AudioTrack>, selected: String, onSelected: (String) -> Unit, query: String, onQuery: (String) -> Unit,
    p: ThemePack, favorites: Set<Long>, playCounts: Map<Long, Int>, recentIds: List<Long>, sortMode: String, onSort: (String) -> Unit,
    onFavorite: (Long) -> Unit, onPlay: (Int, List<AudioTrack>) -> Unit,
    onSearch: () -> Unit, onOpenFolder: (String) -> Unit, onMenu: () -> Unit, onRefresh: () -> Unit, permission: Boolean, requestPermission: () -> Unit,
    onDelete: (AudioTrack) -> Unit, onEditMetadata: (AudioTrack, String, String, String) -> Unit
) {
    val tabs = listOf("Songs", "Folders", "Playlists", "Recently Added", "Favorites", "Recently Played", "Most Played")
    var filtered by remember { mutableStateOf<List<IndexedValue<AudioTrack>>>(emptyList()) }
    var isFiltering by remember { mutableStateOf(true) }

    // Large libraries must never be filtered/sorted on Android's UI thread.
    // This also avoids the O(n²) lookup previously used by Most Played.
    LaunchedEffect(tracks, selected, query, favorites, sortMode, playCounts, recentIds) {
        if (selected == "Folders" || selected == "Playlists") {
            filtered = emptyList()
            isFiltering = false
        } else {
            isFiltering = true
            val result = withContext(Dispatchers.Default) {
                val base = tracks.withIndex().filter { (_, t) ->
                    val match = if (selected == "Songs" && (query.contains("/") || query == "Unknown folder")) {
                        if (query == "Unknown folder") t.folderPath.isBlank() else t.folderPath.contains(query, true)
                    } else "${t.title} ${t.artist} ${t.album} ${t.folderPath}".contains(query, true)
                    match && (selected != "Favorites" || favorites.contains(t.id))
                }
                when (selected) {
                    "Recently Played" -> {
                        val recentRank = recentIds.withIndex().associate { it.value to it.index }
                        base.filter { recentRank.containsKey(it.value.id) }
                            .sortedBy { recentRank[it.value.id] ?: Int.MAX_VALUE }
                    }
                    "Most Played" -> {
                        val byId = base.associateBy { it.value.id }
                        PlaybackStats.sortMostPlayed(
                            base.filter { (playCounts[it.value.id] ?: 0) > 0 }.map { it.value.id },
                            playCounts, recentIds
                        ).mapNotNull { byId[it] }
                    }
                    "Recently Added" -> base.sortedByDescending { it.value.dateAddedSeconds }
                    else -> when (sortMode) {
                        "Title Z-A" -> base.sortedByDescending { it.value.title.lowercase() }
                        "Artist A-Z" -> base.sortedBy { it.value.artist.lowercase() }
                        "Album A-Z" -> base.sortedWith(compareBy({ it.value.album.lowercase() }, { it.value.title.lowercase() }))
                        "Longest first" -> base.sortedByDescending { it.value.duration }
                        "Shortest first" -> base.sortedBy { it.value.duration }
                        "Largest file" -> base.sortedByDescending { it.value.sizeBytes }
                        "Newest added" -> base.sortedByDescending { it.value.dateAddedSeconds }
                        "Oldest added" -> base.sortedBy { it.value.dateAddedSeconds }
                        else -> base.sortedBy { it.value.title.lowercase() }
                    }
                }
            }
            filtered = result
            isFiltering = false
        }
    }
    Column(Modifier.fillMaxSize().padding(bottom = 82.dp)) {
        ScreenHeader("Library", p, onMenu = onMenu, trailing = {
            IconButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, "Refresh", tint = p.muted) }
        })
        OutlinedTextField(value = query, onValueChange = onQuery, modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
            placeholder = { Text("Search songs, artists, albums...", color = p.muted) },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = p.muted) }, singleLine = true,
            shape = RoundedCornerShape(18.dp), colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = p.accent, unfocusedBorderColor = p.card, focusedTextColor = p.text, unfocusedTextColor = p.text,
                cursorColor = p.accent, focusedContainerColor = p.surface, unfocusedContainerColor = p.surface))
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            tabs.forEach { tab ->
                val active = selected == tab
                val tabWidth by animateDpAsState(if (active) 116.dp else 92.dp, tween(260, easing = FastOutSlowInEasing), label = "library_tab_width")
                val tabHeight by animateDpAsState(if (active) 48.dp else 42.dp, tween(240), label = "library_tab_height")
                val tabBorder by animateColorAsState(if (active) p.accent else p.card, tween(220), label = "library_tab_border")
                val tabText by animateColorAsState(if (active) p.text else p.muted, tween(220), label = "library_tab_text")
                Box(Modifier.width(tabWidth).padding(horizontal = 3.dp)
                    .heightIn(min = tabHeight).animateContentSize(tween(240)).clip(RoundedCornerShape(11.dp))
                    .background(if (active) Brush.horizontalGradient(listOf(p.accent.copy(.42f), p.second.copy(.30f))) else Brush.linearGradient(listOf(p.surface,p.surface)))
                    .border(if (active) 1.dp else .5.dp, tabBorder, RoundedCornerShape(11.dp))
                    .clickable { onSelected(tab) }.padding(horizontal = 6.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center) {
                    Text(tab, color = tabText, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        fontSize = if (active) 11.sp else 10.sp, lineHeight = 12.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(when(selected) { "Songs" -> "YOUR MUSIC"; "Recently Added" -> "LATEST TRACKS"; "Most Played" -> "TOP PLAYED"; else -> selected.uppercase() },
                color = p.muted, fontSize = 10.sp, letterSpacing = 1.8.sp, modifier = Modifier.weight(1f))
            if (selected == "Songs" || selected == "Favorites") {
                var sortExpanded by remember { mutableStateOf(false) }
                Box {
                    TextButton(onClick = { sortExpanded = true }, contentPadding = PaddingValues(horizontal = 6.dp)) {
                        Icon(Icons.Default.Sort, null, tint = p.accent, modifier = Modifier.size(16.dp))
                        Text("Sort", color = p.text, fontSize = 11.sp)
                    }
                    DropdownMenu(expanded = sortExpanded, onDismissRequest = { sortExpanded = false }) {
                        listOf("Title A-Z", "Title Z-A", "Artist A-Z", "Album A-Z", "Newest added", "Oldest added", "Longest first", "Shortest first", "Largest file").forEach { mode ->
                            DropdownMenuItem(text = { Text(mode) }, onClick = { onSort(mode); sortExpanded = false })
                        }
                    }
                }
            }
            if (isFiltering) CircularProgressIndicator(modifier = Modifier.size(13.dp), color = p.accent, strokeWidth = 1.5.dp)
            Text(if (isFiltering) "Loading…" else "${filtered.size} tracks", color = p.muted, fontSize = 11.sp)
        }
        if (!permission) EmptyPanel("Access your music", "Allow audio access to scan songs stored on this device.", p, "Grant access", requestPermission)
        else if (selected == "Folders") {
            val folderCounts = remember(tracks) {
                tracks.groupingBy { it.folderPath.ifBlank { "Unknown folder" } }.eachCount().toSortedMap()
            }
            val folderNames = remember(folderCounts) { folderCounts.keys.toList() }
            LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                items(folderNames, key = { it }, contentType = { "folder" }) { group ->
                    Row(Modifier.fillMaxWidth().clickable { onOpenFolder(group) }
                        .padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Folder, null, tint = p.accent)
                        Text(group, color = p.text, modifier = Modifier.padding(start = 12.dp).weight(1f))
                        Text("${folderCounts[group] ?: 0}", color=p.muted, fontSize=11.sp)
                        Icon(Icons.Default.ChevronRight, null, tint = p.muted)
                    }
                }
            }
        }
        else if (selected == "Playlists") {
            PlaylistManagerScreen(tracks, p, { source, index -> onPlay(index, source) }, { onSelected("Songs") })
        }
        else if (isFiltering) {
            Row(Modifier.fillMaxWidth().padding(vertical = 34.dp), horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = p.accent, strokeWidth = 2.dp)
                Text("Preparing your music…", color = p.muted, fontSize = 12.sp, modifier = Modifier.padding(start = 12.dp))
            }
        }
        else if (filtered.isEmpty()) EmptyPanel("No music found", "Add audio files to your device or change your search.", p, "Refresh library", onRefresh)
        else LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            items(filtered, key = { it.value.id }, contentType = { "track" }) { pair ->
                val track = pair.value
                TrackRow(track, p, favorites.contains(track.id), { onFavorite(track.id) }, { onPlay(pair.index, tracks) }, { onDelete(track) }, { title, artist, album -> onEditMetadata(track, title, artist, album) }, animateEntrance = false)
            }
        }
    }
}

@Composable
private fun TrackRow(track: AudioTrack, p: ThemePack, favorite: Boolean, onFavorite: () -> Unit, onClick: () -> Unit,
    onDelete: (() -> Unit)? = null, onEditMetadata: ((String, String, String) -> Unit)? = null,
    animateEntrance: Boolean = true) {
    var entered by remember(track.id) { mutableStateOf(false) }
    var editDialog by remember(track.id) { mutableStateOf(false) }
    var editTitle by remember(track.id) { mutableStateOf(track.title) }
    var editArtist by remember(track.id) { mutableStateOf(track.artist) }
    var editAlbum by remember(track.id) { mutableStateOf(track.album) }
    if (animateEntrance) {
        LaunchedEffect(track.id) { entered = true }
        AnimatedVisibility(
            visible = entered,
            enter = fadeIn(tween(260)) + slideInVertically(tween(300, easing = FastOutSlowInEasing)) { it / 7 }
        ) {
            TrackRowContent(track, p, favorite, onFavorite, onClick, onDelete, onEditMetadata, { editDialog = true })
        }
    } else {
        TrackRowContent(track, p, favorite, onFavorite, onClick, onDelete, onEditMetadata, { editDialog = true }, animateSize = false)
    }
    if (editDialog) {
        AlertDialog(
            onDismissRequest = { editDialog = false },
            title = { Text("Edit song information") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(editTitle, { editTitle = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(editArtist, { editArtist = it }, label = { Text("Artist") }, singleLine = true)
                    OutlinedTextField(editAlbum, { editAlbum = it }, label = { Text("Album") }, singleLine = true)
                    Text("Android will ask for permission before changing the file.", color = p.muted, fontSize = 11.sp)
                }
            },
            confirmButton = { TextButton(onClick = { editDialog = false; onEditMetadata?.invoke(editTitle, editArtist, editAlbum) }) { Text("Continue") } },
            dismissButton = { TextButton(onClick = { editDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun TrackRowContent(
    track: AudioTrack, p: ThemePack, favorite: Boolean, onFavorite: () -> Unit, onClick: () -> Unit,
    onDelete: (() -> Unit)?, onEditMetadata: ((String, String, String) -> Unit)?,
    openEditDialog: () -> Unit, animateSize: Boolean = true
) {
    val rowModifier = if (animateSize) Modifier.fillMaxWidth().animateContentSize(tween(180)) else Modifier.fillMaxWidth()
    Row(rowModifier.clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(52.dp).clip(RoundedCornerShape(13.dp)).background(Brush.linearGradient(listOf(p.accent.copy(.5f),p.second.copy(.35f)))), contentAlignment = Alignment.Center) {
            if (track.albumArtUri != null) AsyncImage(model=track.albumArtUri, contentDescription="Album art", modifier=Modifier.fillMaxSize())
            else Icon(Icons.Default.MusicNote, null, tint = p.text, modifier = Modifier.size(25.dp))
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(track.title, color = p.text, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.artist, color = p.muted, fontSize = 12.sp, maxLines = 1)
        }
        Text(formatDuration(track.duration), color = p.muted, fontSize = 11.sp)
        IconButton(onClick = onFavorite) { Icon(if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, "Favorite", tint = if (favorite) p.accent else p.muted) }
        IconButton(onClick = onClick) { Icon(Icons.Default.PlayArrow, "Play", tint = p.text) }
        if (onEditMetadata != null) IconButton(onClick = openEditDialog) { Icon(Icons.Default.Edit, "Edit song information", tint = p.muted) }
        if (onDelete != null) IconButton(onClick = onDelete) { Icon(Icons.Default.DeleteOutline, "Delete from device", tint = p.muted) }
    }
}

@Composable
private fun NowPlayingScreen(
    title: String, artist: String, artUri: android.net.Uri?, playing: Boolean, position: Long, duration: Long, p: ThemePack,
    onBack: () -> Unit, onPlay: () -> Unit, onNext: () -> Unit, onPrevious: () -> Unit, onSeek: (Long) -> Unit,
    onLyrics: () -> Unit, onQueue: () -> Unit, onEq: () -> Unit, favorite: Boolean, onFavorite: () -> Unit,
    layoutMode: Int, onLayoutMode: (Int) -> Unit, shuffleEnabled: Boolean, onShuffle: (Boolean) -> Unit,
    repeatMode: Int, onRepeat: (Int) -> Unit
) {
    val coverMotion = rememberInfiniteTransition(label = "now_playing_cover_motion")
    val coverTilt by coverMotion.animateFloat(-0.6f, 0.6f,
        infiniteRepeatable(tween(7000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "cover_tilt")
    val coverScale by animateFloatAsState(if (playing) 1f else 0.985f, tween(420), label = "cover_play_scale")
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(p.bg,p.surface,p.bg))).pointerInput(Unit) {
        var dragDistance = 0f
        detectVerticalDragGestures(onVerticalDrag = { _, amount -> dragDistance += amount }, onDragEnd = { if (dragDistance > 90f) onBack(); dragDistance = 0f }, onDragCancel = { dragDistance = 0f })
    }.padding(horizontal = 22.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.KeyboardArrowDown, "Collapse", tint = p.text, modifier = Modifier.size(30.dp)) }
            Spacer(Modifier.weight(1f))
            Text("NOW PLAYING", color = p.accent, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { onLayoutMode((layoutMode + 1) % 3) }) {
                Icon(Icons.Default.Layers, when (layoutMode) { 0 -> "Switch to compact layout"; 1 -> "Switch to minimal layout"; else -> "Switch to classic layout" }, tint = p.accent)
            }
            IconButton(onClick = onQueue) { Icon(Icons.Default.QueueMusic, "Playing queue", tint = p.text) }
        }
        Spacer(Modifier.height(if (layoutMode == 2) 8.dp else 18.dp))
        if (layoutMode != 0) Spacer(Modifier.weight(if (layoutMode == 1) 0.19f else 0.29f))
        Box(Modifier.fillMaxWidth().weight(when (layoutMode) { 1 -> 0.62f; 2 -> 0.42f; else -> 1f })
            .animateContentSize(tween(420, easing = FastOutSlowInEasing))
            .padding(horizontal = if (layoutMode == 2) 48.dp else 12.dp)
            .graphicsLayer { rotationZ = if (layoutMode == 0) coverTilt else 0f; scaleX = coverScale; scaleY = coverScale }
            .clip(RoundedCornerShape(if (layoutMode == 2) 22.dp else 30.dp))
            .background(Brush.linearGradient(listOf(p.accent.copy(.42f),p.second.copy(.35f),p.card))), contentAlignment = Alignment.Center) {
            Crossfade(targetState = artUri, animationSpec = tween(320), label = "now_playing_art_crossfade") { artwork ->
                if (artwork != null) AsyncImage(model=artwork, contentDescription="Album art", modifier=Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                else Icon(Icons.Default.Album, null, tint = p.text.copy(.9f), modifier = Modifier.size(130.dp))
            }
        }
        if (layoutMode != 0) Spacer(Modifier.weight(if (layoutMode == 1) 0.19f else 0.29f))
        Spacer(Modifier.height(if (layoutMode == 2) 12.dp else 22.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                AnimatedContent(targetState = title, transitionSpec = { fadeIn(tween(180)) + slideInVertically(tween(220)) { it / 3 } togetherWith fadeOut(tween(120)) }, label = "now_playing_title") { currentTitle ->
                    Text(currentTitle, color = p.text, fontSize = 23.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                AnimatedContent(targetState = artist, transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) }, label = "now_playing_artist") { currentArtist ->
                    Text(currentArtist, color = p.muted, fontSize = 14.sp)
                }
            }
            IconButton(onClick = onFavorite) { Icon(if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, "Favorite", tint = if (favorite) p.accent else p.muted) }
        }
        Spacer(Modifier.height(5.dp))
        AnimatedAudioVisualizer(playing = playing, palette = p)
        Slider(value = if (duration > 0) position.toFloat().coerceIn(0f,duration.toFloat()) else 0f,
            onValueChange = { onSeek(it.toLong()) }, valueRange = 0f..(duration.coerceAtLeast(1L).toFloat()),
            colors = SliderDefaults.colors(thumbColor = p.accent, activeTrackColor = p.accent, inactiveTrackColor = p.card))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatDuration(position), color = p.muted, fontSize = 11.sp)
            Text(formatDuration(duration), color = p.muted, fontSize = 11.sp)
        }
        Row(Modifier.fillMaxWidth().padding(top = 1.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { onShuffle(!shuffleEnabled) }) {
                Icon(Icons.Default.Shuffle, null, tint = if (shuffleEnabled) p.accent else p.muted, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(4.dp)); Text("Shuffle", color = if (shuffleEnabled) p.accent else p.muted, fontSize = 10.sp)
            }
            TextButton(onClick = { onRepeat(when (repeatMode) { Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL; Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE; else -> Player.REPEAT_MODE_OFF }) }) {
                Icon(if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                    null, tint = if (repeatMode == Player.REPEAT_MODE_OFF) p.muted else p.accent, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(4.dp)); Text(when (repeatMode) { Player.REPEAT_MODE_ONE -> "Repeat one"; Player.REPEAT_MODE_ALL -> "Repeat all"; else -> "Repeat off" },
                    color = if (repeatMode == Player.REPEAT_MODE_OFF) p.muted else p.accent, fontSize = 10.sp)
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onLyrics) { Icon(Icons.Default.Subtitles, "Lyrics", tint = p.accent, modifier = Modifier.size(25.dp)) }
            IconButton(onClick = onPrevious) { Icon(Icons.Default.SkipPrevious, "Previous", tint = p.text, modifier = Modifier.size(34.dp)) }
            val playPulse by animateFloatAsState(if (playing) 1.045f else 1f, tween(360, easing = FastOutSlowInEasing), label = "play_button_pulse")
            Box(Modifier.size(68.dp).graphicsLayer { scaleX = playPulse; scaleY = playPulse }.clip(CircleShape)
                .background(Brush.linearGradient(listOf(p.accent,p.second))).clickable(onClick = onPlay), contentAlignment = Alignment.Center) {
                AnimatedContent(targetState = playing, transitionSpec = { fadeIn(tween(140)) + scaleIn(tween(180)) togetherWith fadeOut(tween(100)) + scaleOut(tween(120)) }, label = "play_pause_icon") { isPlaying ->
                    Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, "Play pause", tint = Color.White, modifier = Modifier.size(36.dp))
                }
            }
            IconButton(onClick = onNext) { Icon(Icons.Default.SkipNext, "Next", tint = p.text, modifier = Modifier.size(34.dp)) }
            IconButton(onClick = onEq) { Icon(Icons.Default.Equalizer, "Equalizer", tint = p.accent, modifier = Modifier.size(25.dp)) }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun QueuePlayingIndicator(palette: ThemePack) {
    val transition = rememberInfiniteTransition(label = "queue_now_playing")
    Row(Modifier.width(28.dp).height(22.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        for (i in 0 until 4) {
            val h by transition.animateFloat(
                initialValue = 5f, targetValue = 8f + (i % 3) * 4f,
                animationSpec = infiniteRepeatable(tween(330 + i * 90, delayMillis = i * 55), RepeatMode.Reverse),
                label = "queue_bar_$i"
            )
            Box(Modifier.width(3.dp).height(h.dp).clip(RoundedCornerShape(3.dp)).background(palette.accent))
        }
    }
}

@Composable
private fun AnimatedAudioVisualizer(playing: Boolean, palette: ThemePack) {
    val transition = rememberInfiniteTransition(label = "audio_visualizer")
    Row(
        Modifier.fillMaxWidth().height(30.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (index in 0 until 25) {
            val normalized = kotlin.math.abs(index - 12) / 12f
            val low = 4f + (1f - normalized) * 5f
            val high = if (playing) 8f + (1f - normalized) * 20f else 4f
            val barHeight by transition.animateFloat(
                initialValue = if (playing) low else 4f,
                targetValue = high,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 360 + (index % 5) * 95, delayMillis = index * 19, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "visualizer_bar_$index"
            )
            Box(
                Modifier.padding(horizontal = 2.dp).width(3.dp).height(barHeight.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Brush.verticalGradient(listOf(palette.second, palette.accent)))
            )
        }
    }
}

@Composable
private fun MiniPlayer(title: String, artist: String, artUri: android.net.Uri?, playing: Boolean, position: Long, duration: Long, p: ThemePack,
                       onOpen: () -> Unit, onPlay: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().animateContentSize(tween(260)).padding(horizontal = 12.dp, vertical = 8.dp).clip(RoundedCornerShape(18.dp))
        .background(p.surface.copy(.98f)).border(1.dp,p.card,RoundedCornerShape(18.dp))) {
        Row(Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(10.dp)).background(Brush.linearGradient(listOf(p.accent,p.second))), contentAlignment = Alignment.Center) {
                Crossfade(targetState = artUri, animationSpec = tween(260), label = "mini_player_art_crossfade") { artwork ->
                    if (artwork != null) AsyncImage(model=artwork, contentDescription="Album art", modifier=Modifier.fillMaxSize())
                    else Icon(Icons.Default.MusicNote, null, tint = Color.White)
                }
            }
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                AnimatedContent(targetState = title, transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(100)) }, label = "mini_player_title") { currentTitle ->
                    Text(currentTitle, color = p.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
                Text("$artist  ·  ${formatDuration(position)} / ${formatDuration(duration)}", color = p.muted, fontSize = 10.sp, maxLines = 1)
            }
            IconButton(onClick = onPlay) {
                AnimatedContent(targetState = playing, transitionSpec = { fadeIn(tween(120)) + scaleIn(tween(160)) togetherWith fadeOut(tween(90)) }, label = "mini_player_play_pause") { isPlaying ->
                    Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, "Play pause", tint = p.text)
                }
            }
        }
        val progressTarget = if (duration > 0) (position.toFloat()/duration).coerceIn(0f,1f) else 0f
        val smoothProgress by animateFloatAsState(progressTarget, tween(420, easing = FastOutSlowInEasing), label = "mini_player_progress")
        LinearProgressIndicator(progress = { smoothProgress },
            modifier = Modifier.fillMaxWidth().height(2.dp), color = p.accent, trackColor = p.card)
    }
}

@Composable
private fun LyricsScreen(title: String, artist: String, album: String, duration: Long, position: Long, p: ThemePack, onBack: () -> Unit) {
    val context = LocalContext.current
    val repository = remember(context) { LyricsRepository(context.applicationContext) }
    val scope = rememberCoroutineScope()
    var result by remember(title, artist) { mutableStateOf<LyricsResult?>(null) }
    var translatedLines by remember(title, artist) { mutableStateOf<List<String?>>(emptyList()) }
    var loading by remember(title, artist) { mutableStateOf(false) }
    var translating by remember(title, artist) { mutableStateOf(false) }
    var error by remember(title, artist) { mutableStateOf<String?>(null) }
    var translationError by remember(title, artist) { mutableStateOf<String?>(null) }

    LaunchedEffect(title, artist, album, duration) {
        loading = true
        error = null
        result = null
        try { result = repository.find(title, artist, album, duration) }
        catch (e: Exception) { error = e.message ?: "Lyrics could not be loaded. Check your internet connection." }
        finally { loading = false }
    }
    val lines = result?.lines().orEmpty()
    val activeLine = lines.indexOfLast { it.timeMs != null && it.timeMs <= position }
    Column(Modifier.fillMaxSize().padding(bottom = 84.dp)) {
        ScreenHeader("Lyrics", p, onBack = onBack)
        Surface(Modifier.fillMaxWidth().padding(horizontal = 18.dp).clickable(onClick = onBack), color = p.surface, shape = RoundedCornerShape(18.dp)) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Album, null, tint = p.accent, modifier = Modifier.size(36.dp))
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Text(title,color=p.text,fontWeight=FontWeight.Bold); Text(artist,color=p.muted,fontSize=12.sp) }
                Text("NOW PLAYING",color=p.accent,fontSize=9.sp)
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal=18.dp, vertical=10.dp), verticalAlignment=Alignment.CenterVertically) {
            Text(when { result?.cached == true -> "SAVED OFFLINE"; result != null -> "ONLINE LYRICS · ${result?.source}"; else -> "ONLINE-FIRST SEARCH" }, color=p.muted, fontSize=9.sp, modifier=Modifier.weight(1f))
            TextButton(enabled = result != null && !translating, onClick = {
                val current = result ?: return@TextButton
                translating = true
                translationError = null
                scope.launch {
                    try {
                        val lyricLines = current.lines().map { it.text }
                        translatedLines = repository.translateLinesToPersian(lyricLines)
                    } catch (e: Exception) {
                        translationError = e.message ?: "Translation is unavailable right now."
                    } finally { translating = false }
                }
            }) { Text(if (translating) "Translating…" else if (translatedLines.isNotEmpty()) "Translate again" else "Persian translation", color=p.accent) }
        }
        Text("Optional machine translation uses an external service and may be limited or unavailable.", color=p.muted, fontSize=9.sp, modifier=Modifier.padding(horizontal=20.dp))
        when {
            loading -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment=Alignment.Center) { CircularProgressIndicator(color=p.accent) }
            result == null -> Column(Modifier.fillMaxWidth().weight(1f).padding(28.dp), horizontalAlignment=Alignment.CenterHorizontally, verticalArrangement=Arrangement.Center) {
                Icon(Icons.Default.SubtitlesOff, null, tint=p.accent, modifier=Modifier.size(42.dp))
                Spacer(Modifier.height(12.dp))
                Text("Lyrics not found", color=p.text, fontWeight=FontWeight.Bold, fontSize=18.sp)
                Text(error ?: "No verified lyrics are available for this track.", color=p.muted, fontSize=12.sp, textAlign=androidx.compose.ui.text.style.TextAlign.Center)
                Text("Lyrics are not invented when a provider has no match.", color=p.muted, fontSize=10.sp, modifier=Modifier.padding(top=10.dp))
            }
            else -> {
                val lyricListState = rememberLazyListState()
                LaunchedEffect(activeLine, lines.size) {
                    if (activeLine >= 0 && lines.isNotEmpty() && lines.any { it.timeMs != null }) lyricListState.animateScrollToItem(activeLine.coerceIn(0, lines.lastIndex))
                }
                LazyColumn(state=lyricListState, modifier=Modifier.fillMaxSize().padding(horizontal=22.dp), horizontalAlignment=Alignment.CenterHorizontally, contentPadding=PaddingValues(bottom=24.dp)) {
                    if (lines.isEmpty()) item { Text("No lyric text was provided.", color=p.muted, modifier=Modifier.padding(24.dp)) }
                    itemsIndexed(lines) { index, line ->
                        val isActiveLine = line.timeMs != null && index == activeLine
                        val karaokeGlow by animateFloatAsState(if (isActiveLine) 0.11f else 0f, tween(240), label = "karaoke_line_glow")
                        Column(Modifier.fillMaxWidth().animateContentSize(tween(200)).clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFFFD54F).copy(alpha = karaokeGlow)).padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            val activeLineColor by animateColorAsState(
                                if (isActiveLine && line.words.isEmpty()) Color(0xFFFFD54F) else p.text.copy(alpha = if (line.timeMs == null) 0.92f else if (isActiveLine) 0.88f else 0.68f),
                                tween(220), label = "lyric_line_color"
                            )
                            val lyricSize by animateFloatAsState(if (isActiveLine) 19f else 16f, tween(220), label = "lyric_line_size")
                            val activeWord = if (isActiveLine) line.activeWordIndex(position) else -1
                            val lyricText = remember(line, isActiveLine, activeWord) {
                                if (line.words.isEmpty()) androidx.compose.ui.text.AnnotatedString(line.text)
                                else buildAnnotatedString {
                                    line.words.forEachIndexed { wordIndex, word ->
                                        if (isActiveLine && wordIndex == activeWord) {
                                            withStyle(SpanStyle(color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold)) { append(word.text) }
                                        } else {
                                            withStyle(SpanStyle(color = p.text.copy(alpha = if (isActiveLine) 0.88f else 0.68f))) { append(word.text) }
                                        }
                                    }
                                }
                            }
                            Text(lyricText,
                                color = activeLineColor,
                                fontSize = lyricSize.sp,
                                fontWeight = if (isActiveLine) FontWeight.Bold else FontWeight.Medium,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier.fillMaxWidth())
                            translatedLines.getOrNull(index)?.takeIf { it.isNotBlank() }?.let { persian ->
                                AnimatedVisibility(
                                    visible = true,
                                    enter = fadeIn(animationSpec = tween(180)) + expandVertically(animationSpec = tween(180))
                                ) {
                                    Text(persian, color = p.accent.copy(alpha = 0.96f), fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
                                }
                            }
                        }
                    }
                    if (result?.syncedLyrics.isNullOrBlank()) item { Text("This source has no timed LRC. Lyrics are displayed as plain text; karaoke sync is unavailable for this track.", color=p.muted, fontSize=10.sp, textAlign=androidx.compose.ui.text.style.TextAlign.Center, modifier=Modifier.padding(vertical=14.dp)) }
                    if (translationError != null) item { Text(translationError!!, color=p.muted, fontSize=11.sp, modifier=Modifier.padding(top=12.dp)) }
                    if (translatedLines.isNotEmpty()) item {
                        Text("ترجمه ماشینی است و ممکن است در بعضی خطوط در دسترس نباشد.",
                            color = p.muted, fontSize = 9.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(top = 12.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueScreen(
    queue: List<AudioTrack>, current: AudioTrack?, p: ThemePack, onClear: () -> Unit,
    onPlay: (Int) -> Unit, onMove: (Int, Int) -> Unit, onBack: () -> Unit
) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    Column(Modifier.fillMaxSize().padding(bottom = 82.dp)) {
        ScreenHeader("Playing Queue", p, onBack = onBack, trailing = { TextButton(onClick = onClear) { Text("Clear", color = p.accent) } })
        Text("${queue.size} tracks · Drag a row to reorder", color = p.muted, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
        if (queue.isEmpty()) EmptyPanel("Queue is empty", "Choose a song from your library to start playing.", p, "Back to Library", onBack)
        else LazyColumn {
            itemsIndexed(queue, key = { _, track -> track.id }) { index, track ->
                val isCurrent = track.id == current?.id
                var dragOffset by remember(track.id) { mutableFloatStateOf(0f) }
                var visible by remember(track.id) { mutableStateOf(false) }
                LaunchedEffect(track.id) { visible = true }
                AnimatedVisibility(visible = visible, enter = fadeIn(tween(220)) + slideInHorizontally(tween(240)) { it / 8 }) {
                    Row(Modifier.fillMaxWidth().animateContentSize(tween(180)).graphicsLayer { translationY = dragOffset; alpha = if (dragOffset == 0f) 1f else 0.82f }
                        .background(if (isCurrent) p.accent.copy(alpha = 0.08f) else Color.Transparent)
                        .pointerInput(track.id, index, queue.size) {
                            detectDragGestures(onDragEnd = {
                                val delta = (dragOffset / with(density) { 68.dp.toPx() }).let { kotlin.math.round(it).toInt() }
                                val target = (index + delta).coerceIn(queue.indices)
                                if (target != index) onMove(index, target)
                                dragOffset = 0f
                            }, onDragCancel = { dragOffset = 0f }, onDrag = { change, amount ->
                                change.consume(); dragOffset += amount.y
                            })
                        }.clickable { onPlay(index) }.padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.DragHandle, "Drag to reorder", tint = if (dragOffset == 0f) p.muted else p.accent)
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(track.title,color=p.text,fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis)
                            Text(track.artist,color=p.muted,fontSize=12.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                        }
                        if (isCurrent) QueuePlayingIndicator(p)
                        Text(formatDuration(track.duration),color=p.muted,fontSize=11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun EqualizerScreen(
    title: String, artist: String, artUri: android.net.Uri?, playing: Boolean, p: ThemePack, outputName: String, bluetoothOutput: Boolean,
    enabled: Boolean, onEnabled: (Boolean) -> Unit,
    advanced: Boolean, onAdvanced: (Boolean) -> Unit, bass: Float, onBass: (Float) -> Unit,
    volume: Float, onVolume: (Float) -> Unit, values: List<Float>, onValues: (List<Float>) -> Unit, onBack: () -> Unit, onPlay: () -> Unit
) {
    val context = LocalContext.current
    var effectDiagnostics by remember { mutableStateOf(mapOf<String, String>()) }
    LaunchedEffect(Unit) {
        while (true) {
            val diagnosticPrefs = context.getSharedPreferences("overplayer_audio_diagnostics", Context.MODE_PRIVATE)
            effectDiagnostics = mapOf(
                "session" to diagnosticPrefs.getInt("audio_session_id", 0).toString(),
                "equalizer" to (diagnosticPrefs.getString("equalizer", "waiting") ?: "waiting"),
                "bass" to (diagnosticPrefs.getString("bass_boost", "waiting") ?: "waiting"),
                "loudness" to (diagnosticPrefs.getString("loudness_enhancer", "waiting") ?: "waiting")
            )
            delay(1000)
        }
    }
    fun diagnosticLabel(value: String): String = when (value) {
        "ready" -> "Ready"
        "off" -> "Off"
        "unsupported" -> "Not supported by this device"
        "no_control" -> "Another audio effect has control"
        "error" -> "Could not apply"
        else -> "Waiting for playback"
    }
    Column(Modifier.fillMaxSize().padding(bottom = 20.dp).verticalScroll(rememberScrollState())) {
        ScreenHeader(if (advanced) "31-Band Equalizer" else "Equalizer", p, onBack = onBack)
        Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp).pointerInput(Unit) {
            var dragDistance = 0f
            detectVerticalDragGestures(onVerticalDrag = { _, amount -> dragDistance += amount }, onDragEnd = { if (dragDistance > 70f) onBack(); dragDistance = 0f }, onDragCancel = { dragDistance = 0f })
        }.clickable(onClick = onBack), color = p.surface, shape = RoundedCornerShape(18.dp)) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(46.dp).clip(RoundedCornerShape(11.dp))
                    .background(Brush.linearGradient(listOf(p.accent.copy(.45f), p.second.copy(.32f)))),
                    contentAlignment = Alignment.Center) {
                    Crossfade(targetState = artUri, animationSpec = tween(260), label = "equalizer_now_playing_art") { artwork ->
                        if (artwork != null) AsyncImage(model = artwork, contentDescription = "Current album cover",
                            modifier = Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                        else Icon(Icons.Default.Album, null, tint = p.text, modifier = Modifier.size(27.dp))
                    }
                }
                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    Text(title,color=p.text,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis)
                    Text(artist,color=p.muted,fontSize=11.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                }
                IconButton(onClick = onPlay) {
                    Icon(if (playing) Icons.Default.PauseCircle else Icons.Default.PlayCircle,
                        if (playing) "Pause" else "Play", tint = p.accent, modifier = Modifier.size(30.dp))
                }
                TextButton(onClick = onBack) { Text("Now Playing", color = p.accent, fontSize = 10.sp) }
            }
        }
        val eqPulse by rememberInfiniteTransition(label = "equalizer_enabled_pulse").animateFloat(
            initialValue = 0.72f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "eq_pulse_alpha"
        )
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("EQUALIZER", color = p.text.copy(alpha = if (enabled) eqPulse else 1f), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Switch(checked = enabled, onCheckedChange = onEnabled, colors = SwitchDefaults.colors(checkedThumbColor = p.accent, checkedTrackColor = p.accent.copy(.35f)))
        }
        Surface(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            color = p.surface, shape = RoundedCornerShape(14.dp)
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    if (bluetoothOutput) "OUTPUT · BLUETOOTH" else "OUTPUT · DEVICE SPEAKER",
                    color = p.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold
                )
                Text(outputName, color = p.text, fontSize = 12.sp)
                Text("Audio session: ${effectDiagnostics["session"] ?: "—"}", color = p.muted, fontSize = 10.sp)
                Text("Equalizer: ${diagnosticLabel(effectDiagnostics["equalizer"] ?: "waiting")}  ·  Bass: ${diagnosticLabel(effectDiagnostics["bass"] ?: "waiting")}", color = p.muted, fontSize = 10.sp)
                Text("Volume enhancer: ${diagnosticLabel(effectDiagnostics["loudness"] ?: "waiting")}", color = p.muted, fontSize = 10.sp)
                if (bluetoothOutput) {
                    Text("Bluetooth routing is detected by Android. Final EQ and volume behavior depends on the phone, Bluetooth codec and car stereo.", color = p.muted, fontSize = 9.sp)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Flat","Bass","Vocal","Rock").forEach { preset ->
                Surface(Modifier.weight(1f).clickable {
                    onValues(expandSevenBandPreset(when(preset) { "Bass" -> listOf(8f,6f,3f,0f,0f,1f,2f); "Vocal" -> listOf(-3f,-1f,3f,5f,4f,1f,0f); "Rock" -> listOf(5f,3f,-1f,2f,4f,5f,4f); else -> List(7){0f} }))
                }, color = p.card, shape = RoundedCornerShape(12.dp)) { Text(preset, color=p.text, fontSize=11.sp, modifier=Modifier.padding(vertical=12.dp).fillMaxWidth(), textAlign=androidx.compose.ui.text.style.TextAlign.Center) }
            }
        }
        AnimatedContent(
            targetState = advanced,
            transitionSpec = { (fadeIn(tween(220)) + slideInVertically(tween(240)) { if (targetState) it / 8 else -it / 8 }) togetherWith (fadeOut(tween(140)) + slideOutVertically(tween(180)) { if (targetState) -it / 10 else it / 10 }) },
            label = "equalizer_band_mode_transition"
        ) { isAdvanced ->
            val labels = if (isAdvanced) listOf("25","31","40","50","63","80","100","125","160","200","250","315","400","500","630","800","1k","1.25k","1.6k","2k","2.5k","3.15k","4k","5k","6.3k","8k","10k","12.5k","16k","20k","22k") else listOf("60","150","400","1k","2.4k","6k","15k")
            val indices = if (isAdvanced) (0 until 31).toList() else listOf(0,5,10,15,20,25,30)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                indices.forEachIndexed { index, bandIndex ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(38.dp)) {
                        Box(Modifier.height(190.dp).width(36.dp), contentAlignment = Alignment.Center) {
                            Slider(value = values.getOrElse(bandIndex) { 0f },
                                onValueChange = { v -> onValues(values.toMutableList().also { while (it.size < 31) it.add(0f); it[bandIndex] = v }) },
                                valueRange = -12f..12f,
                                modifier = Modifier.width(180.dp).height(32.dp).graphicsLayer { rotationZ = -90f })
                        }
                        Text(labels.getOrElse(index) { "${index + 1}" }, color=p.muted, fontSize=8.sp, maxLines=1)
                    }
                }
            }
        }
        Text("Bass Boost  ${bass.toInt()}%", color=p.text, modifier=Modifier.padding(horizontal=20.dp))
        Slider(value=bass,onValueChange=onBass,valueRange=0f..100f,modifier=Modifier.padding(horizontal=16.dp),colors=SliderDefaults.colors(thumbColor=p.accent,activeTrackColor=p.accent))
        Text("Volume Boost  ${volume.toInt()}%", color=p.text, modifier=Modifier.padding(horizontal=20.dp))
        Text("Uses Android LoudnessEnhancer when supported; 150% is capped at +6 dB and may still distort some tracks.", color=p.muted, fontSize=10.sp, modifier=Modifier.padding(horizontal=20.dp))
        Slider(value=volume,onValueChange=onVolume,valueRange=50f..150f,modifier=Modifier.padding(horizontal=16.dp),colors=SliderDefaults.colors(thumbColor=p.accent,activeTrackColor=p.accent))
        if (advanced) Text("Your phone's audio engine may expose fewer hardware bands; 31 controls are mapped to the bands supported by the device.", color=p.muted, fontSize=10.sp, modifier=Modifier.padding(horizontal=20.dp, vertical=8.dp))
        OutlinedButton(onClick={onAdvanced(!advanced)},modifier=Modifier.fillMaxWidth().padding(horizontal=18.dp),colors=ButtonDefaults.outlinedButtonColors(contentColor=p.accent)) {
            Text(if (advanced) "BACK TO 7-BAND EQUALIZER" else "ADVANCED · 31-BAND EQUALIZER  ↗")
        }
    }
}

@Composable
private fun RecognitionScreen(p: ThemePack, message: String, permission: Boolean, requestMic: () -> Unit, onListen: () -> Unit, onHistory: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(bottom = 84.dp)) {
        ScreenHeader("Music Recognition", p, onBack = onHistory)
        Spacer(Modifier.height(26.dp))
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment=Alignment.Center) {
            Column(horizontalAlignment=Alignment.CenterHorizontally, modifier=Modifier.padding(28.dp)) {
                val recognitionPulse by rememberInfiniteTransition(label = "recognition_pulse").animateFloat(
                    initialValue = 0.92f, targetValue = 1.08f,
                    animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                    label = "recognition_scale"
                )
                Box(Modifier.size(170.dp).graphicsLayer { scaleX = recognitionPulse; scaleY = recognitionPulse }
                    .clip(CircleShape).background(Brush.radialGradient(listOf(p.accent.copy(.38f),p.second.copy(.12f),p.bg))),contentAlignment=Alignment.Center) {
                    Icon(Icons.Default.GraphicEq,null,tint=p.accent,modifier=Modifier.size(82.dp))
                }
                Spacer(Modifier.height(28.dp))
                Text("Discover what’s playing",color=p.text,fontSize=22.sp,fontWeight=FontWeight.Bold)
                Text("Identify music playing nearby, then share the result back to OverPlayer to keep your history in one place.",color=p.muted,fontSize=13.sp,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
                Spacer(Modifier.height(22.dp))
                Button(onClick={ if(!permission) requestMic() else onListen() },colors=ButtonDefaults.buttonColors(containerColor=p.accent,contentColor=Color.White),shape=RoundedCornerShape(18.dp)) {
                    Icon(Icons.Default.Mic,null); Spacer(Modifier.width(8.dp)); Text(if(permission) "Identify with installed app" else "Allow microphone")
                }
                Spacer(Modifier.height(12.dp))
                AnimatedContent(targetState = message, transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) }, label = "recognition_status") { status ->
                    Text(status,color=p.muted,fontSize=11.sp,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
                }
                TextButton(onClick=onHistory) { Text("Recognition History",color=p.accent) }
                Text("Shazam is preferred. Google app is used when Shazam is not installed. Results are saved when shared to OverPlayer.",color=p.muted,fontSize=10.sp,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
    }
}

@Composable
private fun HistoryScreen(p: ThemePack, records: List<RecognitionRecord>, onClear: () -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(bottom=84.dp)) {
        ScreenHeader("Recognition History",p,onBack=onBack, trailing = {
            if (records.isNotEmpty()) TextButton(onClick=onClear) { Text("Clear", color=p.accent) }
        })
        if (records.isEmpty()) {
            EmptyPanel("No recognized tracks yet","After Shazam or Google identifies a song, share its result and choose OverPlayer. It will be saved here on this device.",p,"Back",onBack)
        } else {
            LazyColumn(contentPadding=PaddingValues(start=16.dp,end=16.dp,top=8.dp,bottom=18.dp), verticalArrangement=Arrangement.spacedBy(10.dp)) {
                items(records, key={it.id}) { record ->
                    Surface(color=p.surface,shape=RoundedCornerShape(16.dp),modifier=Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement=Arrangement.spacedBy(5.dp)) {
                            Text(record.title,color=p.text,fontWeight=FontWeight.SemiBold,fontSize=15.sp)
                            Text(record.details,color=p.muted,fontSize=12.sp)
                            Text(java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM,java.text.DateFormat.SHORT).format(java.util.Date(record.timestamp)),color=p.accent,fontSize=10.sp)
                            if (record.sharedText.isNotBlank()) Text(record.sharedText,color=p.muted,fontSize=10.sp,maxLines=3,overflow=TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchScreen(tracks: List<AudioTrack>, query: String, onQuery: (String)->Unit, p: ThemePack, onPlay:(Int)->Unit,onBack:()->Unit,onDelete:(AudioTrack)->Unit) {
    Column(Modifier.fillMaxSize().padding(bottom=84.dp)) {
        ScreenHeader("Search",p,onBack=onBack)
        OutlinedTextField(query,onQuery,modifier=Modifier.fillMaxWidth().padding(horizontal=18.dp),placeholder={Text("Songs, artists, albums",color=p.muted)},leadingIcon={Icon(Icons.Default.Search,null,tint=p.muted)},singleLine=true,
            colors=OutlinedTextFieldDefaults.colors(focusedTextColor=p.text,unfocusedTextColor=p.text,focusedBorderColor=p.accent,unfocusedBorderColor=p.card))
        val found=tracks.withIndex().filter{"${it.value.title} ${it.value.artist} ${it.value.album}".contains(query,true)}
        LazyColumn { items(found,key={it.value.id}) { pair -> TrackRow(pair.value,p,false,{}, {onPlay(pair.index)}, {onDelete(pair.value)}) } }
    }
}

@Composable
private fun ThemeScreen(p: ThemePack, selected: String, onSelect:(String)->Unit, onBack:()->Unit) {
    Column(Modifier.fillMaxSize().padding(bottom=24.dp)) {
        ScreenHeader("Choose your vibe",p,onBack=onBack)
        Text("PERSONALIZE YOUR OVERPLAYER",color=p.muted,fontSize=10.sp,letterSpacing=1.6.sp,modifier=Modifier.padding(horizontal=20.dp,vertical=4.dp))
        LazyColumn(contentPadding=PaddingValues(14.dp)) {
            items(themes.chunked(2)) { pair ->
                Row(horizontalArrangement=Arrangement.spacedBy(10.dp),modifier=Modifier.fillMaxWidth().padding(vertical=5.dp)) {
                    pair.forEach { theme ->
                        val chosen = selected == theme.name
                        val themeBorder by animateColorAsState(if (chosen) theme.accent else p.card, tween(220), label = "theme_border")
                        Surface(Modifier.weight(1f).animateContentSize(tween(220)).clickable { onSelect(theme.name) }
                            .border(if(chosen) 2.dp else 1.dp,themeBorder,RoundedCornerShape(16.dp)),
                            color=theme.surface,shape=RoundedCornerShape(16.dp)) {
                            Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically) {
                                Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(Brush.linearGradient(listOf(theme.accent,theme.second))))
                                Text(theme.name,color=theme.text,fontWeight=FontWeight.SemiBold,fontSize=12.sp,modifier=Modifier.padding(start=10.dp).weight(1f))
                                if(selected==theme.name) Icon(Icons.Default.CheckCircle,null,tint=theme.accent)
                            }
                        }
                    }
                    if(pair.size==1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun NavigationDrawer(p: ThemePack, onClose:()->Unit, onNavigate:(Screen)->Unit) {
    Box(Modifier.fillMaxSize().background(Color.Black.copy(.55f)).clickable(onClick=onClose)) {
        AnimatedVisibility(
            visible = true,
            enter = slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { -it } + fadeIn(tween(180)),
            exit = slideOutHorizontally(tween(180)) { -it }
        ) {
        Column(Modifier.fillMaxHeight().fillMaxWidth(.56f).background(p.surface).clickable {}.padding(20.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(p.accent,p.second))),contentAlignment=Alignment.Center) { Icon(Icons.Default.GraphicEq,null,tint=Color.White) }
                Column(Modifier.padding(start=12.dp).weight(1f)) { Text("OverPlayer",color=p.text,fontSize=20.sp,fontWeight=FontWeight.Bold); Text("YOUR MUSIC. YOUR VIBE.",color=p.muted,fontSize=9.sp,letterSpacing=1.2.sp) }
            }
            Spacer(Modifier.height(22.dp))
            val entries=listOf(
                "Now Playing" to Screen.NOW_PLAYING,"Library" to Screen.LIBRARY,"Lyrics" to Screen.LYRICS,
                "Playing Queue" to Screen.QUEUE,"Equalizer" to Screen.EQUALIZER,"Music Recognition" to Screen.RECOGNITION,
                "Recognition History" to Screen.HISTORY,"Theme" to Screen.THEMES
            )
            entries.forEachIndexed { index, (label,target) ->
                var itemVisible by remember(target) { mutableStateOf(false) }
                LaunchedEffect(target) { delay(index * 32L); itemVisible = true }
                AnimatedVisibility(visible = itemVisible, enter = fadeIn(tween(170)) + slideInHorizontally(tween(210)) { -it / 5 }) {
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { onNavigate(target) }.padding(horizontal=12.dp,vertical=14.dp),verticalAlignment=Alignment.CenterVertically) {
                        Icon(when(target){Screen.NOW_PLAYING->Icons.Default.PlayCircle;Screen.LIBRARY->Icons.Default.LibraryMusic;Screen.LYRICS->Icons.Default.Subtitles;Screen.QUEUE->Icons.Default.QueueMusic;Screen.EQUALIZER->Icons.Default.Equalizer;Screen.RECOGNITION->Icons.Default.GraphicEq;Screen.HISTORY->Icons.Default.History;else->Icons.Default.Palette},null,tint=p.accent)
                        Text(label,color=p.text,fontWeight=FontWeight.Medium,modifier=Modifier.padding(start=14.dp))
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun PlaylistManagerScreen(tracks: List<AudioTrack>, p: ThemePack, onPlay: (List<AudioTrack>, Int) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val store = remember(context) { PlayerDataStore(context) }
    var playlists by remember { mutableStateOf(store.playlists()) }
    var selected by remember { mutableStateOf<String?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var showAddTracks by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<String?>(null) }
    var renameTarget by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf("") }
    var selectedToAdd by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var renameValue by remember { mutableStateOf("") }

    val currentIds = selected?.let { playlists[it].orEmpty() }.orEmpty()
    val trackById = remember(tracks) { tracks.associateBy { it.id } }
    // Preserve the explicit playlist order, rather than inheriting MediaStore's sort order.
    val currentTracks = currentIds.mapNotNull { trackById[it] }
    val missingCount = currentIds.size - currentTracks.size

    Column(Modifier.fillMaxSize().padding(bottom = 84.dp)) {
        ScreenHeader(if (selected == null) "Playlists" else selected!!, p,
            onBack = { if (selected != null) selected = null else onBack() },
            trailing = {
                if (selected == null) TextButton(onClick = { name = ""; showCreate = true }) { Text("New +", color = p.accent) }
                else TextButton(onClick = { selectedToAdd = emptySet(); showAddTracks = true }) { Text("Add songs +", color = p.accent) }
            })

        if (selected == null) {
            if (playlists.isEmpty()) {
                EmptyPanel("No playlists yet", "Create a playlist, then add songs from your device library.", p, "Create playlist", { showCreate = true })
            } else {
                LazyColumn(contentPadding = PaddingValues(bottom = 20.dp)) {
                    items(playlists.keys.sortedBy { it.lowercase() }, key = { it }) { playlist ->
                        Row(Modifier.fillMaxWidth().clickable { selected = playlist }.padding(horizontal = 18.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.PlaylistPlay, null, tint = p.accent, modifier = Modifier.size(30.dp))
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text(playlist, color = p.text, fontWeight = FontWeight.SemiBold)
                                Text("${playlists[playlist]?.size ?: 0} songs", color = p.muted, fontSize = 11.sp)
                            }
                            IconButton(onClick = { renameTarget = playlist; renameValue = playlist; showRename = true }) {
                                Icon(Icons.Default.Edit, "Rename playlist", tint = p.muted)
                            }
                            IconButton(onClick = { deleteTarget = playlist; showDeleteConfirm = true }) {
                                Icon(Icons.Default.DeleteOutline, "Delete playlist", tint = p.muted)
                            }
                        }
                    }
                }
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${currentTracks.size} songs", color = p.muted)
                    if (missingCount > 0) Text("$missingCount unavailable on this device", color = p.muted, fontSize = 10.sp)
                }
                TextButton(enabled = currentTracks.isNotEmpty(), onClick = { if (currentTracks.isNotEmpty()) onPlay(currentTracks, 0) }) {
                    Text("Play playlist", color = p.accent)
                }
                IconButton(onClick = { renameTarget = selected; renameValue = selected.orEmpty(); showRename = true }) {
                    Icon(Icons.Default.Edit, "Rename", tint = p.muted)
                }
            }
            if (currentTracks.isEmpty()) {
                EmptyPanel("This playlist is empty", "Add songs from your library. Removing a song here never deletes the file from your phone.", p, "Add songs", { selectedToAdd = emptySet(); showAddTracks = true })
            } else {
                LazyColumn(contentPadding = PaddingValues(bottom = 20.dp)) {
                    itemsIndexed(currentTracks, key = { _, track -> track.id }) { index, track ->
                        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${index + 1}", color = p.muted, fontSize = 11.sp, modifier = Modifier.width(22.dp))
                            Column(Modifier.weight(1f).clickable { onPlay(currentTracks, index) }.padding(vertical = 7.dp)) {
                                Text(track.title, color = p.text, fontWeight = FontWeight.Medium, maxLines = 1)
                                Text(track.artist, color = p.muted, fontSize = 11.sp, maxLines = 1)
                            }
                            IconButton(enabled = index > 0, onClick = {
                                store.moveTrackInPlaylist(selected!!, index, index - 1); playlists = store.playlists()
                            }) { Icon(Icons.Default.ArrowUpward, "Move up", tint = if (index > 0) p.accent else p.muted.copy(alpha = .35f)) }
                            IconButton(enabled = index < currentTracks.lastIndex, onClick = {
                                store.moveTrackInPlaylist(selected!!, index, index + 1); playlists = store.playlists()
                            }) { Icon(Icons.Default.ArrowDownward, "Move down", tint = if (index < currentTracks.lastIndex) p.accent else p.muted.copy(alpha = .35f)) }
                            IconButton(onClick = {
                                store.removeTrackFromPlaylist(selected!!, track.id); playlists = store.playlists()
                            }) { Icon(Icons.Default.RemoveCircleOutline, "Remove from playlist", tint = p.muted) }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) AlertDialog(
        onDismissRequest = { showCreate = false },
        title = { Text("Create playlist") },
        text = { OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, label = { Text("Playlist name") }) },
        confirmButton = {
            TextButton(enabled = name.trim().isNotEmpty() && !playlists.containsKey(name.trim()), onClick = {
                val clean = name.trim(); store.savePlaylist(clean, emptyList()); playlists = store.playlists(); name = ""; showCreate = false
            }) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
    )

    if (showRename && renameTarget != null) AlertDialog(
        onDismissRequest = { showRename = false },
        title = { Text("Rename playlist") },
        text = { OutlinedTextField(value = renameValue, onValueChange = { renameValue = it }, singleLine = true, label = { Text("New name") }) },
        confirmButton = {
            TextButton(enabled = renameValue.trim().isNotEmpty() && (renameValue.trim() == renameTarget || !playlists.containsKey(renameValue.trim())), onClick = {
                val old = renameTarget!!; val clean = renameValue.trim()
                if (store.renamePlaylist(old, clean)) { playlists = store.playlists(); if (selected == old) selected = clean }
                renameTarget = null; showRename = false
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = { showRename = false; renameTarget = null }) { Text("Cancel") } }
    )

    if (showDeleteConfirm && deleteTarget != null) AlertDialog(
        onDismissRequest = { showDeleteConfirm = false; deleteTarget = null },
        title = { Text("Delete playlist?") },
        text = { Text("This removes the playlist only. Music files on your phone will not be deleted.") },
        confirmButton = { TextButton(onClick = {
            val target = deleteTarget!!; store.deletePlaylist(target); playlists = store.playlists()
            if (selected == target) selected = null
            deleteTarget = null; showDeleteConfirm = false
        }) { Text("Delete playlist") } },
        dismissButton = { TextButton(onClick = { showDeleteConfirm = false; deleteTarget = null }) { Text("Cancel") } }
    )

    if (showAddTracks && selected != null) {
        val available = tracks.filterNot { currentIds.contains(it.id) }
        AlertDialog(
            onDismissRequest = { showAddTracks = false },
            title = { Text("Add songs (${selectedToAdd.size} selected)") },
            text = {
                if (available.isEmpty()) Text("All available songs are already in this playlist.")
                else LazyColumn(Modifier.heightIn(max = 440.dp)) {
                    items(available, key = { it.id }) { track ->
                        Row(Modifier.fillMaxWidth().clickable {
                            selectedToAdd = if (selectedToAdd.contains(track.id)) selectedToAdd - track.id else selectedToAdd + track.id
                        }.padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = selectedToAdd.contains(track.id), onCheckedChange = { checked ->
                                selectedToAdd = if (checked) selectedToAdd + track.id else selectedToAdd - track.id
                            })
                            Column(Modifier.weight(1f).padding(start = 8.dp)) {
                                Text(track.title, color = p.text, maxLines = 1)
                                Text(track.artist, color = p.muted, fontSize = 10.sp, maxLines = 1)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(enabled = selectedToAdd.isNotEmpty(), onClick = {
                store.addTracksToPlaylist(selected!!, selectedToAdd.toList()); playlists = store.playlists(); selectedToAdd = emptySet(); showAddTracks = false
            }) { Text("Add selected") } },
            dismissButton = { TextButton(onClick = { showAddTracks = false; selectedToAdd = emptySet() }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun FolderContentsScreen(
    folder: String,
    allTracks: List<AudioTrack>,
    p: ThemePack,
    favorites: Set<Long>,
    onBack: () -> Unit,
    onFavorite: (Long) -> Unit,
    onPlay: (Int) -> Unit,
    onDelete: (AudioTrack) -> Unit,
    onEditMetadata: (AudioTrack, String, String, String) -> Unit
) {
    var folderTracks by remember(folder) { mutableStateOf<List<IndexedValue<AudioTrack>>>(emptyList()) }
    var isLoading by remember(folder) { mutableStateOf(true) }

    // Filtering a large library is CPU work; keep it off Android's main/UI thread.
    LaunchedEffect(allTracks, folder) {
        isLoading = true
        folderTracks = withContext(Dispatchers.Default) {
            allTracks.mapIndexedNotNull { index, track ->
                val belongs = if (folder == "Unknown folder") track.folderPath.isBlank() else track.folderPath == folder
                if (belongs) IndexedValue(index, track) else null
            }
        }
        isLoading = false
    }

    Column(Modifier.fillMaxSize().padding(bottom = 82.dp)) {
        ScreenHeader(folder.substringAfterLast('/').ifBlank { folder }, p, onBack = onBack)
        if (isLoading) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = p.accent, strokeWidth = 2.dp)
                Text("Loading folder…", color = p.muted, fontSize = 11.sp, modifier = Modifier.padding(start = 10.dp))
            }
        } else {
            Text("${folderTracks.size} tracks", color = p.muted, fontSize = 11.sp,
                modifier = Modifier.padding(start = 20.dp, bottom = 10.dp))
            if (folderTracks.isEmpty()) {
                EmptyPanel("Folder is empty", "No playable audio files were found in this folder.", p, "Back to folders", onBack)
            } else {
                LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(folderTracks, key = { it.value.id }) { indexed ->
                        val track = indexed.value
                        TrackRow(
                            track, p, favorites.contains(track.id),
                            { onFavorite(track.id) },
                            { onPlay(indexed.index) },
                            { onDelete(track) },
                            { title, artist, album -> onEditMetadata(track, title, artist, album) },
                            animateEntrance = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SimpleCollectionScreen(title:String, entries:List<String>, p:ThemePack,onBack:()->Unit) {
    Column(Modifier.fillMaxSize().padding(bottom=84.dp)) {
        ScreenHeader(title,p,onBack=onBack)
        entries.forEach { entry -> Row(Modifier.fillMaxWidth().padding(horizontal=20.dp,vertical=14.dp),verticalAlignment=Alignment.CenterVertically) {
            Icon(imageVector = Icons.Default.Folder, contentDescription = null, tint = p.accent)
            Text(entry,color=p.text,modifier=Modifier.padding(start=12.dp))
        } }
    }
}

@Composable
private fun EmptyPanel(title:String,body:String,p:ThemePack,action:String,onAction:()->Unit) {
    Column(Modifier.fillMaxWidth().padding(30.dp),horizontalAlignment=Alignment.CenterHorizontally) {
        Icon(Icons.Default.LibraryMusic,null,tint=p.accent,modifier=Modifier.size(46.dp))
        Spacer(Modifier.height(12.dp))
        Text(title,color=p.text,fontWeight=FontWeight.Bold,fontSize=17.sp)
        Text(body,color=p.muted,fontSize=12.sp,textAlign=androidx.compose.ui.text.style.TextAlign.Center,modifier=Modifier.padding(top=6.dp))
        Spacer(Modifier.height(12.dp))
        TextButton(onClick=onAction){Text(action,color=p.accent)}
    }
}

private fun expandSevenBandPreset(values: List<Float>): List<Float> {
    if (values.size != 7) return List(31) { 0f }
    return List(31) { index ->
        val scaled = index / 5f
        val low = scaled.toInt().coerceIn(0, 6)
        val high = (low + 1).coerceAtMost(6)
        val fraction = scaled - low
        values[low] * (1f - fraction) + values[high] * fraction
    }
}

private fun formatDuration(ms: Long): String {
    val total=(ms.coerceAtLeast(0L)/1000L).toInt()
    return "%d:%02d".format(total/60,total%60)
}
