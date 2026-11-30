/*
 * ArchiveTune (2026)
 * © vossgraves — github.com/vossgraves
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */
package com.metrolist.shared.ui.natune.home

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.home_switch_source
import com.metrolist.shared.generated.resources.import_provider_spotify
import com.metrolist.shared.generated.resources.natune_spotify
import com.metrolist.shared.generated.resources.spotify_sign_in
import com.metrolist.shared.generated.resources.youtube_music
import com.metrolist.shared.settings.HomeSource
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.spotifyimport.spotifyHomeCatalog
import com.metrolist.shared.ui.icons.MetrolistIcons
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

typealias SpotifyHomeLoginContent = @Composable (
    busy: Boolean,
    failed: Boolean,
    clearError: () -> Unit,
    dismiss: () -> Unit,
    submit: (String) -> Unit,
) -> Unit

internal var Settings.spotifyHomeEnabled: Boolean
    get() {
        val selected =
            activeHomeSources.split(',').mapNotNull { token ->
                HomeSource.entries.find { it.name.equals(token.trim(), ignoreCase = true) }
            }
        return selected.isEmpty() || HomeSource.SPOTIFY in selected
    }
    set(enabled) {
        activeHomeSources = if (enabled) HomeSource.entries.joinToString(",") { it.name } else HomeSource.YOUTUBE.name
    }

val showingSpotifyHome: Boolean
    get() =
        spotifyHomeCatalog != null &&
            Settings.shared.run {
                homeSource == HomeSource.SPOTIFY.name && spotifyHomeEnabled && spotifySession.isNotBlank()
            }

private fun selectSpotify() {
    with(Settings.shared) {
        if (!spotifyHomeEnabled) spotifyHomeEnabled = true
        homeSource = HomeSource.SPOTIFY.name
    }
}

@Composable
fun HomeSourceToggleButton(login: SpotifyHomeLoginContent) {
    if (spotifyHomeCatalog == null) return
    var signingIn by remember { mutableStateOf(false) }
    val spotify = showingSpotifyHome
    val needsLogin = Settings.shared.spotifySession.isBlank()
    val label =
        if (needsLogin) {
            stringResource(Res.string.spotify_sign_in)
        } else {
            stringResource(
                Res.string.home_switch_source,
                stringResource(if (spotify) Res.string.youtube_music else Res.string.import_provider_spotify),
            )
        }
    IconButton(onClick = {
        when {
            spotify -> Settings.shared.homeSource = HomeSource.YOUTUBE.name
            needsLogin -> signingIn = true
            else -> selectSpotify()
        }
    }) {
        if (spotify) {
            Icon(MetrolistIcons.Outlined.MusicNote, label, Modifier.size(20.dp))
        } else {
            Icon(painterResource(Res.drawable.natune_spotify), label, Modifier.size(20.dp))
        }
    }
    if (signingIn) SpotifyHomeLogin(login) { signingIn = false }
}

@Composable
internal fun SpotifyHomeLogin(
    login: SpotifyHomeLoginContent,
    dismiss: () -> Unit,
) {
    val catalog = spotifyHomeCatalog ?: return
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    login(busy, failed, { failed = false }, dismiss) { cookie ->
        if (!busy) {
            busy = true
            failed = false
            scope.launch {
                try {
                    Settings.shared.spotifySession = catalog.signIn(cookie)
                    selectSpotify()
                    dismiss()
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    failed = true
                } finally {
                    busy = false
                }
            }
        }
    }
}
