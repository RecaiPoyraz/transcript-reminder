package app.transcriptreminder.ui

import app.transcriptreminder.model.WindowBounds
import java.awt.Dimension
import java.awt.Point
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

internal fun panelPosition(
    workArea: Rectangle,
    panelSize: Dimension,
    centered: Boolean,
    isMac: Boolean,
    trayAnchor: Point?,
): Point {
    val freeWidth = (workArea.width - panelSize.width).coerceAtLeast(0)
    val freeHeight = (workArea.height - panelSize.height).coerceAtLeast(0)
    if (centered) return Point(workArea.x + freeWidth / 2, workArea.y + freeHeight / 2)

    val rightEdge = workArea.x + (freeWidth - 12).coerceAtLeast(0)
    val x = trayAnchor?.let { (it.x - panelSize.width / 2).coerceIn(workArea.x, rightEdge) } ?: rightEdge
    val y = if (isMac) workArea.y + minOf(4, freeHeight) else workArea.y + (freeHeight - 12).coerceAtLeast(0)
    return Point(x, y)
}
