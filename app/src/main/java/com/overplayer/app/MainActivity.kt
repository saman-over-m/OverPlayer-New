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
import android.os.Environment
import android.os.StatFs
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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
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
    val accent: Color, val second: Color, val glow: Color, val line: Color,
    val text: Color = Color(0xFFF4F5FC), val muted: Color = Color(0xFFA6ADC2)
)
private fun mixColor(base: Color, tint: Color, amount: Float): Color {
    val t = amount.coerceIn(0f, 1f)
    return Color(
        red = base.red * (1f - t) + tint.red * t,
        green = base.green * (1f - t) + tint.green * t,
        blue = base.blue * (1f - t) + tint.blue * t,
        alpha = base.alpha * (1f - t) + tint.alpha * t
    )
}

private val themes = listOf(
    ThemePack("Aurora", Color(0xFF090A12), Color(0xFF171426), Color(0xFF202039), Color(0xFFC7A5FF), Color(0xFF55C9DF), Color(0xFF8D62DB), Color(0x24FFFFFFL), Color(0xFFF7F5FF), Color(0xFFB9B4CA)),
    ThemePack("Ocean", Color(0xFF090A12), Color(0xFF10232D), Color(0xFF1B3440), Color(0xFF62E6DB), Color(0xFF55A9F5), Color(0xFF087EAE), Color(0x448BE7E0L), Color(0xFFEFFFFF), Color(0xFFB3D0D5)),
    ThemePack("Sunset", Color(0xFF090A12), Color(0xFF2B1B25), Color(0xFF3A2530), Color(0xFFFFB477), Color(0xFFFF7185), Color(0xFFE45C55), Color(0x44FFC2A0L), Color(0xFFFFF8F1), Color(0xFFE0C0B8)),
    ThemePack("Rose", Color(0xFF090A12), Color(0xFF2A192B), Color(0xFF3B2540), Color(0xFFFF9BD0), Color(0xFFC3A0FF), Color(0xFFD94F9B), Color(0x44F7A8D9L), Color(0xFFFFF5FC), Color(0xFFD9BBD1)),
    ThemePack("Emerald", Color(0xFF090A12), Color(0xFF14271F), Color(0xFF20372C), Color(0xFF83E8B0), Color(0xFFC0E879), Color(0xFF159B75), Color(0x449BE8B0L), Color(0xFFF2FFF6), Color(0xFFB9D2C2)),
    ThemePack("Midnight", Color(0xFF090A12), Color(0xFF171D36), Color(0xFF252D4B), Color(0xFFA9BAFF), Color(0xFF8C9CFF), Color(0xFF5269C9), Color(0x44AABAFFL), Color(0xFFF4F6FF), Color(0xFFBAC3E0)),
    ThemePack("Amber", Color(0xFF090A12), Color(0xFF2A2117), Color(0xFF3A2F20), Color(0xFFFFD27A), Color(0xFFFF9E62), Color(0xFFC47724), Color(0x44F4D28AL), Color(0xFFFFFAF0), Color(0xFFDDC9A8)),
    ThemePack("Arctic", Color(0xFF090A12), Color(0xFF172632), Color(0xFF243846), Color(0xFFA8E8FF), Color(0xFF9BBAFF), Color(0xFF579BDC), Color(0x44A8E8FFL), Color(0xFFF4FBFF), Color(0xFFBFD3DF)),
    ThemePack("Cyberpunk", Color(0xFF090A12), Color(0xFF160D25), Color(0xFF2B1839), Color(0xFFFF4FD8), Color(0xFF39E7FF), Color(0xFFA52BCB), Color(0x44FF75E0L), Color(0xFFFFF5FF), Color(0xFFCBB8D9)),
    ThemePack("Crimson", Color(0xFF090A12), Color(0xFF260F1B), Color(0xFF391827), Color(0xFFFF657A), Color(0xFFFFAD75), Color(0xFFB51F45), Color(0x44FF7187L), Color(0xFFFFF4F5), Color(0xFFD9B8C0)),
    ThemePack("Ultraviolet", Color(0xFF090A12), Color(0xFF171027), Color(0xFF2A1D40), Color(0xFFBD8CFF), Color(0xFF6E7BFF), Color(0xFF7040C8), Color(0x44B18AFFL), Color(0xFFF8F4FF), Color(0xFFC5B9DD)),
    ThemePack("Graphite", Color(0xFF090A12), Color(0xFF111923), Color(0xFF263440), Color(0xFFD4E0EF), Color(0xFF7E9BB8), Color(0xFF536B83), Color(0x38B6C9DCL), Color(0xFFF4F8FC), Color(0xFFB1BFCC)),
    ThemePack("Sapphire", Color(0xFF090A12), Color(0xFF0C1A32), Color(0xFF1A2E4B), Color(0xFF5DA9FF), Color(0xFF45E0E8), Color(0xFF205FBD), Color(0x4465B5FFL), Color(0xFFF1F7FF), Color(0xFFB4C8E2)),
    ThemePack("Toxic", Color(0xFF090A12), Color(0xFF142016), Color(0xFF263827), Color(0xFFB7F34A), Color(0xFF28D6A0), Color(0xFF4B9D32), Color(0x40B7F34AL), Color(0xFFF5FFF1), Color(0xFFBFD2B8)),
    ThemePack("Plasma", Color(0xFF090A12), Color(0xFF211126), Color(0xFF38203B), Color(0xFFFF75A8), Color(0xFFA77BFF), Color(0xFFBD3E9C), Color(0x44FF8DC0L), Color(0xFFFFF5FC), Color(0xFFD6B9D0)),
    ThemePack("Copper", Color(0xFF090A12), Color(0xFF21150F), Color(0xFF38251D), Color(0xFFF0A36B), Color(0xFFD76D54), Color(0xFFA95431), Color(0x44E99A68L), Color(0xFFFFF7F0), Color(0xFFD5BDAC))
)

private fun Modifier.approvedOverPlayerBackground(p: ThemePack): Modifier = this.drawBehind {
    drawRect(p.bg)
    drawRect(
        Brush.radialGradient(
            colors = listOf(p.glow.copy(alpha = .40f), Color.Transparent),
            center = Offset(size.width * 0.12f, 0f),
            radius = size.width * 1.05f
        )
    )
    drawRect(
        Brush.radialGradient(
            colors = listOf(p.second.copy(alpha = .33f), Color.Transparent),
            center = Offset(size.width, size.height * 0.48f),
            radius = size.width * 0.92f
        )
    )
}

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
        glow = animateColorAsState(targetPalette.glow, tween(420, easing = FastOutSlowInEasing), label = "theme_glow").value,
        line = animateColorAsState(targetPalette.line, tween(420, easing = FastOutSlowInEasing), label = "theme_line").value,
        text = animateColorAsState(targetPalette.text, tween(420, easing = FastOutSlowInEasing), label = "theme_text").value,
        muted = animateColorAsState(targetPalette.muted, tween(420, easing = FastOutSlowInEasing), label = "theme_muted").value
    )
    var screen by remember { mutableStateOf(Screen.LIBRARY) }
    var previousScreen by remember { mutableStateOf(Screen.LIBRARY) }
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
    var bass by remember { mutableFloatStateOf(prefs.getFloat("eq_bass", 50f).coerceIn(0f, 100f)) }
    var volume by remember { mutableFloatStateOf(prefs.getFloat("eq_volume", 100f).coerceIn(50f, 150f)) }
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

    fun navigate(target: Screen) {
        if (target == Screen.THEMES && screen != Screen.THEMES) previousScreen = screen
        screen = target
        drawer = false
    }

    BackHandler(enabled = drawer) { drawer = false }
    Box(Modifier.fillMaxSize().approvedOverPlayerBackground(palette)) {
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
                    { id -> toggleFavorite(id) }, { index, source -> playTrack(index, source) }, { searchQuery = query; navigate(Screen.SEARCH) },
                    { folder -> selectedFolder = folder; navigate(Screen.FOLDER_CONTENTS) },
                    { drawer = true }, { navigate(Screen.EQUALIZER) }, refreshTracks, audioPermission, requestAudio, requestDeleteTrack, requestEditMetadata)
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
                Screen.NOW_PLAYING -> NowPlayingScreen(trackTitle, trackArtist, activeTrack?.album.orEmpty(), activeTrack?.albumArtUri, playingNow, position, duration, palette,
                    onMenu = { drawer = true }, onBack = { navigate(Screen.LIBRARY) }, onPlay = { if (playingNow) controller?.pause() else controller?.play() },
                    onNext = { controller?.seekToNextMediaItem() }, onPrevious = { controller?.seekToPreviousMediaItem() },
                    onSeek = { controller?.seekTo(it) }, onLyrics = { navigate(Screen.LYRICS) }, onQueue = { navigate(Screen.QUEUE) },
                    onEq = { navigate(Screen.EQUALIZER) }, favorite = activeTrack?.id?.let { favorites.contains(it) } == true,
                    onFavorite = { activeTrack?.id?.let { id -> toggleFavorite(id) } },
                    layoutMode = nowPlayingLayout, onLayoutMode = { mode -> nowPlayingLayout = mode; prefs.edit().putInt("now_playing_layout", mode).apply() },
                    shuffleEnabled = shuffleEnabled, onShuffle = { enabled -> shuffleEnabled = enabled; controller?.shuffleModeEnabled = enabled },
                    repeatMode = repeatMode, onRepeat = { mode -> repeatMode = mode; controller?.repeatMode = mode })
                Screen.LYRICS -> LyricsScreen(trackTitle, trackArtist, activeTrack?.album.orEmpty(), activeTrack?.albumArtUri, activeTrack?.duration ?: duration, position, palette, { navigate(Screen.NOW_PLAYING) })
                Screen.QUEUE -> QueueScreen(queue, activeTrack, palette,
                    {
                        val activeQueueIndex = queue.indexOfFirst { it.id == activeTrack?.id }
                        if (activeQueueIndex >= 0) {
                            for (index in queue.lastIndex downTo (activeQueueIndex + 1)) controller?.removeMediaItem(index)
                            queue = queue.take(activeQueueIndex + 1)
                        } else {
                            controller?.clearMediaItems()
                            queue = emptyList()
                            hasSelectedTrack = false
                            isPlaying = false
                            position = 0L
                            duration = 0L
                        }
                    },
                    { playTrack(it, queue) }, { from, to ->
                        if (from in queue.indices && to in queue.indices && from != to) {
                            controller?.moveMediaItem(from, to)
                            queue = queue.toMutableList().apply { add(to, removeAt(from)) }
                        }
                    },
                    { index ->
                        if (index in queue.indices) {
                            controller?.removeMediaItem(index)
                            queue = queue.toMutableList().apply { removeAt(index) }
                        }
                    },
                    { navigate(Screen.NOW_PLAYING) }, { navigate(Screen.SEARCH) }, { drawer = true })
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
                    { controller?.seekToNextMediaItem() }, { controller?.seekToPreviousMediaItem() }, { controller?.seekTo(it) })
                Screen.RECOGNITION -> RecognitionScreen(palette, recognitionStatus, micPermission, requestMic, launchRecognition,
                    { navigate(Screen.LIBRARY) }, { navigate(Screen.HISTORY) })
                Screen.HISTORY -> HistoryScreen(palette, recognitionHistory, clearRecognitionHistory, { navigate(Screen.RECOGNITION) })
                Screen.SEARCH -> SearchScreen(tracks, searchQuery, { searchQuery = it }, palette, favorites,
                    { id -> toggleFavorite(id) }, { playTrack(it) }, { query = searchQuery; navigate(Screen.LIBRARY) }, requestDeleteTrack)
                Screen.THEMES -> ThemeScreen(palette, paletteName, { name -> paletteName = name; prefs.edit().putString("theme", name).apply() }, { navigate(previousScreen) })
                Screen.FOLDERS -> FoldersOverviewScreen(tracks, palette, { navigate(Screen.LIBRARY) }, refreshTracks, { folder -> selectedFolder = folder; navigate(Screen.FOLDER_CONTENTS) })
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
                activeTrack?.id?.let { favorites.contains(it) } == true,
                { activeTrack?.id?.let { id -> toggleFavorite(id) } },
                { navigate(Screen.NOW_PLAYING) }, { if (playingNow) controller?.pause() else controller?.play() },
                modifier = Modifier.widthIn(max = 430.dp))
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
private fun ScreenHeader(title: String, palette: ThemePack, onMenu: (() -> Unit)? = null, onBack: (() -> Unit)? = null, trailing: @Composable RowScope.() -> Unit = {}, subtitleOverride: String? = null, showBack: Boolean = true) {
    val subtitle = subtitleOverride ?: when (title) {
        "Library" -> "YOUR MUSIC"
        "Search" -> "Find the sound you're looking for."
        "Queue" -> "Up next, just the way you like it."
        "Folders" -> "Browse music by storage location."
        "Equalizer" -> "7-band sound control"
        "31-Band Equalizer" -> "31-band sound control"
        "Music Recognition" -> "Discover what's playing around you."
        "Recognition History" -> "Your music discoveries, saved here."
        "Playlists" -> "Your collections, your listening flow."
        else -> null
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 19.dp).padding(top = 25.dp, bottom = 10.dp)) {
        Row(Modifier.fillMaxWidth().height(38.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onMenu != null || (onBack != null && showBack)) {
                Box(Modifier.size(38.dp).clip(RoundedCornerShape(13.dp)).background(Color.White.copy(.045f))
                    .border(1.dp, palette.line.copy(alpha = palette.line.alpha * .7f), RoundedCornerShape(13.dp))
                    .clickable { (onMenu ?: onBack)?.invoke() }, contentAlignment = Alignment.Center) {
                    Icon(if (onMenu != null) Icons.Default.Menu else Icons.Default.ArrowBack,
                        if (onMenu != null) "Open menu" else "Back", tint = palette.accent, modifier = Modifier.size(18.dp))
                }
            }
            Text("OVERPLAYER", color = palette.accent, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold,
                letterSpacing = 3.4.sp, modifier = Modifier.padding(start = if (onMenu != null || (onBack != null && showBack)) 11.dp else 0.dp).weight(1f))
            trailing()
        }
        Text(title, color = palette.text, fontSize = if (title == "Library") 23.sp else 32.sp, lineHeight = if (title == "Library") 28.sp else 36.sp, letterSpacing = (-1.1).sp,
            fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 26.dp))
        if (subtitle != null) Text(subtitle, color = palette.muted, fontSize = if (title == "Library") 10.sp else 12.sp, modifier = Modifier.padding(top = 5.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LibraryScreen(
    tracks: List<AudioTrack>, selected: String, onSelected: (String) -> Unit, query: String, onQuery: (String) -> Unit,
    p: ThemePack, favorites: Set<Long>, playCounts: Map<Long, Int>, recentIds: List<Long>, sortMode: String, onSort: (String) -> Unit,
    onFavorite: (Long) -> Unit, onPlay: (Int, List<AudioTrack>) -> Unit,
    onSearch: () -> Unit, onOpenFolder: (String) -> Unit, onMenu: () -> Unit, onEq: () -> Unit, onRefresh: () -> Unit, permission: Boolean, requestPermission: () -> Unit,
    onDelete: (AudioTrack) -> Unit, onEditMetadata: (AudioTrack, String, String, String) -> Unit
) {
    val tabs = listOf("Songs", "Folders", "Playlists", "Recently Added", "Favorites", "Recently Played", "Most Played")
    var foldersSortAscending by remember { mutableStateOf(true) }
    var folderCounts by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var folderCountsLoading by remember { mutableStateOf(true) }
    LaunchedEffect(tracks) {
        folderCountsLoading = true
        folderCounts = withContext(Dispatchers.Default) {
            tracks.groupingBy { it.folderPath.ifBlank { "Unknown folder" } }.eachCount().toSortedMap()
        }
        folderCountsLoading = false
    }
    val folderCount = folderCounts.size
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
    Column(Modifier.fillMaxSize().padding(bottom = 158.dp)) {
        ScreenHeader("Library", p, onMenu = onMenu, trailing = {
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(13.dp)).background(p.surface.copy(alpha = .38f))
                .border(1.dp, p.line, RoundedCornerShape(13.dp)).clickable(onClick = onEq), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Equalizer, "Equalizer", tint = p.accent, modifier = Modifier.size(18.dp))
            }
        }, subtitleOverride = "YOUR MUSIC · ${tracks.size} SONGS")
        Spacer(Modifier.height(7.dp))
        OutlinedTextField(value = query, onValueChange = onQuery, modifier = Modifier.fillMaxWidth().height(43.dp).padding(horizontal = 19.dp),
            placeholder = { Text(if (selected == "Folders") "Search folders..." else "Search songs, artists, albums...", color = p.muted) },
            leadingIcon = { Icon(Icons.Default.Search, "Open full search", tint = p.muted, modifier = Modifier.clickable(onClick = onSearch)) }, singleLine = true,
            shape = RoundedCornerShape(14.dp), textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp), colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = p.accent, unfocusedBorderColor = p.line, focusedTextColor = p.text, unfocusedTextColor = p.text,
                cursorColor = p.accent, focusedContainerColor = p.surface, unfocusedContainerColor = p.surface))
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            tabs.forEach { tab ->
                val active = selected == tab
                val tabWidth by animateDpAsState(if (active) 85.4.dp else 70.dp, tween(280, easing = FastOutSlowInEasing), label = "library_tab_width")
                val tabHeight by animateDpAsState(if (active) 48.dp else 42.dp, tween(240), label = "library_tab_height")
                val tabBorder by animateColorAsState(if (active) p.accent else p.card, tween(220), label = "library_tab_border")
                val tabText by animateColorAsState(if (active) p.text else p.muted, tween(220), label = "library_tab_text")
                Box(Modifier.width(tabWidth).padding(horizontal = 2.dp)
                    .heightIn(min = tabHeight).animateContentSize(tween(240)).shadow(
                        if (active) 6.dp else 0.dp, RoundedCornerShape(11.dp), clip = false,
                        ambientColor = p.glow.copy(alpha = .55f), spotColor = p.glow.copy(alpha = .55f)
                    ).clip(RoundedCornerShape(11.dp))
                    .background(if (active) {
                        if (p.name == "Aurora") Brush.linearGradient(listOf(Color(0xFFE0CAFF), Color(0xFFB995F5)))
                        else Brush.linearGradient(listOf(p.accent, p.second))
                    } else if (p.name == "Aurora")
                        Brush.linearGradient(listOf(Color.White.copy(.045f), Color.White.copy(.025f)))
                    else Brush.linearGradient(listOf(mixColor(p.surface, p.accent, .11f), mixColor(Color(0xFF10131D), p.second, .08f))))
                    .border(if (active) 0.dp else 1.dp, if (active) Color.Transparent else p.line.copy(alpha = p.line.alpha * .55f), RoundedCornerShape(11.dp))
                    .clickable { onSelected(tab) }.padding(horizontal = 6.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center) {
                    Text(tab, color = if (active) p.bg else p.muted, fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                        fontSize = if (active) 8.sp else 6.7.sp, lineHeight = 9.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(when(selected) {
                "Songs" -> "All Songs · A–Z"; "Recently Added" -> "Recently Added"; "Most Played" -> "Most Played · Top first"
                "Recently Played" -> "Recently Played · Latest first"; "Favorites" -> "Your liked songs"; else -> selected
            }, color = p.text, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            if (selected == "Folders") {
                TextButton(onClick = { foldersSortAscending = !foldersSortAscending }, contentPadding = PaddingValues(horizontal = 6.dp)) {
                    Icon(Icons.Default.Sort, null, tint = p.accent, modifier = Modifier.size(16.dp))
                    Text(if (foldersSortAscending) "A–Z" else "Z–A", color = p.text, fontSize = 10.sp)
                }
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
            Text(if (isFiltering) "Loading…" else if (selected == "Folders") "$folderCount folders" else "${filtered.size} tracks", color = p.muted, fontSize = 9.sp)
        }
        if (!permission) EmptyPanel("Access your music", "Allow audio access to scan songs stored on this device.", p, "Grant access", requestPermission)
        else if (selected == "Folders") {
            val folderNames = remember(folderCounts, query, foldersSortAscending) {
                folderCounts.keys.filter { it.contains(query, true) }.let { names ->
                    if (foldersSortAscending) names.sortedBy { it.lowercase() } else names.sortedByDescending { it.lowercase() }
                }
            }
            Column(Modifier.fillMaxSize()) {
                StorageUsageCard(tracks, p)
                if (folderCountsLoading) Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = p.accent, strokeWidth = 2.dp)
                } else if (folderNames.isEmpty()) EmptyPanel("No folders found", "No folders match your search.", p, "Clear search", { onQuery("") })
                else LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(folderNames, key = { it }, contentType = { "folder" }) { group ->
                        Row(Modifier.animateItem().fillMaxWidth().animateContentSize(tween(180)).padding(horizontal = 19.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(17.dp)).background(Brush.linearGradient(listOf(Color.White.copy(.045f), Color.White.copy(.018f))))
                            .border(1.dp, p.line.copy(alpha = p.line.alpha * .55f), RoundedCornerShape(17.dp)).clickable { onOpenFolder(group) }
                            .padding(horizontal = 12.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(p.accent.copy(.42f), p.second.copy(.20f)))), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Folder, null, tint = p.text, modifier = Modifier.size(23.dp))
                            }
                            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                Text(group.substringAfterLast('/'), color = p.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                Text("Internal storage / ${group.substringAfterLast('/')}", color = p.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 5.dp))
                            }
                            Text("${folderCounts[group] ?: 0} songs", color = p.muted, fontSize = 10.sp)
                            Icon(Icons.Default.ChevronRight, null, tint = p.muted, modifier = Modifier.padding(start = 5.dp))
                        }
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
            itemsIndexed(filtered, key = { _, pair -> pair.value.id }, contentType = { _, _ -> "track" }) { visibleIndex, pair ->
                val track = pair.value
                Box(Modifier.animateItem().fillMaxWidth()) {
                    TrackRow(track, p, favorites.contains(track.id), { onFavorite(track.id) }, { onPlay(pair.index, tracks) }, { onDelete(track) }, { title, artist, album -> onEditMetadata(track, title, artist, album) }, animateEntrance = visibleIndex < 8, entranceDelayMillis = visibleIndex * 32L)
                }
            }
        }
    }
}

@Composable
private fun TrackRow(track: AudioTrack, p: ThemePack, favorite: Boolean, onFavorite: () -> Unit, onClick: () -> Unit,
    onDelete: (() -> Unit)? = null, onEditMetadata: ((String, String, String) -> Unit)? = null,
    animateEntrance: Boolean = true, entranceDelayMillis: Long = 0L) {
    var entered by remember(track.id) { mutableStateOf(false) }
    var editDialog by remember(track.id) { mutableStateOf(false) }
    var editTitle by remember(track.id) { mutableStateOf(track.title) }
    var editArtist by remember(track.id) { mutableStateOf(track.artist) }
    var editAlbum by remember(track.id) { mutableStateOf(track.album) }
    if (animateEntrance) {
        LaunchedEffect(track.id, animateEntrance, entranceDelayMillis) {
            if (entranceDelayMillis > 0L) delay(entranceDelayMillis)
            entered = true
        }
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
    val rowModifier = if (animateSize) Modifier.fillMaxWidth().animateContentSize(tween(160)) else Modifier.fillMaxWidth()
    Row(rowModifier.clickable(onClick = onClick).padding(horizontal = 5.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(11.dp)).background(Brush.linearGradient(approvedTrackArtColors(track.id)))) {
            if (track.albumArtUri != null) AsyncImage(model = track.albumArtUri, contentDescription = "Album artwork", modifier = Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
            else {
                Box(Modifier.fillMaxSize(.66f).align(Alignment.Center).border(1.dp, Color.White.copy(.55f), CircleShape))
                Box(Modifier.size(8.dp).align(Alignment.Center).background(Color.White.copy(.65f), CircleShape))
            }
        }
        Column(Modifier.weight(1f).padding(start = 11.dp, end = 7.dp)) {
            Text(track.title, color = p.text, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.artist, color = p.muted, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
        }
        Text(formatDuration(track.duration), color = p.muted, fontSize = 10.sp, modifier = Modifier.padding(end = 4.dp))
        Box {
            IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Default.MoreVert, "Song options", tint = p.muted, modifier = Modifier.size(18.dp))
            }
            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                DropdownMenuItem(text = { Text(if (favorite) "Remove from Favorites" else "Add to Favorites") }, leadingIcon = { Icon(if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, null) }, onClick = { menuExpanded = false; onFavorite() })
                DropdownMenuItem(text = { Text("Play now") }, leadingIcon = { Icon(Icons.Default.PlayArrow, null) }, onClick = { menuExpanded = false; onClick() })
                if (onEditMetadata != null) DropdownMenuItem(text = { Text("Edit information") }, leadingIcon = { Icon(Icons.Default.Edit, null) }, onClick = { menuExpanded = false; openEditDialog() })
                if (onDelete != null) DropdownMenuItem(text = { Text("Delete from device") }, leadingIcon = { Icon(Icons.Default.DeleteOutline, null) }, onClick = { menuExpanded = false; onDelete() })
            }
        }
    }
}

@Composable
private fun NowPlayingScreen(
    title: String, artist: String, album: String, artUri: android.net.Uri?, playing: Boolean, position: Long, duration: Long, p: ThemePack,
    onMenu: () -> Unit, onBack: () -> Unit, onPlay: () -> Unit, onNext: () -> Unit, onPrevious: () -> Unit, onSeek: (Long) -> Unit,
    onLyrics: () -> Unit, onQueue: () -> Unit, onEq: () -> Unit, favorite: Boolean, onFavorite: () -> Unit,
    layoutMode: Int, onLayoutMode: (Int) -> Unit, shuffleEnabled: Boolean, onShuffle: (Boolean) -> Unit,
    repeatMode: Int, onRepeat: (Int) -> Unit
) {
    val context = LocalContext.current
    val coverMotion = rememberInfiniteTransition(label = "approved_cover_motion")
    val coverTilt by coverMotion.animateFloat(-0.35f, 0.35f,
        infiniteRepeatable(tween(7000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "approved_cover_tilt")
    val coverLift by coverMotion.animateFloat(0f, -5f,
        infiniteRepeatable(tween(7000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "approved_cover_lift")
    val coverScale by animateFloatAsState(if (playing) 1f else 0.985f, tween(360), label = "approved_cover_scale")
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .pointerInput(Unit) {
                var dragDistance = 0f
                detectVerticalDragGestures(
                    onVerticalDrag = { _, amount -> dragDistance += amount },
                    onDragEnd = { if (dragDistance > 76f) onBack(); dragDistance = 0f },
                    onDragCancel = { dragDistance = 0f }
                )
            }
            .padding(horizontal = 19.dp).padding(top = 25.dp, bottom = 10.dp)
    ) {
        Row(Modifier.fillMaxWidth().height(38.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(13.dp)).background(p.surface.copy(alpha = .38f))
                .border(1.dp, p.line, RoundedCornerShape(13.dp)).clickable(onClick = onMenu), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Menu, "Open menu", tint = p.accent, modifier = Modifier.size(18.dp))
            }
            Text("OVERPLAYER", color = p.accent, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold,
                letterSpacing = 3.4.sp, modifier = Modifier.padding(start = 11.dp).weight(1f))
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(13.dp)).background(p.surface.copy(alpha = .38f))
                .border(1.dp, p.line, RoundedCornerShape(13.dp)).clickable(onClick = onLayoutModeClick(layoutMode, onLayoutMode)), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Layers, "Change player layout", tint = p.accent, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(9.dp))
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(13.dp)).background(p.surface.copy(alpha = .38f))
                .border(1.dp, p.line, RoundedCornerShape(13.dp)).clickable(onClick = onEq), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Equalizer, "Equalizer", tint = p.accent, modifier = Modifier.size(18.dp))
            }
        }
        Column(Modifier.fillMaxWidth().padding(top = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("NOW PLAYING", color = p.accent, fontSize = 9.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
            Text(title, color = p.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 7.dp))
            Text(listOf(artist, album).filter { it.isNotBlank() }.joinToString(" · "), color = p.muted, fontSize = 11.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 5.dp))
        }
        Spacer(Modifier.height(when (layoutMode) { 1 -> 28.dp; 2 -> 52.dp; else -> 0.dp }))
        BoxWithConstraints(Modifier.fillMaxWidth().padding(top = when (layoutMode) { 1 -> 16.dp; 2 -> 10.dp; else -> 25.dp }), contentAlignment = Alignment.Center) {
            val factor = when (layoutMode) { 1 -> .62f; 2 -> .48f; else -> .76f }
            val maxCover = when (layoutMode) { 1 -> 250.dp; 2 -> 210.dp; else -> 310.dp }
            val viewportWidth = LocalConfiguration.current.screenWidthDp.dp
            val coverSize = minOf(viewportWidth * factor, maxCover)
            Box(Modifier.size(coverSize * .86f).align(Alignment.Center).blur(55.dp)
                .background(Color(0xFFA66BFF).copy(alpha = .28f), RoundedCornerShape(34.dp)))
            val coverPx = with(androidx.compose.ui.platform.LocalDensity.current) { coverSize.toPx() }
            Box(Modifier.size(coverSize).graphicsLayer {
                rotationZ = if (layoutMode == 0) coverTilt else 0f
                translationY = if (layoutMode == 0) coverLift else 0f
                scaleX = coverScale; scaleY = coverScale
            }.shadow(25.dp, RoundedCornerShape(if (layoutMode == 2) 22.dp else 28.dp), clip = false)
                .clip(RoundedCornerShape(if (layoutMode == 2) 22.dp else 28.dp))
                .border(1.dp, Color.White.copy(.12f), RoundedCornerShape(if (layoutMode == 2) 22.dp else 28.dp))
                .background(Brush.linearGradient(listOf(Color(0xFFF3A5BD), Color(0xFF694D91), Color(0xFF11182F), Color(0xFF090B17))))) {
                if (artUri != null) {
                    AsyncImage(model = artUri, contentDescription = "Album cover", modifier = Modifier.fillMaxSize(),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                } else {
                    Box(Modifier.fillMaxSize().background(Brush.radialGradient(
                        listOf(Color(0xFFF8D7FF), Color.Transparent), center = Offset(coverPx * .5f, coverPx * .48f), radius = coverPx * .10f)))
                    Box(Modifier.fillMaxSize().background(Brush.radialGradient(
                        listOf(Color(0xFFE8A4FF), Color(0xFF8D5DBB), Color.Transparent), center = Offset(coverPx * .5f, coverPx * .5f), radius = coverPx * .38f)))
                    Box(Modifier.fillMaxSize().background(Brush.radialGradient(
                        listOf(Color(0xFF1B1B42), Color.Transparent), center = Offset(coverPx * .5f, coverPx * .70f), radius = coverPx * .58f)))
                    Box(Modifier.fillMaxSize(.72f).align(Alignment.Center).graphicsLayer { rotationZ = -25f; scaleY = .72f }
                        .border(1.dp, Color.White.copy(.55f), CircleShape))
                    Box(Modifier.fillMaxSize(.46f).align(Alignment.Center)
                        .background(Brush.radialGradient(listOf(Color.White.copy(.32f), Color(0xFF392C66).copy(.65f), Color(0xFF11152B)), center = Offset(coverPx * .18f, coverPx * .13f)), CircleShape)
                        .border(1.dp, Color.White.copy(.62f), CircleShape))
                    Box(Modifier.align(Alignment.TopEnd).offset(x = -(coverSize * .15f), y = coverSize * .18f).size(coverSize * .17f)
                        .background(Brush.radialGradient(listOf(Color.White, Color(0xFFD5BAFF), Color(0xFF8261AD), Color(0xFF24203C))), CircleShape))
                    Column(Modifier.align(Alignment.BottomStart).padding(start = 20.dp, end = 12.dp, bottom = 18.dp)) {
                        Text(artist.uppercase(), color = Color.White.copy(.78f), fontSize = if (layoutMode == 2) 7.sp else 8.sp, letterSpacing = 3.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text(album.ifBlank { title }.uppercase(), color = Color.White, fontSize = when (layoutMode) { 1 -> 18.sp; 2 -> 15.sp; else -> 21.sp }, letterSpacing = (-1).sp, fontWeight = FontWeight.ExtraBold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        Spacer(Modifier.height(when (layoutMode) { 1 -> 32.dp; 2 -> 20.dp; else -> 0.dp }))
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = when (layoutMode) { 1 -> 18.dp; 2 -> 14.dp; else -> 26.dp }), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                AnimatedContent(targetState = title, transitionSpec = { fadeIn(tween(180)) + slideInVertically(tween(220)) { it / 3 } togetherWith fadeOut(tween(120)) }, label = "approved_track_title") {
                    Text(it, color = p.text, fontSize = when (layoutMode) { 1 -> 18.sp; 2 -> 16.sp; else -> 20.sp }, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(artist, color = p.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            }
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(15.dp)).background(Color.White.copy(.035f))
                .border(1.dp, Color.White.copy(.10f), RoundedCornerShape(15.dp)).clickable(onClick = onFavorite), contentAlignment = Alignment.Center) {
                Icon(if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, "Favorite",
                    tint = if (favorite) p.accent else p.accent, modifier = Modifier.size(20.dp))
            }
        }
        AnimatedAudioVisualizer(playing = playing, palette = p)
        Slider(value = if (duration > 0) position.toFloat().coerceIn(0f, duration.toFloat()) else 0f,
            onValueChange = { onSeek(it.toLong()) }, valueRange = 0f..duration.coerceAtLeast(1L).toFloat(),
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(20.dp).padding(horizontal = 3.dp),
            colors = SliderDefaults.colors(thumbColor = p.accent, activeTrackColor = p.accent, inactiveTrackColor = Color.White.copy(.20f)))
        Row(Modifier.fillMaxWidth().padding(horizontal = 3.dp).padding(top = 5.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatDuration(position), color = p.muted, fontSize = 9.sp)
            Text(formatDuration(duration), color = p.muted, fontSize = 9.sp)
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = if (layoutMode == 2) 11.dp else if (layoutMode == 1) 15.dp else 19.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onShuffle(!shuffleEnabled) }) { Icon(Icons.Default.Shuffle, "Shuffle", tint = if (shuffleEnabled) p.accent else p.muted, modifier = Modifier.size(21.dp)) }
            IconButton(onClick = onPrevious) { Icon(Icons.Default.SkipPrevious, "Previous", tint = p.muted, modifier = Modifier.size(24.dp)) }
            val playPulse by animateFloatAsState(if (playing) 1.025f else 1f, tween(360, easing = FastOutSlowInEasing), label = "approved_play_pulse")
            val playSize = when (layoutMode) { 1 -> 56.dp; 2 -> 50.dp; else -> 62.dp }
            Box(Modifier.size(playSize).graphicsLayer { scaleX = playPulse; scaleY = playPulse }.clip(CircleShape)
                .background(if (p.name == "Aurora") Brush.linearGradient(listOf(Color(0xFFF0E7FF), Color(0xFFB995EF)))
                    else Brush.linearGradient(listOf(p.text, p.accent, p.second)))
                .clickable(onClick = onPlay), contentAlignment = Alignment.Center) {
                AnimatedContent(targetState = playing, transitionSpec = { fadeIn(tween(140)) + scaleIn(tween(180)) togetherWith fadeOut(tween(100)) + scaleOut(tween(120)) }, label = "approved_play_icon") {
                    Icon(if (it) Icons.Default.Pause else Icons.Default.PlayArrow, "Play pause", tint = if (p.name == "Aurora") Color(0xFF171020) else p.bg, modifier = Modifier.size(if (layoutMode == 2) 22.dp else 26.dp))
                }
            }
            IconButton(onClick = onNext) { Icon(Icons.Default.SkipNext, "Next", tint = p.muted, modifier = Modifier.size(24.dp)) }
            IconButton(onClick = { onRepeat(when (repeatMode) { Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL; Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE; else -> Player.REPEAT_MODE_OFF }) }) {
                Icon(if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Default.RepeatOne else Icons.Default.Repeat, "Repeat",
                    tint = if (repeatMode == Player.REPEAT_MODE_OFF) p.muted else p.accent, modifier = Modifier.size(21.dp))
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = if (layoutMode == 2) 12.dp else 20.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable {
                android.widget.Toast.makeText(context, "Audio output: This device", android.widget.Toast.LENGTH_SHORT).show()
            }.padding(vertical = 5.dp, horizontal = 4.dp)) {
                Icon(Icons.Default.VolumeUp, null, tint = p.muted, modifier = Modifier.size(15.dp))
                Text("Device", color = p.muted, fontSize = 9.sp, modifier = Modifier.padding(start = 6.dp))
            }
            Box(Modifier.clip(RoundedCornerShape(12.dp)).background(Color.White.copy(.035f))
                .border(1.dp, Color.White.copy(.10f), RoundedCornerShape(12.dp)).clickable(onClick = onQueue)
                .padding(horizontal = 12.dp, vertical = 9.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.QueueMusic, null, tint = p.accent, modifier = Modifier.size(13.dp))
                    Text("Playing Queue", color = p.accent, fontSize = 10.sp, modifier = Modifier.padding(start = 6.dp))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable(onClick = onLyrics)) {
                Icon(Icons.Default.Subtitles, null, tint = p.muted, modifier = Modifier.size(16.dp))
                Text("Lyrics", color = p.muted, fontSize = 9.sp, modifier = Modifier.padding(start = 6.dp))
            }
        }
        Text("SWIPE DOWN ANYWHERE TO MINIMIZE", color = p.muted, fontSize = 9.sp, letterSpacing = .3.sp,
            modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 16.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

private fun onLayoutModeClick(mode: Int, onLayoutMode: (Int) -> Unit): () -> Unit = {
    onLayoutMode((mode + 1) % 3)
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
        Modifier.fillMaxWidth().height(31.dp).padding(top = 14.dp, bottom = 3.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (index in 0 until 29) {
            val normalized = kotlin.math.abs(index - 14) / 14f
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
                    .background(if (palette.name == "Aurora") Brush.verticalGradient(listOf(Color(0xFF8F6BD4), Color(0xFFE3C9FF)))
                        else Brush.verticalGradient(listOf(palette.glow, palette.second)))
            )
        }
    }
}

@Composable
private fun MiniPlayer(title: String, artist: String, artUri: android.net.Uri?, playing: Boolean, position: Long, duration: Long, p: ThemePack,
                       favorite: Boolean, onFavorite: () -> Unit, onOpen: () -> Unit, onPlay: () -> Unit, modifier: Modifier = Modifier) {
    val miniColors = if (p.name == "Aurora") listOf(Color(0xFF29213D), Color(0xFF131E2D)) else listOf(p.card, p.surface)
    val miniDensity = androidx.compose.ui.platform.LocalDensity.current
    val miniArtCenter = with(miniDensity) { Offset(21.dp.toPx(), 21.dp.toPx()) }
    val miniArtRadius = with(miniDensity) { 19.dp.toPx() }
    val progressTarget = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
    val smoothProgress by animateFloatAsState(progressTarget, tween(220, easing = FastOutSlowInEasing), label = "approved_mini_progress")
    Column(modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 14.dp)
        .shadow(14.dp, RoundedCornerShape(19.dp), clip = false)
        .clip(RoundedCornerShape(19.dp))
        .background(Brush.linearGradient(miniColors.map { it.copy(alpha = .98f) }))
        .drawBehind {
            if (p.name != "Aurora") {
                drawRect(Brush.radialGradient(listOf(p.glow.copy(alpha = .25f), Color.Transparent),
                    center = Offset(0f, 0f), radius = size.width * .95f))
                drawRect(Brush.radialGradient(listOf(p.accent.copy(alpha = .12f), Color.Transparent),
                    center = Offset(size.width, size.height * .45f), radius = size.width * .9f))
            }
        }
        .border(1.dp, p.line, RoundedCornerShape(19.dp))
        .clickable(onClick = onOpen).padding(horizontal = 13.dp, vertical = 10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(43.dp).clip(RoundedCornerShape(11.dp)).background(Brush.linearGradient(listOf(Color(0xFFE9A5BD), Color(0xFF403765), Color(0xFF11182F)))), contentAlignment = Alignment.Center) {
                Crossfade(targetState = artUri, animationSpec = tween(220), label = "approved_mini_art") { artwork ->
                    if (artwork != null) AsyncImage(model = artwork, contentDescription = "Album cover", modifier = Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                    else {
                        Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0xFFF8D7FF), Color(0xFF986BC0), Color.Transparent), center = miniArtCenter, radius = miniArtRadius)))
                        Box(Modifier.fillMaxSize(.66f).align(Alignment.Center).border(1.dp, Color.White.copy(.45f), CircleShape))
                        Box(Modifier.size(7.dp).align(Alignment.Center).background(Color.White.copy(.65f), CircleShape))
                    }
                }
            }
            Column(Modifier.weight(1f).padding(horizontal = 11.dp)) {
                AnimatedContent(targetState = title, transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(100)) }, label = "approved_mini_title") {
                    Text(it, color = p.text, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text("$artist · Now Playing", color = p.muted, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
            }
            IconButton(onClick = onFavorite, modifier = Modifier.size(34.dp)) {
                Icon(if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, "Favorite", tint = if (favorite) p.accent else p.accent, modifier = Modifier.size(17.dp))
            }
            Box(Modifier.size(35.dp).clip(CircleShape)
                .background(if (p.name == "Aurora") Brush.linearGradient(listOf(Color(0xFFE8DDFF), Color(0xFFE8DDFF)))
                    else Brush.linearGradient(listOf(p.text, p.accent, p.second))).clickable(onClick = onPlay), contentAlignment = Alignment.Center) {
                Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, "Play pause", tint = if (p.name == "Aurora") Color(0xFF171222) else p.bg, modifier = Modifier.size(18.dp))
            }
        }
        Box(Modifier.fillMaxWidth().padding(top = 8.dp).height(3.dp).clip(CircleShape).background(Color.White.copy(.12f))) {
            Box(Modifier.fillMaxWidth(smoothProgress).fillMaxHeight().clip(CircleShape)
                .background(if (p.name == "Aurora") Brush.horizontalGradient(listOf(Color(0xFF8F6BD4), Color(0xFFE3C9FF)))
                    else Brush.horizontalGradient(listOf(p.glow, p.accent, p.second))))
        }
        Row(Modifier.fillMaxWidth().padding(top = 5.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatDuration(position), color = p.muted, fontSize = 9.sp)
            Text(formatDuration(duration), color = p.muted, fontSize = 9.sp)
        }
    }
}

@Composable
private fun LyricsScreen(title: String, artist: String, album: String, artUri: android.net.Uri?, duration: Long, position: Long, p: ThemePack, onBack: () -> Unit) {
    val context = LocalContext.current
    val repository = remember(context) { LyricsRepository(context.applicationContext) }
    val scope = rememberCoroutineScope()
    var result by remember(title, artist) { mutableStateOf<LyricsResult?>(null) }
    var translatedLines by remember(title, artist) { mutableStateOf<List<String?>>(emptyList()) }
    var loading by remember(title, artist) { mutableStateOf(false) }
    var translating by remember(title, artist) { mutableStateOf(false) }
    var error by remember(title, artist) { mutableStateOf<String?>(null) }
    var translationError by remember(title, artist) { mutableStateOf<String?>(null) }
    var karaokeEnabled by remember(title, artist) { mutableStateOf(true) }
    var translationVisible by remember(title, artist) { mutableStateOf(false) }
    var optionsExpanded by remember { mutableStateOf(false) }
    var showSourceDialog by remember { mutableStateOf(false) }
    var fontSize by remember { mutableFloatStateOf(16f) }
    var refreshToken by remember(title, artist) { mutableIntStateOf(0) }

    LaunchedEffect(title, artist, album, duration, refreshToken) {
        loading = true; error = null; result = null
        try { result = repository.find(title, artist, album, duration) }
        catch (e: Exception) { error = e.message ?: "Lyrics could not be loaded. Check your internet connection." }
        finally { loading = false }
    }
    fun translateLyrics() {
        val current = result ?: return
        if (translatedLines.isNotEmpty()) { translationVisible = true; return }
        if (translating) return
        translating = true; translationError = null
        scope.launch {
            try { translatedLines = repository.translateLinesToPersian(current.lines().map { it.text }); translationVisible = translatedLines.isNotEmpty() }
            catch (e: Exception) { translationError = e.message ?: "Translation is unavailable right now." }
            finally { translating = false }
        }
    }
    val lines = result?.lines().orEmpty()
    val activeLine = lines.indexOfLast { it.timeMs != null && it.timeMs <= position }
    val trackProgress = if (duration > 0L) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
    Column(Modifier.fillMaxSize().padding(bottom = 112.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 19.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.ChevronLeft, "Back to Now Playing", tint = p.text, modifier = Modifier.size(26.dp))
            }
            Text("Lyrics", color = p.text, fontSize = 21.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).padding(start = 7.dp))
            Box {
                Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(Color.White.copy(.045f))
                    .border(1.dp, Color.White.copy(.10f), RoundedCornerShape(11.dp)).clickable { optionsExpanded = true }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.MoreHoriz, "Lyrics options", tint = p.accent, modifier = Modifier.size(20.dp))
                }
                DropdownMenu(expanded = optionsExpanded, onDismissRequest = { optionsExpanded = false }) {
                    DropdownMenuItem(text = { Text("Text size smaller") }, onClick = { fontSize = (fontSize - 1f).coerceAtLeast(12f); optionsExpanded = false })
                    DropdownMenuItem(text = { Text("Text size larger") }, onClick = { fontSize = (fontSize + 1f).coerceAtMost(25f); optionsExpanded = false })
                    DropdownMenuItem(text = { Text(if (karaokeEnabled) "Turn Karaoke Sync off" else "Turn Karaoke Sync on") }, onClick = { karaokeEnabled = !karaokeEnabled; optionsExpanded = false })
                    DropdownMenuItem(text = { Text(if (translationVisible) "Hide translation" else "Show Persian translation") }, onClick = { if (translationVisible) translationVisible = false else translateLyrics(); optionsExpanded = false })
                    DropdownMenuItem(text = { Text("Lyrics source") }, onClick = { showSourceDialog = true; optionsExpanded = false })
                    DropdownMenuItem(text = { Text("Search lyrics again") }, onClick = { translatedLines = emptyList(); translationVisible = false; refreshToken++; optionsExpanded = false })
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        if (showSourceDialog) AlertDialog(onDismissRequest = { showSourceDialog = false },
            title = { Text("Lyrics source", color = p.text) },
            text = { Text(result?.source ?: "No lyrics source is currently available.", color = p.muted) },
            confirmButton = { TextButton(onClick = { showSourceDialog = false }) { Text("Close", color = p.accent) } },
            containerColor = p.surface)
        Box(Modifier.fillMaxWidth().padding(horizontal = 19.dp, vertical = 8.dp).clip(RoundedCornerShape(17.dp))
            .background(Brush.linearGradient(listOf(p.card, p.surface)))
            .border(1.dp, p.line.copy(alpha = p.line.alpha * .8f), RoundedCornerShape(17.dp)).clickable(onClick = onBack)) {
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)).background(Brush.linearGradient(listOf(p.accent.copy(.55f), p.second.copy(.32f)))), contentAlignment = Alignment.Center) {
                    if (artUri != null) AsyncImage(model = artUri, contentDescription = "Current album cover", modifier = Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                    else Icon(Icons.Default.Album, null, tint = p.text, modifier = Modifier.size(23.dp))
                }
                Column(Modifier.weight(1f).padding(start = 11.dp)) {
                    Text("NOW PLAYING", color = p.accent, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                    Text(title, color = p.text, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                    Text("$artist · $album", color = p.muted, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                }
                Icon(Icons.Default.NorthEast, null, tint = p.muted, modifier = Modifier.size(16.dp))
            }
            Box(Modifier.align(Alignment.BottomStart).padding(horizontal = 12.dp).fillMaxWidth().height(2.dp)
                .clip(CircleShape).background(Color.White.copy(.08f))) {
                Box(Modifier.fillMaxWidth(trackProgress).fillMaxHeight().background(p.accent))
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 19.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(if (karaokeEnabled) p.accent.copy(.12f) else Color.White.copy(.035f))
                .border(1.dp, if (karaokeEnabled) p.accent.copy(.55f) else p.line, RoundedCornerShape(12.dp))
                .clickable { karaokeEnabled = !karaokeEnabled }.padding(horizontal = 12.dp, vertical = 9.dp), contentAlignment = Alignment.Center) {
                Text("◉  Karaoke Sync", color = if (karaokeEnabled) p.text else p.muted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            }
            Box(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(if (translationVisible) p.accent.copy(.12f) else Color.White.copy(.035f))
                .border(1.dp, if (translationVisible) p.accent.copy(.55f) else p.line, RoundedCornerShape(12.dp))
                .clickable { if (translationVisible) translationVisible = false else translateLyrics() }.padding(horizontal = 12.dp, vertical = 9.dp), contentAlignment = Alignment.Center) {
                Text(if (translating) "Translating…" else "文A  Translate", color = if (translationVisible) p.text else p.muted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Text(when { result?.cached == true -> "SAVED OFFLINE"; result != null -> "ONLINE LYRICS · ${result?.source}"; else -> "Lyrics are searched automatically when this screen opens" },
            color = p.muted, fontSize = 9.sp, modifier = Modifier.padding(horizontal = 21.dp, vertical = 4.dp))
        when {
            loading -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = p.accent, strokeWidth = 2.dp) }
            result == null -> Column(Modifier.fillMaxWidth().weight(1f).padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(Icons.Default.SubtitlesOff, null, tint = p.accent, modifier = Modifier.size(42.dp))
                Text("Find your lyrics", color = p.text, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.padding(top = 12.dp))
                Text(error ?: "No verified lyrics are available for this track.", color = p.muted, fontSize = 12.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 7.dp))
                Text("Lyrics are not invented when a provider has no match.", color = p.muted, fontSize = 10.sp, modifier = Modifier.padding(top = 10.dp))
            }
            else -> {
                val lyricListState = rememberLazyListState()
                LaunchedEffect(activeLine, lines.size) {
                    if (karaokeEnabled && activeLine >= 0 && lines.isNotEmpty() && lines.any { it.timeMs != null }) lyricListState.animateScrollToItem(activeLine.coerceIn(0, lines.lastIndex))
                }
                LazyColumn(state = lyricListState, modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 19.dp), horizontalAlignment = Alignment.CenterHorizontally, contentPadding = PaddingValues(top = 12.dp, bottom = 20.dp)) {
                    if (lines.isEmpty()) item { Text("No lyric text was provided.", color = p.muted, modifier = Modifier.padding(24.dp)) }
                    itemsIndexed(lines) { index, line ->
                        val isActiveLine = karaokeEnabled && line.timeMs != null && index == activeLine
                        val karaokePulse = if (isActiveLine) {
                            rememberInfiniteTransition(label = "karaoke_line_glow_$index").animateFloat(
                                initialValue = 0.72f, targetValue = 1f,
                                animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                                label = "karaoke_glow_alpha_$index"
                            ).value
                        } else 1f
                        val activeWord = if (isActiveLine) line.activeWordIndex(position) else -1
                        val lyricText = remember(line, isActiveLine, activeWord, p.text) {
                            if (line.words.isEmpty()) androidx.compose.ui.text.AnnotatedString(line.text)
                            else buildAnnotatedString {
                                line.words.forEachIndexed { wordIndex, word ->
                                    if (isActiveLine && wordIndex == activeWord) withStyle(SpanStyle(color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold)) { append(word.text) }
                                    else withStyle(SpanStyle(color = p.text)) { append(word.text) }
                                }
                            }
                        }
                        Column(Modifier.fillMaxWidth().animateContentSize(tween(180))
                            .graphicsLayer { scaleX = if (isActiveLine) 1.015f else 1f }
                            .clip(RoundedCornerShape(13.dp))
                            .background(if (isActiveLine) Brush.horizontalGradient(listOf(p.accent.copy(alpha = .16f * karaokePulse), p.glow.copy(alpha = .075f * karaokePulse), Color.Transparent)) else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent)))
                            .padding(horizontal = 10.dp, vertical = 13.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(lyricText, color = if (line.words.isEmpty() && isActiveLine) Color(0xFFFFD54F) else p.text.copy(alpha = .94f),
                                fontSize = (if (isActiveLine) fontSize + 2f else fontSize).sp, fontWeight = if (isActiveLine) FontWeight.Bold else FontWeight.Medium,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth())
                            translatedLines.getOrNull(index)?.takeIf { translationVisible && it.isNotBlank() }?.let { persian ->
                                Text(persian, color = p.accent, fontSize = 11.sp, fontWeight = FontWeight.Medium,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.End, modifier = Modifier.fillMaxWidth().padding(top = 7.dp))
                            }
                        }
                    }
                    if (result?.syncedLyrics.isNullOrBlank()) item { Text("This source has no timed LRC. Lyrics are displayed as plain text; karaoke sync is unavailable for this track.", color = p.muted, fontSize = 10.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(vertical = 14.dp)) }
                    if (translationError != null) item { Text(translationError!!, color = p.muted, fontSize = 11.sp, modifier = Modifier.padding(top = 12.dp)) }
                    if (translatedLines.isNotEmpty()) item { Text("ترجمه ماشینی است و ممکن است در بعضی خطوط در دسترس نباشد.", color = p.muted, fontSize = 9.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Line sync · Auto follow", color = p.muted, fontSize = 8.sp, modifier = Modifier.weight(1f))
            TextButton(onClick = { translatedLines = emptyList(); translationVisible = false; refreshToken++ }) { Text("↻  Search again", color = p.accent, fontSize = 9.sp) }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QueueScreen(
    queue: List<AudioTrack>, current: AudioTrack?, p: ThemePack, onClear: () -> Unit,
    onPlay: (Int) -> Unit, onMove: (Int, Int) -> Unit, onRemove: (Int) -> Unit,
    onBack: () -> Unit, onSearch: () -> Unit, onMenu: () -> Unit
) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val scope = rememberCoroutineScope()
    var currentIndex by remember { mutableIntStateOf(-1) }
    var confirmClearQueue by remember { mutableStateOf(false) }
    var upNext by remember { mutableStateOf<List<IndexedValue<AudioTrack>>>(emptyList()) }
    var queuePreparing by remember { mutableStateOf(true) }
    LaunchedEffect(queue, current?.id) {
        queuePreparing = true
        val result = withContext(Dispatchers.Default) {
            val activeIndex = queue.indexOfFirst { it.id == current?.id }
            activeIndex to queue.withIndex().filter { activeIndex < 0 || it.index > activeIndex }
        }
        currentIndex = result.first
        upNext = result.second
        queuePreparing = false
    }
    Column(Modifier.fillMaxSize().padding(bottom = 158.dp)) {
        ScreenHeader("Queue", p, onBack = onBack, showBack = false, subtitleOverride = "Up next, just the way you like it. · ${upNext.size} tracks", trailing = {
            Box {
                IconButton(onClick = onSearch, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.Search, "Search music", tint = p.accent, modifier = Modifier.size(18.dp))
                }
            }
            Box {
                IconButton(onClick = onMenu, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.MoreHoriz, "More options", tint = p.accent, modifier = Modifier.size(19.dp))
                }
            }
        })
        if (current != null) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 19.dp, vertical = 13.dp)
                .clip(RoundedCornerShape(19.dp)).background(Brush.linearGradient(listOf(p.card, p.surface)))
                .border(1.dp, p.line, RoundedCornerShape(19.dp)).clickable(onClick = onBack)
                .padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(55.dp).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(Color(0xFFE9A5BD), Color(0xFF403765), Color(0xFF11182F))))) {
                    if (current.albumArtUri != null) AsyncImage(model = current.albumArtUri, contentDescription = "Current album cover", modifier = Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                    else Icon(Icons.Default.Album, null, tint = Color.White, modifier = Modifier.align(Alignment.Center).size(25.dp))
                }
                Column(Modifier.weight(1f).padding(start = 11.dp)) {
                    Text("NOW PLAYING", color = p.accent, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                    Text(current.title, color = p.text, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                    Text("${current.artist} · ${current.album}", color = p.muted, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                }
                QueuePlayingIndicator(p)
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Up Next", color = p.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("${upNext.size} songs in your queue", color = p.muted, fontSize = 10.sp, modifier = Modifier.padding(top = 6.dp))
            }
            Text("Drag to reorder", color = p.muted, fontSize = 9.sp, modifier = Modifier.padding(end = 8.dp))
            Box(Modifier.clip(RoundedCornerShape(11.dp)).background(Color.White.copy(.045f))
                .border(1.dp, Color.White.copy(.10f), RoundedCornerShape(11.dp)).clickable { confirmClearQueue = true }.padding(horizontal = 11.dp, vertical = 9.dp)) {
                Text("Clear Queue", color = p.accent, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        if (queuePreparing) Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = p.accent, strokeWidth = 2.dp)
        } else if (queue.isEmpty() || upNext.isEmpty()) {
            EmptyPanel("Queue is empty", "Choose a song from your library to start playing.", p, "Back to Library", onBack)
        } else LazyColumn(contentPadding = PaddingValues(start = 19.dp, end = 19.dp, bottom = 24.dp)) {
            items(upNext, key = { it.value.id }) { indexed ->
                val index = indexed.index
                val track = indexed.value
                var dragOffset by remember(track.id) { mutableFloatStateOf(0f) }
                val settleOffset = remember(track.id) { Animatable(0f) }
                var itemMenuExpanded by remember(track.id) { mutableStateOf(false) }
                Row(Modifier.animateItem().fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(15.dp))
                    .background(if (dragOffset != 0f || settleOffset.value != 0f) Color.White.copy(.045f) else Color.Transparent)
                    .border(1.dp, if (dragOffset != 0f || settleOffset.value != 0f) p.accent.copy(.35f) else p.line.copy(alpha = p.line.alpha * .55f), RoundedCornerShape(15.dp))
                    .graphicsLayer { translationY = dragOffset + settleOffset.value; alpha = if (dragOffset != 0f || settleOffset.value != 0f) .88f else 1f }
                    .clickable { onPlay(index) }.padding(horizontal = 8.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.DragHandle, "Drag to reorder", tint = if (dragOffset != 0f) p.accent else p.muted,
                        modifier = Modifier.size(24.dp).pointerInput(track.id, index, queue.size) {
                            var dragged = 0f
                            detectDragGestures(onDragEnd = {
                                val delta = (dragged / with(density) { 68.dp.toPx() }).let { kotlin.math.round(it).toInt() }
                                val targetDisplay = (upNext.indexOfFirst { it.index == index } + delta).coerceIn(upNext.indices)
                                val target = upNext.getOrNull(targetDisplay)?.index ?: index
                                if (target != index) onMove(index, target)
                                scope.launch {
                                    settleOffset.snapTo(dragOffset)
                                    dragOffset = 0f
                                    settleOffset.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 650f))
                                }
                            }, onDragCancel = {
                                scope.launch {
                                    settleOffset.snapTo(dragOffset)
                                    dragOffset = 0f
                                    settleOffset.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 650f))
                                }
                            }, onDrag = { change, amount ->
                                change.consume()
                                dragged += amount.y
                                dragOffset += amount.y
                            })
                        })
                    Box(Modifier.padding(start = 7.dp).size(48.dp).clip(RoundedCornerShape(12.dp)).background(Brush.linearGradient(approvedTrackArtColors(track.id)))) {
                        if (track.albumArtUri != null) AsyncImage(model = track.albumArtUri, contentDescription = "Album cover", modifier = Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                        else Icon(Icons.Default.MusicNote, null, tint = Color.White, modifier = Modifier.align(Alignment.Center).size(20.dp))
                    }
                    Column(Modifier.weight(1f).padding(horizontal = 11.dp)) {
                        Text(track.title, color = p.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${track.artist} · ${track.album}", color = p.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 5.dp))
                    }
                    Text(formatDuration(track.duration), color = p.muted, fontSize = 10.sp, modifier = Modifier.padding(end = 3.dp))
                    Box {
                        IconButton(onClick = { itemMenuExpanded = true }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.MoreVert, "More options", tint = p.muted, modifier = Modifier.size(17.dp))
                        }
                        DropdownMenu(expanded = itemMenuExpanded, onDismissRequest = { itemMenuExpanded = false }) {
                            DropdownMenuItem(text = { Text("Play next") }, leadingIcon = { Icon(Icons.Default.SkipNext, null) }, onClick = {
                                itemMenuExpanded = false
                                val target = if (currentIndex >= 0) currentIndex + 1 else 0
                                if (index != target && target in queue.indices) onMove(index, target)
                            })
                            DropdownMenuItem(text = { Text("Remove from queue") }, leadingIcon = { Icon(Icons.Default.RemoveCircleOutline, null) }, onClick = { itemMenuExpanded = false; onRemove(index) })
                        }
                    }
                }
            }
        }
    }
    if (confirmClearQueue) AlertDialog(
        onDismissRequest = { confirmClearQueue = false },
        title = { Text("Clear upcoming songs?", color = p.text) },
        text = { Text("The current song will keep playing. All upcoming songs will be removed from the queue.", color = p.muted) },
        confirmButton = { TextButton(onClick = { confirmClearQueue = false; onClear() }) { Text("Clear queue", color = p.accent) } },
        dismissButton = { TextButton(onClick = { confirmClearQueue = false }) { Text("Cancel", color = p.muted) } },
        containerColor = p.surface
    )
}

@Composable
private fun EqualizerScreen(
    title: String, artist: String, artUri: android.net.Uri?, playing: Boolean, position: Long, duration: Long,
    p: ThemePack, outputName: String, bluetoothOutput: Boolean,
    enabled: Boolean, onEnabled: (Boolean) -> Unit,
    advanced: Boolean, onAdvanced: (Boolean) -> Unit, bass: Float, onBass: (Float) -> Unit,
    volume: Float, onVolume: (Float) -> Unit, values: List<Float>, onValues: (List<Float>) -> Unit,
    onBack: () -> Unit, onPlay: () -> Unit, onNext: () -> Unit, onPrevious: () -> Unit, onSeek: (Long) -> Unit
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
    Column(Modifier.fillMaxSize().padding(bottom = 112.dp).verticalScroll(rememberScrollState())) {
        ScreenHeader(if (advanced) "31-Band Equalizer" else "Equalizer", p, onBack = onBack)
        Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp).pointerInput(Unit) {
            var dragDistance = 0f
            detectVerticalDragGestures(onVerticalDrag = { _, amount -> dragDistance += amount }, onDragEnd = { if (dragDistance > 70f) onBack(); dragDistance = 0f }, onDragCancel = { dragDistance = 0f })
        }.clickable(onClick = onBack), color = p.surface, shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 9.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(listOf(p.accent.copy(.45f), p.second.copy(.32f)))),
                        contentAlignment = Alignment.Center) {
                        Crossfade(targetState = artUri, animationSpec = tween(260), label = "equalizer_now_playing_art") { artwork ->
                            if (artwork != null) AsyncImage(model = artwork, contentDescription = "Current album cover",
                                modifier = Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                            else Icon(Icons.Default.Album, null, tint = p.text, modifier = Modifier.size(25.dp))
                        }
                    }
                    Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                        Text("NOW PLAYING · SWIPE DOWN TO RETURN", color = p.accent, fontSize = 7.sp,
                            fontWeight = FontWeight.Bold, letterSpacing = .8.sp, maxLines = 1)
                        Text(title, color = p.text, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                        Text(artist, color = p.muted, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 3.dp))
                    }
                    Box(Modifier.size(36.dp).clip(CircleShape)
                        .background(Brush.linearGradient(listOf(p.text, p.accent))).clickable(onClick = onPlay), contentAlignment = Alignment.Center) {
                        Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                            if (playing) "Pause" else "Play", tint = p.bg, modifier = Modifier.size(19.dp))
                    }
                }
                val eqProgress = if (duration > 0L) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
                Box(Modifier.fillMaxWidth().padding(top = 8.dp).height(3.dp).clip(CircleShape)
                    .background(Color.White.copy(.13f))
                    .pointerInput(duration) {
                        detectTapGestures { point ->
                            if (duration > 0L) onSeek((duration * (point.x / size.width).coerceIn(0f, 1f)).toLong())
                        }
                    }
                    .pointerInput(duration) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            if (duration > 0L) onSeek((duration * (change.position.x / size.width).coerceIn(0f, 1f)).toLong())
                        }
                    }) {
                    Box(Modifier.fillMaxWidth(eqProgress).fillMaxHeight().background(p.accent))
                }
                Row(Modifier.fillMaxWidth().padding(top = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(formatDuration(position), color = p.muted, fontSize = 8.sp, modifier = Modifier.weight(1f))
                    IconButton(onClick = onPrevious, modifier = Modifier.size(27.dp)) {
                        Icon(Icons.Default.SkipPrevious, "Previous track", tint = p.muted, modifier = Modifier.size(17.dp))
                    }
                    IconButton(onClick = onNext, modifier = Modifier.size(27.dp)) {
                        Icon(Icons.Default.SkipNext, "Next track", tint = p.muted, modifier = Modifier.size(17.dp))
                    }
                    Text(formatDuration(duration), color = p.muted, fontSize = 8.sp, textAlign = androidx.compose.ui.text.style.TextAlign.End,
                        modifier = Modifier.weight(1f))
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
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            val presetValues = mapOf(
                "Flat" to List(7) { 0f }, "Bass" to listOf(8f,6f,3f,0f,0f,1f,2f),
                "Vocal" to listOf(-3f,-1f,3f,5f,4f,1f,0f), "Rock" to listOf(5f,3f,-1f,2f,4f,5f,4f),
                "Pop" to listOf(2f,4f,1f,0f,2f,4f,3f), "Jazz" to listOf(4f,2f,0f,2f,3f,2f,3f),
                "Classical" to listOf(3f,2f,0f,-1f,1f,3f,4f)
            )
            presetValues.filter { !advanced || it.key in setOf("Flat", "Bass", "Vocal", "Rock") }.forEach { (preset, presetValue) ->
                Box(Modifier.clip(RoundedCornerShape(20.dp)).background(if (preset == "Flat" && values.all { it == 0f }) p.accent.copy(.12f) else Color.White.copy(.04f))
                    .border(1.dp, if (preset == "Flat" && values.all { it == 0f }) p.accent.copy(.55f) else p.line, RoundedCornerShape(20.dp))
                    .clickable { onValues(expandSevenBandPreset(presetValue)) }.padding(horizontal = 13.dp, vertical = 9.dp)) {
                    Text(preset, color = if (preset == "Flat" && values.all { it == 0f }) p.text else p.muted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Surface(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            color = Color.White.copy(.035f), shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, p.line)
        ) {
        AnimatedContent(
            targetState = advanced,
            transitionSpec = { (fadeIn(tween(220)) + slideInVertically(tween(240)) { if (targetState) it / 8 else -it / 8 }) togetherWith (fadeOut(tween(140)) + slideOutVertically(tween(180)) { if (targetState) -it / 10 else it / 10 }) },
            label = "equalizer_band_mode_transition"
        ) { isAdvanced ->
            val labels = if (isAdvanced) listOf("20","25","31","40","50","63","80","100","125","160","200","250","315","400","500","630","800","1k","1.25k","1.6k","2k","2.5k","3.15k","4k","5k","6.3k","8k","10k","12.5k","16k","20k") else listOf("60","150","400","1k","2.4k","6k","15k")
            val indices = if (isAdvanced) (0 until 31).toList() else listOf(0,5,10,15,20,25,30)
            if (isAdvanced) {
                Column(Modifier.fillMaxWidth().heightIn(max = 430.dp).verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    indices.chunked(5).forEach { bandRow ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                            bandRow.forEach { bandIndex ->
                                VerticalEqBand(
                                    value = values.getOrElse(bandIndex) { 0f },
                                    label = labels[bandIndex],
                                    palette = p,
                                    onValueChange = { v -> onValues(values.toMutableList().also { while (it.size < 31) it.add(0f); it[bandIndex] = v }) },
                                    modifier = Modifier.width(48.dp)
                                )
                            }
                            repeat(5 - bandRow.size) { Spacer(Modifier.width(48.dp)) }
                        }
                    }
                }
            } else {
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    indices.forEachIndexed { index, bandIndex ->
                        VerticalEqBand(
                            value = values.getOrElse(bandIndex) { 0f },
                            label = labels[index],
                            palette = p,
                            onValueChange = { v -> onValues(values.toMutableList().also { while (it.size < 31) it.add(0f); it[bandIndex] = v }) },
                            modifier = Modifier.width(39.dp)
                        )
                    }
                }
            }
        }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 19.dp, vertical = 9.dp).clip(RoundedCornerShape(15.dp))
            .background(Color.White.copy(.035f)).border(1.dp, p.line, RoundedCornerShape(15.dp)).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Bass Boost", color = p.text, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text("Deeper low-end · ${bass.toInt()}%", color = p.muted, fontSize = 8.sp, modifier = Modifier.padding(top = 4.dp))
            }
            Switch(checked = bass > 0f, onCheckedChange = { onBass(if (it) 50f else 0f) },
                colors = SwitchDefaults.colors(checkedThumbColor = p.text, checkedTrackColor = p.accent.copy(.55f)))
        }
        Surface(
            Modifier.fillMaxWidth().padding(horizontal = 19.dp, vertical = 8.dp),
            color = Color.White.copy(.035f), shape = RoundedCornerShape(15.dp), border = BorderStroke(1.dp, p.line)
        ) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Volume Boost", color = p.text, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("${volume.toInt()}%", color = p.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Slider(value = volume, onValueChange = onVolume, valueRange = 50f..150f,
                    colors = SliderDefaults.colors(thumbColor = p.accent, activeTrackColor = p.accent))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("50%", color = p.muted, fontSize = 8.sp)
                    Text("100%", color = p.muted, fontSize = 8.sp)
                    Text("150%", color = p.muted, fontSize = 8.sp)
                }
                Text("Android LoudnessEnhancer is used when supported. Boost above 100% may distort some tracks.",
                    color = p.muted, fontSize = 8.sp, modifier = Modifier.padding(top = 6.dp))
            }
        }
        if (advanced) Text("Your phone's audio engine may expose fewer hardware bands; 31 controls are mapped to the bands supported by the device.", color=p.muted, fontSize=10.sp, modifier=Modifier.padding(horizontal=20.dp, vertical=8.dp))
        OutlinedButton(onClick={onAdvanced(!advanced)},modifier=Modifier.fillMaxWidth().padding(horizontal=18.dp),colors=ButtonDefaults.outlinedButtonColors(contentColor=p.accent)) {
            Text(if (advanced) "BACK TO 7-BAND EQUALIZER" else "ADVANCED · 31-BAND EQUALIZER  ↗")
        }
    }
}

@Composable
private fun RecognitionScreen(p: ThemePack, message: String, permission: Boolean, requestMic: () -> Unit, onListen: () -> Unit, onBack: () -> Unit, onHistory: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(bottom = 112.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 19.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.ChevronLeft, "Back", tint = p.text, modifier = Modifier.size(25.dp))
            }
            Column(Modifier.weight(1f).padding(start = 8.dp)) {
                Text("OVERPLAYER SOUND ID", color = p.accent, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.8.sp)
                Text("Music Recognition", color = p.text, fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
            }
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(13.dp)).background(p.surface.copy(alpha = .38f))
                .border(1.dp, p.line, RoundedCornerShape(13.dp)).clickable(onClick = onHistory), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.History, "Recognition history", tint = p.accent, modifier = Modifier.size(18.dp))
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 19.dp, vertical = 8.dp).clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(.035f)).border(1.dp, p.line.copy(alpha = p.line.alpha * .7f), RoundedCornerShape(14.dp)).padding(4.dp)) {
            Box(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(Brush.linearGradient(listOf(p.text, p.accent)))
                .padding(vertical = 10.dp), contentAlignment = Alignment.Center) { Text("Recognize", color = p.bg, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            Box(Modifier.weight(1f).clickable(onClick = onHistory).padding(vertical = 10.dp), contentAlignment = Alignment.Center) { Text("History", color = p.muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
        }
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 24.dp)) {
                val pulse by rememberInfiniteTransition(label = "recognition_orbit").animateFloat(0.82f, 1.18f,
                    infiniteRepeatable(tween(3000, easing = FastOutSlowInEasing), RepeatMode.Restart), label = "recognition_orbit_pulse")
                Box(Modifier.size(174.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.fillMaxSize().border(1.dp, p.accent.copy(.30f), CircleShape))
                    Box(Modifier.fillMaxSize(.83f).border(1.dp, p.accent.copy(.40f), CircleShape))
                    Box(Modifier.fillMaxSize(.94f).graphicsLayer { scaleX = pulse; scaleY = pulse; alpha = 1f - (pulse - .82f) / .36f }
                        .border(1.dp, p.second.copy(.33f), CircleShape))
                    Box(Modifier.size(104.dp).background(Brush.radialGradient(listOf(p.text, p.accent, p.glow)), CircleShape)
                        .border(1.dp, Color.White.copy(.15f), CircleShape), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.MusicNote, null, tint = p.bg, modifier = Modifier.size(46.dp))
                    }
                }
                Text("Discover what's playing", color = p.text, fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 24.dp))
                Text("Hold your phone near the music, then share the match back to OverPlayer.", color = p.muted, fontSize = 11.sp,
                    lineHeight = 18.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
                Box(Modifier.widthIn(max = 260.dp).fillMaxWidth().padding(top = 25.dp).clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(p.text, p.accent)))
                    .clickable { if (!permission) requestMic() else onListen() }.padding(vertical = 15.dp), contentAlignment = Alignment.Center) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.GraphicEq, null, tint = p.bg, modifier = Modifier.size(19.dp))
                        Text(if (permission) "Tap to recognize" else "Tap to allow microphone", color = p.bg, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(start = 10.dp))
                    }
                }
                AnimatedContent(targetState = message, transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) }, label = "recognition_status") {
                    Text(it, color = p.muted, fontSize = 10.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.padding(top = 10.dp))
                }
                Text("♫  Audio is used for recognition; saved matches stay on this device.", color = p.muted, fontSize = 9.sp,
                    lineHeight = 15.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 27.dp))
            }
        }
    }
}

@Composable
private fun HistoryScreen(p: ThemePack, records: List<RecognitionRecord>, onClear: () -> Unit, onBack: () -> Unit) {
    val dateGroups = remember(records) {
        records.sortedByDescending { it.timestamp }.groupBy {
            java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM).format(java.util.Date(it.timestamp))
        }
    }
    Column(Modifier.fillMaxSize().padding(bottom = 112.dp)) {
        ScreenHeader("Recognition History", p, onBack = onBack, trailing = {
            if (records.isNotEmpty()) TextButton(onClick = onClear) { Text("Clear all", color = p.accent, fontSize = 9.sp) }
        })
        if (records.isEmpty()) EmptyPanel("No recognized songs yet", "Songs you identify will appear here, grouped by date.", p, "Back to recognition", onBack)
        else LazyColumn(contentPadding = PaddingValues(start = 19.dp, end = 19.dp, bottom = 22.dp)) {
            dateGroups.forEach { (date, itemsForDate) ->
                item(key = "date_$date") {
                    Text(date.uppercase(), color = p.accent, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold,
                        letterSpacing = .4.sp, modifier = Modifier.padding(start = 5.dp, top = 18.dp, bottom = 8.dp))
                }
                items(itemsForDate, key = { it.id }) { record ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(47.dp).clip(RoundedCornerShape(12.dp)).background(Brush.linearGradient(listOf(Color(0xFFE4A2B6), Color(0xFF604477), Color(0xFF11172C)))), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.MusicNote, null, tint = p.text, modifier = Modifier.size(20.dp))
                        }
                        Column(Modifier.weight(1f).padding(start = 11.dp)) {
                            Text(record.title, color = p.text, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(record.details, color = p.muted, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 5.dp))
                        }
                        Text(java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(java.util.Date(record.timestamp)), color = p.muted, fontSize = 9.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchScreen(tracks: List<AudioTrack>, query: String, onQuery: (String)->Unit, p: ThemePack, favorites: Set<Long>, onFavorite: (Long) -> Unit,
                          onPlay:(Int)->Unit,onBack:()->Unit,onDelete:(AudioTrack)->Unit) {
    val context = LocalContext.current
    val searchFocusRequester = remember { FocusRequester() }
    val searchPrefs = remember(context) { context.getSharedPreferences("overplayer_search_history", Context.MODE_PRIVATE) }
    var recentQueries by remember { mutableStateOf(searchPrefs.getStringSet("recent", emptySet()).orEmpty().toList().take(8)) }
    var found by remember { mutableStateOf<List<IndexedValue<AudioTrack>>>(emptyList()) }
    var filtering by remember { mutableStateOf(false) }
    LaunchedEffect(query, tracks) {
        if (query.isBlank()) { found = emptyList(); filtering = false }
        else {
            filtering = true
            val normalized = query.trim()
            val result = withContext(Dispatchers.Default) {
                tracks.withIndex().filter { (_, track) -> "${track.title} ${track.artist} ${track.album}".contains(normalized, true) }
            }
            found = result
            filtering = false
            delay(650)
            if (normalized.length >= 2) {
                recentQueries = (listOf(normalized) + recentQueries.filterNot { it.equals(normalized, true) }).take(8)
                searchPrefs.edit().putStringSet("recent", recentQueries.toSet()).apply()
            }
        }
    }
    Column(Modifier.fillMaxSize().padding(bottom = 158.dp)) {
        ScreenHeader("Search", p, onBack = onBack, showBack = false, trailing = {
            IconButton(onClick = { searchFocusRequester.requestFocus() }, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Default.Search, "Focus search", tint = p.accent, modifier = Modifier.size(18.dp))
            }
        })
        Spacer(Modifier.height(19.dp))
        OutlinedTextField(value = query, onValueChange = onQuery,
            modifier = Modifier.fillMaxWidth().height(54.dp).padding(horizontal = 19.dp).focusRequester(searchFocusRequester),
            placeholder = { Text("Songs, artists, albums...", color = p.muted, fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = p.accent) }, singleLine = true,
            shape = RoundedCornerShape(17.dp), textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = p.text, unfocusedTextColor = p.text,
                focusedBorderColor = p.accent.copy(.55f), unfocusedBorderColor = p.line,
                focusedContainerColor = Color.White.copy(.035f), unfocusedContainerColor = Color.White.copy(.025f), cursorColor = p.accent))
        if (query.isBlank()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Browse by mood", color = p.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("Explore", color = p.muted, fontSize = 10.sp)
            }
            val moods = listOf("Chill & Relax" to "Soft sounds for slow moments", "Focus" to "Stay in your zone", "Night Drive" to "For the road after dark", "Energy" to "Turn it up")
            Column(Modifier.padding(horizontal = 19.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                moods.chunked(2).forEachIndexed { rowIndex, pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                        pair.forEachIndexed { colIndex, mood ->
                            val brush = when (rowIndex * 2 + colIndex) {
                                0 -> listOf(Color(0xFF5B367D), Color(0xFF211C3D)); 1 -> listOf(Color(0xFF24556B), Color(0xFF17263D))
                                2 -> listOf(Color(0xFF8B4E69), Color(0xFF34223F)); else -> listOf(Color(0xFF79613B), Color(0xFF34273A))
                            }
                            Column(Modifier.weight(1f).height(105.dp).clip(RoundedCornerShape(18.dp))
                                .background(Brush.linearGradient(brush)).border(1.dp, p.line.copy(alpha = p.line.alpha * .55f), RoundedCornerShape(18.dp))
                                .padding(14.dp), verticalArrangement = Arrangement.Bottom) {
                                Text(mood.first, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text(mood.second, color = Color.White.copy(.72f), fontSize = 9.sp, modifier = Modifier.padding(top = 5.dp))
                            }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 22.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Recent Searches", color = p.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                TextButton(onClick = { recentQueries = emptyList(); searchPrefs.edit().remove("recent").apply() }, enabled = recentQueries.isNotEmpty()) {
                    Text("Clear", color = p.muted, fontSize = 10.sp)
                }
            }
            if (recentQueries.isEmpty()) Text("Your recent searches will appear here.", color = p.muted, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
            else LazyColumn(contentPadding = PaddingValues(start = 19.dp, end = 19.dp, bottom = 20.dp)) {
                items(recentQueries, key = { it }) { term ->
                    val matchedTrack = remember(tracks, term) {
                        tracks.firstOrNull { track -> track.title.equals(term, true) || track.artist.equals(term, true) || track.album.equals(term, true) }
                    }
                    val recentKind = matchedTrack?.let { track ->
                        when {
                            track.title.equals(term, true) -> "Song · ${track.artist}"
                            track.artist.equals(term, true) -> "Artist"
                            track.album.equals(term, true) -> "Album · ${track.artist}"
                            else -> "Recent search"
                        }
                    } ?: "Recent search"
                    Row(Modifier.fillMaxWidth().clickable { onQuery(term) }.padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(43.dp).clip(RoundedCornerShape(12.dp)).background(Brush.linearGradient(approvedTrackArtColors(matchedTrack?.id ?: term.hashCode().toLong()))), contentAlignment = Alignment.Center) {
                            if (matchedTrack?.albumArtUri != null) AsyncImage(model = matchedTrack.albumArtUri, contentDescription = "Recent search artwork", modifier = Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                            else Icon(Icons.Default.History, null, tint = Color.White)
                        }
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(term, color = p.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(recentKind, color = p.muted, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                        }
                        Icon(Icons.Default.NorthWest, null, tint = p.muted, modifier = Modifier.size(17.dp))
                    }
                }
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 17.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Search Results", color = p.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(if (filtering) "Searching…" else "${found.size} results", color = p.muted, fontSize = 10.sp)
            }
            if (filtering) Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.TopCenter) { CircularProgressIndicator(color = p.accent, modifier = Modifier.padding(28.dp)) }
            else if (found.isEmpty()) EmptyPanel("No results found", "Try another song, artist or album name.", p, "Clear search", { onQuery("") })
            else LazyColumn(contentPadding = PaddingValues(start = 19.dp, end = 19.dp, bottom = 24.dp)) {
                itemsIndexed(found, key = { _, pair -> pair.value.id }) { visibleIndex, pair ->
                    Box(Modifier.fillMaxWidth()) {
                        TrackRow(pair.value, p, favorites.contains(pair.value.id), { onFavorite(pair.value.id) }, { onPlay(pair.index) }, { onDelete(pair.value) }, animateEntrance = visibleIndex < 8, entranceDelayMillis = visibleIndex * 32L)
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeScreen(p: ThemePack, selected: String, onSelect:(String)->Unit, onBack:()->Unit) {
    Box(Modifier.fillMaxSize().background(Color(0xBD050611)).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp).widthIn(max = 390.dp)
            .clip(RoundedCornerShape(23.dp)).background(Brush.linearGradient(listOf(p.surface, p.bg)))
            .border(1.dp, p.line, RoundedCornerShape(23.dp)).clickable { }
            .padding(19.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Choose your vibe", color = p.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("PERSONALIZE YOUR OVERPLAYER", color = p.muted, fontSize = 8.sp, letterSpacing = 1.4.sp, modifier = Modifier.padding(top = 5.dp))
                }
                Box(Modifier.size(32.dp).clip(RoundedCornerShape(11.dp)).background(Color.White.copy(.05f))
                    .border(1.dp, Color.White.copy(.10f), RoundedCornerShape(11.dp)).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Close, "Close themes", tint = p.text, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(Modifier.height(17.dp))
            Column(Modifier.heightIn(max = 510.dp).verticalScroll(rememberScrollState())) {
                themes.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { theme ->
                            val chosen = selected == theme.name
                            Row(Modifier.weight(1f).padding(bottom = 10.dp).clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(.035f)).border(if (chosen) 1.5.dp else 1.dp,
                                    if (chosen) theme.accent else Color.White.copy(.09f), RoundedCornerShape(14.dp))
                                .clickable { onSelect(theme.name) }.padding(9.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(28.dp).clip(RoundedCornerShape(9.dp)).background(Brush.linearGradient(listOf(theme.accent, theme.second))))
                                Text(theme.name, color = theme.text, fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 8.dp))
                                if (chosen) Icon(Icons.Default.CheckCircle, null, tint = theme.accent, modifier = Modifier.size(15.dp))
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
            Text("Text and icons automatically adjust for clear contrast.", color = p.muted, fontSize = 9.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 7.dp))
        }
    }
}

@Composable
private fun NavigationDrawer(p: ThemePack, onClose:()->Unit, onNavigate:(Screen)->Unit) {
    Box(Modifier.fillMaxSize().background(Color(0x8803040B)).clickable(enabled = true, onClick = { onClose() }) , contentAlignment = Alignment.CenterStart) {
        AnimatedVisibility(visible = true, enter = slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) { -it } + fadeIn(tween(180))) {
            Column(Modifier.fillMaxHeight().fillMaxWidth(.68f).widthIn(max = 250.dp)
                .background(Brush.linearGradient(listOf(p.surface, p.bg, p.bg)))
                .drawBehind {
                    drawRect(Brush.radialGradient(listOf(p.glow.copy(alpha = .38f), Color.Transparent),
                        center = Offset(size.width * .08f, 0f), radius = size.width * .95f))
                    drawRect(Brush.radialGradient(listOf(p.second.copy(alpha = .24f), Color.Transparent),
                        center = Offset(size.width, size.height * .48f), radius = size.width * .92f))
                }
                .border(width = 1.dp, color = p.line, shape = RoundedCornerShape(topEnd = 18.dp, bottomEnd = 18.dp))
                .clickable { }
                .padding(start = 10.dp, end = 10.dp, top = 24.dp, bottom = 16.dp)) {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(p.accent.copy(.22f), p.second.copy(.15f), Color.White.copy(.035f))))
                    .border(1.dp, p.line, RoundedCornerShape(16.dp)).padding(horizontal = 10.dp, vertical = 13.dp)) {
                    Text("OVERPLAYER", color = p.accent, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.5.sp)
                    Text("Your music space", color = p.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 5.dp))
                    Text("YOUR SOUND. YOUR SPACE.", color = p.muted, fontSize = 7.sp, letterSpacing = 1.1.sp, modifier = Modifier.padding(top = 4.dp))
                }
                Text("PLAYBACK", color = p.muted, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp,
                    modifier = Modifier.padding(start = 6.dp, top = 18.dp, bottom = 6.dp))
                val playbackEntries = listOf(
                    "Now Playing" to Screen.NOW_PLAYING, "Library" to Screen.LIBRARY, "Lyrics" to Screen.LYRICS,
                    "Playing Queue" to Screen.QUEUE, "Equalizer" to Screen.EQUALIZER
                )
                playbackEntries.forEachIndexed { index, (label, target) ->
                    DrawerItem(label, target, p, index) { onNavigate(target) }
                }
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(.08f)))
                Text("DISCOVER", color = p.muted, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp,
                    modifier = Modifier.padding(start = 6.dp, top = 13.dp, bottom = 6.dp))
                listOf("Music Recognition" to Screen.RECOGNITION, "Recognition History" to Screen.HISTORY).forEachIndexed { index, (label, target) ->
                    DrawerItem(label, target, p, index + 5) { onNavigate(target) }
                }
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(.08f)))
                DrawerItem("Theme", Screen.THEMES, p, 8) { onNavigate(Screen.THEMES) }
                Spacer(Modifier.weight(1f))
                Text("Made for the love of music  ✦", color = p.muted, fontSize = 8.sp, modifier = Modifier.padding(start = 5.dp, bottom = 5.dp))
            }
        }
    }
}

@Composable
private fun DrawerItem(label: String, target: Screen, p: ThemePack, index: Int, onClick: () -> Unit) {
    val icon = when (target) {
        Screen.NOW_PLAYING -> Icons.Default.MusicNote
        Screen.LIBRARY -> Icons.Default.LibraryMusic
        Screen.LYRICS -> Icons.Default.Subtitles
        Screen.QUEUE -> Icons.Default.QueueMusic
        Screen.EQUALIZER -> Icons.Default.Equalizer
        Screen.RECOGNITION -> Icons.Default.GraphicEq
        Screen.HISTORY -> Icons.Default.History
        else -> Icons.Default.Palette
    }
    var visible by remember(target) { mutableStateOf(false) }
    LaunchedEffect(target) { delay(index * 28L); visible = true }
    AnimatedVisibility(visible = visible, enter = fadeIn(tween(160)) + slideInHorizontally(tween(200)) { -it / 6 }) {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp)).clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(29.dp).clip(RoundedCornerShape(10.dp)).background(Brush.linearGradient(listOf(p.accent.copy(.22f), p.second.copy(.14f))))
                .border(1.dp, p.line.copy(alpha = p.line.alpha * .8f), RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = p.accent, modifier = Modifier.size(16.dp))
            }
            Text(label, color = p.text, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f).padding(start = 8.dp))
            Icon(Icons.Default.ChevronRight, null, tint = p.muted, modifier = Modifier.size(16.dp))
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

    Column(Modifier.fillMaxSize().padding(bottom = if (showHeader) 158.dp else 0.dp)) {
        if (showHeader || selected != null) ScreenHeader(if (selected == null) "Playlists" else selected!!, p,
            onBack = { if (selected != null) selected = null else onBack() },
            trailing = {
                if (selected == null) TextButton(onClick = { name = ""; showCreate = true }) { Text("New +", color = p.accent) }
                else TextButton(onClick = { selectedToAdd = emptySet(); showAddTracks = true }) { Text("Add songs +", color = p.accent) }
            })
        else Row(Modifier.fillMaxWidth().padding(horizontal = 19.dp, vertical = 7.dp), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = { name = ""; showCreate = true }) { Text("New Playlist +", color = p.accent) }
        }

        if (selected == null) {
            if (playlists.isEmpty()) {
                EmptyPanel("No playlists yet", "Create a playlist, then add songs from your device library.", p, "Create playlist", { showCreate = true })
            } else {
                LazyColumn(contentPadding = PaddingValues(bottom = 20.dp)) {
                    items(playlists.keys.sortedBy { it.lowercase() }, key = { it }) { playlist ->
                        Row(Modifier.fillMaxWidth().padding(horizontal = 19.dp, vertical = 4.dp).clip(RoundedCornerShape(16.dp))
                            .background(Brush.linearGradient(listOf(Color.White.copy(.04f), Color.White.copy(.018f))))
                            .border(1.dp, p.line.copy(alpha = p.line.alpha * .55f), RoundedCornerShape(16.dp)).clickable { selected = playlist }
                            .padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(48.dp).clip(RoundedCornerShape(13.dp)).background(Brush.linearGradient(listOf(p.accent.copy(.42f), p.second.copy(.22f)))), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.PlaylistPlay, null, tint = p.text, modifier = Modifier.size(26.dp))
                            }
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text(playlist, color = p.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                Text("${playlists[playlist]?.size ?: 0} songs · Playlist", color = p.muted, fontSize = 10.sp, modifier = Modifier.padding(top = 5.dp))
                            }
                            IconButton(onClick = { renameTarget = playlist; renameValue = playlist; showRename = true }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.Edit, "Rename playlist", tint = p.muted, modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = { deleteTarget = playlist; showDeleteConfirm = true }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.MoreVert, "Playlist options", tint = p.muted, modifier = Modifier.size(17.dp))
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
private fun StorageUsageCard(tracks: List<AudioTrack>, p: ThemePack) {
    var musicBytes by remember { mutableLongStateOf(0L) }
    var storageTotal by remember { mutableLongStateOf(0L) }
    var storageAvailable by remember { mutableLongStateOf(0L) }
    LaunchedEffect(tracks) {
        val stats = withContext(Dispatchers.IO) {
            val musicSize = tracks.sumOf { it.sizeBytes.coerceAtLeast(0L) }
            val storage = runCatching { StatFs(Environment.getExternalStorageDirectory().absolutePath) }.getOrNull()
            Triple(musicSize, storage?.totalBytes ?: 0L, storage?.availableBytes ?: 0L)
        }
        musicBytes = stats.first; storageTotal = stats.second; storageAvailable = stats.third
    }
    val usedRatio = if (storageTotal > 0L) ((storageTotal - storageAvailable).toFloat() / storageTotal).coerceIn(0f, 1f) else 0f
    fun formatBytes(bytes: Long): String = when {
        bytes >= 1024L * 1024L * 1024L -> "%.1f GB".format(bytes / (1024.0 * 1024.0 * 1024.0))
        bytes >= 1024L * 1024L -> "%.0f MB".format(bytes / (1024.0 * 1024.0))
        else -> "%.0f KB".format(bytes / 1024.0)
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 19.dp, vertical = 9.dp).clip(RoundedCornerShape(18.dp))
        .background(Brush.linearGradient(listOf(p.card.copy(alpha = .85f), p.surface.copy(alpha = .72f))))
        .border(1.dp, p.line, RoundedCornerShape(18.dp)).padding(15.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("◫  Internal Storage", color = p.text, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text(if (storageTotal > 0L) "${(usedRatio * 100).toInt()}% used" else "Storage info unavailable", color = p.muted, fontSize = 9.sp)
        }
        Box(Modifier.fillMaxWidth().padding(vertical = 11.dp).height(6.dp).clip(CircleShape).background(Color.White.copy(.10f))) {
            if (storageTotal > 0L) Box(Modifier.fillMaxWidth(usedRatio).fillMaxHeight().clip(CircleShape)
                .background(Brush.horizontalGradient(listOf(p.accent, p.second))))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Music files · ${formatBytes(musicBytes)}", color = p.muted, fontSize = 9.sp)
            Text(if (storageTotal > 0L) "${formatBytes(storageAvailable)} available" else "${tracks.size} audio files", color = p.muted, fontSize = 9.sp)
        }
    }
}

@Composable
private fun FoldersOverviewScreen(tracks: List<AudioTrack>, p: ThemePack, onBack: () -> Unit, onRefresh: () -> Unit, onOpenFolder: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    var sortAscending by remember { mutableStateOf(true) }
    var folderMoreExpanded by remember { mutableStateOf(false) }
    var folderNames by remember(tracks) { mutableStateOf(emptyList<String>()) }
    var foldersLoading by remember { mutableStateOf(true) }
    LaunchedEffect(tracks, query, sortAscending) {
        foldersLoading = true
        folderNames = withContext(Dispatchers.Default) {
            val names = tracks.map { it.folderPath.ifBlank { "Unknown folder" } }.distinct().filter { it.contains(query, true) }
            if (sortAscending) names.sortedBy { it.lowercase() } else names.sortedByDescending { it.lowercase() }
        }
        foldersLoading = false
    }
    var folderCounts by remember(tracks) { mutableStateOf<Map<String, Int>>(emptyMap()) }
    LaunchedEffect(tracks) {
        folderCounts = withContext(Dispatchers.Default) {
            tracks.groupingBy { it.folderPath.ifBlank { "Unknown folder" } }.eachCount()
        }
    }
    Column(Modifier.fillMaxSize().padding(bottom = 158.dp)) {
        ScreenHeader("Folders", p, onBack = onBack, showBack = false, subtitleOverride = "Browse music by storage location. · ${folderNames.size} folders", trailing = {
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(13.dp)).background(p.surface.copy(alpha = .38f))
                .border(1.dp, p.line, RoundedCornerShape(13.dp)).clickable(onClick = onRefresh), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Refresh, "Refresh folders", tint = p.accent, modifier = Modifier.size(18.dp))
            }
            Box {
                IconButton(onClick = { folderMoreExpanded = true }, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Default.MoreHoriz, "Folder options", tint = p.accent, modifier = Modifier.size(19.dp))
                }
                DropdownMenu(expanded = folderMoreExpanded, onDismissRequest = { folderMoreExpanded = false }) {
                    DropdownMenuItem(text = { Text("Sort A–Z") }, onClick = { folderMoreExpanded = false; sortAscending = true })
                    DropdownMenuItem(text = { Text("Sort Z–A") }, onClick = { folderMoreExpanded = false; sortAscending = false })
                    DropdownMenuItem(text = { Text("Refresh folders") }, onClick = { folderMoreExpanded = false; onRefresh() })
                }
            }
        })
        StorageUsageCard(tracks, p)
        Spacer(Modifier.height(18.dp))
        OutlinedTextField(value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 19.dp),
            placeholder = { Text("Search folders...", color = p.muted, fontSize = 12.sp) },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = p.muted, modifier = Modifier.size(17.dp)) }, singleLine = true,
            shape = RoundedCornerShape(15.dp), textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp),
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = p.text, unfocusedTextColor = p.text, focusedBorderColor = p.accent.copy(.55f), unfocusedBorderColor = p.line, focusedContainerColor = Color.White.copy(.025f), unfocusedContainerColor = Color.White.copy(.025f)))
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Music Folders", color = p.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text(if (sortAscending) "A–Z  ⌄" else "Z–A  ⌄", color = p.accent, fontSize = 10.sp,
                modifier = Modifier.clickable { sortAscending = !sortAscending })
        }
        if (foldersLoading) Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = p.accent, strokeWidth = 2.dp)
        } else if (folderNames.isEmpty()) EmptyPanel("No folders found", "No audio folders match your search.", p, "Clear search", { query = "" })
        else LazyColumn(contentPadding = PaddingValues(start = 19.dp, end = 19.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(folderNames, key = { it }) { folder ->
                val count = folderCounts[folder] ?: 0
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(Brush.linearGradient(listOf(Color.White.copy(.04f), Color.White.copy(.018f))))
                    .border(1.dp, p.line.copy(alpha = p.line.alpha * .55f), RoundedCornerShape(17.dp)).clickable { onOpenFolder(folder) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(p.accent.copy(.42f), p.second.copy(.20f)))), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Folder, null, tint = p.text, modifier = Modifier.size(23.dp))
                    }
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(folder.substringAfterLast('/'), color = p.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Text("Internal storage / ${folder.substringAfterLast('/')}", color = p.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 5.dp))
                    }
                    Text("$count songs", color = p.muted, fontSize = 10.sp)
                    Icon(Icons.Default.ChevronRight, null, tint = p.muted, modifier = Modifier.padding(start = 5.dp))
                }
            }
        }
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

    Column(Modifier.fillMaxSize().padding(bottom = 158.dp)) {
        ScreenHeader(folder.substringAfterLast('/').ifBlank { folder }, p, onBack = onBack)
        if (isLoading) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = p.accent, strokeWidth = 2.dp)
                Text("Loading folder…", color = p.muted, fontSize = 11.sp, modifier = Modifier.padding(start = 10.dp))
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${folderTracks.size} songs", color = p.text, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("Folder contents", color = p.muted, fontSize = 9.sp)
            }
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

private fun approvedTrackArtColors(trackId: Long): List<Color> = when (kotlin.math.abs(trackId % 5L).toInt()) {
    0 -> listOf(Color(0xFFE9A5BD), Color(0xFF403765), Color(0xFF11182F))
    1 -> listOf(Color(0xFF709AB8), Color(0xFF283352), Color(0xFFC37A9A))
    2 -> listOf(Color(0xFFE2A36F), Color(0xFF694F68), Color(0xFF172037))
    3 -> listOf(Color(0xFF83B8A2), Color(0xFF2B4A57), Color(0xFF172338))
    else -> listOf(Color(0xFFC59BD9), Color(0xFF493764), Color(0xFF172038))
}

@Composable
private fun VerticalEqBand(
    value: Float,
    label: String,
    palette: ThemePack,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val clamped = value.coerceIn(-12f, 12f)
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(
            modifier = Modifier.fillMaxWidth().height(112.dp)
                .pointerInput(Unit) {
                    detectTapGestures { point ->
                        val normalized = (1f - point.y / size.height).coerceIn(0f, 1f)
                        latestOnValueChange(normalized * 24f - 12f)
                    }
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        val normalized = (1f - change.position.y / size.height).coerceIn(0f, 1f)
                        latestOnValueChange(normalized * 24f - 12f)
                    }
                }
        ) {
            val x = size.width / 2f
            val top = 7.dp.toPx()
            val bottom = size.height - 7.dp.toPx()
            val center = (top + bottom) / 2f
            val thumbY = bottom - ((clamped + 12f) / 24f) * (bottom - top)
            drawLine(Color.White.copy(alpha = .18f), Offset(x, top), Offset(x, bottom),
                strokeWidth = 4.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawLine(palette.accent.copy(alpha = .85f), Offset(x, center), Offset(x, thumbY),
                strokeWidth = 4.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawCircle(Color.White.copy(alpha = .95f), radius = 5.dp.toPx(), center = Offset(x, thumbY))
            drawCircle(palette.accent, radius = 3.dp.toPx(), center = Offset(x, thumbY))
        }
        Text(label, color = palette.muted, fontSize = 7.sp, maxLines = 1,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 3.dp))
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
