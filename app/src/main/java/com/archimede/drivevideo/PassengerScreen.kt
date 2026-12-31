@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package com.archimede.drivevideo

import android.app.Presentation
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.view.Display
import android.view.WindowManager
import androidx.media3.common.Player
import androidx.media3.ui.PlayerView

/** Secondary displays Android offers for app content. Mirrored screens are not listed. */
fun passengerDisplays(context: Context): List<Display> =
    context.getSystemService(DisplayManager::class.java)
        .getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION).toList()

/** Video-only window on a display the user declared as not visible to the driver. */
class PassengerPresentation(context: Context, display: Display, private val player: Player) :
    Presentation(context, display) {
    private var view: PlayerView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        view = PlayerView(context).also {
            it.useController = false
            it.player = player
            setContentView(it)
        }
    }

    override fun onStop() {
        view?.player = null
        super.onStop()
    }
}
