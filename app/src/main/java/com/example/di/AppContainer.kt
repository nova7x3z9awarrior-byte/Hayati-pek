package com.example.di

import android.content.Context
import com.example.data.preferences.FlowPreferences
import io.github.aedev.flow.data.local.AppDatabase
import io.github.aedev.flow.data.profile.ActiveProfile
import io.github.aedev.flow.data.profile.ProfileRegistry
import io.github.aedev.flow.data.recommendation.FlowNeuroEngine

/**
 * Lightweight manual dependency injection container for Flow.
 * All heavy components (Room v36, ProfileRegistry, FlowNeuroEngine) initialize lazily on first use.
 */
interface AppContainer {
    val flowPreferences: FlowPreferences
    val deviceDatabase: AppDatabase
    val profileDatabase: AppDatabase
    val profileRegistry: ProfileRegistry
    val flowNeuroEngine: FlowNeuroEngine
}

class DefaultAppContainer(context: Context) : AppContainer {
    private val appContext = context.applicationContext

    override val flowPreferences: FlowPreferences by lazy {
        FlowPreferences(appContext)
    }

    override val deviceDatabase: AppDatabase by lazy {
        AppDatabase.device(appContext)
    }

    override val profileDatabase: AppDatabase by lazy {
        AppDatabase.profile(appContext)
    }

    override val profileRegistry: ProfileRegistry by lazy {
        ActiveProfile.registry(appContext)
    }

    override val flowNeuroEngine: FlowNeuroEngine by lazy {
        FlowNeuroEngine(appContext)
    }
}
