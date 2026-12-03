package com.claudeskin.app.ui

import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import com.claudeskin.app.theme.ClaudeSerif
import com.claudeskin.app.theme.ClaudeSans
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.claudeskin.app.theme.ClaudeCream
import com.claudeskin.app.theme.ClaudeDark
import com.claudeskin.app.theme.ClaudeMuted
import com.claudeskin.app.theme.ClaudeOrange
import com.claudeskin.app.theme.ClaudeSurfaceVariant
import java.util.Locale

/**
 * Full-screen voice mode: live speech-to-text through the platform recognizer,
 * with the transcript handed back to the composer. No audio leaves the device
 * unless the system recognizer is a cloud-backed one (that is the OS's choice).
 */
@Composable
fun ClaudeVoiceSheet(
    onDismiss: () -> Unit,
    onUseText: (String) -> Unit,
) {
    val context = LocalContext.current
    var transcript by remember { mutableStateOf("") }
    var status by remember { mutableStateOf(VoiceStatus.Listening) }
    var restartToken by remember { mutableIntStateOf(0) }
    var recognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }

    val available = remember { SpeechRecognizer.isRecognitionAvailable(context) }

    DisposableEffect(restartToken, available) {
        if (!available) return@DisposableEffect onDispose { }
        val engine = SpeechRecognizer.createSpeechRecognizer(context)
        recognizer = engine
        val listener = object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                status = VoiceStatus.Listening
            }

            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() {
                if (status == VoiceStatus.Listening) status = VoiceStatus.Thinking
            }

            override fun onError(error: Int) {
                status = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT,
                    -> if (transcript.isBlank()) VoiceStatus.Ready else VoiceStatus.Thinking

                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> VoiceStatus.Denied
                    else -> VoiceStatus.Failed
                }
            }

            override fun onResults(results: Bundle?) {
                val text = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                if (text.isNotBlank()) transcript = text
                status = VoiceStatus.Ready
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val text = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                if (text.isNotBlank()) transcript = text
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        }
        engine.setRecognitionListener(listener)
        engine.startListening(
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            },
        )
        onDispose {
            runCatching { engine.stopListening() }
            runCatching { engine.destroy() }
            recognizer = null
        }
    }

    LaunchedEffect(Unit) {
        if (!available) status = VoiceStatus.Unavailable
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ClaudeCream)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 8.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(ClaudeSurfaceVariant)
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Close voice mode",
                    tint = ClaudeDark,
                    modifier = Modifier.size(19.dp),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 72.dp, bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = when (status) {
                        VoiceStatus.Listening -> "Listening"
                        VoiceStatus.Thinking -> "Got it"
                        VoiceStatus.Ready -> "Tap the mic to add more"
                        VoiceStatus.Denied -> "Microphone access denied"
                        VoiceStatus.Unavailable -> "Speech recognition unavailable"
                        VoiceStatus.Failed -> "Didn't catch that"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = ClaudeMuted,
                )

                Spacer(modifier = Modifier.size(28.dp))

                Box(contentAlignment = Alignment.Center) {
                    PulsingStarburst(
                        active = status == VoiceStatus.Listening,
                        size = 120.dp,
                    )
                }

                Spacer(modifier = Modifier.size(32.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Text(
                        text = transcript.ifBlank {
                            when (status) {
                                VoiceStatus.Unavailable -> "This device has no speech service. Type instead, or install one from Settings."
                                VoiceStatus.Denied -> "Allow microphone access to talk to Claude."
                                VoiceStatus.Failed -> "Something went wrong listening. Try again."
                                else -> "Say something…"
                            }
                        },
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = ClaudeSerif,
                            fontSize = 21.sp,
                            lineHeight = 31.sp,
                        ),
                        color = if (transcript.isBlank()) ClaudeMuted else ClaudeDark,
                        textAlign = TextAlign.Center,
                    )
                }

                if (status == VoiceStatus.Listening || status == VoiceStatus.Thinking) {
                    Surface(
                        shape = CircleShape,
                        color = ClaudeSurfaceVariant,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .clickable {
                                runCatching { recognizer?.stopListening() }
                                status = VoiceStatus.Ready
                            },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Mic,
                                contentDescription = "Stop listening",
                                tint = ClaudeDark,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = ClaudeSurfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(24.dp))
                                .clickable { restartToken++ },
                        ) {
                            Text(
                                text = "Try again",
                                style = MaterialTheme.typography.labelLarge,
                                color = ClaudeDark,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 14.dp),
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = if (transcript.isBlank()) ClaudeSurfaceVariant else ClaudeDark,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(24.dp))
                                .clickable(enabled = transcript.isNotBlank()) {
                                    onUseText(transcript.trim())
                                },
                        ) {
                            Text(
                                text = "Use text",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (transcript.isBlank()) ClaudeMuted else Color.White,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 14.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private enum class VoiceStatus { Listening, Thinking, Ready, Failed, Denied, Unavailable }

@Composable
private fun PulsingStarburst(active: Boolean, size: androidx.compose.ui.unit.Dp) {
    val transition = rememberInfiniteTransition(label = "voice")
    val pulse by transition.animateFloat(
        initialValue = 0.82f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "voicePulse",
    )
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
        ),
        label = "voiceRotation",
    )
    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = if (active) pulse else 1f
                scaleY = if (active) pulse else 1f
                rotationZ = rotation
            },
        contentAlignment = Alignment.Center,
    ) {
        ClaudeStarburst(
            modifier = Modifier.size(size * 0.62f),
            color = if (active) ClaudeOrange else ClaudeMuted,
        )
    }
}
