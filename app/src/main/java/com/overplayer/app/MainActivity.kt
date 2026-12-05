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
    ThemePack("Aurora", Color(0xFF090A12), Color(0xFF151322), Color(0xFF211D31), Color(0xFFC7A5FF), Color(0xFF6D83C4),
        Color(0xFFF7F5FF), Color(0xFF85869B)),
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

    val materialColorScheme = remember(palette.bg, palette.surface, palette.card, palette.accent, palette.second, palette.text, palette.muted) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = Color.White,
            secondary = palette.second,
            onSecondary = Color.White,
            background = palette.bg,
            onBackground = palette.text,
            surface = palette.surface,
            onSurface = palette.text,
            surfaceVariant = palette.card,
            onSurfaceVariant = palette.muted,
            outline = Color.White.copy(alpha = .14f)
        )
    }
    BackHandler(enabled = drawer) { drawer = false }
    MaterialTheme(colorScheme = materialColorScheme) {
    Box(Modifier.fillMaxSize().background(palette.bg)) {
        Box(Modifier.fillMaxWidth().height(440.dp).align(Alignment.TopStart)
            .background(Brush.radialGradient(listOf(palette.accent.copy(alpha = .19f), Color.Transparent))))
        Box(Modifier.fillMaxWidth().height(520.dp).align(Alignment.CenterEnd)
            .background(Brush.radialGradient(listOf(palette.second.copy(alpha = .12f), Color.Transparent))))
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
                Screen.NOW_PLAYING -> NowPlayingScreen(trackTitle, trackArtist, activeTrack?.albumArtUri, playingNow, position, duration,
                    outputName, bluetoothOutput, palette,
                    onBack = { navigate(Screen.LIBRARY) }, onPlay = { if (playingNow) controller?.pause() else controller?.play() },
                    onNext = { controller?.seekToNextMediaItem() }, onPrevious = { controller?.seekToPreviousMediaItem() },
                    onSeek = { controller?.seekTo(it) }, onLyrics = { navigate(Screen.LYRICS) }, onQueue = { navigate(Screen.QUEUE) },
                    onEq = { navigate(Screen.EQUALIZER) }, favorite = activeTrack?.id?.let { favorites.contains(it) } == true,
                    onFavorite = { activeTrack?.id?.let { id -> toggleFavorite(id) } },
                    layoutMode = nowPlayingLayout, onLayoutMode = { mode -> nowPlayingLayout = mode; prefs.edit().putInt("now_playing_layout", mode).apply() },
                    shuffleEnabled = shuffleEnabled, onShuffle = { enabled -> shuffleEnabled = enabled; controller?.shuffleModeEnabled = enabled },
                    repeatMode = repeatMode, onRepeat = { mode -> repeatMode = mode; controller?.repeatMode = mode })
                Screen.LYRICS -> LyricsScreen(trackTitle, trackArtist, activeTrack?.albumArtUri, activeTrack?.album.orEmpty(), activeTrack?.duration ?: duration, position, palette, { navigate(Screen.NOW_PLAYING) })
                Screen.QUEUE -> QueueScreen(queue, activeTrack, palette,
                    { controller?.clearMediaItems(); queue = emptyList(); hasSelectedTrack = false; isPlaying = false; position = 0L; duration = 0L },
                    { playTrack(it, queue) }, { from, to ->
                        if (from in queue.indices && to in queue.indices && from != to) {
                            controller?.moveMediaItem(from, to)
                            queue = queue.toMutableList().apply { add(to, removeAt(from)) }
                        }
                    }, { navigate(Screen.NOW_PLAYING) }, { index ->
                        if (index in queue.indices) {
                            controller?.removeMediaItem(index)
                            queue = queue.toMutableList().apply { removeAt(index) }
                        }
                    })
                Screen.EQUALIZER -> EqualizerScreen(trackTitle, trackArtist, activeTrack?.albumArtUri, playingNow, position, duration, palette, outputName, bluetoothOutput, eqOn, { enabled ->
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
                    }, { navigate(Screen.NOW_PLAYING) }, { if (playingNow) controller?.pause() else controller?.play() },
                    { controller?.seekToNextMediaItem() }, { controller?.seekToPreviousMediaItem() })
                Screen.RECOGNITION -> RecognitionScreen(palette, recognitionStatus, micPermission, requestMic, launchRecognition, { navigate(Screen.HISTORY) })
                Screen.HISTORY -> HistoryScreen(palette, recognitionHistory, clearRecognitionHistory, { navigate(Screen.RECOGNITION) })
                Screen.SEARCH -> SearchScreen(tracks, searchQuery, { searchQuery = it }, palette, favorites,
                    { id -> toggleFavorite(id) }, { playTrack(it) }, { navigate(Screen.LIBRARY) }, requestDeleteTrack)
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
}

@Composable
private fun ScreenHeader(
    title: String,
    palette: ThemePack,
    onMenu: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {}
) {
    val subtitle = when (title) {
        "Library" -> "Your music, all in one place."
        "Folders" -> "Browse music by storage location."
        "Playing Queue" -> "Up next, just the way you like it."
        "Lyrics" -> "Follow every line, in sync."
        "Search" -> "Find the sound you’re looking for."
        "Equalizer", "31-Band Equalizer" -> "Shape every detail of your sound."
        "Music Recognition" -> "Discover what’s playing around you."
        "Recognition History" -> "Your discoveries, saved in one place."
        "Playlists" -> "Your collections, your order."
        "Choose your vibe" -> "Personalize your OverPlayer."
        else -> "YOUR MUSIC. YOUR VIBE."
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 19.dp, vertical = 10.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
            when {
                onMenu != null -> IconButton(onClick = onMenu, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Default.Menu, "Menu", tint = palette.text, modifier = Modifier.size(22.dp))
                }
                onBack != null -> IconButton(onClick = onBack, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Default.KeyboardArrowLeft, "Back", tint = palette.text, modifier = Modifier.size(27.dp))
                }
                else -> Spacer(Modifier.width(38.dp))
            }
            Text("OVERPLAYER", color = palette.accent, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold,
                letterSpacing = 3.1.sp, modifier = Modifier.weight(1f))
            trailing()
        }
        Spacer(Modifier.height(17.dp))
        Text(title, color = palette.text, fontSize = 29.sp, lineHeight = 33.sp,
            fontWeight = FontWeight.ExtraBold, letterSpacing = (-.8).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(subtitle, color = palette.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 5.dp))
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
        OutlinedTextField(value = query, onValueChange = onQuery,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 19.dp),
            placeholder = { Text("Search songs, artists, albums...", color = p.muted, fontSize = 12.sp) },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = p.accent, modifier = Modifier.size(19.dp)) },
            singleLine = true, shape = RoundedCornerShape(15.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = p.accent.copy(.72f), unfocusedBorderColor = Color.White.copy(.08f),
                focusedTextColor = p.text, unfocusedTextColor = p.text, cursorColor = p.accent,
                focusedContainerColor = p.surface.copy(.78f), unfocusedContainerColor = p.surface.copy(.58f)))
        Spacer(Modifier.height(15.dp))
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
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(when(selected) { "Songs" -> "ALL SONGS"; "Recently Added" -> "LATEST TRACKS"; "Most Played" -> "TOP PLAYED"; "Recently Played" -> "YOUR RECENT PLAYS"; else -> selected.uppercase() },
                    color = p.text, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.15.sp)
                Text(if (selected == "Songs") "Alphabetical · ${sortMode}" else "${filtered.size} tracks in this view",
                    color = p.muted, fontSize = 9.sp, modifier = Modifier.padding(top = 3.dp))
            }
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
            if (selected != "Folders" && selected != "Playlists") {
                Text(if (isFiltering) "Loading…" else "${filtered.size} tracks", color = p.muted, fontSize = 10.sp)
            }
        }
        if (!permission) EmptyPanel("Access your music", "Allow audio access to scan songs stored on this device.", p, "Grant access", requestPermission)
        else if (selected == "Folders") {
            val folderCounts = remember(tracks) {
                tracks.groupingBy { it.folderPath.ifBlank { "Unknown folder" } }.eachCount().toSortedMap()
            }
            val folderNames = remember(folderCounts, query) { folderCounts.keys.filter { it.contains(query, ignoreCase = true) } }
            Surface(Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 3.dp),
                color = p.surface.copy(.70f), shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(.06f))) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp),verticalAlignment=Alignment.CenterVertically) {
                    Icon(Icons.Default.FolderOpen,null,tint=p.accent,modifier=Modifier.size(20.dp))
                    Column(Modifier.padding(start=10.dp).weight(1f)) {
                        Text("FOLDERS ON THIS DEVICE",color=p.text,fontSize=9.sp,fontWeight=FontWeight.Bold,letterSpacing=1.1.sp)
                        Text("Browse by storage location",color=p.muted,fontSize=9.sp,modifier=Modifier.padding(top=3.dp))
                    }
                    Text("${folderNames.size}",color=p.accent,fontSize=17.sp,fontWeight=FontWeight.Bold)
                }
            }
            if (folderNames.isEmpty()) EmptyPanel("No folders found", "No audio folders match your search.", p, "Clear search", { onQuery("") })
            else LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                items(folderNames, key = { it }, contentType = { "folder" }) { group ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(Brush.horizontalGradient(listOf(p.surface.copy(.82f), p.card.copy(.38f))))
                        .border(1.dp, Color.White.copy(.06f), RoundedCornerShape(17.dp))
                        .clickable { onOpenFolder(group) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(48.dp).clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(listOf(p.accent.copy(.48f), p.second.copy(.28f)))), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Folder, null, tint = p.text, modifier = Modifier.size(25.dp))
                        }
                        Column(Modifier.padding(start = 12.dp).weight(1f)) {
                            Text(group.substringAfterLast('/').ifBlank { group }, color = p.text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(group, color = p.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 4.dp))
                        }
                        Text("${folderCounts[group] ?: 0} songs", color=p.muted, fontSize=10.sp)
                        Icon(Icons.Default.ChevronRight, null, tint = p.accent, modifier = Modifier.padding(start = 5.dp))
                    }
                }
            }
        }
        else if (selected == "Playlists") {
            PlaylistManagerScreen(tracks, p, { source, index -> onPlay(index, source) }, { onSelected("Songs") }, showHeader = false)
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
    var menuExpanded by remember(track.id) { mutableStateOf(false) }
    val rowShape = RoundedCornerShape(16.dp)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)
            .clip(rowShape)
            .background(Brush.horizontalGradient(listOf(p.surface.copy(alpha = .78f), p.card.copy(alpha = .34f))))
            .border(1.dp, Color.White.copy(alpha = .055f), rowShape)
            .then(if (animateSize) Modifier.animateContentSize(tween(180)) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
            .background(Brush.linearGradient(listOf(p.accent.copy(.48f), p.second.copy(.28f)))),
            contentAlignment = Alignment.Center) {
            if (track.albumArtUri != null) {
                AsyncImage(model = track.albumArtUri, contentDescription = "Album art", modifier = Modifier.fillMaxSize(),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop)
            } else {
                Icon(Icons.Default.MusicNote, null, tint = p.text, modifier = Modifier.size(23.dp))
            }
        }
        Column(Modifier.weight(1f).padding(horizontal = 11.dp)) {
            Text(track.title, color = p.text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.artist + if (track.album.isNotBlank()) " · ${track.album}" else "", color = p.muted,
                fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(formatDuration(track.duration), color = p.muted, fontSize = 10.sp)
            if (favorite) Icon(Icons.Default.Favorite, null, tint = p.accent, modifier = Modifier.padding(top = 4.dp).size(12.dp))
        }
        Box {
            IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Default.MoreVert, "Song options", tint = p.muted, modifier = Modifier.size(19.dp))
            }
            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                DropdownMenuItem(text = { Text(if (favorite) "Remove from favorites" else "Add to favorites") },
                    leadingIcon = { Icon(if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, null) },
                    onClick = { menuExpanded = false; onFavorite() })
                if (onEditMetadata != null) DropdownMenuItem(text = { Text("Edit song information") },
                    leadingIcon = { Icon(Icons.Default.Edit, null) }, onClick = { menuExpanded = false; openEditDialog() })
                if (onDelete != null) DropdownMenuItem(text = { Text("Delete from device") },
                    leadingIcon = { Icon(Icons.Default.DeleteOutline, null) }, onClick = { menuExpanded = false; onDelete() })
            }
        }
    }
}

@Composable
private fun NowPlayingScreen(
    title: String, artist: String, artUri: android.net.Uri?, playing: Boolean, position: Long, duration: Long,
    outputName: String, bluetoothOutput: Boolean, p: ThemePack,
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
            IconButton(onClick = onBack) { Icon(Icons.Default.KeyboardArrowDown, "Collapse", tint = p.text, modifier = Modifier.size(29.dp)) }
            Text("OVERPLAYER", color = p.accent, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold,
                letterSpacing = 2.7.sp, modifier = Modifier.weight(1f))
            IconButton(onClick = { onLayoutMode((layoutMode + 1) % 3) }) {
                Icon(Icons.Default.Layers, when (layoutMode) { 0 -> "Switch to compact layout"; 1 -> "Switch to minimal layout"; else -> "Switch to classic layout" }, tint = p.accent)
            }
            IconButton(onClick = onQueue) { Icon(Icons.Default.QueueMusic, "Playing queue", tint = p.text) }
        }
        Column(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("NOW PLAYING", color = p.accent, fontSize = 9.sp, letterSpacing = 2.2.sp, fontWeight = FontWeight.Bold)
            Text("${title}", color = p.text.copy(.96f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 5.dp))
            Text(artist, color = p.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 3.dp))
        }
        Spacer(Modifier.height(if (layoutMode == 2) 7.dp else 13.dp))
        if (layoutMode != 0) Spacer(Modifier.weight(if (layoutMode == 1) 0.19f else 0.29f))
        val coverMaxSize = when (layoutMode) { 1 -> 250.dp; 2 -> 185.dp; else -> 310.dp }
        Box(Modifier.widthIn(max = coverMaxSize).fillMaxWidth().aspectRatio(1f).align(Alignment.CenterHorizontally)
            .animateContentSize(tween(420, easing = FastOutSlowInEasing))
            .padding(horizontal = if (layoutMode == 2) 48.dp else 12.dp)
            .graphicsLayer { rotationZ = if (layoutMode == 0) coverTilt else 0f; scaleX = coverScale; scaleY = coverScale }
            .shadow(24.dp, RoundedCornerShape(if (layoutMode == 2) 22.dp else 30.dp))
            .clip(RoundedCornerShape(if (layoutMode == 2) 22.dp else 30.dp))
            .border(1.dp, Color.White.copy(.12f), RoundedCornerShape(if (layoutMode == 2) 22.dp else 30.dp))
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
        Row(Modifier.fillMaxWidth().padding(top = 5.dp),horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically) {
            Icon(if(bluetoothOutput) Icons.Default.Bluetooth else Icons.Default.Speaker,
                if(bluetoothOutput) "Bluetooth output" else "Device speaker",tint=p.accent,modifier=Modifier.size(14.dp))
            Text("${if(bluetoothOutput) "BLUETOOTH" else "DEVICE"} · $outputName",color=p.muted,fontSize=8.sp,
                letterSpacing=.7.sp,modifier=Modifier.padding(start=6.dp),maxLines=1,overflow=TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(4.dp))
        Text("SWIPE DOWN ANYWHERE TO MINIMIZE", color = p.muted.copy(.72f), fontSize = 8.sp,
            letterSpacing = 1.15.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
        Spacer(Modifier.height(8.dp))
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
    Column(modifier.fillMaxWidth().animateContentSize(tween(260)).padding(horizontal = 12.dp, vertical = 8.dp)
        .shadow(18.dp,RoundedCornerShape(19.dp)).clip(RoundedCornerShape(19.dp))
        .background(Brush.horizontalGradient(listOf(p.card.copy(.96f),p.surface.copy(.98f))))
        .border(1.dp,Color.White.copy(.12f),RoundedCornerShape(19.dp))) {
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
private fun LyricsScreen(title: String, artist: String, artUri: android.net.Uri?, album: String, duration: Long, position: Long, p: ThemePack, onBack: () -> Unit) {
    val context = LocalContext.current
    val repository = remember(context) { LyricsRepository(context.applicationContext) }
    val scope = rememberCoroutineScope()
    var result by remember(title, artist) { mutableStateOf<LyricsResult?>(null) }
    var translatedLines by remember(title, artist) { mutableStateOf<List<String?>>(emptyList()) }
    var loading by remember(title, artist) { mutableStateOf(false) }
    var translating by remember(title, artist) { mutableStateOf(false) }
    var error by remember(title, artist) { mutableStateOf<String?>(null) }
    var translationError by remember(title, artist) { mutableStateOf<String?>(null) }
    var showTranslation by remember(title, artist) { mutableStateOf(false) }
    var karaokeEnabled by remember(title, artist) { mutableStateOf(true) }
    var lyricFontSize by remember(title, artist) { mutableFloatStateOf(17f) }
    var retryToken by remember(title, artist) { mutableIntStateOf(0) }
    var optionsExpanded by remember { mutableStateOf(false) }
    var showSourceInfo by remember { mutableStateOf(false) }

    LaunchedEffect(title, artist, album, duration, retryToken) {
        loading = true
        error = null
        result = null
        translatedLines = emptyList()
        try { result = repository.find(title, artist, album, duration) }
        catch (e: Exception) { error = e.message ?: "Lyrics could not be loaded. Check your internet connection." }
        finally { loading = false }
    }
    val lines = result?.lines().orEmpty()
    val activeLine = if (karaokeEnabled) lines.indexOfLast { it.timeMs != null && it.timeMs <= position } else -1
    Column(Modifier.fillMaxSize().padding(bottom = 84.dp)) {
        ScreenHeader("Lyrics", p, onBack = onBack, trailing = {
            Box {
                IconButton(onClick = { optionsExpanded = true }) {
                    Icon(Icons.Default.MoreVert, "Lyrics options", tint = p.text)
                }
                DropdownMenu(expanded = optionsExpanded, onDismissRequest = { optionsExpanded = false }) {
                    DropdownMenuItem(text = { Text("Decrease text size") }, leadingIcon = { Icon(Icons.Default.TextDecrease,null) },
                        onClick = { lyricFontSize = (lyricFontSize - 1f).coerceAtLeast(13f); optionsExpanded = false })
                    DropdownMenuItem(text = { Text("Increase text size") }, leadingIcon = { Icon(Icons.Default.TextIncrease,null) },
                        onClick = { lyricFontSize = (lyricFontSize + 1f).coerceAtMost(23f); optionsExpanded = false })
                    DropdownMenuItem(text = { Text(if (karaokeEnabled) "Turn karaoke sync off" else "Turn karaoke sync on") },
                        leadingIcon = { Icon(Icons.Default.GraphicEq,null) }, onClick = { karaokeEnabled = !karaokeEnabled; optionsExpanded = false })
                    DropdownMenuItem(text = { Text("Search lyrics again") }, leadingIcon = { Icon(Icons.Default.Refresh,null) },
                        onClick = { retryToken++; optionsExpanded = false })
                    DropdownMenuItem(text = { Text("Lyrics source information") }, leadingIcon = { Icon(Icons.Default.Info,null) },
                        onClick = { optionsExpanded = false; showSourceInfo = true })
                }
            }
        })
        Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp).clickable(onClick = onBack),
            color = p.surface.copy(.82f), shape = RoundedCornerShape(18.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(.08f))) {
            Column(Modifier.padding(13.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(46.dp).clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(listOf(p.accent.copy(.5f),p.second.copy(.3f)))),contentAlignment=Alignment.Center) {
                        if (artUri != null) AsyncImage(model=artUri,contentDescription="Current album artwork",modifier=Modifier.fillMaxSize(),
                            contentScale=androidx.compose.ui.layout.ContentScale.Crop)
                        else Icon(Icons.Default.Album,null,tint=p.text,modifier=Modifier.size(25.dp))
                    }
                    Column(Modifier.weight(1f).padding(horizontal = 11.dp)) {
                        Text("NOW PLAYING",color=p.accent,fontSize=8.sp,fontWeight=FontWeight.Bold,letterSpacing=1.3.sp)
                        Text(title,color=p.text,fontWeight=FontWeight.Bold,fontSize=13.sp,maxLines=1,overflow=TextOverflow.Ellipsis,
                            modifier=Modifier.padding(top=3.dp))
                        Text(listOf(artist,album).filter{it.isNotBlank()}.joinToString(" · "),color=p.muted,fontSize=10.sp,
                            maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.padding(top=3.dp))
                    }
                    Icon(Icons.Default.OpenInNew,null,tint=p.accent,modifier=Modifier.size(18.dp))
                }
                val progress = if (duration > 0) (position.toFloat()/duration).coerceIn(0f,1f) else 0f
                Box(Modifier.fillMaxWidth().padding(top=11.dp).height(2.dp).clip(CircleShape).background(p.card)) {
                    Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(Brush.horizontalGradient(listOf(p.accent,p.second))))
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal=17.dp, vertical=10.dp),
            horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically) {
            Surface(Modifier.weight(1f).clickable { karaokeEnabled = !karaokeEnabled },
                color=if(karaokeEnabled) p.accent.copy(.16f) else p.surface.copy(.65f),shape=RoundedCornerShape(12.dp),
                border=androidx.compose.foundation.BorderStroke(1.dp,if(karaokeEnabled) p.accent.copy(.45f) else Color.White.copy(.06f))) {
                Row(Modifier.padding(horizontal=10.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically) {
                    Icon(Icons.Default.GraphicEq,null,tint=if(karaokeEnabled) p.accent else p.muted,modifier=Modifier.size(15.dp))
                    Text("Karaoke Sync",color=p.text,fontSize=10.sp,fontWeight=FontWeight.Medium,modifier=Modifier.padding(start=6.dp).weight(1f))
                    Text(if(karaokeEnabled) "On" else "Off",color=p.accent,fontSize=9.sp)
                }
            }
            Surface(Modifier.weight(1f).clickable {
                if (translatedLines.isNotEmpty()) showTranslation = !showTranslation
                else if (result != null && !translating) {
                    translating = true; translationError = null
                    scope.launch {
                        try { translatedLines = repository.translateLinesToPersian(result!!.lines().map { it.text }); showTranslation = translatedLines.isNotEmpty() }
                        catch (e: Exception) { translationError = e.message ?: "Translation is unavailable right now." }
                        finally { translating = false }
                    }
                }
            }, color=if(showTranslation) p.accent.copy(.16f) else p.surface.copy(.65f),shape=RoundedCornerShape(12.dp),
                border=androidx.compose.foundation.BorderStroke(1.dp,if(showTranslation) p.accent.copy(.45f) else Color.White.copy(.06f))) {
                Row(Modifier.padding(horizontal=10.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically) {
                    Icon(Icons.Default.Translate,null,tint=p.accent,modifier=Modifier.size(15.dp))
                    Text(if(translating) "Translating…" else "Translate",color=p.text,fontSize=10.sp,fontWeight=FontWeight.Medium,
                        modifier=Modifier.padding(start=6.dp).weight(1f))
                    Text(if(showTranslation) "On" else "Off",color=p.accent,fontSize=9.sp)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal=20.dp, vertical=3.dp),verticalAlignment=Alignment.CenterVertically) {
            Text(when { result?.cached == true -> "SAVED OFFLINE"; result != null -> "ONLINE LYRICS · ${result?.source}"; else -> "ONLINE-FIRST SEARCH" },
                color=p.muted,fontSize=8.sp,fontWeight=FontWeight.Bold,letterSpacing=1.05.sp,modifier=Modifier.weight(1f))
            TextButton(onClick={retryToken++},enabled=!loading) {
                Icon(Icons.Default.Refresh,null,tint=p.accent,modifier=Modifier.size(14.dp));
                Text("Search again",color=p.accent,fontSize=10.sp)
            }
        }
        when {
            loading -> Box(Modifier.fillMaxWidth().weight(1f),contentAlignment=Alignment.Center) {
                Column(horizontalAlignment=Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color=p.accent)
                    Text("Searching online lyrics…",color=p.muted,fontSize=11.sp,modifier=Modifier.padding(top=12.dp))
                }
            }
            result == null -> Column(Modifier.fillMaxWidth().weight(1f).padding(28.dp),horizontalAlignment=Alignment.CenterHorizontally,
                verticalArrangement=Arrangement.Center) {
                Icon(Icons.Default.SubtitlesOff,null,tint=p.accent,modifier=Modifier.size(45.dp))
                Spacer(Modifier.height(12.dp))
                Text("Lyrics not found",color=p.text,fontWeight=FontWeight.Bold,fontSize=18.sp)
                Text(error ?: "No verified lyrics are available for this track.",color=p.muted,fontSize=12.sp,
                    textAlign=androidx.compose.ui.text.style.TextAlign.Center)
                Text("Timed lyrics are not available for every song. We never invent missing lines.",color=p.muted,fontSize=10.sp,
                    textAlign=androidx.compose.ui.text.style.TextAlign.Center,modifier=Modifier.padding(top=10.dp))
            }
            else -> {
                val lyricListState = rememberLazyListState()
                LaunchedEffect(activeLine, lines.size) {
                    if (activeLine >= 0 && lines.isNotEmpty() && lines.any { it.timeMs != null })
                        lyricListState.animateScrollToItem(activeLine.coerceIn(0, lines.lastIndex))
                }
                LazyColumn(state=lyricListState,modifier=Modifier.fillMaxSize().padding(horizontal=17.dp),
                    horizontalAlignment=Alignment.CenterHorizontally,contentPadding=PaddingValues(bottom=24.dp)) {
                    if (lines.isEmpty()) item { Text("No lyric text was provided.",color=p.muted,modifier=Modifier.padding(24.dp)) }
                    itemsIndexed(lines) { index,line ->
                        val isActiveLine = karaokeEnabled && line.timeMs != null && index == activeLine
                        val activeWord = if(isActiveLine) line.activeWordIndex(position) else -1
                        val lyricText = remember(line,isActiveLine,activeWord,p.text) {
                            if(line.words.isEmpty()) androidx.compose.ui.text.AnnotatedString(line.text)
                            else buildAnnotatedString {
                                line.words.forEachIndexed { wordIndex,word ->
                                    if(isActiveLine && wordIndex==activeWord) withStyle(SpanStyle(color=Color(0xFFFFD54F),fontWeight=FontWeight.Bold)) { append(word.text) }
                                    else withStyle(SpanStyle(color=p.text.copy(alpha=if(isActiveLine) .95f else .66f))) { append(word.text) }
                                }
                            }
                        }
                        Column(Modifier.fillMaxWidth().padding(vertical=5.dp).clip(RoundedCornerShape(13.dp))
                            .background(if(isActiveLine) Color(0xFFFFD54F).copy(.09f) else Color.Transparent)
                            .padding(horizontal=9.dp,vertical=9.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                            Text(lyricText,color=if(isActiveLine && line.words.isEmpty()) Color(0xFFFFD54F) else p.text.copy(alpha=if(isActiveLine) 1f else .72f),
                                fontSize=(if(isActiveLine) lyricFontSize+1f else lyricFontSize).sp,
                                fontWeight=if(isActiveLine) FontWeight.Bold else FontWeight.Medium,
                                textAlign=androidx.compose.ui.text.style.TextAlign.Center,modifier=Modifier.fillMaxWidth())
                            if(showTranslation) translatedLines.getOrNull(index)?.takeIf{it.isNotBlank()}?.let { persian ->
                                Text(persian,color=p.accent,fontSize=(lyricFontSize-3f).coerceAtLeast(11f).sp,fontWeight=FontWeight.Medium,
                                    textAlign=androidx.compose.ui.text.style.TextAlign.Center,modifier=Modifier.fillMaxWidth().padding(top=5.dp))
                            }
                        }
                    }
                    if(result?.syncedLyrics.isNullOrBlank()) item {
                        Text("This source has no timed LRC. Plain lyrics are shown; karaoke sync is unavailable for this track.",
                            color=p.muted,fontSize=10.sp,textAlign=androidx.compose.ui.text.style.TextAlign.Center,modifier=Modifier.padding(vertical=14.dp))
                    }
                    if(translationError!=null) item { Text(translationError!!,color=p.muted,fontSize=10.sp,modifier=Modifier.padding(12.dp)) }
                    if(showTranslation && translatedLines.isNotEmpty()) item {
                        Text("ترجمه ماشینی است و ممکن است در بعضی خطوط در دسترس نباشد.",color=p.muted,fontSize=9.sp,
                            textAlign=androidx.compose.ui.text.style.TextAlign.Center,modifier=Modifier.fillMaxWidth().padding(top=12.dp))
                    }
                }
            }
        }
    }
    if (showSourceInfo) AlertDialog(
        onDismissRequest = { showSourceInfo = false },
        title = { Text("Lyrics source") },
        text = { Text(when {
            result?.cached == true -> "These lyrics were loaded from the local offline cache. Source: ${result?.source ?: "Unknown"}."
            result != null -> "Lyrics were retrieved online. Source: ${result?.source ?: "Unknown"}. Timed karaoke is available only when the provider supplies synchronized LRC data."
            else -> "No lyrics source is available because this track has no verified result yet."
        }) },
        confirmButton = { TextButton(onClick = { showSourceInfo = false }) { Text("Close") } }
    )
}

@Composable
private fun QueueScreen(
    queue: List<AudioTrack>, current: AudioTrack?, p: ThemePack, onClear: () -> Unit,
    onPlay: (Int) -> Unit, onMove: (Int, Int) -> Unit, onBack: () -> Unit, onRemove: (Int) -> Unit
) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val currentIndex = queue.indexOfFirst { it.id == current?.id }
    val upcoming = if (currentIndex >= 0) queue.withIndex().drop(currentIndex + 1) else queue.withIndex().toList()
    Column(Modifier.fillMaxSize().padding(bottom = 82.dp)) {
        ScreenHeader("Playing Queue", p, onBack = onBack, trailing = {
            TextButton(onClick = onClear, enabled = queue.isNotEmpty()) { Text("Clear Queue", color = p.accent, fontSize = 11.sp) }
        })
        if (queue.isNotEmpty() && current != null) {
            Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp), color = p.surface.copy(.82f),
                shape = RoundedCornerShape(19.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(.08f))) {
                Column(Modifier.padding(14.dp)) {
                    Text("NOW PLAYING", color = p.accent, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                    Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(54.dp).clip(RoundedCornerShape(13.dp))
                            .background(Brush.linearGradient(listOf(p.accent.copy(.5f), p.second.copy(.3f)))), contentAlignment = Alignment.Center) {
                            if (current.albumArtUri != null) AsyncImage(model = current.albumArtUri, contentDescription = "Current track artwork",
                                modifier = Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                            else Icon(Icons.Default.Album, null, tint = p.text, modifier = Modifier.size(27.dp))
                        }
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(current.title, color = p.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(current.artist + if (current.album.isNotBlank()) " · ${current.album}" else "", color = p.muted,
                                fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                        }
                        QueuePlayingIndicator(p)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("UP NEXT", color = p.text, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                Text("Drag to reorder · ${upcoming.size} ${if (upcoming.size == 1) "song" else "songs"}", color = p.muted, fontSize = 10.sp,
                    modifier = Modifier.padding(top = 3.dp))
            }
            Text("${queue.size} tracks", color = p.muted, fontSize = 10.sp)
        }
        if (queue.isEmpty()) EmptyPanel("Queue is empty", "Choose a song from your library to start playing.", p, "Back to Library", onBack)
        else if (upcoming.isEmpty()) EmptyPanel("You’re all caught up", "There are no more tracks after the current song.", p, "Back to Now Playing", onBack)
        else LazyColumn(contentPadding = PaddingValues(bottom = 20.dp)) {
            items(upcoming, key = { it.value.id }, contentType = { "queue-track" }) { indexed ->
                val index = indexed.index
                val track = indexed.value
                var dragOffset by remember(track.id) { mutableFloatStateOf(0f) }
                var menuExpanded by remember(track.id) { mutableStateOf(false) }
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (dragOffset != 0f) p.accent.copy(.10f) else p.surface.copy(.62f))
                    .border(1.dp, Color.White.copy(.055f), RoundedCornerShape(16.dp))
                    .graphicsLayer { translationY = dragOffset; alpha = if (dragOffset == 0f) 1f else .82f }
                    .pointerInput(track.id, index, queue.size) {
                        detectDragGestures(onDragEnd = {
                            val delta = (dragOffset / with(density) { 68.dp.toPx() }).let { kotlin.math.round(it).toInt() }
                            val target = (index + delta).coerceIn(queue.indices)
                            if (target != index) onMove(index, target)
                            dragOffset = 0f
                        }, onDragCancel = { dragOffset = 0f }, onDrag = { change, amount ->
                            change.consume(); dragOffset += amount.y
                        })
                    }.clickable { onPlay(index) }.padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.DragHandle, "Drag to reorder", tint = if (dragOffset == 0f) p.muted else p.accent)
                    Box(Modifier.padding(start = 7.dp).size(43.dp).clip(RoundedCornerShape(11.dp))
                        .background(Brush.linearGradient(listOf(p.accent.copy(.45f), p.second.copy(.28f)))), contentAlignment = Alignment.Center) {
                        if (track.albumArtUri != null) AsyncImage(model = track.albumArtUri, contentDescription = "Album art",
                            modifier = Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                        else Icon(Icons.Default.MusicNote, null, tint = p.text)
                    }
                    Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                        Text(track.title, color = p.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(track.artist, color = p.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp))
                    }
                    Text(formatDuration(track.duration), color = p.muted, fontSize = 10.sp)
                    Box {
                        IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.MoreVert, "Track options", tint = p.muted, modifier = Modifier.size(18.dp))
                        }
                        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                            DropdownMenuItem(text = { Text("Remove from queue") }, leadingIcon = { Icon(Icons.Default.RemoveCircleOutline,null) },
                                onClick = { menuExpanded = false; onRemove(index) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EqualizerScreen(
    title: String, artist: String, artUri: android.net.Uri?, playing: Boolean, position: Long, duration: Long,
    p: ThemePack, outputName: String, bluetoothOutput: Boolean,
    enabled: Boolean, onEnabled: (Boolean) -> Unit,
    advanced: Boolean, onAdvanced: (Boolean) -> Unit, bass: Float, onBass: (Float) -> Unit,
    volume: Float, onVolume: (Float) -> Unit, values: List<Float>, onValues: (List<Float>) -> Unit,
    onBack: () -> Unit, onPlay: () -> Unit, onNext: () -> Unit, onPrevious: () -> Unit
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
            detectVerticalDragGestures(onVerticalDrag = { _, amount -> dragDistance += amount },
                onDragEnd = { if (dragDistance > 70f) onBack(); dragDistance = 0f }, onDragCancel = { dragDistance = 0f })
        }.clickable(onClick = onBack), color = p.surface.copy(.82f), shape = RoundedCornerShape(18.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(.08f))) {
            Column(Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(listOf(p.accent.copy(.5f),p.second.copy(.3f)))),contentAlignment=Alignment.Center) {
                        if (artUri != null) AsyncImage(model=artUri,contentDescription="Current album cover",modifier=Modifier.fillMaxSize(),
                            contentScale=androidx.compose.ui.layout.ContentScale.Crop)
                        else Icon(Icons.Default.Album,null,tint=p.text,modifier=Modifier.size(26.dp))
                    }
                    Column(Modifier.weight(1f).padding(horizontal=10.dp)) {
                        Text("NOW PLAYING · SWIPE DOWN TO RETURN",color=p.accent,fontSize=7.sp,fontWeight=FontWeight.Bold,letterSpacing=.75.sp)
                        Text(title,color=p.text,fontWeight=FontWeight.Bold,fontSize=12.sp,maxLines=1,overflow=TextOverflow.Ellipsis,
                            modifier=Modifier.padding(top=4.dp))
                        Text(artist,color=p.muted,fontSize=10.sp,maxLines=1,overflow=TextOverflow.Ellipsis,
                            modifier=Modifier.padding(top=3.dp))
                    }
                    IconButton(onClick=onPrevious,modifier=Modifier.size(34.dp)) { Icon(Icons.Default.SkipPrevious,null,tint=p.muted) }
                    IconButton(onClick=onPlay,modifier=Modifier.size(36.dp)) {
                        Icon(if(playing) Icons.Default.PauseCircle else Icons.Default.PlayCircle,
                            if(playing) "Pause" else "Play",tint=p.accent,modifier=Modifier.size(29.dp))
                    }
                    IconButton(onClick=onNext,modifier=Modifier.size(34.dp)) { Icon(Icons.Default.SkipNext,null,tint=p.muted) }
                }
                val eqProgress = if(duration>0) (position.toFloat()/duration).coerceIn(0f,1f) else 0f
                Box(Modifier.fillMaxWidth().padding(top=10.dp).height(2.dp).clip(CircleShape).background(p.card)) {
                    Box(Modifier.fillMaxWidth(eqProgress).fillMaxHeight().background(Brush.horizontalGradient(listOf(p.accent,p.second))))
                }
                Row(Modifier.fillMaxWidth().padding(top=5.dp),horizontalArrangement=Arrangement.SpaceBetween) {
                    Text(formatDuration(position),color=p.muted,fontSize=8.sp)
                    Text(formatDuration(duration),color=p.muted,fontSize=8.sp)
                }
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
        Text("SOUND PRESETS", color = p.muted, fontSize = 9.sp, fontWeight = FontWeight.Bold,
            letterSpacing = 1.4.sp, modifier = Modifier.padding(start = 20.dp, top = 10.dp, bottom = 8.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Flat","Bass","Vocal","Rock","Pop","Jazz","Classical").forEach { preset ->
                val presetValues = when (preset) {
                    "Bass" -> listOf(8f,6f,3f,0f,0f,1f,2f)
                    "Vocal" -> listOf(-3f,-1f,3f,5f,4f,1f,0f)
                    "Rock" -> listOf(5f,3f,-1f,2f,4f,5f,4f)
                    "Pop" -> listOf(0f,3f,5f,2f,-1f,0f,1f)
                    "Jazz" -> listOf(4f,2f,-2f,2f,3f,2f,3f)
                    "Classical" -> listOf(4f,3f,2f,1f,-1f,2f,3f)
                    else -> List(7) { 0f }
                }
                Surface(Modifier.width(88.dp).clickable { onValues(expandSevenBandPreset(presetValues)) },
                    color = p.surface.copy(.78f), shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(.07f))) {
                    Text(preset, color = p.text, fontSize = 11.sp, fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(vertical = 12.dp).fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
        }
        Text(if (advanced) "31 FREQUENCY BANDS" else "7-BAND CONTROL", color = p.muted, fontSize = 9.sp,
            fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp, modifier = Modifier.padding(start = 20.dp, top = 18.dp))
        Surface(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), color = p.surface.copy(.76f),
            shape = RoundedCornerShape(18.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(.07f))) {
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
        }
        Text("Bass Boost  ${bass.toInt()}%", color=p.text, fontWeight = FontWeight.SemiBold, modifier=Modifier.padding(horizontal=20.dp, vertical = 5.dp))
        Slider(value=bass,onValueChange=onBass,valueRange=0f..100f,modifier=Modifier.padding(horizontal=16.dp),colors=SliderDefaults.colors(thumbColor=p.accent,activeTrackColor=p.accent))
        Text("Volume Boost  ${volume.toInt()}%", color=p.text, fontWeight = FontWeight.SemiBold, modifier=Modifier.padding(horizontal=20.dp, vertical = 5.dp))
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
        ScreenHeader("Music Recognition", p, onBack = onHistory, trailing = {
            TextButton(onClick = onHistory) { Text("History", color = p.accent, fontSize = 10.sp) }
        })
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            val recognitionPulse by rememberInfiniteTransition(label = "recognition_pulse").animateFloat(
                initialValue = 0.96f, targetValue = 1.04f,
                animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "recognition_scale"
            )
            Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp), color = p.surface.copy(.62f),
                shape = RoundedCornerShape(26.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(.07f))) {
                Column(Modifier.padding(horizontal = 22.dp, vertical = 23.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("OVERPLAYER SOUND ID", color = p.accent, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
                    Box(Modifier.padding(top = 17.dp).size(150.dp).graphicsLayer { scaleX = recognitionPulse; scaleY = recognitionPulse }
                        .clip(CircleShape).background(Brush.radialGradient(listOf(p.accent.copy(.38f), p.second.copy(.12f), p.bg))),
                        contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.GraphicEq, null, tint = p.accent, modifier = Modifier.size(74.dp))
                    }
                    Spacer(Modifier.height(20.dp))
                    Text("Discover what’s playing", color = p.text, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Text("Hold your phone near the music and let a recognition app identify it. Share the result back to OverPlayer to save it in your history.",
                        color = p.muted, fontSize = 11.sp, lineHeight = 16.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.padding(top = 7.dp))
                    Spacer(Modifier.height(20.dp))
                    Button(onClick = { if (!permission) requestMic() else onListen() },
                        colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = Color.White),
                        shape = RoundedCornerShape(15.dp), modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Mic, null); Spacer(Modifier.width(8.dp))
                        Text(if (permission) "Identify with installed app" else "Allow microphone")
                    }
                    Spacer(Modifier.height(12.dp))
                    AnimatedContent(targetState = message, transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                        label = "recognition_status") { status ->
                        Text(status, color = p.muted, fontSize = 10.sp, lineHeight = 14.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                    Text("Shazam is preferred. Google is used when Shazam is unavailable. Results are saved only after you share them to OverPlayer.",
                        color = p.muted, fontSize = 9.sp, lineHeight = 13.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.padding(top = 12.dp))
                }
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
                    Surface(color=p.surface.copy(.78f),shape=RoundedCornerShape(17.dp),modifier=Modifier.fillMaxWidth(),
                        border=androidx.compose.foundation.BorderStroke(1.dp,Color.White.copy(.07f))) {
                        Row(Modifier.padding(14.dp),verticalAlignment=Alignment.Top) {
                            Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp))
                                .background(Brush.linearGradient(listOf(p.accent.copy(.48f),p.second.copy(.28f)))),contentAlignment=Alignment.Center) {
                                Icon(Icons.Default.GraphicEq,null,tint=p.text)
                            }
                            Column(Modifier.padding(start=12.dp).weight(1f), verticalArrangement=Arrangement.spacedBy(5.dp)) {
                                Text(record.title,color=p.text,fontWeight=FontWeight.SemiBold,fontSize=14.sp)
                                Text(record.details,color=p.muted,fontSize=11.sp)
                                Text(java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM,java.text.DateFormat.SHORT).format(java.util.Date(record.timestamp)),color=p.accent,fontSize=9.sp)
                                if (record.sharedText.isNotBlank()) Text(record.sharedText,color=p.muted,fontSize=10.sp,maxLines=3,overflow=TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchScreen(
    tracks: List<AudioTrack>, query: String, onQuery: (String)->Unit, p: ThemePack, favorites: Set<Long>,
    onFavorite:(Long)->Unit, onPlay:(Int)->Unit, onBack:()->Unit, onDelete:(AudioTrack)->Unit
) {
    var found by remember { mutableStateOf<List<IndexedValue<AudioTrack>>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    LaunchedEffect(tracks, query) {
        searching = true
        found = withContext(Dispatchers.Default) {
            if (query.isBlank()) emptyList() else tracks.withIndex().filter {
                "${it.value.title} ${it.value.artist} ${it.value.album}".contains(query, true)
            }
        }
        searching = false
    }
    Column(Modifier.fillMaxSize().padding(bottom=84.dp)) {
        ScreenHeader("Search",p,onBack=onBack)
        OutlinedTextField(query,onQuery,modifier=Modifier.fillMaxWidth().padding(horizontal=18.dp),
            placeholder={Text("Songs, artists, albums...",color=p.muted,fontSize=12.sp)},
            leadingIcon={Icon(Icons.Default.Search,null,tint=p.accent)},singleLine=true,shape=RoundedCornerShape(15.dp),
            colors=OutlinedTextFieldDefaults.colors(focusedTextColor=p.text,unfocusedTextColor=p.text,
                focusedBorderColor=p.accent,unfocusedBorderColor=Color.White.copy(.08f),cursorColor=p.accent,
                focusedContainerColor=p.surface.copy(.78f),unfocusedContainerColor=p.surface.copy(.55f)))
        Row(Modifier.fillMaxWidth().padding(horizontal=20.dp, vertical=15.dp), verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(if (query.isBlank()) "START EXPLORING" else "SEARCH RESULTS", color=p.text, fontSize=10.sp,
                    fontWeight=FontWeight.Bold, letterSpacing=1.35.sp)
                Text(if (query.isBlank()) "Find a song, artist or album from your library." else "${found.size} matching tracks",
                    color=p.muted,fontSize=10.sp,modifier=Modifier.padding(top=4.dp))
            }
            if (searching) CircularProgressIndicator(modifier=Modifier.size(16.dp),color=p.accent,strokeWidth=1.7.dp)
        }
        when {
            query.isBlank() -> Column(Modifier.fillMaxWidth().padding(horizontal=16.dp)) {
                Surface(color=p.surface.copy(.72f),shape=RoundedCornerShape(18.dp),
                    border=androidx.compose.foundation.BorderStroke(1.dp,Color.White.copy(.06f))) {
                    Column(Modifier.padding(17.dp)) {
                        Text("YOUR MUSIC, ONE SEARCH AWAY",color=p.accent,fontSize=9.sp,fontWeight=FontWeight.Bold,letterSpacing=1.4.sp)
                        Text("Search across your songs, artists and albums",color=p.text,fontSize=15.sp,fontWeight=FontWeight.SemiBold,
                            modifier=Modifier.padding(top=8.dp))
                        Text("Start typing above and your matching tracks will appear here.",color=p.muted,fontSize=11.sp,
                            modifier=Modifier.padding(top=5.dp))
                    }
                }
                Text("QUICK TIPS",color=p.muted,fontSize=9.sp,fontWeight=FontWeight.Bold,letterSpacing=1.3.sp,
                    modifier=Modifier.padding(start=4.dp,top=20.dp,bottom=9.dp))
                listOf("Search by song title", "Find tracks by artist", "Search album names").forEachIndexed { index, label ->
                    Row(Modifier.fillMaxWidth().padding(vertical=4.dp).clip(RoundedCornerShape(13.dp))
                        .background(p.surface.copy(.52f)).padding(12.dp),verticalAlignment=Alignment.CenterVertically) {
                        Icon(when(index){0->Icons.Default.MusicNote;1->Icons.Default.Person;else->Icons.Default.Album},null,tint=p.accent)
                        Text(label,color=p.text,fontSize=11.sp,modifier=Modifier.padding(start=11.dp))
                    }
                }
            }
            searching -> Box(Modifier.fillMaxWidth().weight(1f),contentAlignment=Alignment.Center) {
                CircularProgressIndicator(color=p.accent)
            }
            found.isEmpty() -> EmptyPanel("No matching tracks", "Try another title, artist or album name.", p, "Clear search", { onQuery("") })
            else -> LazyColumn(contentPadding=PaddingValues(bottom=20.dp)) {
                items(found,key={it.value.id},contentType={"search-track"}) { pair ->
                    TrackRow(pair.value,p,favorites.contains(pair.value.id),{onFavorite(pair.value.id)},
                        {onPlay(pair.index)}, {onDelete(pair.value)}, animateEntrance=false)
                }
            }
        }
    }
}

@Composable
private fun ThemeScreen(p: ThemePack, selected: String, onSelect:(String)->Unit, onBack:()->Unit) {
    Column(Modifier.fillMaxSize().padding(bottom=24.dp)) {
        ScreenHeader("Choose your vibe",p,onBack=onBack)
        Text("PERSONALIZE YOUR OVERPLAYER",color=p.muted,fontSize=9.sp,fontWeight=FontWeight.Bold,
            letterSpacing=1.55.sp,modifier=Modifier.padding(horizontal=20.dp,vertical=5.dp))
        Text("Choose a palette. The entire player follows your selection.",color=p.muted,fontSize=11.sp,
            modifier=Modifier.padding(horizontal=20.dp))
        LazyColumn(contentPadding=PaddingValues(start=14.dp,end=14.dp,top=12.dp,bottom=24.dp),
            verticalArrangement=Arrangement.spacedBy(10.dp)) {
            items(themes.chunked(2)) { pair ->
                Row(horizontalArrangement=Arrangement.spacedBy(10.dp),modifier=Modifier.fillMaxWidth()) {
                    pair.forEach { theme ->
                        val chosen = selected == theme.name
                        val shape = RoundedCornerShape(18.dp)
                        Column(Modifier.weight(1f).clip(shape)
                            .background(Brush.verticalGradient(listOf(theme.surface,theme.bg)))
                            .border(if(chosen) 2.dp else 1.dp,if(chosen) theme.accent else Color.White.copy(.08f),shape)
                            .clickable { onSelect(theme.name) }.padding(12.dp)) {
                            Row(verticalAlignment=Alignment.CenterVertically) {
                                Text(theme.name,color=theme.text,fontWeight=FontWeight.Bold,fontSize=12.sp,modifier=Modifier.weight(1f))
                                if(chosen) Icon(Icons.Default.CheckCircle,null,tint=theme.accent,modifier=Modifier.size(18.dp))
                            }
                            Row(Modifier.fillMaxWidth().padding(top=12.dp).clip(RoundedCornerShape(11.dp))
                                .background(theme.card).padding(8.dp),verticalAlignment=Alignment.CenterVertically) {
                                Box(Modifier.size(28.dp).clip(RoundedCornerShape(8.dp))
                                    .background(Brush.linearGradient(listOf(theme.accent,theme.second))))
                                Column(Modifier.weight(1f).padding(start=8.dp)) {
                                    Box(Modifier.fillMaxWidth(.72f).height(5.dp).clip(CircleShape).background(theme.text.copy(.85f)))
                                    Box(Modifier.fillMaxWidth(.48f).padding(top=5.dp).height(4.dp).clip(CircleShape).background(theme.muted.copy(.7f)))
                                }
                                Box(Modifier.size(23.dp).clip(CircleShape).background(theme.accent))
                            }
                            Row(Modifier.padding(top=10.dp),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                                listOf(theme.bg,theme.surface,theme.card,theme.accent,theme.second).forEach { color ->
                                    Box(Modifier.weight(1f).height(7.dp).clip(RoundedCornerShape(5.dp)).background(color))
                                }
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
    Box(Modifier.fillMaxSize().background(Color.Black.copy(.58f)).clickable(onClick=onClose)) {
        Column(Modifier.fillMaxHeight().fillMaxWidth(.84f).align(Alignment.CenterStart)
            .clip(RoundedCornerShape(topEnd=26.dp,bottomEnd=26.dp))
            .background(Brush.verticalGradient(listOf(p.surface,p.bg)))
            .border(width=1.dp,color=Color.White.copy(.08f),shape=RoundedCornerShape(topEnd=26.dp,bottomEnd=26.dp))
            .clickable {}.padding(horizontal=18.dp, vertical=22.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Box(Modifier.size(50.dp).clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(p.accent,p.second))),contentAlignment=Alignment.Center) {
                    Icon(Icons.Default.GraphicEq,null,tint=Color.White,modifier=Modifier.size(27.dp))
                }
                Column(Modifier.padding(start=12.dp).weight(1f)) {
                    Text("OVERPLAYER",color=p.accent,fontSize=11.sp,fontWeight=FontWeight.ExtraBold,letterSpacing=2.3.sp)
                    Text("Your music space",color=p.text,fontSize=18.sp,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=3.dp))
                    Text("YOUR SOUND. YOUR SPACE.",color=p.muted,fontSize=8.sp,letterSpacing=1.25.sp,modifier=Modifier.padding(top=3.dp))
                }
            }
            Spacer(Modifier.height(27.dp))
            Text("PLAYBACK",color=p.muted,fontSize=9.sp,fontWeight=FontWeight.Bold,letterSpacing=1.7.sp,
                modifier=Modifier.padding(start=8.dp,bottom=8.dp))
            val playback = listOf(
                Triple("Now Playing",Screen.NOW_PLAYING,Icons.Default.PlayCircle),
                Triple("Library",Screen.LIBRARY,Icons.Default.LibraryMusic),
                Triple("Lyrics",Screen.LYRICS,Icons.Default.Subtitles),
                Triple("Playing Queue",Screen.QUEUE,Icons.Default.QueueMusic),
                Triple("Equalizer",Screen.EQUALIZER,Icons.Default.Equalizer)
            )
            playback.forEachIndexed { index, entry ->
                DrawerEntry(entry.first,entry.second,entry.third,p,index,onNavigate)
            }
            Spacer(Modifier.height(13.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(.08f)))
            Spacer(Modifier.height(16.dp))
            Text("DISCOVER",color=p.muted,fontSize=9.sp,fontWeight=FontWeight.Bold,letterSpacing=1.7.sp,
                modifier=Modifier.padding(start=8.dp,bottom=8.dp))
            val discover = listOf(
                Triple("Music Recognition",Screen.RECOGNITION,Icons.Default.GraphicEq),
                Triple("Recognition History",Screen.HISTORY,Icons.Default.History),
                Triple("Theme",Screen.THEMES,Icons.Default.Palette)
            )
            discover.forEachIndexed { index, entry -> DrawerEntry(entry.first,entry.second,entry.third,p,index+5,onNavigate) }
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(p.card.copy(.42f)).padding(13.dp),
                verticalAlignment=Alignment.CenterVertically) {
                Icon(Icons.Default.Favorite,null,tint=p.accent,modifier=Modifier.size(16.dp))
                Text("Made for the love of music",color=p.muted,fontSize=10.sp,modifier=Modifier.padding(start=9.dp).weight(1f))
                Text("✦",color=p.accent)
            }
        }
    }
}

@Composable
private fun DrawerEntry(label:String,target:Screen,icon: androidx.compose.ui.graphics.vector.ImageVector,p:ThemePack,index:Int,onNavigate:(Screen)->Unit) {
    var itemVisible by remember(target) { mutableStateOf(false) }
    LaunchedEffect(target) { delay(index * 28L); itemVisible = true }
    AnimatedVisibility(visible=itemVisible,enter=fadeIn(tween(160))+slideInHorizontally(tween(190)){ -it/7 }) {
        Row(Modifier.fillMaxWidth().padding(vertical=3.dp).clip(RoundedCornerShape(14.dp))
            .background(p.surface.copy(.44f)).clickable { onNavigate(target) }
            .padding(horizontal=12.dp,vertical=13.dp),verticalAlignment=Alignment.CenterVertically) {
            Box(Modifier.size(32.dp).clip(RoundedCornerShape(10.dp))
                .background(Brush.linearGradient(listOf(p.accent.copy(.25f),p.second.copy(.16f)))),contentAlignment=Alignment.Center) {
                Icon(icon,null,tint=p.accent,modifier=Modifier.size(18.dp))
            }
            Text(label,color=p.text,fontWeight=FontWeight.Medium,fontSize=12.sp,modifier=Modifier.padding(start=12.dp).weight(1f))
            Icon(Icons.Default.ChevronRight,null,tint=p.muted,modifier=Modifier.size(18.dp))
        }
    }
}

@Composable
private fun PlaylistManagerScreen(tracks: List<AudioTrack>, p: ThemePack, onPlay: (List<AudioTrack>, Int) -> Unit, onBack: () -> Unit, showHeader: Boolean = true) {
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

    Column(Modifier.fillMaxSize().padding(bottom = if (showHeader) 84.dp else 0.dp)) {
        if (showHeader) {
            ScreenHeader(if (selected == null) "Playlists" else selected!!, p,
                onBack = { if (selected != null) selected = null else onBack() },
                trailing = {
                    if (selected == null) TextButton(onClick = { name = ""; showCreate = true }) { Text("New +", color = p.accent) }
                    else TextButton(onClick = { selectedToAdd = emptySet(); showAddTracks = true }) { Text("Add songs +", color = p.accent) }
                })
        } else {
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 7.dp),verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if(selected==null) "YOUR PLAYLISTS" else selected!!,color=p.text,fontSize=11.sp,fontWeight=FontWeight.Bold,letterSpacing=1.2.sp)
                    if(selected==null) Text("Organize the music you love.",color=p.muted,fontSize=10.sp,modifier=Modifier.padding(top=3.dp))
                }
                if (selected == null) TextButton(onClick = { name = ""; showCreate = true }) { Text("New +", color = p.accent) }
                else TextButton(onClick = { selectedToAdd = emptySet(); showAddTracks = true }) { Text("Add songs +", color = p.accent) }
            }
        }

        if (selected == null) {
            if (playlists.isEmpty()) {
                EmptyPanel("No playlists yet", "Create a playlist, then add songs from your device library.", p, "Create playlist", { showCreate = true })
            } else {
                LazyColumn(contentPadding = PaddingValues(bottom = 20.dp)) {
                    items(playlists.keys.sortedBy { it.lowercase() }, key = { it }) { playlist ->
                        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(17.dp)).background(p.surface.copy(.76f))
                            .border(1.dp,Color.White.copy(.06f),RoundedCornerShape(17.dp))
                            .clickable { selected = playlist }.padding(12.dp),verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(49.dp).clip(RoundedCornerShape(14.dp))
                                .background(Brush.linearGradient(listOf(p.accent.copy(.5f),p.second.copy(.3f)))),contentAlignment=Alignment.Center) {
                                Icon(Icons.Default.PlaylistPlay,null,tint=p.text,modifier=Modifier.size(28.dp))
                            }
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text(playlist, color = p.text, fontWeight = FontWeight.SemiBold,fontSize=13.sp)
                                Text("${playlists[playlist]?.size ?: 0} songs", color = p.muted, fontSize = 10.sp,modifier=Modifier.padding(top=4.dp))
                            }
                            IconButton(onClick = { renameTarget = playlist; renameValue = playlist; showRename = true }) {
                                Icon(Icons.Default.Edit, "Rename playlist", tint = p.muted,modifier=Modifier.size(18.dp))
                            }
                            IconButton(onClick = { deleteTarget = playlist; showDeleteConfirm = true }) {
                                Icon(Icons.Default.DeleteOutline, "Delete playlist", tint = p.muted,modifier=Modifier.size(18.dp))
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
                        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 3.dp)
                            .clip(RoundedCornerShape(15.dp)).background(p.surface.copy(.62f))
                            .border(1.dp,Color.White.copy(.05f),RoundedCornerShape(15.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${index + 1}", color = p.accent, fontSize = 10.sp, fontWeight=FontWeight.Bold, modifier = Modifier.width(22.dp))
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
    var folderQuery by remember(folder) { mutableStateOf("") }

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
    var visibleTracks by remember(folder) { mutableStateOf<List<IndexedValue<AudioTrack>>>(emptyList()) }
    LaunchedEffect(folderTracks, folderQuery) {
        visibleTracks = withContext(Dispatchers.Default) {
            if (folderQuery.isBlank()) folderTracks else folderTracks.filter {
                "${it.value.title} ${it.value.artist} ${it.value.album}".contains(folderQuery, ignoreCase = true)
            }
        }
    }

    Column(Modifier.fillMaxSize().padding(bottom = 82.dp)) {
        ScreenHeader(folder.substringAfterLast('/').ifBlank { folder }, p, onBack = onBack)
        Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            color = p.surface.copy(.78f), shape = RoundedCornerShape(18.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(.07f))) {
            Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).clip(RoundedCornerShape(14.dp))
                    .background(Brush.linearGradient(listOf(p.accent.copy(.52f), p.second.copy(.30f)))), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Folder, null, tint = p.text, modifier = Modifier.size(26.dp))
                }
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text("FOLDER COLLECTION", color = p.accent, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
                    Text("${if (isLoading) "Loading" else folderTracks.size} tracks", color = p.text, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp))
                    Text(folder, color = p.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 3.dp))
                }
                if (!isLoading && folderTracks.isNotEmpty()) {
                    IconButton(onClick = { onPlay(0) }) {
                        Icon(Icons.Default.PlayCircle, "Play folder", tint = p.accent, modifier = Modifier.size(30.dp))
                    }
                }
            }
        }
        OutlinedTextField(folderQuery, { folderQuery = it }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp),
            placeholder = { Text("Search in this folder", color = p.muted, fontSize = 12.sp) },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = p.accent) }, singleLine = true,
            shape = RoundedCornerShape(14.dp), colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = p.accent, unfocusedBorderColor = Color.White.copy(.08f),
                focusedTextColor = p.text, unfocusedTextColor = p.text, cursorColor = p.accent,
                focusedContainerColor = p.surface.copy(.7f), unfocusedContainerColor = p.surface.copy(.52f)))
        when {
            isLoading -> Row(Modifier.fillMaxWidth().padding(vertical = 32.dp), horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(19.dp), color = p.accent, strokeWidth = 2.dp)
                Text("Preparing folder contents…", color = p.muted, fontSize = 11.sp, modifier = Modifier.padding(start = 10.dp))
            }
            visibleTracks.isEmpty() -> EmptyPanel("No music in this folder", "Try another search or return to your folders.", p, "Back to folders", onBack)
            else -> LazyColumn(contentPadding = PaddingValues(top = 2.dp, bottom = 22.dp)) {
                items(visibleTracks, key = { it.value.id }, contentType = { "folder-track" }) { indexed ->
                    val track = indexed.value
                    TrackRow(track, p, favorites.contains(track.id), { onFavorite(track.id) },
                        { onPlay(indexed.index) }, { onDelete(track) },
                        { title, artist, album -> onEditMetadata(track, title, artist, album) }, animateEntrance = false)
                }
            }
        }
    }
}

@Composable
private fun SimpleCollectionScreen(title:String, entries:List<String>, p:ThemePack,onBack:()->Unit) {
    Column(Modifier.fillMaxSize().padding(bottom=84.dp)) {
        ScreenHeader(title,p,onBack=onBack)
        if (entries.isEmpty()) EmptyPanel("Nothing here yet", "Your ${title.lowercase()} collection will appear here.", p, "Back", onBack)
        else LazyColumn(contentPadding = PaddingValues(bottom = 20.dp)) {
            items(entries, key = { it }) { entry ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(16.dp)).background(p.surface.copy(.72f))
                    .border(1.dp, Color.White.copy(.06f), RoundedCornerShape(16.dp))
                    .padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(13.dp))
                        .background(Brush.linearGradient(listOf(p.accent.copy(.5f), p.second.copy(.28f)))), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Folder, null, tint = p.text)
                    }
                    Text(entry.substringAfterLast('/').ifBlank { entry }, color=p.text, fontWeight=FontWeight.Medium,
                        modifier=Modifier.padding(start=12.dp).weight(1f), maxLines=1, overflow=TextOverflow.Ellipsis)
                    Icon(Icons.Default.ChevronRight, null, tint=p.muted)
                }
            }
        }
    }
}

@Composable
private fun EmptyPanel(title:String,body:String,p:ThemePack,action:String,onAction:()->Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal=20.dp, vertical=26.dp)
        .clip(RoundedCornerShape(22.dp)).background(p.surface.copy(.62f))
        .border(1.dp,Color.White.copy(.07f),RoundedCornerShape(22.dp)).padding(24.dp),
        horizontalAlignment=Alignment.CenterHorizontally) {
        Box(Modifier.size(62.dp).clip(RoundedCornerShape(19.dp))
            .background(Brush.linearGradient(listOf(p.accent.copy(.35f),p.second.copy(.2f)))),contentAlignment=Alignment.Center) {
            Icon(Icons.Default.LibraryMusic,null,tint=p.accent,modifier=Modifier.size(31.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(title,color=p.text,fontWeight=FontWeight.Bold,fontSize=17.sp,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
        Text(body,color=p.muted,fontSize=11.sp,lineHeight=16.sp,textAlign=androidx.compose.ui.text.style.TextAlign.Center,
            modifier=Modifier.padding(top=7.dp))
        Spacer(Modifier.height(12.dp))
        Button(onClick=onAction,colors=ButtonDefaults.buttonColors(containerColor=p.accent,contentColor=Color.White),
            shape=RoundedCornerShape(13.dp)) { Text(action,fontSize=11.sp,fontWeight=FontWeight.SemiBold) }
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
