package net.prototux.aare.screen;

import android.view.MotionEvent;
import android.view.Surface;

/**
 * A media app's own car screen. AARE binds the app's service, hands it a surface to draw on in
 * place of AARE's own media screens, and passes on the car's touches in the surface's pixels.
 */
interface ICarScreen {
    /** Draw on [surface] from now on; again with new values when it changes. */
    oneway void show(in Surface surface, int width, int height, int densityDpi, float fontScale) = 1;

    /** The surface is gone: stop drawing. */
    oneway void hide() = 2;

    oneway void touch(in MotionEvent event) = 3;

    /** The car's Back. False when the app has nothing to go back to, so AARE leaves it. */
    boolean back() = 4;
}
