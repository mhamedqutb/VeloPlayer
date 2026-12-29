package com.veloplayer.app.player

import android.content.Context
import android.content.Intent
import com.veloplayer.app.data.PlaybackItem

object PlayerQueue {
    @Volatile
    var items: List<PlaybackItem> = emptyList()

    @Volatile
    var currentIndex: Int = 0

    fun launch(context: Context, list: List<PlaybackItem>, startIndex: Int = 0) {
        if (list.isEmpty()) return
        items = list
        currentIndex = startIndex.coerceIn(0, list.lastIndex)
        val intent = Intent(context, PlayerActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun launchSingle(context: Context, item: PlaybackItem) {
        launch(context, listOf(item), 0)
    }
}
