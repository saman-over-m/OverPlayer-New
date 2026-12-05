package com.overplayer.app

import android.media.audiofx.BassBoost
import android.media.audiofx.LoudnessEnhancer
import android.os.CountDownTimer
import android.media.audiofx.Equalizer
import android.net.Uri
import android.app.PendingIntent
import android.content.Intent
import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

class PlaybackService : MediaSessionService() {
    companion object {
        @Volatile private var activeService: PlaybackService? = null
        fun applySoundPreset(name: String, bass: Int) { activeService?.applyPreset(name, bass) }
        fun startSleepTimer(minutes: Int) { activeService?.startTimer(minutes) }
        fun cancelSleepTimer() { activeService?.sleepTimer?.cancel(); activeService?.sleepTimer = null }
        fun setEffectsEnabled(enabled: Boolean) { activeService?.setEffectsEnabledInternal(enabled) }
        fun applyCustomBands(values: List<Float>, bass: Int) { activeService?.applyCustomBandsInternal(values, bass) }
        fun setVolumeBoost(percent: Int) { activeService?.setVolumeBoostInternal(percent) }
    }
    private var mediaSession: MediaSession? = null
    private var exoPlayer: ExoPlayer? = null
    private var effectsEnabled: Boolean = false
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var volumeBoostPercent: Int = 100
    private var graphicEqCurve: List<Float> = List(31) { 0f }
    private var bassBoostPercent: Int = 50
    private var sleepTimer: CountDownTimer? = null
    private val stateHandler = Handler(Looper.getMainLooper())
    private var restoringState = false
    private val persistPlaybackState = object : Runnable {
        override fun run() {
            val player = exoPlayer ?: return
            savePlaybackState(player)
            if (player.isPlaying) stateHandler.postDelayed(this, 5_000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        activeService = this
        val player = ExoPlayer.Builder(this).build().apply {
            // handleAudioFocus=true delegates transient focus loss (calls/navigation
            // prompts/other apps) and recovery to ExoPlayer. Noisy handling below
            // pauses when wired/Bluetooth headphones are physically disconnected.
            setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), true
            )
            setHandleAudioBecomingNoisy(true)
            addAnalyticsListener(object : AnalyticsListener {
                override fun onAudioSessionIdChanged(eventTime: AnalyticsListener.EventTime, audioSessionId: Int) {
                    attachEffects(audioSessionId)
                }
            })
        }
        exoPlayer = player
        player.addListener(object : androidx.media3.common.Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                persistPlaybackDiagnostics(player, null)
                if (playbackState == androidx.media3.common.Player.STATE_ENDED) savePlaybackState(player)
            }
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                persistPlaybackDiagnostics(player, error.errorCodeName)
                savePlaybackState(player)
            }
            override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
                savePlaybackState(player)
            }
            override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
                if (!restoringState) savePlaybackState(player)
            }
            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                if (!restoringState) savePlaybackState(player)
            }
            override fun onRepeatModeChanged(repeatMode: Int) {
                if (!restoringState) savePlaybackState(player)
            }
            override fun onPositionDiscontinuity(
                oldPosition: androidx.media3.common.Player.PositionInfo,
                newPosition: androidx.media3.common.Player.PositionInfo,
                reason: Int
            ) { savePlaybackState(player) }
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                stateHandler.removeCallbacks(persistPlaybackState)
                if (isPlaying) stateHandler.postDelayed(persistPlaybackState, 5_000L)
                savePlaybackState(player)
            }
        })
        restorePlaybackState(player)
        // The MediaSession is the single source of truth for notification, lock-screen,
        // headset and Bluetooth AVRCP controls. Explicit session activity makes the
        // media notification open the existing player task rather than a second copy.
        val sessionActivity = PendingIntent.getActivity(
            this,
            1001,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivity)
            .build()
    }

    private var activeAudioSessionId: Int = 0
    private var equalizerStatus: String = "waiting"
    private var bassBoostStatus: String = "waiting"
    private var loudnessStatus: String = "waiting"

    private fun attachEffects(sessionId: Int) {
        releaseEffects()
        activeAudioSessionId = sessionId
        if (sessionId <= 0) {
            equalizerStatus = "waiting"
            bassBoostStatus = "waiting"
            loudnessStatus = "waiting"
            persistEffectDiagnostics()
            return
        }

        // Create each Android AudioEffect independently. One unsupported effect must
        // never prevent the other effects from being attached to this audio session.
        equalizer = runCatching { Equalizer(0, sessionId) }.getOrNull()
        val eqHasControl = runCatching { equalizer?.hasControl() == true }.getOrDefault(false)
        val eqEnabled = eqHasControl && runCatching { equalizer?.enabled = effectsEnabled }.isSuccess
        equalizerStatus = when {
            equalizer == null -> "unsupported"
            !eqHasControl -> "no_control"
            !eqEnabled -> "error"
            effectsEnabled -> "ready"
            else -> "off"
        }

        bassBoost = runCatching { BassBoost(0, sessionId) }.getOrNull()
        val bassHasControl = runCatching { bassBoost?.hasControl() == true }.getOrDefault(false)
        val bassEnabled = bassHasControl && runCatching { bassBoost?.enabled = effectsEnabled }.isSuccess
        bassBoostStatus = when {
            bassBoost == null -> "unsupported"
            !bassHasControl -> "no_control"
            !bassEnabled -> "error"
            effectsEnabled -> "ready"
            else -> "off"
        }

        loudnessEnhancer = runCatching { LoudnessEnhancer(sessionId) }.getOrNull()
        val loudnessHasControl = runCatching { loudnessEnhancer?.hasControl() == true }.getOrDefault(false)
        val loudnessConfigured = loudnessHasControl && runCatching {
            loudnessEnhancer?.setTargetGain(volumeBoostGainMb())
            loudnessEnhancer?.enabled = volumeBoostPercent > 100
        }.isSuccess
        loudnessStatus = when {
            loudnessEnhancer == null -> "unsupported"
            !loudnessHasControl -> "no_control"
            !loudnessConfigured -> "error"
            volumeBoostPercent > 100 -> "ready"
            else -> "off"
        }

        applyCustomBandsInternal(graphicEqCurve, bassBoostPercent)
        persistEffectDiagnostics()
    }


    private fun persistPlaybackDiagnostics(player: ExoPlayer, errorCode: String?) {
        runCatching {
            getSharedPreferences("overplayer_playback_diagnostics", MODE_PRIVATE).edit()
                .putInt("playback_state", player.playbackState)
                .putBoolean("play_when_ready", player.playWhenReady)
                .putBoolean("is_playing", player.isPlaying)
                .putString("last_error", errorCode.orEmpty())
                .putLong("updated_at", System.currentTimeMillis())
                .apply()
        }
    }

    /** Persist queue metadata and position so process death does not erase the listening session. */
    private fun savePlaybackState(player: ExoPlayer) {
        if (restoringState) return
        runCatching {
            val prefs = getSharedPreferences("overplayer_playback_state", MODE_PRIVATE)
            if (player.mediaItemCount <= 0 || player.currentMediaItemIndex == C.INDEX_UNSET) {
                prefs.edit().remove("queue").remove("index").remove("position").apply()
                return
            }
            val items = JSONArray()
            for (index in 0 until player.mediaItemCount) {
                val item = player.getMediaItemAt(index)
                val uri = item.localConfiguration?.uri ?: continue
                val metadata = item.mediaMetadata
                items.put(JSONObject().apply {
                    put("id", item.mediaId)
                    put("uri", uri.toString())
                    put("title", metadata.title?.toString().orEmpty())
                    put("artist", metadata.artist?.toString().orEmpty())
                    put("album", metadata.albumTitle?.toString().orEmpty())
                    put("artwork_uri", metadata.artworkUri?.toString().orEmpty())
                })
            }
            if (items.length() == 0) return
            prefs.edit()
                .putString("queue", items.toString())
                .putInt("index", player.currentMediaItemIndex.coerceAtLeast(0))
                .putLong("position", player.currentPosition.coerceAtLeast(0L))
                .putBoolean("shuffle_enabled", player.shuffleModeEnabled)
                .putInt("repeat_mode", player.repeatMode)
                .putLong("saved_at", System.currentTimeMillis())
                .apply()
        }
    }

    /** Restore paused by design; the user explicitly resumes playback. */
    private fun restorePlaybackState(player: ExoPlayer) {
        val prefs = getSharedPreferences("overplayer_playback_state", MODE_PRIVATE)
        val raw = prefs.getString("queue", null) ?: return
        runCatching {
            val array = JSONArray(raw)
            val items = (0 until array.length()).mapNotNull { index ->
                val entry = array.optJSONObject(index) ?: return@mapNotNull null
                val uri = entry.optString("uri").takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
                    ?: return@mapNotNull null
                androidx.media3.common.MediaItem.Builder()
                    .setMediaId(entry.optString("id", uri.toString()))
                    .setUri(uri)
                    .setMediaMetadata(androidx.media3.common.MediaMetadata.Builder()
                        .setTitle(entry.optString("title"))
                        .setArtist(entry.optString("artist"))
                        .setAlbumTitle(entry.optString("album"))
                        .setArtworkUri(entry.optString("artwork_uri").takeIf { it.isNotBlank() }?.let(Uri::parse))
                        .build())
                    .build()
            }
            if (items.isEmpty()) return
            val index = prefs.getInt("index", 0).coerceIn(0, items.lastIndex)
            val position = prefs.getLong("position", 0L).coerceAtLeast(0L)
            restoringState = true
            player.setMediaItems(items, index, position)
            player.shuffleModeEnabled = prefs.getBoolean("shuffle_enabled", false)
            player.repeatMode = prefs.getInt("repeat_mode", Player.REPEAT_MODE_OFF)
                .coerceIn(Player.REPEAT_MODE_OFF, Player.REPEAT_MODE_ALL)
            player.prepare()
            player.pause()
            restoringState = false
        }.onFailure {
            restoringState = false
            getSharedPreferences("overplayer_playback_state", MODE_PRIVATE).edit()
                .remove("queue").remove("index").remove("position").apply()
        }
    }

    private fun persistEffectDiagnostics() {
        runCatching {
            getSharedPreferences("overplayer_audio_diagnostics", MODE_PRIVATE).edit()
                .putInt("audio_session_id", activeAudioSessionId)
                .putString("equalizer", equalizerStatus)
                .putString("bass_boost", bassBoostStatus)
                .putString("loudness_enhancer", loudnessStatus)
                .apply()
        }
    }

    private fun volumeBoostGainMb(): Int =
        ((volumeBoostPercent - 100).coerceIn(0, 50) * 12)

    private fun startTimer(minutes: Int) {
        sleepTimer?.cancel()
        if (minutes <= 0) return
        sleepTimer = object : CountDownTimer(minutes * 60_000L, 1_000L) {
            override fun onTick(millisUntilFinished: Long) = Unit
            override fun onFinish() { mediaSession?.player?.pause(); sleepTimer = null }
        }.start()
    }

    private fun applyPreset(name: String, bass: Int) {
        val sevenBand = when (name) {
            "Bass Boost" -> listOf(8f, 6f, 3f, 0f, 0f, 1f, 2f)
            "Vocal" -> listOf(-3f, -1f, 3f, 5f, 4f, 1f, 0f)
            "Classical" -> listOf(3f, 2f, -1f, 1f, 2f, 3f, 3f)
            "Electronic" -> listOf(5f, 3f, -1f, 2f, 4f, 5f, 4f)
            else -> List(7) { 0f }
        }
        val graphicCurve = List(31) { index ->
            val position = index / 5f
            val low = position.toInt().coerceIn(0, 6)
            val high = (low + 1).coerceAtMost(6)
            val fraction = position - low
            sevenBand[low] * (1f - fraction) + sevenBand[high] * fraction
        }
        applyCustomBandsInternal(graphicCurve, bass)
    }

    private fun setEffectsEnabledInternal(enabled: Boolean) {
        effectsEnabled = enabled
        val eqHasControl = runCatching { equalizer?.hasControl() == true }.getOrDefault(false)
        val eqOk = eqHasControl && runCatching { equalizer?.enabled = enabled }.isSuccess
        val bassHasControl = runCatching { bassBoost?.hasControl() == true }.getOrDefault(false)
        val bassOk = bassHasControl && runCatching { bassBoost?.enabled = enabled }.isSuccess
        equalizerStatus = when {
            equalizer == null && activeAudioSessionId <= 0 -> "waiting"
            equalizer == null -> "unsupported"
            !eqHasControl -> "no_control"
            !eqOk -> "error"
            !enabled -> "off"
            else -> "ready"
        }
        bassBoostStatus = when {
            bassBoost == null && activeAudioSessionId <= 0 -> "waiting"
            bassBoost == null -> "unsupported"
            !bassHasControl -> "no_control"
            !bassOk -> "error"
            !enabled -> "off"
            else -> "ready"
        }
        persistEffectDiagnostics()
    }

    private fun applyCustomBandsInternal(values: List<Float>, bass: Int) {
        graphicEqCurve = if (values.size == 31) values.toList() else List(31) { 0f }
        bassBoostPercent = bass.coerceIn(0, 100)

        val eq = equalizer
        if (eq != null) {
            val hasControl = runCatching { eq.hasControl() }.getOrDefault(false)
            val applied = hasControl && runCatching {
                val range = eq.bandLevelRange
                val hardwareFrequencies = (0 until eq.numberOfBands.toInt()).map { band ->
                    eq.getCenterFreq(band.toShort()).toInt()
                }
                val mappedDb = EqualizerMapping.mapToHardwareBands(graphicEqCurve, hardwareFrequencies)
                mappedDb.forEachIndexed { index, db ->
                    val millibels = (db * 100f).toInt().coerceIn(range[0].toInt(), range[1].toInt())
                    eq.setBandLevel(index.toShort(), millibels.toShort())
                }
            }.isSuccess
            equalizerStatus = when {
                !hasControl -> "no_control"
                !applied -> "error"
                !effectsEnabled -> "off"
                else -> "ready"
            }
        }

        val bass = bassBoost
        if (bass != null) {
            val hasControl = runCatching { bass.hasControl() }.getOrDefault(false)
            val applied = hasControl && runCatching { bass.setStrength((bassBoostPercent * 10).coerceIn(0, 1000).toShort()) }.isSuccess
            bassBoostStatus = when {
                !hasControl -> "no_control"
                !applied -> "error"
                !effectsEnabled -> "off"
                else -> "ready"
            }
        }
        persistEffectDiagnostics()
    }

    private fun setVolumeBoostInternal(percent: Int) {
        volumeBoostPercent = percent.coerceIn(50, 150)
        // Below 100% use ExoPlayer's linear gain. Above 100%, keep the player at
        // unity and use LoudnessEnhancer, whose range is deliberately capped at +6 dB.
        runCatching {
            exoPlayer?.volume = (volumeBoostPercent.coerceAtMost(100) / 100f).coerceIn(0f, 1f)
        }
        val enhancer = loudnessEnhancer
        if (enhancer != null) {
            val applied = runCatching {
                enhancer.setTargetGain(volumeBoostGainMb())
                enhancer.enabled = volumeBoostPercent > 100
            }.isSuccess
            loudnessStatus = when {
                !applied -> "error"
                volumeBoostPercent <= 100 -> "off"
                else -> "ready"
            }
        } else {
            loudnessStatus = if (activeAudioSessionId > 0) "unsupported" else "waiting"
        }
        persistEffectDiagnostics()
    }

    private fun releaseEffects() {
        runCatching { equalizer?.release() }; equalizer = null
        runCatching { bassBoost?.release() }; bassBoost = null
        runCatching { loudnessEnhancer?.release() }; loudnessEnhancer = null
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Persist the latest queue/position before delegating lifecycle policy to
        // MediaSessionService: ongoing playback remains alive after swipe-away,
        // while an idle/paused service is allowed to stop cleanly.
        exoPlayer?.let { savePlaybackState(it) }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        exoPlayer?.let { savePlaybackState(it) }
        stateHandler.removeCallbacks(persistPlaybackState)
        mediaSession?.run { player.release(); release() }
        mediaSession = null
        exoPlayer = null
        activeService = null
        sleepTimer?.cancel(); sleepTimer = null
        releaseEffects()
        super.onDestroy()
    }
}
