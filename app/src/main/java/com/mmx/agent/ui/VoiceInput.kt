package com.mmx.agent.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/**
 * Voice input through the system recognizer (no API key, works offline on most
 * Chinese ROMs). Partial results stream into the composer as the user speaks.
 */
class VoiceController(private val context: Context) {

    private var recognizer: SpeechRecognizer? = null

    val isAvailable: Boolean
        get() = SpeechRecognizer.isRecognitionAvailable(context)

    fun start(
        onPartial: (String) -> Unit,
        onFinal: (String) -> Unit,
        onError: (String) -> Unit,
    ) {
        if (!isAvailable) {
            onError(com.mmx.agent.core.z("这台手机没有可用的语音识别服务"))
            return
        }
        stop()
        val engine = SpeechRecognizer.createSpeechRecognizer(context)
        recognizer = engine
        engine.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) = Unit
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit

            override fun onError(error: Int) {
                onError(voiceError(error))
                stop()
            }

            override fun onResults(results: Bundle?) {
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                if (text.isNotBlank()) onFinal(text)
                stop()
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val text = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                if (text.isNotBlank()) onPartial(text)
            }
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "zh-CN")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        runCatching { engine.startListening(intent) }
            .onFailure { onError(it.message ?: com.mmx.agent.core.z("启动语音识别失败")) }
    }

    fun stop() {
        recognizer?.let { engine ->
            runCatching { engine.stopListening() }
            runCatching { engine.destroy() }
        }
        recognizer = null
    }

    private fun voiceError(code: Int): String = when (code) {
        SpeechRecognizer.ERROR_AUDIO -> com.mmx.agent.core.z("录音出错")
        SpeechRecognizer.ERROR_CLIENT -> com.mmx.agent.core.z("语音识别被中断")
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> com.mmx.agent.core.z("没有麦克风权限")
        SpeechRecognizer.ERROR_NETWORK -> com.mmx.agent.core.z("语音识别需要联网")
        SpeechRecognizer.ERROR_NO_MATCH -> com.mmx.agent.core.z("没听清，再说一次")
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> com.mmx.agent.core.z("语音服务忙，稍后再试")
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> com.mmx.agent.core.z("没有听到声音")
        else -> com.mmx.agent.core.z("语音识别失败（$code）")
    }
}
