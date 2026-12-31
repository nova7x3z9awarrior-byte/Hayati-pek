package io.github.aedev.flow.data.contentfilter

import io.github.aedev.flow.data.model.Video

/** Exact Flow-Tube/Flow extension extracted verbatim from MembersOnlyFilter.kt. */
val Video.isMembersOnly: Boolean get() = membersOnlyText != null
