package top.met6.music.mobile.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.met6.music.mobile.models.Song
import top.met6.music.mobile.state.AppState
import androidx.compose.ui.draw.blur
import androidx.compose.ui.text.font.FontFamily
import top.met6.amll.AppleMusicLyricPlayer
import top.met6.amll.OptimizeLyricOptions
import top.met6.music.mobile.lyric.LyricFormat
import top.met6.amll.AppleMusicLyricPlayerStyle
import met_music_android.shared.generated.resources.Res
import met_music_android.shared.generated.resources.spotify_mix
import org.jetbrains.compose.resources.Font

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullScreenPlayer() {
    val song = AppState.currentSong.value ?: return
    var showQueueSheet by remember { mutableStateOf(false) }
    var showTranslation by remember { mutableStateOf(true) }


    // Prevent screen from dimming/sleeping during playback
    KeepScreenOn()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0C0C0E))
    ) {
        // Zoomed-in and heavily blurred cover image background
        val coverUrl = song.bestCoverUrl
        if (coverUrl.isNotEmpty()) {
            CachedImage(
                songId = song.cacheKey,
                imageUrl = coverUrl,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(60.dp),
                contentScale = ContentScale.Crop
            )
        }

        // Dark gradient overlay / scrim to ensure contrast and legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.5f),
                            Color.Black.copy(alpha = 0.75f),
                            Color(0xFF0A0A0C).copy(alpha = 0.95f)
                        )
                    )
                )
        )
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            val isLandscape = maxWidth > maxHeight
            val isTablet = minOf(maxWidth, maxHeight) >= 600.dp

            if (isLandscape) {
                if (isTablet) {
                    // Tablet Landscape: Left Cover + details & controls always visible, Right Lyrics
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .safeDrawingPadding()
                            .padding(24.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .pointerInput(Unit) {
                                    var totalDragY = 0f
                                    detectVerticalDragGestures(
                                        onDragStart = { totalDragY = 0f },
                                        onDragEnd = {
                                            if (totalDragY > 150f) {
                                                AppState.isFullScreenPlayer.value = false
                                            }
                                        },
                                        onVerticalDrag = { change, dragAmount ->
                                            change.consume()
                                            totalDragY += dragAmount
                                        }
                                    )
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            PlayerHeader(isLandscape = true)
                            
                            val coverUrl = song.bestCoverUrl
                            CachedImage(
                                songId = song.cacheKey,
                                imageUrl = coverUrl,
                                modifier = Modifier
                                    .fillMaxWidth(0.8f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(16.dp)),
                                onColorExtracted = { AppState.currentThemeColor.value = it }
                            )
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            SongDetailsSection(song = song)
                            
                            PlaybackScrubber()
                            
                            PlaybackControls(isLandscape = true) {
                                showQueueSheet = true
                            }
                        }
                        
                        Spacer(modifier = Modifier.width(32.dp))
                        
                        Column(
                            modifier = Modifier
                                .weight(1.2f)
                                .fillMaxHeight()
                        ) {
                            Text(
                                text = "歌词",
                                color = Color.White.copy(alpha = 0.5f),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )
                            Box(modifier = Modifier.fillMaxSize().weight(1f)) {
                                LyricsView(showTranslation = showTranslation)
                            }
                        }
                    }
                } else {
                    // Phone Landscape: Left Cover (click to overlay controls), Right Lyrics
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .safeDrawingPadding()
                            .padding(16.dp)
                    ) {
                        var showControlsOverCover by remember { mutableStateOf(false) }
                        
                        // Left Column: Cover + Controls Overlay
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(end = 8.dp)
                                .pointerInput(Unit) {
                                    var totalDragY = 0f
                                    detectVerticalDragGestures(
                                        onDragStart = { totalDragY = 0f },
                                        onDragEnd = {
                                            if (totalDragY > 150f) {
                                                AppState.isFullScreenPlayer.value = false
                                            }
                                        },
                                        onVerticalDrag = { change, dragAmount ->
                                            change.consume()
                                            totalDragY += dragAmount
                                        }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            val coverUrl = song.bestCoverUrl
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight(0.85f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { showControlsOverCover = !showControlsOverCover }
                            ) {
                                CachedImage(
                                    songId = song.cacheKey,
                                    imageUrl = coverUrl,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop,
                                    onColorExtracted = { AppState.currentThemeColor.value = it }
                                )
                                
                                if (showControlsOverCover) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color.Black.copy(alpha = 0.75f))
                                            .padding(12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            SongDetailsSection(song = song)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            PlaybackScrubber()
                                            Spacer(modifier = Modifier.height(4.dp))
                                            PlaybackControls(isLandscape = true) {
                                                showQueueSheet = true
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        
                        // Right Column: Lyrics
                        Column(
                            modifier = Modifier
                                .weight(1.1f)
                                .fillMaxHeight()
                                .padding(start = 8.dp)
                        ) {
                            Text(
                                text = "歌词",
                                color = Color.White.copy(alpha = 0.5f),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )
                            Box(modifier = Modifier.fillMaxSize().weight(1f)) {
                                LyricsView(showTranslation = showTranslation)
                            }
                        }
                    }
                }
            } else {
                // Portrait (Phone or Tablet): Vertical layout with horizontal pager (swipe left/right)
                Column(modifier = Modifier.fillMaxSize()) {
                    PlayerHeader(isLandscape = false)
                    
                    Box(modifier = Modifier.weight(1f)) {
                        PortraitPager(
                            song = song,
                            showTranslation = showTranslation,
                            onShowTranslationChange = { showTranslation = it }
                        ) {
                            showQueueSheet = true
                        }
                    }
                }
            }
        }

        // Current Queue Bottom Sheet
        if (showQueueSheet) {
            val scope = rememberCoroutineScope()
            val listState = rememberLazyListState()

            ModalBottomSheet(
                onDismissRequest = { showQueueSheet = false },
                containerColor = CardBackground,
                contentColor = Color.White
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "播放列表",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        IconButton(onClick = {
                            val currentId = AppState.currentSong.value?.cacheKey
                            val queue = AppState.currentQueue.value
                            val index = queue.indexOfFirst { it.cacheKey == currentId }
                            if (index >= 0) {
                                scope.launch {
                                    listState.animateScrollToItem(index)
                                }
                            }
                        }) {
                            Icon(imageVector = Icons.Default.LocationOn, contentDescription = "Locate", tint = Color.LightGray)
                        }
                    }
                    
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxWidth().fillMaxHeight(0.85f)
                    ) {
                        itemsIndexed(AppState.currentQueue.value) { idx, s ->
                            SongRow(song = s, index = idx) {
                                AppState.playSongAtIndex(idx)
                                showQueueSheet = false
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
fun PlayerHeader(isLandscape: Boolean) {
    Box(
        modifier = Modifier
            .statusBarsPadding()
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(42.dp)
                .height(5.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.7f))
                .clickable { AppState.isFullScreenPlayer.value = false }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PortraitPager(
    song: Song,
    showTranslation: Boolean,
    onShowTranslationChange: (Boolean) -> Unit,
    onShowQueue: () -> Unit
) {
    val pagerState = rememberPagerState(initialPage = AppState.fullScreenPlayerPage.value, pageCount = { 2 })

    LaunchedEffect(pagerState.currentPage) {
        AppState.fullScreenPlayerPage.value = pagerState.currentPage
    }

    HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
        if (page == 0) {
            // Page 1: Cover and Controls
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp)
                    .pointerInput(Unit) {
                        var totalDragY = 0f
                        detectVerticalDragGestures(
                            onDragStart = { totalDragY = 0f },
                            onDragEnd = {
                                if (totalDragY > 150f) {
                                    AppState.isFullScreenPlayer.value = false
                                }
                            },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                totalDragY += dragAmount
                            }
                        )
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceAround
            ) {
                val coverUrl = song.bestCoverUrl
                CachedImage(
                    songId = song.cacheKey,
                    imageUrl = coverUrl,
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(16.dp)),
                    onColorExtracted = { AppState.currentThemeColor.value = it }
                )
                
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    SongDetailsSection(song = song)
                    Spacer(modifier = Modifier.height(16.dp))
                    PlaybackScrubber()
                    Spacer(modifier = Modifier.height(8.dp))
                    PlaybackControls(isLandscape = false, onShowQueue = onShowQueue)
                }
            }
        } else {
            // Page 2: Lyrics Page
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp)
            ) {
                // Header (cover + song + artist)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                        .pointerInput(Unit) {
                            var totalDragY = 0f
                            detectVerticalDragGestures(
                                onDragStart = { totalDragY = 0f },
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    totalDragY += dragAmount
                                },
                                onDragEnd = {
                                    if (totalDragY > 120f) {
                                        AppState.isFullScreenPlayer.value = false
                                    }
                                },
                                onDragCancel = { totalDragY = 0f },
                            )
                        },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CachedImage(
                        songId = song.cacheKey,
                        imageUrl = song.bestCoverUrl,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = song.name,
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = song.artists.joinToString(" & ") { it.name },
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        LocalLibraryPlaybackLabel()
                    }
                }

                // Lyrics
                Box(modifier = Modifier.fillMaxSize().weight(1f)) {
                    LyricsView(showTranslation = showTranslation)
                }

                // Bottom Action Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Queue button on the left
                    IconButton(onClick = onShowQueue) {
                        Icon(imageVector = Icons.Default.List, contentDescription = "播放列表", tint = Color.White)
                    }

                    // Previous / Play / Pause / Next controls in the center
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Previous Song
                        IconButton(onClick = { AppState.prevSong() }) {
                            Icon(
                                imageVector = MusicIcons.SkipPrevious,
                                contentDescription = "Previous",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        // Play / Pause button
                        val isPlaying = AppState.player.isPlaying.value
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.1f))
                                .clickable {
                                    AppState.togglePlayPause()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) MusicIcons.Pause else MusicIcons.Play,
                                contentDescription = "Play/Pause",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        // Next Song
                        IconButton(onClick = { AppState.nextSong() }) {
                            Icon(
                                imageVector = MusicIcons.SkipNext,
                                contentDescription = "Next",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    // Translation button on the right
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (showTranslation) Color.White.copy(alpha = 0.2f) else Color.Transparent)
                            .border(
                                width = 1.dp,
                                color = if (showTranslation) Color.Transparent else Color.White.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(20.dp)
                            )
                            .clickable { onShowTranslationChange(!showTranslation) }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "翻译",
                            color = if (showTranslation) Color.White else Color.White.copy(alpha = 0.5f),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SongDetailsSection(song: Song) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = song.name,
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = song.artists.joinToString(" & ") { it.name },
            color = Color.LightGray,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        LocalLibraryPlaybackLabel()
    }
}

@Composable
private fun LocalLibraryPlaybackLabel() {
    val track = AppState.currentLocalLibraryTrack.value ?: return
    val label = track.qualityLabel?.let { "本地曲库 · $it" } ?: "本地曲库"
    Text(
        text = label,
        color = Color.LightGray,
        fontSize = 12.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun PlaybackScrubber() {
    val duration = if (AppState.player.durationMs.value > 0) {
        AppState.player.durationMs.value
    } else {
        AppState.currentSong.value?.durationMs ?: 0L
    }
    
    val pos = if (AppState.player.durationMs.value > 0) {
        AppState.player.currentPositionMs.value
    } else {
        AppState.savedPlaybackPositionMs.value
    }
    
    var draggedPositionMs by remember(duration) { mutableStateOf<Long?>(null) }
    val displayedPositionMs = draggedPositionMs ?: pos
    val progress = if (duration > 0) {
        displayedPositionMs.toFloat() / duration.toFloat()
    } else {
        0f
    }
    
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
    ) {
        Slider(
            value = progress,
            onValueChange = {
                draggedPositionMs = (it * duration).toLong().coerceIn(0L, duration)
            },
            onValueChangeFinished = {
                draggedPositionMs?.let(AppState::seekTo)
                draggedPositionMs = null
            },
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color.White.copy(alpha = 0.2f)
            ),
            modifier = Modifier.fillMaxWidth()
        )
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = formatTime(displayedPositionMs), color = Color.Gray, fontSize = 12.sp)
            Text(text = formatTime(duration), color = Color.Gray, fontSize = 12.sp)
        }
    }
}

@Composable
fun PlaybackControls(isLandscape: Boolean, onShowQueue: () -> Unit) {
    val isPlaying = AppState.player.isPlaying.value

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val currentMode = AppState.playbackMode.value
        val toggleMode = {
            val modes = top.met6.music.mobile.state.PlaybackMode.values()
            val nextOrdinal = (currentMode.ordinal + 1) % modes.size
            AppState.setPlaybackMode(modes[nextOrdinal])
        }

        if (!isLandscape) {
            // Queue button on left for portrait
            IconButton(onClick = onShowQueue) {
                Icon(imageVector = Icons.Default.List, contentDescription = "Queue", tint = Color.LightGray)
            }
        } else {
            // Playback mode button on left for landscape
            IconButton(onClick = toggleMode) {
                val icon = when (currentMode) {
                    top.met6.music.mobile.state.PlaybackMode.SEQUENCE -> MusicIcons.Repeat
                    top.met6.music.mobile.state.PlaybackMode.LOOP_LIST -> MusicIcons.Repeat
                    top.met6.music.mobile.state.PlaybackMode.SHUFFLE -> MusicIcons.Shuffle
                    top.met6.music.mobile.state.PlaybackMode.LOOP_SINGLE -> MusicIcons.RepeatOne
                }
                Icon(imageVector = icon, contentDescription = "Mode", tint = if (currentMode == top.met6.music.mobile.state.PlaybackMode.SEQUENCE) Color.LightGray else Color.White)
            }
        }

        // Previous
        IconButton(onClick = { AppState.prevSong() }) {
            Icon(
                imageVector = MusicIcons.SkipPrevious,
                contentDescription = "Previous",
                tint = Color.White,
                modifier = Modifier.size(36.dp)
            )
        }

        // Play / Pause
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.1f))
                .clickable {
                    AppState.togglePlayPause()
                }
        ) {
            Icon(
                imageVector = if (isPlaying) MusicIcons.Pause else MusicIcons.Play,
                contentDescription = "Play/Pause",
                tint = Color.White,
                modifier = Modifier.size(40.dp)
            )
        }

        // Next
        IconButton(onClick = { AppState.nextSong() }) {
            Icon(
                imageVector = MusicIcons.SkipNext,
                contentDescription = "Next",
                tint = Color.White,
                modifier = Modifier.size(36.dp)
            )
        }

        if (!isLandscape) {
            // Playback mode on right for portrait
            IconButton(onClick = toggleMode) {
                val icon = when (currentMode) {
                    top.met6.music.mobile.state.PlaybackMode.SEQUENCE -> MusicIcons.Repeat
                    top.met6.music.mobile.state.PlaybackMode.LOOP_LIST -> MusicIcons.Repeat
                    top.met6.music.mobile.state.PlaybackMode.SHUFFLE -> MusicIcons.Shuffle
                    top.met6.music.mobile.state.PlaybackMode.LOOP_SINGLE -> MusicIcons.RepeatOne
                }
                Icon(imageVector = icon, contentDescription = "Mode", tint = if (currentMode == top.met6.music.mobile.state.PlaybackMode.SEQUENCE) Color.LightGray else Color.White)
            }
        } else {
            // Show queue button on the right for landscape
            IconButton(onClick = onShowQueue) {
                Icon(imageVector = Icons.Default.List, contentDescription = "Queue", tint = Color.LightGray)
            }
        }
    }
}

@Composable
fun LyricsView(showTranslation: Boolean = true) {
    val lines = AppState.lyricLines.value
    val spotifyFont = if (AppState.useSpotifyFont.value) {
        Font(Res.font.spotify_mix)
    } else {
        null
    }
    val lyricFontFamily = remember(spotifyFont) {
        if (spotifyFont != null) {
            FontFamily(spotifyFont)
        } else {
            FontFamily.Default
        }
    }

    val format = AppState.currentLyricFormat()
    AppleMusicLyricPlayer(
        lyricLines = lines,
        optimizeOptions = OptimizeLyricOptions(
            resetLineTimestamps = false,
            tryAdvanceStartTime = false,
        ),
        // Row anticipation is configured separately from the media clock used by the karaoke mask.
        currentTimeMs = AppState.player.currentPositionMs.value + AppState.lyricOffsetMs.value,
        isPlaying = AppState.player.isPlaying.value,
        showTranslation = showTranslation,
        style = AppleMusicLyricPlayerStyle(
            fontSize = AppState.lyricFontSize.value.sp,
            lineTransitionLeadMs = format.transitionLeadMs(AppState.lyricLeadMs.value),
            holdsAdjacentLines = format.holdsAdjacentLines,
            lineTimedLyrics = format == LyricFormat.LRC,
            userScrollResumeDelayMs = 3_000,
            playbackDiscontinuityRevision = AppState.player.playbackDiscontinuityRevision,
            lineWidthFraction = 1f,
            // The player already dims inactive groups to 20%. Avoid multiplying
            // that by the default 20% glyph mask for line-timed LRC (4% total).
            inactiveMaskAlpha = if (format == LyricFormat.LRC) 1f else 0.2f,
        ),
        fontFamily = lyricFontFamily,
        modifier = Modifier.fillMaxSize(),
        emptyContent = {
            Text(text = "暂无歌词", color = Color.Gray, fontSize = 16.sp)
        },
        onLineClick = { line ->
            // Seek to the first sung word even when a row receives focus early.
            val lyricPosition = line.words.firstOrNull { it.word.isNotBlank() }?.startTime
                ?: line.startTime
            val targetPosition = lyricPosition - AppState.lyricOffsetMs.value
            AppState.seekTo(targetPosition.coerceAtLeast(0L))
        },
    )
}

private fun formatTime(ms: Long): String {
    val sec = ms / 1000
    val m = sec / 60
    val s = sec % 60
    val mStr = if (m < 10) "0$m" else "$m"
    val sStr = if (s < 10) "0$s" else "$s"
    return "$mStr:$sStr"
}
