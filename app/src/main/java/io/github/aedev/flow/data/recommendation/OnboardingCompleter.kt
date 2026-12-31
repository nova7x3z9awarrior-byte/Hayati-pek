package io.github.aedev.flow.data.recommendation

import android.content.Context

/** Seeds the engine with the topics picked during onboarding and marks onboarding done. */
class OnboardingCompleter
    constructor(
        private val context: Context,
    ) {
        suspend fun complete(topics: Set<String>) = FlowNeuroEngine.completeOnboarding(context, topics)
    }
