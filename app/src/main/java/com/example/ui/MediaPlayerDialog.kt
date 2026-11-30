package com.example.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioAttributes as PlatformAudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.view.LayoutInflater
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.decode.SvgDecoder
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

enum class MediaKind {
    IMAGE, VIDEO, AUDIO, OTHER
}

private val IMAGE_EXTENSIONS = setOf(
    "jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif", "svg", "ico", "avif"
)
private val VIDEO_EXTENSIONS = setOf(
    "mp4", "mkv", "webm", "3gp", "avi", "mov", "m4v", "flv", "ts", "mpeg", "mpg", "wmv"
)
private val AUDIO_EXTENSIONS = setOf(
    "mp3", "wav", "ogg", "m4a", "aac", "flac", "opus", "amr", "mid", "midi", "wma", "weba"
)

fun detectMediaKind(extension: String, mimeType: String? = null): MediaKind {
    val ext = extension.lowercase(Locale.US)
    return when {
        mimeType?.startsWith("image/") == true || ext in IMAGE_EXTENSIONS -> MediaKind.IMAGE
        mimeType?.startsWith("video/") == true || ext in VIDEO_EXTENSIONS -> MediaKind.VIDEO
        mimeType?.startsWith("audio/") == true || ext in AUDIO_EXTENSIONS -> MediaKind.AUDIO
        else -> MediaKind.OTHER
    }
}

private fun resolveUriMeta(context: Context, uri: Uri): Triple<String, String, MediaKind> {
    try {
        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
    } catch (_: Exception) {
    }
    var name = uri.lastPathSegment?.substringAfterLast('/') ?: "media_file"
    try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    name = cursor.getString(idx) ?: name
                }
            }
        }
    } catch (_: Exception) {
    }
    val mime = try {
        context.contentResolver.getType(uri)
    } catch (_: Exception) {
        null
    }
    val ext = name.substringAfterLast('.', "").lowercase(Locale.US)
    val resolvedExt = ext.ifBlank { mime?.substringAfter('/') ?: "media" }
    return Triple(name, resolvedExt, detectMediaKind(ext, mime))
}

@Composable
fun MediaPlayerDialog(
    initialFile: File? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var currentUri by remember(initialFile) {
        mutableStateOf(initialFile?.let { Uri.fromFile(it) })
    }
    var displayName by remember(initialFile) {
        mutableStateOf(initialFile?.name ?: "")
    }
    var fileExtension by remember(initialFile) {
        mutableStateOf(initialFile?.extension?.lowercase(Locale.US) ?: "")
    }
    var mediaKind by remember(initialFile) {
        mutableStateOf(
            if (initialFile != null) detectMediaKind(initialFile.extension.lowercase(Locale.US)) else MediaKind.OTHER
        )
    }

    val openDocAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val (name, ext, kind) = resolveUriMeta(context, uri)
            currentUri = uri
            displayName = name
            fileExtension = ext
            mediaKind = if (kind == MediaKind.OTHER) MediaKind.AUDIO else kind
        }
    }

    val anyMediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val (name, ext, kind) = resolveUriMeta(context, uri)
            currentUri = uri
            displayName = name
            fileExtension = ext
            mediaKind = kind
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val (name, ext, kind) = resolveUriMeta(context, uri)
            currentUri = uri
            displayName = name
            fileExtension = ext
            mediaKind = if (kind == MediaKind.OTHER) MediaKind.IMAGE else kind
        }
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val (name, ext, kind) = resolveUriMeta(context, uri)
            currentUri = uri
            displayName = name
            fileExtension = ext
            mediaKind = if (kind == MediaKind.OTHER) MediaKind.VIDEO else kind
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = when (mediaKind) {
                                MediaKind.IMAGE -> Icons.Default.Image
                                MediaKind.VIDEO -> Icons.Default.VideoLibrary
                                MediaKind.AUDIO -> Icons.Default.AudioFile
                                MediaKind.OTHER -> Icons.Default.PermMedia
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = appString(R.string.media_player),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (displayName.isNotBlank()) {
                                Text(
                                    text = "$displayName • ${appStringFormat(R.string.supported_formats_label, fileExtension.uppercase(Locale.US))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = appString(R.string.close))
                    }
                }

                // Quick Media Pickers Row (Image / Video / Audio)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            try {
                                imagePickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            } catch (_: Exception) {
                                anyMediaPickerLauncher.launch(arrayOf("image/*"))
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("pick_image_button"),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(appString(R.string.pick_image), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium)
                    }

                    FilledTonalButton(
                        onClick = {
                            try {
                                videoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            } catch (_: Exception) {
                                anyMediaPickerLauncher.launch(arrayOf("video/*"))
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("pick_video_button"),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.VideoFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(appString(R.string.pick_video), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium)
                    }

                    FilledTonalButton(
                        onClick = {
                            openDocAudioLauncher.launch(arrayOf("audio/*"))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("pick_audio_button"),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.LibraryMusic, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(appString(R.string.pick_audio), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium)
                    }
                }

                // Main Player / Viewer Area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center
                ) {
                    val uri = currentUri
                    if (uri != null && mediaKind != MediaKind.OTHER) {
                        MediaContentViewer(
                            uri = uri,
                            displayName = displayName,
                            extension = fileExtension,
                            mediaKind = mediaKind,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(42.dp)
                                )
                            }
                            Text(
                                text = appString(R.string.media_hub_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = appString(R.string.no_media_selected),
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = {
                                    anyMediaPickerLauncher.launch(arrayOf("image/*", "video/*", "audio/*"))
                                },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Icon(Icons.Default.FolderOpen, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(appString(R.string.pick_any_media))
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(appString(R.string.close))
                    }
                }
            }
        }
    }
}

@Composable
fun MediaContentViewer(
    uri: Uri,
    displayName: String,
    extension: String,
    mediaKind: MediaKind,
    modifier: Modifier = Modifier
) {
    when (mediaKind) {
        MediaKind.IMAGE -> UniversalImageViewer(uri = uri, displayName = displayName, modifier = modifier)
        MediaKind.VIDEO -> UniversalVideoPlayer(uri = uri, modifier = modifier)
        MediaKind.AUDIO -> UniversalAudioPlayer(uri = uri, displayName = displayName, extension = extension, modifier = modifier)
        MediaKind.OTHER -> Unit
    }
}

@Composable
fun UniversalImageViewer(
    uri: Uri,
    displayName: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val imageLoader = remember(context) {
        ImageLoader.Builder(context)
            .components {
                if (Build.VERSION.SDK_INT >= 28) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
                add(SvgDecoder.Factory())
            }
            .build()
    }

    var isLoading by remember(uri) { mutableStateOf(true) }
    var coilFailed by remember(uri) { mutableStateOf(false) }
    var fallbackBitmap by remember(uri) { mutableStateOf<Bitmap?>(null) }
    var fallbackChecked by remember(uri) { mutableStateOf(false) }

    LaunchedEffect(coilFailed, uri) {
        if (coilFailed && !fallbackChecked) {
            fallbackBitmap = withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                } catch (_: Exception) {
                    null
                }
            }
            fallbackChecked = true
            isLoading = false
        }
    }

    var scale by remember(uri) { mutableStateOf(1f) }
    var offsetX by remember(uri) { mutableStateOf(0f) }
    var offsetY by remember(uri) { mutableStateOf(0f) }

    Box(
        modifier = modifier
            .background(Color(0xFF0B1120))
            .pointerInput(uri) {
                detectTransformGestures { _, pan, zoom, _ ->
                    scale = (scale * zoom).coerceIn(0.8f, 5f)
                    if (scale > 1f) {
                        offsetX += pan.x
                        offsetY += pan.y
                    } else {
                        offsetX = 0f
                        offsetY = 0f
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (!coilFailed) {
            AsyncImage(
                model = uri,
                imageLoader = imageLoader,
                contentDescription = displayName,
                contentScale = ContentScale.Fit,
                onLoading = { isLoading = true },
                onSuccess = { isLoading = false },
                onError = {
                    coilFailed = true
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp)
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offsetX,
                        translationY = offsetY
                    )
            )
        } else {
            val bmp = fallbackBitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = displayName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp)
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offsetX,
                            translationY = offsetY
                        )
                )
            } else if (fallbackChecked) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.BrokenImage,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = appString(R.string.image_load_error),
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        if (isLoading) {
            CircularProgressIndicator(color = Color.White)
        }

        Surface(
            color = Color.Black.copy(alpha = 0.6f),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = appString(R.string.zoom_hint),
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall
                )
                if (scale != 1f) {
                    TextButton(
                        onClick = { scale = 1f; offsetX = 0f; offsetY = 0f },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier.height(26.dp)
                    ) {
                        Text(appString(R.string.reset_zoom), color = Color(0xFF38BDF8), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
fun UniversalVideoPlayer(
    uri: Uri,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appLanguage = LocalAppLanguage.current
    var errorMsg by remember(uri) { mutableStateOf<String?>(null) }
    var useNativeFallback by remember(uri) { mutableStateOf(false) }
    var retryCounter by remember(uri) { mutableIntStateOf(0) }
    var isLooping by remember(uri) { mutableStateOf(false) }
    var isMuted by remember(uri) { mutableStateOf(false) }
    var playbackSpeed by remember(uri) { mutableFloatStateOf(1f) }

    val exoPlayer = remember(uri, retryCounter) {
        val attrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()
        ExoPlayer.Builder(context)
            .setAudioAttributes(attrs, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                setMediaItem(MediaItem.fromUri(uri))
                prepare()
                playWhenReady = true
            }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                if (!useNativeFallback) {
                    useNativeFallback = true
                } else {
                    errorMsg = AppStrings.getRes(
                        R.string.playback_error_fmt,
                        context,
                        appLanguage,
                        error.localizedMessage ?: error.errorCodeName
                    )
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    Column(
        modifier = modifier.background(Color.Black),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            if (!useNativeFallback) {
                AndroidView(
                    factory = { ctx ->
                        (LayoutInflater.from(ctx).inflate(R.layout.exo_texture_player_view, null) as PlayerView).apply {
                            player = exoPlayer
                            useController = true
                        }
                    },
                    update = { view ->
                        if (view.player != exoPlayer) {
                            view.player = exoPlayer
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            val mc = MediaController(ctx)
                            mc.setAnchorView(this)
                            setMediaController(mc)
                            setOnPreparedListener { mp ->
                                mp.isLooping = isLooping
                                if (isMuted) mp.setVolume(0f, 0f) else mp.setVolume(1f, 1f)
                                start()
                            }
                            setOnErrorListener { _, what, extra ->
                                errorMsg = AppStrings.getRes(
                                    R.string.playback_error_fmt,
                                    ctx,
                                    appLanguage,
                                    "Video codec/format error ($what/$extra)"
                                )
                                true
                            }
                            setVideoURI(uri)
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            errorMsg?.let { err ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = err,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                        Button(onClick = {
                            errorMsg = null
                            useNativeFallback = false
                            retryCounter++
                        }) {
                            Text(appString(R.string.retry_playback))
                        }
                    }
                }
            }
        }

        // Extra Playback Controls Bar (Loop / Mute / Speed)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = {
                isLooping = !isLooping
                exoPlayer.repeatMode = if (isLooping) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            }) {
                Icon(Icons.Default.Repeat, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (isLooping) appString(R.string.loop_on) else appString(R.string.loop_off), style = MaterialTheme.typography.labelSmall)
            }

            TextButton(onClick = {
                isMuted = !isMuted
                exoPlayer.volume = if (isMuted) 0f else 1f
            }) {
                Icon(
                    imageVector = if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (isMuted) appString(R.string.unmute) else appString(R.string.mute), style = MaterialTheme.typography.labelSmall)
            }

            TextButton(onClick = {
                playbackSpeed = when (playbackSpeed) {
                    1f -> 1.5f
                    1.5f -> 2f
                    2f -> 0.5f
                    else -> 1f
                }
                exoPlayer.setPlaybackSpeed(playbackSpeed)
            }) {
                Icon(Icons.Default.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(appStringFormat(R.string.speed_fmt, "${playbackSpeed}x"), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
fun UniversalAudioPlayer(
    uri: Uri,
    displayName: String,
    extension: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appLanguage = LocalAppLanguage.current
    var isPlaying by remember(uri) { mutableStateOf(false) }
    var currentPos by remember(uri) { mutableLongStateOf(0L) }
    var duration by remember(uri) { mutableLongStateOf(0L) }
    var isSeeking by remember(uri) { mutableStateOf(false) }
    var isLooping by remember(uri) { mutableStateOf(false) }
    var isMuted by remember(uri) { mutableStateOf(false) }
    var errorMsg by remember(uri) { mutableStateOf<String?>(null) }
    var useNativeAudioFallback by remember(uri) { mutableStateOf(false) }
    var nativeMediaPlayer by remember(uri) { mutableStateOf<MediaPlayer?>(null) }

    val exoPlayer = remember(uri) {
        val attrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()
        ExoPlayer.Builder(context)
            .setAudioAttributes(attrs, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                setMediaItem(MediaItem.fromUri(uri))
                prepare()
                playWhenReady = true
            }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                if (!useNativeAudioFallback) isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (useNativeAudioFallback) return
                if (playbackState == Player.STATE_READY) {
                    duration = exoPlayer.duration.coerceAtLeast(0L)
                } else if (playbackState == Player.STATE_ENDED) {
                    isPlaying = false
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                if (!useNativeAudioFallback) {
                    useNativeAudioFallback = true
                } else {
                    errorMsg = AppStrings.getRes(
                        R.string.playback_error_fmt,
                        context,
                        appLanguage,
                        error.localizedMessage ?: error.errorCodeName
                    )
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Native Android MediaPlayer fallback if ExoPlayer encounters an unsupported audio codec
    DisposableEffect(useNativeAudioFallback, uri) {
        var mp: MediaPlayer? = null
        if (useNativeAudioFallback) {
            try {
                mp = MediaPlayer().apply {
                    setAudioAttributes(
                        PlatformAudioAttributes.Builder()
                            .setUsage(PlatformAudioAttributes.USAGE_MEDIA)
                            .setContentType(PlatformAudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    setDataSource(context, uri)
                    setOnPreparedListener { prepared ->
                        duration = prepared.duration.toLong().coerceAtLeast(0L)
                        prepared.isLooping = isLooping
                        if (isMuted) prepared.setVolume(0f, 0f) else prepared.setVolume(1f, 1f)
                        prepared.start()
                        isPlaying = true
                        errorMsg = null
                    }
                    setOnCompletionListener {
                        if (!isLooping) isPlaying = false
                    }
                    setOnErrorListener { _, what, extra ->
                        errorMsg = AppStrings.getRes(
                            R.string.playback_error_fmt,
                            context,
                            appLanguage,
                            "Audio error ($what/$extra)"
                        )
                        isPlaying = false
                        true
                    }
                    prepareAsync()
                }
                nativeMediaPlayer = mp
            } catch (e: Exception) {
                errorMsg = AppStrings.getRes(
                    R.string.playback_error_fmt,
                    context,
                    appLanguage,
                    e.localizedMessage ?: "Audio error"
                )
            }
        }
        onDispose {
            mp?.let {
                try {
                    if (it.isPlaying) it.stop()
                    it.release()
                } catch (_: Exception) {
                }
            }
            if (nativeMediaPlayer == mp) {
                nativeMediaPlayer = null
            }
        }
    }

    LaunchedEffect(exoPlayer, useNativeAudioFallback, nativeMediaPlayer, isPlaying, isSeeking) {
        while (true) {
            if (!isSeeking) {
                if (useNativeAudioFallback) {
                    val mp = nativeMediaPlayer
                    if (mp != null) {
                        try {
                            currentPos = mp.currentPosition.toLong().coerceAtLeast(0L)
                            val d = mp.duration.toLong()
                            if (d > 0) duration = d
                        } catch (_: Exception) {
                        }
                    }
                } else {
                    currentPos = exoPlayer.currentPosition.coerceAtLeast(0L)
                    val d = exoPlayer.duration
                    if (d > 0) duration = d
                }
            }
            delay(200L)
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "disc_spin")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "disc_angle"
    )

    Column(
        modifier = modifier
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.surfaceVariant,
                        MaterialTheme.colorScheme.surface
                    )
                )
            )
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Rotating Audio Disc Artwork
        Box(
            modifier = Modifier
                .size(136.dp)
                .rotate(if (isPlaying) angle else 0f)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.MusicNote,
                contentDescription = appString(R.string.media_type_audio),
                tint = Color.White,
                modifier = Modifier.size(60.dp)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = displayName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "${appString(R.string.media_type_audio)} • ${extension.uppercase(Locale.US)}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )

        errorMsg?.let { err ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = err,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Seekbar
        val safeDuration = duration.coerceAtLeast(1L)
        Slider(
            value = currentPos.coerceIn(0L, safeDuration).toFloat(),
            onValueChange = { newValue ->
                isSeeking = true
                currentPos = newValue.toLong()
            },
            onValueChangeFinished = {
                if (useNativeAudioFallback) {
                    try {
                        nativeMediaPlayer?.seekTo(currentPos.toInt())
                    } catch (_: Exception) {
                    }
                } else {
                    exoPlayer.seekTo(currentPos)
                }
                isSeeking = false
            },
            valueRange = 0f..safeDuration.toFloat(),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(formatMediaTime(currentPos), style = MaterialTheme.typography.labelSmall)
            Text(formatMediaTime(duration), style = MaterialTheme.typography.labelSmall)
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Playback Buttons
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            IconButton(
                onClick = {
                    val target = (currentPos - 10_000L).coerceAtLeast(0L)
                    currentPos = target
                    if (useNativeAudioFallback) {
                        nativeMediaPlayer?.seekTo(target.toInt())
                    } else {
                        exoPlayer.seekTo(target)
                    }
                },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Default.Replay10, contentDescription = appString(R.string.rewind_10), modifier = Modifier.size(30.dp))
            }

            FilledIconButton(
                onClick = {
                    if (useNativeAudioFallback) {
                        nativeMediaPlayer?.let { mp ->
                            if (mp.isPlaying) {
                                mp.pause()
                                isPlaying = false
                            } else {
                                mp.start()
                                isPlaying = true
                            }
                        }
                    } else {
                        if (exoPlayer.playbackState == Player.STATE_ENDED) {
                            exoPlayer.seekTo(0L)
                            exoPlayer.play()
                        } else if (isPlaying) {
                            exoPlayer.pause()
                        } else {
                            exoPlayer.play()
                        }
                    }
                },
                modifier = Modifier.size(64.dp)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) appString(R.string.pause) else appString(R.string.play),
                    modifier = Modifier.size(34.dp)
                )
            }

            IconButton(
                onClick = {
                    val target = (currentPos + 10_000L).coerceAtMost(safeDuration)
                    currentPos = target
                    if (useNativeAudioFallback) {
                        nativeMediaPlayer?.seekTo(target.toInt())
                    } else {
                        exoPlayer.seekTo(target)
                    }
                },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Default.Forward10, contentDescription = appString(R.string.forward_10), modifier = Modifier.size(30.dp))
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FilterChip(
                selected = isLooping,
                onClick = {
                    isLooping = !isLooping
                    if (useNativeAudioFallback) {
                        nativeMediaPlayer?.isLooping = isLooping
                    } else {
                        exoPlayer.repeatMode = if (isLooping) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
                    }
                },
                label = { Text(if (isLooping) appString(R.string.loop_on) else appString(R.string.loop_off)) },
                leadingIcon = { Icon(Icons.Default.Repeat, contentDescription = null, modifier = Modifier.size(16.dp)) }
            )
            FilterChip(
                selected = isMuted,
                onClick = {
                    isMuted = !isMuted
                    if (useNativeAudioFallback) {
                        val vol = if (isMuted) 0f else 1f
                        nativeMediaPlayer?.setVolume(vol, vol)
                    } else {
                        exoPlayer.volume = if (isMuted) 0f else 1f
                    }
                },
                label = { Text(if (isMuted) appString(R.string.unmute) else appString(R.string.mute)) },
                leadingIcon = {
                    Icon(
                        if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            )
        }
    }
}

private fun formatMediaTime(millis: Long): String {
    val totalSeconds = (millis / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}
