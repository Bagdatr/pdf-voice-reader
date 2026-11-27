package com.pdfvoicereader.app.speech

import android.os.Looper
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import com.google.common.util.concurrent.Futures

class TtsPlayer(looper: Looper, private val engine: SpeechEngine, private val title: () -> String) : SimpleBasePlayer(looper) {
    override fun getState(): State {
        val speech = engine.state.value
        val commands = Player.Commands.Builder()
            .add(Player.COMMAND_PLAY_PAUSE)
            .add(Player.COMMAND_SEEK_TO_NEXT)
            .add(Player.COMMAND_SEEK_TO_PREVIOUS)
            .add(Player.COMMAND_GET_METADATA)
            .add(Player.COMMAND_GET_CURRENT_MEDIA_ITEM)
            .build()
        val mediaItem = MediaItem.Builder().setMediaId("doc").setMediaMetadata(MediaMetadata.Builder().setTitle(title()).build()).build()
        val item = MediaItemData.Builder("doc").setMediaItem(mediaItem).setDurationUs(C.TIME_UNSET).setIsSeekable(false).build()
        return State.Builder().setAvailableCommands(commands).setPlayWhenReady(speech.playing, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST).setPlaybackState(if (!speech.ready) Player.STATE_IDLE else if (speech.ended) Player.STATE_ENDED else Player.STATE_READY).setPlaylist(listOf(item)).build()
    }

    override fun handleSetPlayWhenReady(playWhenReady: Boolean) = Futures.immediateVoidFuture().also { if (playWhenReady) engine.play() else engine.pause() }

    override fun handleSeek(mediaItemIndex: Int, positionMs: Long, seekCommand: Int) = Futures.immediateVoidFuture().also {
        when (seekCommand) {
            Player.COMMAND_SEEK_TO_NEXT, Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM -> engine.next()
            Player.COMMAND_SEEK_TO_PREVIOUS, Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM -> engine.previous()
        }
    }

    fun refresh() = invalidateState()
}
