package com.metrolist.shared.ui.settings

import androidx.compose.runtime.Composable
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.appearance_style
import com.metrolist.shared.generated.resources.queue
import com.metrolist.shared.generated.resources.settings_home_library
import com.metrolist.shared.generated.resources.settings_home_library_description
import com.metrolist.shared.generated.resources.settings_mix_description
import com.metrolist.shared.generated.resources.settings_more_options
import com.metrolist.shared.generated.resources.settings_navigation_gestures
import com.metrolist.shared.generated.resources.settings_navigation_gestures_description
import com.metrolist.shared.generated.resources.settings_queue_description
import com.metrolist.shared.generated.resources.settings_section_player_content
import com.metrolist.shared.ui.components.mixingTitle
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun organizeSettingsRegistry(registry: SettingsUiRegistry): SettingsUiRegistry {
    val moreSettings = stringResource(Res.string.settings_more_options)
    return registry
        .withSubpage(
            SettingsPageId.APPEARANCE,
            SettingsPageId.APPEARANCE_NAVIGATION,
            stringResource(Res.string.settings_navigation_gestures),
            stringResource(Res.string.settings_navigation_gestures_description),
            moreSettings,
            groupIds = setOf("tabs", "gestures", "misc"),
        ).withSubpage(
            SettingsPageId.PLAYER,
            SettingsPageId.PLAYER_QUEUE,
            stringResource(Res.string.queue),
            stringResource(Res.string.settings_queue_description),
            moreSettings,
            groupIds = setOf("queue"),
        ).withSubpage(
            SettingsPageId.PLAYER,
            SettingsPageId.PLAYER_MIX,
            mixingTitle(),
            stringResource(Res.string.settings_mix_description),
            moreSettings,
            groupIds = setOf("mix"),
        ).withSubpage(
            SettingsPageId.CONTENT,
            SettingsPageId.CONTENT_HOME,
            stringResource(Res.string.settings_home_library),
            stringResource(Res.string.settings_home_library_description),
            moreSettings,
            groupIds = setOf("homeSections", "autoPlaylists"),
        ).withPageLinks(
            SettingsPageId.PLAYER,
            stringResource(Res.string.settings_section_player_content),
            SettingsPageId.NATUNE_LYRICS,
        ).withPageLinks(
            SettingsPageId.NATUNE_LYRICS,
            moreSettings,
            SettingsPageId.LYRICS,
        ).withPageLinks(
            SettingsPageId.APPEARANCE,
            stringResource(Res.string.appearance_style),
            SettingsPageId.NATUNE_PLAYER_DESIGN,
            SettingsPageId.NATUNE_NAVIGATION_BAR,
            SettingsPageId.NATUNE_HOME_DESIGN,
            SettingsPageId.NATUNE_LYRICS,
            SettingsPageId.NATUNE_LIQUID_GLASS,
        ).withPageLinks(
            SettingsPageId.PRIVACY,
            moreSettings,
            SettingsPageId.SUPPORTED_LINKS,
            first = false,
        )
}

/**
 * Links related settings pages and supplies a parent for pages outside the root groups.
 */
internal fun SettingsUiRegistry.withPageLinks(
    parentId: SettingsPageId,
    title: String,
    vararg targets: SettingsPageId,
    first: Boolean = true,
): SettingsUiRegistry {
    val links =
        targets.mapNotNull { get(it) }.map { page ->
            SettingsItemRegistration(
                id = "link:${page.id}",
                title = page.title,
                description = page.subtitle,
                control = SettingsControl.NAVIGATION,
                destination = page.id,
            )
        }
    if (links.isEmpty()) return this
    val group = listOf(SettingsGroupRegistration(id = "pageLinks", title = title, items = links))
    return copy(
        pages =
            pages.map { page ->
                if (page.id == parentId) page.copy(groups = if (first) group + page.groups else page.groups + group) else page
            },
    )
}

internal fun SettingsUiRegistry.withSubpage(
    parentId: SettingsPageId,
    id: SettingsPageId,
    title: String,
    subtitle: String,
    navigationGroupTitle: String,
    groupIds: Set<String> = emptySet(),
    itemIds: Set<String> = emptySet(),
): SettingsUiRegistry {
    val parent = get(parentId) ?: return this
    val moved = mutableListOf<SettingsGroupRegistration>()
    val remaining = mutableListOf<SettingsGroupRegistration>()
    parent.groups.forEach { group ->
        val (selected, retained) = group.items.partition { group.id in groupIds || it.id in itemIds }
        if (selected.isNotEmpty()) moved += group.copy(items = selected)
        if (retained.isNotEmpty()) remaining += group.copy(items = retained)
    }
    if (moved.isEmpty()) return this
    require(get(id) == null) { "Settings page already registered: $id" }
    val navigation =
        SettingsItemRegistration(
            id = "subpage:$id",
            title = title,
            description = subtitle,
            control = SettingsControl.NAVIGATION,
            destination = id,
        )
    val navigationGroup = remaining.firstOrNull { it.id == "subpages" }
    remaining.removeAll { it.id == "subpages" }
    remaining +=
        SettingsGroupRegistration(
            id = "subpages",
            title = navigationGroupTitle,
            items = navigationGroup?.items.orEmpty() + navigation,
        )
    val subpage = SettingsPageRegistration(id, title, subtitle, parent.icon, parent.tone, moved)
    return copy(pages = pages.map { if (it.id == parentId) it.copy(groups = remaining) else it } + subpage)
}
