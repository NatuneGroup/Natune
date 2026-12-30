/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 * Portions © vossgraves — github.com/vossgraves
 *
 * Shared port of Natune's onboarding pages. The page dots come from YumaPlayer's onboarding.
 */

package com.metrolist.shared.ui.natune.onboarding

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.allow
import com.metrolist.shared.generated.resources.back
import com.metrolist.shared.generated.resources.login
import com.metrolist.shared.generated.resources.natune_onboarding_account
import com.metrolist.shared.generated.resources.natune_onboarding_app_icon_small
import com.metrolist.shared.generated.resources.natune_onboarding_arrow_forward
import com.metrolist.shared.generated.resources.natune_onboarding_bolt
import com.metrolist.shared.generated.resources.natune_onboarding_discord
import com.metrolist.shared.generated.resources.natune_onboarding_github
import com.metrolist.shared.generated.resources.natune_onboarding_history
import com.metrolist.shared.generated.resources.natune_onboarding_library_music
import com.metrolist.shared.generated.resources.natune_onboarding_login
import com.metrolist.shared.generated.resources.natune_onboarding_security
import com.metrolist.shared.generated.resources.natune_onboarding_star
import com.metrolist.shared.generated.resources.natune_onboarding_telegram
import com.metrolist.shared.generated.resources.next
import com.metrolist.shared.generated.resources.onboarding_community_discord_title
import com.metrolist.shared.generated.resources.onboarding_community_github_desc
import com.metrolist.shared.generated.resources.onboarding_community_subtitle
import com.metrolist.shared.generated.resources.onboarding_community_telegram_desc
import com.metrolist.shared.generated.resources.onboarding_community_telegram_title
import com.metrolist.shared.generated.resources.onboarding_community_title
import com.metrolist.shared.generated.resources.onboarding_finish
import com.metrolist.shared.generated.resources.onboarding_lets_go
import com.metrolist.shared.generated.resources.onboarding_login_benefits_title
import com.metrolist.shared.generated.resources.onboarding_login_history_desc
import com.metrolist.shared.generated.resources.onboarding_login_history_title
import com.metrolist.shared.generated.resources.onboarding_login_library_desc
import com.metrolist.shared.generated.resources.onboarding_login_library_title
import com.metrolist.shared.generated.resources.onboarding_login_optional
import com.metrolist.shared.generated.resources.onboarding_login_playback_desc
import com.metrolist.shared.generated.resources.onboarding_login_playback_title
import com.metrolist.shared.generated.resources.onboarding_login_skip
import com.metrolist.shared.generated.resources.onboarding_login_subtitle
import com.metrolist.shared.generated.resources.onboarding_login_title
import com.metrolist.shared.generated.resources.onboarding_permission_allowed_by_install
import com.metrolist.shared.generated.resources.onboarding_permission_unavailable
import com.metrolist.shared.generated.resources.onboarding_permissions_subtitle
import com.metrolist.shared.generated.resources.onboarding_permissions_title
import com.metrolist.shared.generated.resources.onboarding_restore_backup
import com.metrolist.shared.generated.resources.onboarding_step_of
import com.metrolist.shared.generated.resources.onboarding_version_label
import com.metrolist.shared.generated.resources.onboarding_welcome_subtitle
import com.metrolist.shared.generated.resources.onboarding_welcome_title
import com.metrolist.shared.generated.resources.permission_status_allowed
import com.metrolist.shared.generated.resources.support_development_star
import com.metrolist.shared.ui.components.ContainedLoadingIndicator
import com.metrolist.shared.ui.natune.glass.glassAwareCardBorder
import com.metrolist.shared.ui.natune.glass.glassAwareCardColor
import com.metrolist.shared.ui.utils.toPolygonShape
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val ContentMaxWidth = 680.dp
private val PagePadding = PaddingValues(horizontal = 24.dp, vertical = 28.dp)
private val ActionButtonPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)
private val RowPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)

private const val REPOSITORY_URL = "https://github.com/NatuneGroup/Natune"
private const val DISCORD_URL = "https://discord.gg/XF2fpb9rTq"
private const val TELEGRAM_URL = "https://t.me/ArchiveTuneGC"

/** Where a page sits in the flow. Only the page on screen has [canAct], so a tap during a page change does nothing. */
@Immutable
class NatuneOnboardingProgress(
    val page: Int,
    val pageCount: Int,
    val canAct: Boolean,
    val working: Boolean,
    val onBack: () -> Unit,
    val onNext: () -> Unit,
)

enum class NatuneOnboardingPermissionStatus(
    internal val label: StringResource,
) {
    ALLOWED(Res.string.permission_status_allowed),
    NEEDS_ACTION(Res.string.allow),
    ALLOWED_BY_INSTALL(Res.string.onboarding_permission_allowed_by_install),
    UNAVAILABLE(Res.string.onboarding_permission_unavailable),
}

/** [onAllow] is null when there is nothing left to ask for. */
@Immutable
class NatuneOnboardingPermission(
    val id: String,
    val title: StringResource,
    val description: StringResource,
    val icon: DrawableResource,
    val status: NatuneOnboardingPermissionStatus,
    val onAllow: (() -> Unit)?,
)

private class LoginBenefit(
    val title: StringResource,
    val description: StringResource,
    val icon: DrawableResource,
)

private val loginBenefits =
    listOf(
        LoginBenefit(
            Res.string.onboarding_login_library_title,
            Res.string.onboarding_login_library_desc,
            Res.drawable.natune_onboarding_library_music,
        ),
        LoginBenefit(
            Res.string.onboarding_login_history_title,
            Res.string.onboarding_login_history_desc,
            Res.drawable.natune_onboarding_history,
        ),
        LoginBenefit(
            Res.string.onboarding_login_playback_title,
            Res.string.onboarding_login_playback_desc,
            Res.drawable.natune_onboarding_bolt,
        ),
    )

private class CommunityLink(
    val title: StringResource,
    val description: StringResource,
    val icon: DrawableResource,
    val url: String,
)

private val communityLinks =
    listOf(
        CommunityLink(
            Res.string.support_development_star,
            Res.string.onboarding_community_github_desc,
            Res.drawable.natune_onboarding_github,
            REPOSITORY_URL,
        ),
        CommunityLink(
            Res.string.onboarding_community_discord_title,
            Res.string.onboarding_community_telegram_desc,
            Res.drawable.natune_onboarding_discord,
            DISCORD_URL,
        ),
        CommunityLink(
            Res.string.onboarding_community_telegram_title,
            Res.string.onboarding_community_telegram_desc,
            Res.drawable.natune_onboarding_telegram,
            TELEGRAM_URL,
        ),
    )

@Composable
fun NatuneWelcomePage(
    versionName: String,
    showPrivacyPolicy: Boolean,
    progress: NatuneOnboardingProgress,
    modifier: Modifier = Modifier,
) {
    OnboardingPageList(stringResource(Res.string.onboarding_welcome_title), progress, modifier, itemSpacing = 28.dp) {
        item(key = "welcome") {
            BoxWithConstraints(Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth()) {
                if (maxWidth >= 620.dp) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(28.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1.05f), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                            WelcomeTitle()
                            VersionPill(versionName)
                        }
                        SunnyIdentityPanel(Modifier.weight(0.95f))
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(30.dp),
                    ) {
                        WelcomeTitle()
                        VersionPill(versionName)
                        Spacer(Modifier.heightIn(min = 24.dp))
                        SunnyIdentityPanel()
                    }
                }
            }
        }
        if (showPrivacyPolicy) {
            item(key = "privacy") { OnboardingPrivacyPolicy(Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth()) }
        }
        item(key = "actions") { OnboardingInlineActions(progress) }
    }
}

@Composable
fun NatunePermissionsPage(
    permissions: List<NatuneOnboardingPermission>,
    progress: NatuneOnboardingProgress,
    modifier: Modifier = Modifier,
) {
    OnboardingPageList(stringResource(Res.string.onboarding_permissions_title), progress, modifier) {
        item(key = "header") {
            OnboardingPageHeader(
                icon = painterResource(Res.drawable.natune_onboarding_security),
                title = stringResource(Res.string.onboarding_permissions_title),
                subtitle = stringResource(Res.string.onboarding_permissions_subtitle),
            )
        }
        itemsIndexed(permissions, key = { _, permission -> permission.id }) { index, permission ->
            PermissionRow(permission, index, permissions.size)
        }
        item(key = "actions") { OnboardingInlineActions(progress) }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NatuneLoginPage(
    progress: NatuneOnboardingProgress,
    onLogin: () -> Unit,
    onRestoreBackup: () -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null,
) {
    OnboardingPageList(stringResource(Res.string.onboarding_login_title), progress, modifier) {
        item(key = "header") {
            OnboardingPageHeader(
                icon = painterResource(Res.drawable.natune_onboarding_login),
                title = stringResource(Res.string.onboarding_login_title),
                subtitle = stringResource(Res.string.onboarding_login_subtitle),
            )
        }
        item(key = "optional") {
            OnboardingCard {
                Row(
                    modifier = Modifier.padding(20.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SunnyIcon(
                        icon = painterResource(Res.drawable.natune_onboarding_account),
                        size = 72.dp,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    )
                    Text(
                        text = stringResource(Res.string.onboarding_login_optional),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        item(key = "benefits-title") {
            Text(
                text = stringResource(Res.string.onboarding_login_benefits_title),
                modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        itemsIndexed(loginBenefits) { index, benefit ->
            OnboardingRow(
                title = stringResource(benefit.title),
                description = stringResource(benefit.description),
                index = index,
                count = loginBenefits.size,
                onClick = onLogin,
                leadingContent = {
                    RowIcon(
                        icon = benefit.icon,
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                    )
                },
                trailingContent = { RowArrow() },
            )
        }
        if (error != null) item(key = "error") { OnboardingError(error) }
        item(key = "actions") { LoginActions(progress, onLogin, onRestoreBackup) }
    }
}

@Composable
fun NatuneCommunityPage(
    progress: NatuneOnboardingProgress,
    onOpenLink: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OnboardingPageList(stringResource(Res.string.onboarding_community_title), progress, modifier) {
        item(key = "header") {
            OnboardingPageHeader(
                icon = painterResource(Res.drawable.natune_onboarding_star),
                title = stringResource(Res.string.onboarding_community_title),
                subtitle = stringResource(Res.string.onboarding_community_subtitle),
            )
        }
        item(key = "spotlight") { CommunitySpotlight() }
        itemsIndexed(communityLinks) { index, link ->
            OnboardingRow(
                title = stringResource(link.title),
                description = stringResource(link.description),
                index = index,
                count = communityLinks.size,
                onClick = { onOpenLink(link.url) },
                leadingContent = {
                    RowIcon(
                        icon = link.icon,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    )
                },
                trailingContent = { RowArrow() },
            )
        }
        item(key = "actions") { OnboardingInlineActions(progress) }
    }
}

/** A step Natune does not have, such as the library migration, drawn like its other pages. */
@Composable
fun NatuneOnboardingStepPage(
    icon: ImageVector,
    title: String,
    subtitle: String,
    progress: NatuneOnboardingProgress,
    primaryLabel: String,
    onPrimary: () -> Unit,
    modifier: Modifier = Modifier,
    secondaryLabel: String? = null,
    onSecondary: () -> Unit = {},
    error: String? = null,
    content: @Composable () -> Unit = {},
) {
    OnboardingPageList(title, progress, modifier) {
        item(key = "header") { OnboardingPageHeader(rememberVectorPainter(icon), title, subtitle) }
        item(key = "content") {
            Column(
                modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                content()
            }
        }
        if (error != null) item(key = "error") { OnboardingError(error) }
        item(key = "actions") {
            OnboardingActionColumn {
                OnboardingPageDots(
                    currentPage = progress.page,
                    pageCount = progress.pageCount,
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 8.dp),
                )
                OnboardingButton(primaryLabel, onPrimary, Modifier.fillMaxWidth(), !progress.working)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (progress.page > 0) {
                        OnboardingBackButton(progress.onBack, Modifier.weight(1f), !progress.working)
                    }
                    if (secondaryLabel != null) {
                        TextButton(onClick = onSecondary, modifier = Modifier.weight(1f), enabled = !progress.working) {
                            ActionLabel(secondaryLabel)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OnboardingPageList(
    title: String,
    progress: NatuneOnboardingProgress,
    modifier: Modifier,
    itemSpacing: Dp = ListItemDefaults.SegmentedGap,
    content: LazyListScope.() -> Unit,
) {
    val position = stringResource(Res.string.onboarding_step_of, progress.page + 1, progress.pageCount)
    LazyColumn(
        modifier =
            modifier.fillMaxSize().semantics {
                paneTitle = title
                stateDescription = position
            },
        contentPadding = PagePadding,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(itemSpacing),
        content = content,
    )
}

@Composable
private fun OnboardingError(message: String) {
    Text(
        text = message,
        modifier =
            Modifier
                .widthIn(max = ContentMaxWidth)
                .fillMaxWidth()
                .padding(top = 12.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
    )
}

@Composable
private fun WelcomeTitle() {
    LargePageTitle(
        title = stringResource(Res.string.onboarding_welcome_title),
        subtitle = stringResource(Res.string.onboarding_welcome_subtitle),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VersionPill(versionName: String) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ) {
            Text(
                text = stringResource(Res.string.onboarding_version_label, versionName),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SunnyIdentityPanel(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxWidth().heightIn(min = 260.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.80f).aspectRatio(1f),
            shape = MaterialShapes.Sunny.toPolygonShape(),
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            tonalElevation = 2.dp,
            shadowElevation = 1.dp,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(Res.drawable.natune_onboarding_app_icon_small),
                    contentDescription = null,
                    modifier = Modifier.size(150.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SunnyIcon(
    icon: Painter,
    size: Dp,
    contentColor: Color,
) {
    Surface(
        modifier = Modifier.size(size),
        shape = MaterialShapes.Sunny.toPolygonShape(),
        color = MaterialTheme.colorScheme.primary,
        contentColor = contentColor,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(34.dp))
        }
    }
}

@Composable
private fun OnboardingPageHeader(
    icon: Painter,
    title: String,
    subtitle: String,
) {
    Column(
        modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth().padding(bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        SunnyIcon(icon, size = 88.dp, contentColor = MaterialTheme.colorScheme.surfaceContainerHighest)
        LargePageTitle(title, subtitle)
    }
}

@Composable
private fun LargePageTitle(
    title: String,
    subtitle: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = title,
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.SemiBold,
            fontStyle = FontStyle.Italic,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun OnboardingCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier =
            Modifier
                .widthIn(max = ContentMaxWidth)
                .fillMaxWidth()
                .then(modifier)
                .glassAwareCardBorder(MaterialTheme.shapes.extraLarge),
        shape = MaterialTheme.shapes.extraLarge,
        color = glassAwareCardColor(),
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 1.dp,
        content = content,
    )
}

@Composable
private fun CommunitySpotlight() {
    OnboardingCard(Modifier.padding(bottom = 14.dp)) {
        Row(
            modifier = Modifier.padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            communityLinks.forEach { link ->
                Surface(
                    modifier = Modifier.weight(1f).aspectRatio(1f),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(painterResource(link.icon), contentDescription = null, modifier = Modifier.size(30.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OnboardingRow(
    title: String,
    description: String,
    index: Int,
    count: Int,
    onClick: () -> Unit,
    leadingContent: @Composable () -> Unit,
    trailingContent: @Composable () -> Unit,
) {
    SegmentedListItem(
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth().heightIn(min = 88.dp),
        colors = ListItemDefaults.segmentedColors(containerColor = glassAwareCardColor()),
        contentPadding = RowPadding,
        leadingContent = leadingContent,
        supportingContent = { Text(description, style = MaterialTheme.typography.bodyMedium) },
        trailingContent = trailingContent,
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun RowIcon(
    icon: DrawableResource,
    containerColor: Color,
    contentColor: Color,
) {
    Surface(
        modifier = Modifier.size(56.dp),
        shape = MaterialTheme.shapes.large,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
private fun RowArrow() {
    Icon(
        painter = painterResource(Res.drawable.natune_onboarding_arrow_forward),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun PermissionRow(
    permission: NatuneOnboardingPermission,
    index: Int,
    count: Int,
) {
    val colors = MaterialTheme.colorScheme
    val (containerColor, contentColor) =
        when (permission.status) {
            NatuneOnboardingPermissionStatus.ALLOWED -> colors.primary to colors.onPrimary
            NatuneOnboardingPermissionStatus.NEEDS_ACTION -> colors.tertiary to colors.onTertiary
            NatuneOnboardingPermissionStatus.ALLOWED_BY_INSTALL -> colors.secondary to colors.onSecondary
            NatuneOnboardingPermissionStatus.UNAVAILABLE -> colors.surfaceVariant to colors.onSurfaceVariant
        }
    OnboardingRow(
        title = stringResource(permission.title),
        description = stringResource(permission.description),
        index = index,
        count = count,
        onClick = { permission.onAllow?.invoke() },
        leadingContent = { RowIcon(permission.icon, containerColor, contentColor) },
        trailingContent = { PermissionStatusAction(permission) },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PermissionStatusAction(permission: NatuneOnboardingPermission) {
    val onAllow = permission.onAllow
    if (onAllow != null) {
        FilledTonalButton(
            onClick = onAllow,
            shapes = ButtonDefaults.shapes(),
            contentPadding = ButtonDefaults.SmallContentPadding,
        ) {
            Text(stringResource(Res.string.allow))
        }
    } else {
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ) {
            Text(
                text = stringResource(permission.status.label),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Composable
private fun LoginActions(
    progress: NatuneOnboardingProgress,
    onLogin: () -> Unit,
    onRestoreBackup: () -> Unit,
) {
    OnboardingActionColumn {
        Button(
            onClick = onLogin,
            modifier = Modifier.fillMaxWidth(),
            enabled = !progress.working,
            contentPadding = ActionButtonPadding,
        ) {
            Icon(
                painter = painterResource(Res.drawable.natune_onboarding_login),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.size(8.dp))
            ActionLabel(stringResource(Res.string.login))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OnboardingBackButton(progress.onBack, Modifier.weight(1f), !progress.working)
            TextButton(onClick = progress.onNext, modifier = Modifier.weight(1f), enabled = !progress.working) {
                ActionLabel(stringResource(Res.string.onboarding_login_skip))
            }
        }
        TextButton(onClick = onRestoreBackup, modifier = Modifier.fillMaxWidth(), enabled = !progress.working) {
            ActionLabel(stringResource(Res.string.onboarding_restore_backup))
        }
        if (progress.working) ContainedLoadingIndicator(Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable
private fun OnboardingInlineActions(progress: NatuneOnboardingProgress) {
    val nextLabel =
        stringResource(
            when (progress.page) {
                0 -> Res.string.onboarding_lets_go
                progress.pageCount - 1 -> Res.string.onboarding_finish
                else -> Res.string.next
            },
        )
    OnboardingActionColumn {
        OnboardingPageDots(
            currentPage = progress.page,
            pageCount = progress.pageCount,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 8.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (progress.page > 0) OnboardingBackButton(progress.onBack, Modifier.weight(1f))
            OnboardingButton(nextLabel, progress.onNext, Modifier.weight(1f))
        }
    }
}

@Composable
private fun OnboardingActionColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier =
            Modifier
                .widthIn(max = ContentMaxWidth)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(top = 28.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

/** One pill per page, with the current one stretched wide. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OnboardingPageDots(
    currentPage: Int,
    pageCount: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(pageCount) { index ->
            val selected = index == currentPage
            val width by animateDpAsState(
                targetValue = if (selected) 26.dp else 10.dp,
                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                label = "onboardingDotWidth",
            )
            Box(
                Modifier
                    .height(10.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(
                        if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
                        },
                    ),
            )
        }
    }
}

@Composable
private fun OnboardingButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(onClick = onClick, modifier = modifier, enabled = enabled, contentPadding = ActionButtonPadding) {
        ActionLabel(text)
    }
}

@Composable
private fun OnboardingBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    OutlinedButton(onClick = onClick, modifier = modifier, enabled = enabled, contentPadding = ActionButtonPadding) {
        ActionLabel(stringResource(Res.string.back))
    }
}

@Composable
private fun ActionLabel(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
}
