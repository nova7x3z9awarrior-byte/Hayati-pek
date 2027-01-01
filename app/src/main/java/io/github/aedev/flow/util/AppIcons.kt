package io.github.aedev.flow.util

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.R

/** A launcher alias: its manifest suffix, the name the picker shows and the adaptive icon it installs. */
data class LauncherIcon(
    val suffix: String,
    @StringRes val nameRes: Int,
    @DrawableRes val iconRes: Int,
)

object AppIcons {
    /** Component name prefix shared by every alias (the application id namespace). */
    const val NAMESPACE = "io.github.aedev.flow"

    /** The alias enabled by default in the manifest. Used as a safe fallback. */
    const val DEFAULT_SUFFIX = ".IconFlowRed"

    /**
     * Every launcher alias, in manifest declaration order. A shipped alias is never removed or renamed:
     * a user who picked it would be left with no launcher entry after the update. Retire an icon by
     * pointing its alias at new art instead.
     */
    val ALL: List<LauncherIcon> =
        listOf(
            LauncherIcon(".IconFlowRed", R.string.icon_name_flow_red, R.mipmap.ic_launcher),
            LauncherIcon(".IconFlowLight", R.string.icon_name_flow_light, R.mipmap.ic_launcher),
            LauncherIcon(".IconFlowPlay", R.string.icon_name_flow_play, R.mipmap.ic_launcher),
            LauncherIcon(".IconAmoled", R.string.icon_name_amoled, R.mipmap.ic_launcher),
            LauncherIcon(".IconMonochrome", R.string.icon_name_monochrome, R.mipmap.ic_launcher),
            LauncherIcon(".IconGhost", R.string.icon_name_ghost, R.mipmap.ic_launcher),
            LauncherIcon(".IconDynamic", R.string.icon_name_dynamic, R.mipmap.ic_launcher),
            LauncherIcon(".IconMaterialSky", R.string.icon_name_material_sky, R.mipmap.ic_launcher),
            LauncherIcon(".IconMaterialMint", R.string.icon_name_material_mint, R.mipmap.ic_launcher),
            LauncherIcon(".IconExpressiveScallop", R.string.icon_name_expressive_scallop, R.mipmap.ic_launcher),
            LauncherIcon(".IconExpressiveSegmented", R.string.icon_name_expressive_segmented, R.mipmap.ic_launcher),
            LauncherIcon(".IconExpressivePlay", R.string.icon_name_expressive_play, R.mipmap.ic_launcher),
            LauncherIcon(".IconExpressiveSky", R.string.icon_name_expressive_sky, R.mipmap.ic_launcher),
            LauncherIcon(".IconExpressiveMint", R.string.icon_name_expressive_mint, R.mipmap.ic_launcher),
            LauncherIcon(".IconExpressiveCookie", R.string.icon_name_expressive_cookie, R.mipmap.ic_launcher),
            LauncherIcon(".IconExpressiveOval", R.string.icon_name_expressive_oval, R.mipmap.ic_launcher),
            LauncherIcon(".IconExpressivePill", R.string.icon_name_expressive_pill, R.mipmap.ic_launcher),
            LauncherIcon(".IconArtClapper", R.string.icon_name_clapper, R.mipmap.ic_launcher),
            LauncherIcon(".IconArtClapperDark", R.string.icon_name_clapper_dark, R.mipmap.ic_launcher),
            LauncherIcon(".IconArtNeon", R.string.icon_name_neon, R.mipmap.ic_launcher),
            LauncherIcon(".IconArtAurora", R.string.icon_name_aurora, R.mipmap.ic_launcher),
            LauncherIcon(".IconArtMallow", R.string.icon_name_mallow, R.mipmap.ic_launcher),
            LauncherIcon(".IconArtWafer", R.string.icon_name_wafer, R.mipmap.ic_launcher),
            LauncherIcon(".IconArtBaklava", R.string.icon_name_baklava, R.mipmap.ic_launcher),
            LauncherIcon(".IconArtGummy", R.string.icon_name_gummy, R.mipmap.ic_launcher),
            LauncherIcon(".IconArtDonut", R.string.icon_name_donut, R.mipmap.ic_launcher),
            LauncherIcon(".IconArtCandyCane", R.string.icon_name_cane, R.mipmap.ic_launcher),
            LauncherIcon(".IconArtTelly", R.string.icon_name_telly, R.mipmap.ic_launcher),
            LauncherIcon(".IconArtMixtape", R.string.icon_name_mixtape, R.mipmap.ic_launcher),
            LauncherIcon(".IconArtBauhaus", R.string.icon_name_bauhaus, R.mipmap.ic_launcher),
            LauncherIcon(".IconArtTide", R.string.icon_name_tide, R.mipmap.ic_launcher),
        )

    val ALL_SUFFIXES: List<String> = ALL.map { it.suffix }

    fun icon(suffix: String): LauncherIcon = ALL.firstOrNull { it.suffix == suffix } ?: ALL.first { it.suffix == DEFAULT_SUFFIX }
}
