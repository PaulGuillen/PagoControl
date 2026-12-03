package com.devpaul.pagocontrol.platform.speech

import android.content.Context
import android.media.AudioAttributes
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import java.util.Locale

/** Initializes on demand and releases the engine after a short idle period. */
class PaymentVoice(context: Context) {
    private val context = context.applicationContext
    private val handler = Handler(Looper.getMainLooper())
    private var engine: TextToSpeech? = null
    private var ready = false
    private var generation = 0
    private val pending = mutableListOf<() -> Boolean>()
    private val release = Runnable { releaseEngine() }

    fun sayYape(isAllowed: () -> Boolean) {
        handler.post {
            if (!isAllowed()) return@post
            if (ready) {
                speak(isAllowed)
            } else {
                pending.add(isAllowed)
                if (engine == null) {
                    val current = ++generation
                    runCatching {
                        engine = TextToSpeech(context) { status ->
                            handler.post initialized@{
                                if (current != generation) return@initialized
                                val active = engine ?: return@initialized
                                if (status != TextToSpeech.SUCCESS ||
                                    active.setLanguage(Locale.forLanguageTag("es-PE")) < TextToSpeech.LANG_AVAILABLE
                                ) {
                                    releaseEngine()
                                } else {
                                    active.setAudioAttributes(AudioAttributes.Builder()
                                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                                    ready = true
                                    val queued = pending.toList()
                                    pending.clear()
                                    queued.forEach { speak(it) }
                                }
                            }
                        }
                    }.onFailure { releaseEngine() }
                }
            }
            handler.removeCallbacks(release)
            handler.postDelayed(release, 15_000)
        }
    }

    fun stop() { handler.post { releaseEngine() } }

    private fun speak(isAllowed: () -> Boolean) {
        if (isAllowed()) runCatching { engine?.speak("Yape", TextToSpeech.QUEUE_ADD, null, "yape-${System.nanoTime()}") }
    }

    private fun releaseEngine() {
        handler.removeCallbacks(release)
        generation++
        pending.clear()
        ready = false
        runCatching { engine?.stop() }
        runCatching { engine?.shutdown() }
        engine = null
    }
}
