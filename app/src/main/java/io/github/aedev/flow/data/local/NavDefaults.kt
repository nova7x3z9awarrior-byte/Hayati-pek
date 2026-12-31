package io.github.aedev.flow.data.local

/** Exact Flow default tab order matching upstream Flow-Tube/Flow PlayerPreferences.kt. */
val DEFAULT_NAV_TAB_ORDER = listOf(0, 1, 2, 3, 4, 5, 6, 7, 8)

/** When the bottom bar and the side rail name their tabs under the icons. */
enum class NavBarLabels {
    ALWAYS,
    SELECTED,
    NEVER,
}
