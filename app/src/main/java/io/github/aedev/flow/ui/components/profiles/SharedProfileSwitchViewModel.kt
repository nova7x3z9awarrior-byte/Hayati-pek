package io.github.aedev.flow.ui.components.profiles

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.FlowApplication

/** The activity's [ProfileSwitchViewModel], the one whose [SwitchRefusals] the app shell shows. */
@Composable
internal fun sharedProfileSwitchViewModel(): ProfileSwitchViewModel {
    val context = LocalContext.current
    val activity = context as? ComponentActivity
    val factory =
        remember(context) {
            val app = context.applicationContext as FlowApplication
            val container = app.appContainer
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    ProfileSwitchViewModel(
                        context = app,
                        profiles = container.profileRepository,
                        switcher = container.profileSwitcher,
                        pendingWatchLater = container.pendingWatchLater,
                        preferences = container.playerPreferences,
                    ) as T
            }
        }
    return if (activity != null) {
        viewModel(viewModelStoreOwner = activity, factory = factory)
    } else {
        viewModel(factory = factory)
    }
}
