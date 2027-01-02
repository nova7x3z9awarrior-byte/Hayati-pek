package io.github.aedev.flow.ui.screens.settings.wellbeing

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.FlowApplication
import io.github.aedev.flow.notification.DailyLimitGuard

const val TIMES_UP_ROUTE = "times_up"

class TimesUpLaunchViewModel(
    private val guard: DailyLimitGuard,
) : ViewModel() {
    val pageRequested = guard.pageRequested

    fun consume() = guard.consumePageRequest()

    companion object {
        fun factory(activity: ComponentActivity): ViewModelProvider.Factory {
            val guard = (activity.application as FlowApplication).appContainer.dailyLimitGuard
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    TimesUpLaunchViewModel(guard) as T
            }
        }
    }
}

/**
 * Opens the Time's up page when the daily limit runs out, or the next time Flow is on screen when it ran out in the
 * background or in a car. [enabled] holds it back during onboarding and picture-in-picture.
 */
@Composable
fun TimesUpLaunchEffect(
    enabled: Boolean,
    onOpen: () -> Unit,
) {
    val activity = LocalContext.current as? ComponentActivity ?: return
    val factory = remember(activity) { TimesUpLaunchViewModel.factory(activity) }
    val viewModel: TimesUpLaunchViewModel = viewModel(viewModelStoreOwner = activity, factory = factory)
    val requested by viewModel.pageRequested.collectAsStateWithLifecycle()
    val open by rememberUpdatedState(onOpen)
    LaunchedEffect(requested, enabled) {
        if (requested && enabled) {
            viewModel.consume()
            open()
        }
    }
}
