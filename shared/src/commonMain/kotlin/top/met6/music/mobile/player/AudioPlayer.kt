package top.met6.music.mobile.player

import androidx.compose.runtime.State
import top.met6.music.mobile.storage.PlatformContext

interface AudioPlayer {
    /** True when this platform needs a complete local asset for reliable random access. */
    val accurateSeekRequiresLocalFile: Boolean get() = false
    val isPlaying: State<Boolean>
    val isReady: State<Boolean>
    val currentPositionMs: State<Long>
    /** Platform presentation clock used by time-synchronized UI such as lyrics. */
    val presentationPositionMs: State<Long>
    /** Changes when an explicit seek or media reset invalidates lyric interpolation. */
    val playbackDiscontinuityRevision: Long get() = 0L
    val durationMs: State<Long>
    val volume: State<Float>

    fun play(urlOrPath: String, autoPlay: Boolean = true, startPositionMs: Long = 0L)
    fun playWithFallback(url: String, startPositionMs: Long, onError: (Long, Boolean) -> Unit) {
        play(url, startPositionMs = startPositionMs)
    }
    fun pause()
    fun resume()
    fun stop()
    fun seekTo(positionMs: Long)
    fun setVolume(vol: Float)
    fun release()
    
    var onPlaybackComplete: (() -> Unit)?
}

expect fun createAudioPlayer(context: PlatformContext): AudioPlayer
