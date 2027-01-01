package com.family.kidview

import android.os.Bundle
import android.view.Window
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.journeyapps.barcodescanner.CaptureActivity

/** Install once per window. Android still handles back gestures and temporary edge swipes. */
internal fun Window.hidePhoneControls() {
    val controller = WindowCompat.getInsetsController(this, decorView)
    fun hide() {
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.navigationBars())
    }
    hide()
    // The system may restore the buttons while another window (e.g. voice search) is on top.
    decorView.viewTreeObserver.addOnWindowFocusChangeListener { focused -> if (focused) hide() }
}

/** Compose dialogs have their own window, including Pause and the wardrobe. */
@Composable
internal fun HideDialogPhoneControls() {
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window
    LaunchedEffect(window) { window?.hidePhoneControls() }
}

class PairScannerActivity : CaptureActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.hidePhoneControls()
    }
}
