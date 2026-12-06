/*
 * ArchiveTune (2026)
 * © vossgraves — github.com/vossgraves
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * Opening animation vector-drawable path loader — ported from YumaPlayer (github.com/MuwMx/YumaPlayer),
 * ui/component/splash/SplashVectorLoader.kt (GPL-3.0).
 */

package com.metrolist.android.ui.splash

import android.content.Context
import android.graphics.Path
import androidx.core.graphics.PathParser
import org.xmlpull.v1.XmlPullParser

object SplashVectorLoader {
    fun loadPath(
        context: Context,
        resId: Int,
    ): Path? =
        runCatching {
            context.resources.getXml(resId).use { parser ->
                val outline = Path()
                while (parser.next() != XmlPullParser.END_DOCUMENT) {
                    if (parser.eventType != XmlPullParser.START_TAG || parser.name != "path") continue
                    val pathData = parser.getAttributeValue(ANDROID_NAMESPACE, "pathData") ?: continue
                    val path = runCatching { PathParser.createPathFromPathData(pathData) }.getOrNull()
                    if (path != null) {
                        outline.addPath(path)
                    }
                }
                outline.takeUnless { it.isEmpty }
            }
        }.getOrNull()

    private const val ANDROID_NAMESPACE = "http://schemas.android.com/apk/res/android"
}
