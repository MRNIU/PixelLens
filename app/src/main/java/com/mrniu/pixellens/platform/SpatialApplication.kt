// Copyright The PixelLens Contributors

package com.mrniu.pixellens.platform

import android.app.Application
import com.pico.spatial.ui.foundation.dsl.launch
import com.mrniu.pixellens.mainApp

class SpatialApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        launch(::mainApp)
    }
}
