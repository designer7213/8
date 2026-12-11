package com.mino.pooltrainer

import android.app.Application

class MinoApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppGraph.init(this)
    }
}
