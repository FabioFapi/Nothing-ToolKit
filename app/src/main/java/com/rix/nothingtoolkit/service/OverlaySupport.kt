/**
 * Helpers for the capsule overlay: a Lifecycle/SavedState/ViewModelStore owner for a ComposeView that
 * lives outside an activity, the root view that turns outside touches and Back into dismiss requests,
 * a PendingIntent sender allowed to start activities from the background, and the real
 * [com.rix.nothingtoolkit.capsule.CapsuleActions] implementation.
 */
package com.rix.nothingtoolkit.service

import android.app.ActivityOptions
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import android.widget.FrameLayout
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.rix.nothingtoolkit.capsule.CallInfo
import com.rix.nothingtoolkit.capsule.CapsuleActions
import com.rix.nothingtoolkit.capsule.CapsuleStore
import com.rix.nothingtoolkit.capsule.NotificationInfo

class OverlayLifecycleOwner : LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner {
    private val registry = LifecycleRegistry(this)
    private val savedState = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = registry
    override val savedStateRegistry: SavedStateRegistry get() = savedState.savedStateRegistry
    override val viewModelStore = ViewModelStore()

    fun create() {
        savedState.performRestore(null)
        registry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
    }

    fun resume() {
        registry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    fun destroy() {
        registry.currentState = Lifecycle.State.DESTROYED
        viewModelStore.clear()
    }

    fun attachTo(view: android.view.View) {
        view.setViewTreeLifecycleOwner(this)
        view.setViewTreeSavedStateRegistryOwner(this)
        view.setViewTreeViewModelStoreOwner(this)
    }
}

class OverlayRoot(context: Context, private val onDismissRequest: () -> Unit) : FrameLayout(context) {
    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_OUTSIDE) {
            onDismissRequest()
            return true
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
            onDismissRequest()
            return true
        }
        return super.dispatchKeyEvent(event)
    }
}

fun PendingIntent.sendFromOverlay(context: Context, fillIn: Intent? = null): Boolean = runCatching {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_ALWAYS
        } else {
            @Suppress("DEPRECATION")
            ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
        }
        val options = ActivityOptions.makeBasic().setPendingIntentBackgroundActivityStartMode(mode).toBundle()
        send(context, 0, fillIn, null, null, null, options)
    } else {
        send(context, 0, fillIn)
    }
}.isSuccess

class OverlayCapsuleActions(private val context: Context) : CapsuleActions {
    override fun playPause() { CapsuleStore.mediaControls?.playPause() }
    override fun next() { CapsuleStore.mediaControls?.next() }
    override fun previous() { CapsuleStore.mediaControls?.previous() }
    override fun seekTo(positionMs: Long) { CapsuleStore.mediaControls?.seekTo(positionMs) }
    override fun openMedia() { CapsuleStore.mediaControls?.open() }

    override fun openNotification(info: NotificationInfo) {
        val sent = info.contentIntent?.sendFromOverlay(context) == true
        if (!sent) openPackage(info.packageName)
        CapsuleStore.dismissNotification(info.key)
    }

    override fun reply(info: NotificationInfo, text: String) {
        val reply = info.reply ?: return
        val intent = Intent()
        val results = Bundle().apply { putCharSequence(reply.remoteInput.resultKey, text) }
        RemoteInput.addResultsToIntent(arrayOf(reply.remoteInput), intent, results)
        runCatching { reply.intent.send(context, 0, intent) }
        CapsuleStore.dismissNotification(info.key)
    }

    override fun dismissNotification(key: String) = CapsuleStore.dismissNotification(key)

    override fun dismissEvent(id: Long) = CapsuleStore.dismissEvent(id)

    override fun open(intent: PendingIntent?, packageName: String) {
        if (intent?.sendFromOverlay(context) != true) openPackage(packageName)
    }

    override fun answer(call: CallInfo) {
        call.answer?.sendFromOverlay(context) ?: open(call.contentIntent, call.packageName)
    }

    override fun decline(call: CallInfo) {
        (call.decline ?: call.hangUp)?.sendFromOverlay(context)
    }

    override fun hangUp(call: CallInfo) {
        (call.hangUp ?: call.decline)?.sendFromOverlay(context)
    }

    override fun openPackage(packageName: String) {
        context.packageManager.getLaunchIntentForPackage(packageName)?.let {
            runCatching { context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }
}
