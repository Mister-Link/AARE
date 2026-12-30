package net.prototux.aare.media

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.graphics.SurfaceTexture
import android.os.IBinder
import android.os.RemoteException
import android.util.Log
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import net.prototux.aare.R
import net.prototux.aare.screen.ICarScreen

/**
 * A media app's own car screen ([MediaApp.carScreen]): the app draws it itself, on a surface we lend it over
 * [ICarScreen], and gets the car's touches. For an app whose look AARE's own media screens can't give it.
 * [onFailed] is called when the app doesn't come up or goes away for good, to show AARE's screens instead.
 */
@SuppressLint("ClickableViewAccessibility")
@Composable
internal fun AppCarScreen(
    app: MediaApp,
    screen: ComponentName,
    densityDpi: Int,
    modifier: Modifier,
    /** Gets the app's Back handler while this is on screen, and null after. */
    onBack: ((() -> Boolean)?) -> Unit,
    onFailed: () -> Unit,
) {
    val context = LocalContext.current
    val fontScale = LocalDensity.current.fontScale
    val lent = remember(screen) { LentScreen(context.applicationContext, screen, onFailed) }
    DisposableEffect(lent) {
        lent.bind()
        onBack(lent::back)
        onDispose { onBack(null); lent.release() }
    }
    LaunchedEffect(lent) {
        delay(FIRST_PICTURE_MS)
        if (!lent.drawn) { Log.w(TAG, "${screen.flattenToShortString()} drew nothing"); onFailed() }
    }
    Box(modifier.background(MaterialTheme.colorScheme.background)) {
        AndroidView(
            factory = { ctx ->
                TextureView(ctx).apply {
                    // Transparent until the app's first picture, so the "connecting" below shows through.
                    isOpaque = false
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) = lent.lend(Surface(st), w, h, densityDpi, fontScale)
                        override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) = lent.lend(Surface(st), w, h, densityDpi, fontScale)
                        override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean { lent.takeBack(); return true }
                        override fun onSurfaceTextureUpdated(st: SurfaceTexture) { lent.drawn = true }
                    }
                    setOnTouchListener { _, event -> lent.touch(event); true }
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
        if (!lent.drawn) Placeholder(stringResource(R.string.media_connecting_to, app.label), loading = true)
    }
}

/** The binding to the app and the surface it has. Main thread. */
private class LentScreen(private val context: Context, private val component: ComponentName, private val onFailed: () -> Unit) : ServiceConnection {
    var drawn by mutableStateOf(false)
    private var app: ICarScreen? = null
    private var bound = false
    private var show: ((ICarScreen) -> Unit)? = null
    private var surface: Surface? = null

    fun bind() {
        bound = runCatching { context.bindService(Intent().setComponent(component), this, Context.BIND_AUTO_CREATE or Context.BIND_IMPORTANT) }
            .onFailure { Log.w(TAG, "bind ${component.flattenToShortString()}", it) }.getOrDefault(false)
        if (!bound) onFailed()
    }

    fun lend(to: Surface, width: Int, height: Int, dpi: Int, fontScale: Float) {
        surface?.release()
        surface = to
        show = { it.show(to, width, height, dpi, fontScale) }
        call { show?.invoke(it) }
    }

    fun takeBack() {
        show = null
        call { it.hide() }
        surface?.release()
        surface = null
    }

    fun touch(event: android.view.MotionEvent) = call { it.touch(event) }

    fun back(): Boolean {
        var used = false
        call { used = it.back() }
        return used
    }

    fun release() {
        takeBack()
        if (bound) context.unbindService(this)
        bound = false
        app = null
    }

    override fun onServiceConnected(name: ComponentName, binder: IBinder) {
        app = ICarScreen.Stub.asInterface(binder)
        call { show?.invoke(it) }
    }

    /** The app's process died: Android starts the service again by itself, and the picture comes back then. */
    override fun onServiceDisconnected(name: ComponentName) { app = null }
    override fun onBindingDied(name: ComponentName) = onFailed()
    override fun onNullBinding(name: ComponentName) = onFailed()

    private inline fun call(action: (ICarScreen) -> Unit) {
        try { app?.let(action) } catch (e: RemoteException) { Log.w(TAG, "${component.packageName}: $e") }
    }
}

private const val TAG = "AareAppCarScreen"
/** How long the app may take to start and draw before AARE shows its own media screens instead. */
private const val FIRST_PICTURE_MS = 12_000L
