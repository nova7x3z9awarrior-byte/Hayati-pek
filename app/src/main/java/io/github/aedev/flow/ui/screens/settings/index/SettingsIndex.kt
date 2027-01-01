package io.github.aedev.flow.ui.screens.settings.index

import io.github.aedev.flow.ui.components.settings.SettingEntry

/** Options in Settings included so far, in page order. */
internal object SettingsIndex {
    val all: List<SettingEntry> by lazy {
        DestinationIndex.all +
            AppearanceIndex.all +
            ThemeIndex.all +
            CustomThemeIndex.all +
            FontIndex.all +
            NavigationBarIndex.all +
            DateTimeIndex.all +
            WidgetsIndex.all +
            NotificationsIndex.all +
            WellbeingIndex.all +
            BackupIndex.all +
            ProfilesIndex.all +
            SecurityIndex.all +
            AboutIndex.all
    }
}
