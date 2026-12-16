package com.devpaul.pagocontrol.platform.speech

import android.content.Context
import android.media.AudioAttributes
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.devpaul.pagocontrol.platform.analytics.AppAnalytics
import com.devpaul.pagocontrol.platform.notifications.MonitoringDiagnostics
import java.util.Locale

class PaymentVoice(context: Context) {
    private val context = context.applicationContext
    private val handler = Handler(Looper.getMainLooper())
    private var engine: TextToSpeech? = null
    private var ready = false
    private var generation = 0
    private var lastUtterance: String? = null
    private data class Announcement(val wallet: String, val isAllowed: () -> Boolean)
    private val pending = mutableListOf<Announcement>()
    private val release = Runnable { releaseEngine() }

    fun announce(wallet: String, isAllowed: () -> Boolean) {
        require(wallet.isNotBlank())
        val announcement = Announcement(wallet, isAllowed)
        handler.post {
            if (!isAllowed()) return@post
            if (ready) {
                speak(announcement)
            } else {
                pending.add(announcement)
                if (engine == null) {
                    val current = ++generation
                    runCatching {
                        engine = TextToSpeech(context) { status ->
                            handler.post initialized@{
                                if (current != generation) return@initialized
                                val active = engine ?: return@initialized
                                if (status != TextToSpeech.SUCCESS) {
                                    AppAnalytics.error("payment_voice_initialize", IllegalStateException("tts_engine_unavailable"), "engine_unavailable")
                                    releaseEngine()
                                } else if (active.setLanguage(Locale.forLanguageTag("es-PE")) < TextToSpeech.LANG_AVAILABLE) {
                                    AppAnalytics.error("payment_voice_language", IllegalStateException("tts_language_unavailable"), "language_unavailable")
                                    releaseEngine()
                                } else {
                                    active.setAudioAttributes(AudioAttributes.Builder()
                                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                                    configureVoice(active)
                                    installProgressListener(active, current)
                                    ready = true
                                    val queued = pending.toList()
                                    pending.clear()
                                    queued.forEach { speak(it) }
                                }
                            }
                        }
                    }.onFailure {
                        AppAnalytics.error("payment_voice_initialize", it)
                        releaseEngine()
                    }
                }
            }
            handler.removeCallbacks(release)
            handler.postDelayed(release, if (ready) 60_000 else 15_000)
        }
    }

    fun stop() { handler.post { releaseEngine() } }

    private fun installProgressListener(active: TextToSpeech, current: Int) {
        active.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                handler.post {
                    if (current != generation) return@post
                    MonitoringDiagnostics.event("payment_voice", "started")
                    handler.removeCallbacks(release)
                    // Bounded watchdog for a stalled engine, reset by each queued utterance.
                    handler.postDelayed(release, 60_000)
                }
            }

            override fun onDone(utteranceId: String?) = finished(utteranceId, "completed")
            @Deprecated("Required by the platform callback")
            override fun onError(utteranceId: String?) = finished(utteranceId, "failed")
            override fun onError(utteranceId: String?, errorCode: Int) = finished(utteranceId, "failed")

            private fun finished(utteranceId: String?, result: String) {
                handler.post {
                    if (current != generation) return@post
                    MonitoringDiagnostics.event("payment_voice", result)
                    if (utteranceId == lastUtterance) {
                        handler.removeCallbacks(release)
                        handler.postDelayed(release, 2_000)
                    }
                }
            }
        })
    }

    private fun configureVoice(active: TextToSpeech) {
        // Android has no standard gender field; use gender metadata when provided.
        val feminine = Regex("(?:^|[-_\\s])(female|woman|mujer|femenina)(?:$|[-_\\s])", RegexOption.IGNORE_CASE)
        val voices = active.voices.orEmpty().filter {
            it.locale.language == "es" && !it.isNetworkConnectionRequired
        }
        voices.filter { voice ->
            feminine.containsMatchIn(voice.name) ||
                voice.features.orEmpty().any { feminine.containsMatchIn(it) }
        }.sortedWith(compareByDescending<Voice> { it.locale.country == "PE" }
            .thenByDescending { it.quality }.thenBy { it.name })
            .firstOrNull()?.let { active.voice = it }
        active.setPitch(1.18f)
        active.setSpeechRate(1.08f)
    }

    private fun speak(announcement: Announcement) {
        if (announcement.isAllowed()) runCatching {
            val utterance = "payment-${System.nanoTime()}"
            lastUtterance = utterance
            val result = engine?.speak("\u00a1Recibiste un pago por ${announcement.wallet}!", TextToSpeech.QUEUE_ADD,
                null, utterance)
            if (result == TextToSpeech.SUCCESS) AppAnalytics.outcome("payment_voice", "queued")
            else AppAnalytics.error("payment_voice_speak", IllegalStateException("tts_request_rejected"), "speak_rejected")
        }.onFailure { AppAnalytics.error("payment_voice_speak", it) }
    }

    private fun releaseEngine() {
        handler.removeCallbacks(release)
        generation++
        pending.clear()
        lastUtterance = null
        ready = false
        runCatching { engine?.stop() }
        runCatching { engine?.shutdown() }
        engine = null
    }
}
