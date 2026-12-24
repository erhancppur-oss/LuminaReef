package com.maximasoft.luminareef.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.min

data class EngineState(
    val playing: Boolean = false,
    /** sound id -> volume 0..1 (only enabled layers). */
    val layers: Map<String, Float> = emptyMap(),
    val master: Float = 0.8f,
    /** Wall-clock time the sleep timer ends, 0 = no timer. */
    val sleepEndsAt: Long = 0L,
    val sleepTotalMs: Long = 0L,
    val title: String = "Lumina Reef",
)

/**
 * Real-time synthesizer + mixer. All layers are generated in code on a dedicated audio thread
 * and written to an [AudioTrack]. Thread-safe controls via [state].
 */
@Singleton
class SoundEngine @Inject constructor(@ApplicationContext private val context: Context) {

    private val _state = MutableStateFlow(EngineState())
    val state: StateFlow<EngineState> = _state.asStateFlow()

    private val sr: Int = run {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        am.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)?.toIntOrNull()?.takeIf { it in 22050..48000 } ?: 44100
    }
    private val block = 1024

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var focusRequest: AudioFocusRequest? = null
    private var ducked = false

    @Volatile private var thread: Thread? = null
    @Volatile private var running = false
    private val chime by lazy { ChimeVoice(sr) }
    @Volatile private var chimeRequested = 0

    private val fx by lazy { WaterFx(sr) }
    private val fxQueue = java.util.concurrent.ConcurrentLinkedQueue<Pair<WaterFx.Fx, Float>>()

    /** Plop, nibble or tap on the glass at [x] (0 left .. 1 right). Silent unless the soundscape is on. */
    fun effect(kind: WaterFx.Fx, x: Float) { if (_state.value.playing && fxQueue.size < 6) fxQueue.add(kind to x) }

    /** Fired when the sleep timer ran out and playback stopped by itself. */
    var onSleepFinished: (() -> Unit)? = null
    /** Fired on any state change (used by the media session). */
    var onChanged: ((EngineState) -> Unit)? = null

    // ---------------------------------------------------------------- controls

    fun setLayer(id: String, volume: Float) {
        _state.update { s ->
            val l = s.layers.toMutableMap()
            if (volume <= 0.001f) l.remove(id) else l[id] = volume.coerceIn(0f, 1f)
            s.copy(layers = l)
        }
        changed()
    }

    fun setMix(layers: Map<String, Float>, title: String? = null) {
        _state.update { it.copy(layers = layers.filterValues { v -> v > 0.001f }, title = title ?: it.title) }
        changed()
    }

    fun setMaster(v: Float) { _state.update { it.copy(master = v.coerceIn(0f, 1f)) }; changed() }

    fun setTitle(t: String) { _state.update { it.copy(title = t) }; changed() }

    fun setSleepTimer(minutes: Int) {
        val now = System.currentTimeMillis()
        _state.update {
            if (minutes <= 0) it.copy(sleepEndsAt = 0L, sleepTotalMs = 0L)
            else it.copy(sleepEndsAt = now + minutes * 60_000L, sleepTotalMs = minutes * 60_000L)
        }
        changed()
    }

    fun play() {
        if (_state.value.playing) return
        if (!requestFocus()) return
        _state.update { it.copy(playing = true) }
        startThread()
        changed()
    }

    fun pause() {
        _state.update { it.copy(playing = false) }
        abandonFocus()
        changed()
    }

    fun toggle() = if (_state.value.playing) pause() else play()

    /** A gentle bell, also when nothing else is playing (focus timer, rewards). */
    fun chime(gentle: Boolean = false) {
        chimeRequested = if (gentle) 1 else 2
        startThread()
    }

    private fun changed() { onChanged?.invoke(_state.value) }

    // ---------------------------------------------------------------- audio focus

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS -> pause()
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> pause()
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> ducked = true
            AudioManager.AUDIOFOCUS_GAIN -> ducked = false
        }
    }

    private fun requestFocus(): Boolean {
        val r = if (Build.VERSION.SDK_INT >= 26) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(attributes)
                .setOnAudioFocusChangeListener(focusListener)
                .setWillPauseWhenDucked(false)
                .build()
            focusRequest = req
            audioManager.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(focusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
        }
        return r == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    private fun abandonFocus() {
        if (Build.VERSION.SDK_INT >= 26) focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        else @Suppress("DEPRECATION") audioManager.abandonAudioFocus(focusListener)
    }

    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    // ---------------------------------------------------------------- audio thread

    private fun create(id: String): Voice? = when (id) {
        "rain" -> RainVoice(sr)
        "thunder" -> ThunderVoice(sr)
        "bubbles" -> BubblesVoice(sr)
        "aquarium" -> AquariumVoice(sr)
        "ocean" -> OceanVoice(sr)
        "waterfall" -> WaterfallVoice(sr)
        "forest" -> ForestVoice(sr)
        "fire" -> FireVoice(sr)
        "crickets" -> CricketsVoice(sr)
        "white" -> NoiseVoice(sr, 0, 11)
        "pink" -> NoiseVoice(sr, 1, 13)
        "brown" -> NoiseVoice(sr, 2, 17)
        "piano" -> PianoVoice(sr)
        "ambient" -> AmbientVoice(sr)
        "lofi" -> LofiVoice(sr)
        "bowls" -> BowlsVoice(sr)
        "harp" -> HarpVoice(sr)
        "whales" -> WhaleVoice(sr)
        "chimes" -> WindChimeVoice(sr)
        else -> null
    }

    @Synchronized
    private fun startThread() {
        if (thread?.isAlive == true) return
        running = true
        thread = Thread({ loop() }, "LuminaAudio").apply {
            priority = Thread.MAX_PRIORITY
            start()
        }
    }

    private fun loop() {
        val minBuf = AudioTrack.getMinBufferSize(sr, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_FLOAT)
        val track = AudioTrack.Builder()
            .setAudioAttributes(attributes)
            .setAudioFormat(
                AudioFormat.Builder().setSampleRate(sr).setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).build()
            )
            .setBufferSizeInBytes(max(minBuf, block * 8 * 4))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        track.play()

        val voices = HashMap<String, Voice>()
        val gains = HashMap<String, Float>()
        val l = FloatArray(block); val r = FloatArray(block)
        val vl = FloatArray(block); val vr = FloatArray(block)
        val revL = FloatArray(block); val revR = FloatArray(block)
        val out = FloatArray(block * 2)
        val reverb = Reverb(sr)
        val rv = FloatArray(2)
        var masterGain = 0f
        var silentBlocks = 0

        try {
            while (running) {
                val s = _state.value
                val playing = s.playing
                if (chimeRequested != 0) { chime.ring(chimeRequested == 1); chimeRequested = 0 }

                // sleep timer fade
                var sleepK = 1f
                if (playing && s.sleepEndsAt > 0L) {
                    val left = s.sleepEndsAt - System.currentTimeMillis()
                    val fadeMs = min(120_000L, max(20_000L, s.sleepTotalMs / 4))
                    sleepK = (left.toFloat() / fadeMs).coerceIn(0f, 1f)
                    if (left <= 0L) {
                        _state.update { it.copy(playing = false, sleepEndsAt = 0L, sleepTotalMs = 0L) }
                        abandonFocus()
                        changed()
                        onSleepFinished?.invoke()
                    }
                }
                val targetMaster = if (playing) s.master * sleepK * (if (ducked) 0.3f else 1f) else 0f

                java.util.Arrays.fill(l, 0f); java.util.Arrays.fill(r, 0f)
                java.util.Arrays.fill(revL, 0f); java.util.Arrays.fill(revR, 0f)

                // add/remove voices
                for ((id, _) in s.layers) if (!voices.containsKey(id)) create(id)?.let { voices[id] = it; gains[id] = 0f }
                val it = voices.entries.iterator()
                while (it.hasNext()) {
                    val (id, v) = it.next()
                    val target = s.layers[id] ?: 0f
                    val g0 = gains[id] ?: 0f
                    if (target == 0f && g0 < 0.0005f) { it.remove(); gains.remove(id); continue }
                    val g1 = g0 + (target - g0) * 0.08f
                    gains[id] = g1
                    if (masterGain < 0.0005f && targetMaster == 0f) continue
                    v.render(vl, vr, block)
                    val send = v.reverbSend
                    for (i in 0 until block) {
                        val g = g0 + (g1 - g0) * (i.toFloat() / block)
                        val a = vl[i] * g * g
                        val b = vr[i] * g * g
                        l[i] += a; r[i] += b
                        if (send > 0f) { revL[i] += a * send; revR[i] += b * send }
                    }
                }
                val chimeOn = chime.busy
                if (chimeOn) {
                    chime.render(vl, vr, block)
                    for (i in 0 until block) { l[i] += vl[i] * 0.8f; r[i] += vr[i] * 0.8f; revL[i] += vl[i] * 0.5f; revR[i] += vr[i] * 0.5f }
                }
                while (true) { val (k, x) = fxQueue.poll() ?: break; fx.hit(k, x) }
                if (fx.busy) {
                    fx.render(vl, vr, block)
                    for (i in 0 until block) { l[i] += vl[i] * 0.6f; r[i] += vr[i] * 0.6f; revL[i] += vl[i] * 0.2f; revR[i] += vr[i] * 0.2f }
                }
                for (i in 0 until block) {
                    reverb.process(revL[i], revR[i], rv)
                    l[i] += rv[0]; r[i] += rv[1]
                }

                for (i in 0 until block) {
                    masterGain += (targetMaster - masterGain) * 0.0005f
                    val mg = if (chimeOn) max(masterGain, 0.7f) else masterGain
                    out[i * 2] = Dsp.soft(l[i] * mg * 1.6f)
                    out[i * 2 + 1] = Dsp.soft(r[i] * mg * 1.6f)
                }
                track.write(out, 0, out.size, AudioTrack.WRITE_BLOCKING)

                silentBlocks = if (!playing && masterGain < 0.0005f && !chimeOn) silentBlocks + 1 else 0
                if (silentBlocks > 40) break
            }
        } finally {
            runCatching { track.pause(); track.flush(); track.release() }
            synchronized(this) { thread = null }
        }
        // a play() that raced with shutdown restarts the thread
        if (_state.value.playing || chimeRequested != 0) startThread()
    }

    fun shutdown() { running = false }
}
