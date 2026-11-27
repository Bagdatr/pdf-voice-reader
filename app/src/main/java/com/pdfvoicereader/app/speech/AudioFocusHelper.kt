package com.pdfvoicereader.app.speech

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager

class AudioFocusHelper(context: Context, private val onLoss: () -> Unit, private val onGain: () -> Unit) {
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private var transientLoss = false
    val wasTransientLoss: Boolean get() = transientLoss
    private val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
        .setOnAudioFocusChangeListener { change ->
            when (change) {
                AudioManager.AUDIOFOCUS_LOSS -> {
                    transientLoss = false
                    onLoss()
                }
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                    transientLoss = true
                    onLoss()
                }
                AudioManager.AUDIOFOCUS_GAIN -> if (transientLoss) {
                    onGain()
                    transientLoss = false
                }
            }
        }
        .build()

    fun request(): Boolean = audioManager.requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED

    fun abandon() {
        audioManager.abandonAudioFocusRequest(request)
    }
}
