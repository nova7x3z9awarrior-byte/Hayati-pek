package io.github.aedev.flow.ui.screens.sync.linked

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.FlowApplication
import com.example.R
import io.github.aedev.flow.sync2.service.LinkedSync

internal class LinkedSyncAlertsViewModel(
    sync: LinkedSync,
) : ViewModel() {
    val received = sync.received

    companion object {
        fun factory(sync: LinkedSync): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    LinkedSyncAlertsViewModel(sync) as T
            }
    }
}

/** Says briefly what a Sync now brought in, while the app is on screen. */
@Composable
fun LinkedSyncAlerts(snackbarHostState: SnackbarHostState) {
    val context = LocalContext.current
    val factory =
        remember(context) {
            LinkedSyncAlertsViewModel.factory(
                (context.applicationContext as FlowApplication).appContainer.linkedSync,
            )
        }
    val viewModel: LinkedSyncAlertsViewModel = viewModel(factory = factory)
    val resources = context.resources
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel, snackbarHostState, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.received.collect {
                snackbarHostState.showSnackbar(resources.getQuantityString(R.plurals.linked_received, it.changes, it.changes, it.from))
            }
        }
    }
}
