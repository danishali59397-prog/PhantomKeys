package com.phantom.keys

import android.app.Application
import com.phantom.keys.data.AppContainer

class PhantomApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
