package io.github.aedev.flow.ui.components.applock

import android.app.Activity
import android.app.KeyguardManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.example.R
import io.github.aedev.flow.applock.AppLock

/**
 * Asks for the phone's own unlock (PIN, pattern, password, or device biometrics via KeyguardManager)
 * without requiring FragmentActivity or extra biometric library dependencies.
 * [onResult] gets whether it succeeded.
 */
@Composable
internal fun rememberAppUnlock(
    appLock: AppLock,
    onResult: (Boolean) -> Unit = {},
): () -> Unit {
    val context = LocalContext.current
    val title = stringResource(R.string.app_lock_prompt_title)
    val currentOnResult by rememberUpdatedState(onResult)
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val succeeded = result.resultCode == Activity.RESULT_OK
            appLock.endAuthentication(succeeded)
            currentOnResult(succeeded)
        }
    return remember(context, launcher, title) {
        {
            val keyguard = context.getSystemService(KeyguardManager::class.java)
            @Suppress("DEPRECATION")
            val intent = keyguard?.createConfirmDeviceCredentialIntent(title, null)
            if (intent != null) {
                appLock.beginAuthentication()
                launcher.launch(intent)
            } else {
                val unlockedWithoutLock = !appLock.isDeviceSecure()
                appLock.endAuthentication(unlockedWithoutLock)
                currentOnResult(unlockedWithoutLock)
            }
        }
    }
}
