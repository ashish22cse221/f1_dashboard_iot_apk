package com.apexdash.app.media

import android.graphics.Color
import android.media.MediaPlayer
import android.net.Uri
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.apexdash.app.R

@Composable
fun IntroVideoOverlay(soundEnabled: Boolean, onFinished: () -> Unit) {
    val context = LocalContext.current
    var videoView by remember { mutableStateOf<VideoView?>(null) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    LaunchedEffect(soundEnabled, mediaPlayer) {
        mediaPlayer?.setVolume(if (soundEnabled) 0.3f else 0f, if (soundEnabled) 0.3f else 0f)
    }

    DisposableEffect(Unit) {
        onDispose {
            videoView?.stopPlayback()
            mediaPlayer = null
        }
    }

    Box(Modifier.fillMaxSize().background(ComposeColor.Black)) {
        AndroidView(
            factory = { viewContext ->
                VideoView(viewContext).apply {
                    setBackgroundColor(Color.BLACK)
                    setZOrderOnTop(true)
                    keepScreenOn = true
                    setVideoURI(
                        Uri.parse("android.resource://${context.packageName}/${R.raw.intro}")
                    )
                    setOnPreparedListener { prepared ->
                        mediaPlayer = prepared
                        prepared.isLooping = false
                        prepared.setVolume(
                            if (soundEnabled) 0.3f else 0f,
                            if (soundEnabled) 0.3f else 0f
                        )
                        start()
                    }
                    setOnCompletionListener { onFinished() }
                    setOnErrorListener { _, _, _ ->
                        onFinished()
                        true
                    }
                    videoView = this
                }
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}
