package com.example.di

import android.content.Context
import com.example.data.preferences.FlowPreferences

/**
 * Lightweight manual dependency injection container for Flow.
 * Dependencies are created lazily on first use to keep cold startup fast.
 * Future parts (Room DB, FlowNeuro engine, InnerTube clients, Media3) attach here.
 */
interface AppContainer {
    val flowPreferences: FlowPreferences
}

class DefaultAppContainer(context: Context) : AppContainer {
    private val appContext = context.applicationContext

    override val flowPreferences: FlowPreferences by lazy {
        FlowPreferences(appContext)
    }
}
