package app.transcriptreminder.ui

import app.transcriptreminder.model.WindowBounds
import java.awt.Rectangle

internal fun monitorFor(window: WindowBounds, screens: List<Rectangle>): Int? {
    if (window.width <= 0 || window.height <= 0) return null
    val x1 = window.x.toLong()
    val y1 = window.y.toLong()
    val x2 = x1 + window.width
    val y2 = y1 + window.height
    return screens.indices.maxByOrNull { index ->
        val screen = screens[index]
        val overlapWidth = (minOf(x2, screen.x.toLong() + screen.width) - maxOf(x1, screen.x.toLong())).coerceAtLeast(0)
        val overlapHeight = (minOf(y2, screen.y.toLong() + screen.height) - maxOf(y1, screen.y.toLong())).coerceAtLeast(0)
        overlapWidth * overlapHeight
    }?.takeIf { index ->
        val screen = screens[index]
        x1 < screen.x.toLong() + screen.width && x2 > screen.x &&
            y1 < screen.y.toLong() + screen.height && y2 > screen.y
    }
}
