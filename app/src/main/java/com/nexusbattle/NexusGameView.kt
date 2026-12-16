package com.nexusbattle

import android.content.Context
import android.opengl.GLSurfaceView

class NexusGameView(context: Context) : GLSurfaceView(context) {

    val gameRenderer = NexusRenderer()

    init {
        setEGLContextClientVersion(2)

        setRenderer(gameRenderer)

        renderMode = RENDERMODE_CONTINUOUSLY

        isFocusable = true
        keepScreenOn = true
    }
}
