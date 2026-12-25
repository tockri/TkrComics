package tk.tkr.tkrcomics.ui.viewer

import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.RememberObserver
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.painter.Painter
import kotlin.math.roundToInt

/** 表示している間だけ [drawable] を再生する。`remember` で保持して使う。 */
class AnimationPainter(private val drawable: AnimatedImageDrawable) :
    Painter(),
    RememberObserver {
    private val handler = Handler(Looper.getMainLooper())

    /** 描画中に読み、コマが変わるたびに描き直させる。 */
    private var frame by mutableIntStateOf(0)

    private val callback = object : Drawable.Callback {
        override fun invalidateDrawable(who: Drawable) {
            frame++
        }

        override fun scheduleDrawable(who: Drawable, what: Runnable, `when`: Long) {
            handler.postAtTime(what, who, `when`)
        }

        override fun unscheduleDrawable(who: Drawable, what: Runnable) = handler.removeCallbacks(what, who)
    }

    override val intrinsicSize = Size(drawable.intrinsicWidth.toFloat(), drawable.intrinsicHeight.toFloat())

    override fun DrawScope.onDraw() {
        frame
        drawable.setBounds(0, 0, size.width.roundToInt(), size.height.roundToInt())
        drawIntoCanvas { drawable.draw(it.nativeCanvas) }
    }

    override fun onRemembered() {
        drawable.callback = callback
        drawable.start()
    }

    override fun onForgotten() {
        drawable.stop()
        drawable.callback = null
        handler.removeCallbacksAndMessages(drawable)
    }

    override fun onAbandoned() = Unit
}
