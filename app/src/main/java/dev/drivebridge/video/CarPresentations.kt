package dev.drivebridge.video

import android.app.Presentation
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.view.Display
import android.view.SurfaceView
import android.view.View

class AaCarPresentation(context: Context, display: Display) : Presentation(context, display) {
    val videoSurfaceView: SurfaceView by lazy { SurfaceView(context) }
    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(videoSurfaceView)
    }
}

class DashboardPresentation(context: Context, display: Display) : Presentation(context, display) {
    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(DashboardCanvasView(context))
    }
}

private class DashboardCanvasView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(android.graphics.Color.rgb(9, 15, 23))
        paint.color = android.graphics.Color.rgb(181, 242, 71)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 18f
        val size = minOf(width, height).toFloat()
        canvas.drawArc(width / 2f - size * .34f, height / 2f - size * .34f, width / 2f + size * .34f,
            height / 2f + size * .34f, 135f, 270f, false, paint)
        paint.style = Paint.Style.FILL
        paint.color = android.graphics.Color.WHITE
        paint.textAlign = Paint.Align.CENTER
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = size * .22f
        canvas.drawText("—", width / 2f, height / 2f + size * .08f, paint)
        paint.textSize = size * .055f
        paint.color = android.graphics.Color.LTGRAY
        canvas.drawText("km/h", width / 2f, height / 2f + size * .16f, paint)
        paint.textSize = size * .05f
        canvas.drawText("LIVE DATA NOT CONNECTED", width / 2f, height * .88f, paint)
    }
}
