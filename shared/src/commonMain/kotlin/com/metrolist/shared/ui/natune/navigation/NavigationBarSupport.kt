/*
 * Natune (2026)
 * The recorded page behind Natune's frosted bar, and its tab icons.
 * ArchiveTune (2026) | © Rukamori — github.com/rukamori | Portions © vossgraves — github.com/vossgraves
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.natune.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.natune_nav_home_filled
import com.metrolist.shared.generated.resources.natune_nav_home_outlined
import com.metrolist.shared.generated.resources.natune_nav_library_filled
import com.metrolist.shared.generated.resources.natune_nav_library_outlined
import com.metrolist.shared.generated.resources.natune_nav_search
import com.metrolist.shared.ui.navigation.AdaptiveNavigationItem
import com.metrolist.shared.ui.utils.supportsNativeBlur
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/**
 * The page recorded each frame into [layer]. The frosted bar draws that layer, offset by the page's position, behind a
 * blur so the pixels underneath show through.
 */
class NavigationBarBackdrop(
    val layer: GraphicsLayer,
) {
    var contentOffsetInRoot: Offset = Offset.Zero
}

/** Null when nothing frosted is on screen or the device cannot blur. */
val LocalNavigationBarBackdrop = compositionLocalOf<NavigationBarBackdrop?> { null }

/** Recording the page costs an extra draw per frame, so it only happens while [active]. */
@Composable
fun rememberNavigationBarBackdrop(active: Boolean): NavigationBarBackdrop? {
    if (!active || !supportsNativeBlur()) return null
    val layer = rememberGraphicsLayer()
    return remember(layer) { NavigationBarBackdrop(layer) }
}

fun Modifier.recordNavigationBarBackdrop(backdrop: NavigationBarBackdrop?): Modifier =
    if (backdrop == null) {
        this
    } else {
        onGloballyPositioned { backdrop.contentOffsetInRoot = it.positionInRoot() }
            .drawWithContent {
                backdrop.layer.record { this@drawWithContent.drawContent() }
                drawLayer(backdrop.layer)
            }
    }

/** Natune's tabs and the icons it draws for them. */
enum class NatuneTab(
    internal val icon: DrawableResource,
    internal val selectedIcon: DrawableResource,
) {
    HOME(Res.drawable.natune_nav_home_outlined, Res.drawable.natune_nav_home_filled),
    SEARCH(Res.drawable.natune_nav_search, Res.drawable.natune_nav_search),
    LIBRARY(Res.drawable.natune_nav_library_outlined, Res.drawable.natune_nav_library_filled),
}

/** Tabs Natune does not have keep their Metrolist icon. */
@Composable
internal fun AdaptiveNavigationItem<*>.natunePainter(selected: Boolean): Painter {
    val drawable = if (selected) natuneTab?.selectedIcon else natuneTab?.icon
    return if (drawable != null) {
        painterResource(drawable)
    } else {
        rememberVectorPainter(if (selected) selectedIcon else icon)
    }
}

/** The scale Compose animations run at here, which already follows the app's animation setting. */
@Composable
internal fun rememberAnimationScale(): Float = rememberCoroutineScope().coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
