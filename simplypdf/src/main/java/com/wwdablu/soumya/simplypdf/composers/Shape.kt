package com.wwdablu.soumya.simplypdf.composers

import android.graphics.PointF

/**
 * A shape drawn by the [ShapeComposer]. Sizes are in points, like the rest of the page.
 */
sealed class Shape {

    /** Width of the area the shape takes on the page. */
    abstract val width: Float

    /** Height of the area the shape takes on the page. */
    abstract val height: Float

    /** A horizontal line, for example to separate sections. */
    class Line(val length: Float) : Shape() {
        override val width get() = length
        override val height get() = 0f
    }

    /** A rectangle, with rounded corners when [cornerRadius] is above 0. */
    class Rectangle @JvmOverloads constructor(override val width: Float, override val height: Float,
                                              val cornerRadius: Float = 0f) : Shape()

    /** A circle. */
    class Circle(val diameter: Float) : Shape() {
        override val width get() = diameter
        override val height get() = diameter
    }

    /** An oval filling the given width and height. */
    class Oval(override val width: Float, override val height: Float) : Shape()

    /**
     * A closed shape through the given points, such as a triangle. The points are relative to
     * each other; the shape is placed so that its leftmost and topmost points touch the edges of
     * its area.
     */
    class Polygon(val points: List<PointF>) : Shape() {
        override val width get() = if (points.isEmpty()) 0f else points.maxOf { it.x } - points.minOf { it.x }
        override val height get() = if (points.isEmpty()) 0f else points.maxOf { it.y } - points.minOf { it.y }
    }
}
