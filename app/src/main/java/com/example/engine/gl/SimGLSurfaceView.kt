package com.example.engine.gl

import android.content.Context
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import com.example.engine.world.SimControls

class SimGLSurfaceView(
    context: Context,
    val renderer: SimRenderer,
    private val controls: SimControls
) : GLSurfaceView(context) {

    private var lastTouchX = 0f
    private var lastTouchY = 0f

    init {
        setEGLContextClientVersion(2)
        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        preserveEGLContextOnPause = true
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastTouchX = event.x
                lastTouchY = event.y
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.x - lastTouchX
                val dy = event.y - lastTouchY
                controls.cameraYawDelta += dx
                controls.cameraPitchDelta += dy
                lastTouchX = event.x
                lastTouchY = event.y
            }
        }
        return true
    }
}
