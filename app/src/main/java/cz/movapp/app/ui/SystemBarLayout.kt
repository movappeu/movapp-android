package cz.movapp.app.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContextCompat
import cz.movapp.app.R

/** Paint the top inset supplied by fitsSystemWindows when the status bar is transparent. */
class SystemBarLayout(context: Context, attrs: AttributeSet) : ConstraintLayout(context, attrs) {
    private val statusBarPaint = Paint().apply {
        color = ContextCompat.getColor(context, R.color.primaryDarkColor)
    }

    override fun dispatchDraw(canvas: Canvas) {
        canvas.drawRect(0f, 0f, width.toFloat(), paddingTop.toFloat(), statusBarPaint)
        super.dispatchDraw(canvas)
    }
}
