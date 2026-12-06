package com.metrolist.shared.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.account
import com.metrolist.shared.generated.resources.cancel
import com.metrolist.shared.generated.resources.monochrome_relay_servers
import com.metrolist.shared.generated.resources.monochrome_relay_servers_description
import com.metrolist.shared.generated.resources.playback_sources
import com.metrolist.shared.generated.resources.remove
import com.metrolist.shared.generated.resources.save
import com.metrolist.shared.generated.resources.source_amazon_music
import com.metrolist.shared.generated.resources.source_amazon_operator_token
import com.metrolist.shared.generated.resources.source_credential_configured
import com.metrolist.shared.generated.resources.source_credential_empty
import com.metrolist.shared.generated.resources.source_custom_instances
import com.metrolist.shared.generated.resources.source_custom_instances_description
import com.metrolist.shared.generated.resources.source_deezer
import com.metrolist.shared.generated.resources.source_monochrome
import com.metrolist.shared.generated.resources.source_qobuz
import com.metrolist.shared.generated.resources.source_qobuz_add_account
import com.metrolist.shared.generated.resources.source_qobuz_app_id
import com.metrolist.shared.generated.resources.source_qobuz_app_secret
import com.metrolist.shared.generated.resources.source_qobuz_auth_token
import com.metrolist.shared.generated.resources.source_qobuz_manual_account
import com.metrolist.shared.generated.resources.source_qobuz_remove_account
import com.metrolist.shared.generated.resources.source_qq_key
import com.metrolist.shared.generated.resources.source_qq_login_qq
import com.metrolist.shared.generated.resources.source_qq_login_type
import com.metrolist.shared.generated.resources.source_qq_login_wechat
import com.metrolist.shared.generated.resources.source_qq_music
import com.metrolist.shared.generated.resources.source_qq_uin
import com.metrolist.shared.generated.resources.source_tidal
import com.metrolist.shared.generated.resources.source_tidal_access_token
import com.metrolist.shared.generated.resources.source_tidal_country_code
import com.metrolist.shared.generated.resources.source_tidal_country_code_description
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.source.providers.QobuzPersonalAccount
import com.metrolist.shared.source.providers.decodeQobuzAccounts
import com.metrolist.shared.source.providers.saveQobuzAccounts
import com.metrolist.shared.ui.components.AlertDialog
import com.metrolist.shared.ui.icons.MetrolistIcons
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SettingsUiRegistryBuilder.registerSourceIntegrations() {
    val settings = Settings.shared
    val icon = MetrolistIcons.Outlined.MusicNote
    val accountsTitle = stringResource(Res.string.account)
    val serversTitle = stringResource(Res.string.source_custom_instances)
    val qobuzAccounts = remember(settings.qobuzTokens) { decodeQobuzAccounts(settings.qobuzTokens) }
    var addingQobuzAccount by remember { mutableStateOf(false) }

    page(SettingsPageId.INTEGRATION_TIDAL, stringResource(Res.string.source_tidal), null, icon, SettingsTone.BLUE) {
        group("tidalAccount", accountsTitle) {
            sourceCredential(
                "tidalToken",
                Res.string.source_tidal_access_token,
                settings.tidalAccessToken,
            ) { settings.tidalAccessToken = it }
            text(
                id = "tidalCountry",
                title = stringResource(Res.string.source_tidal_country_code),
                description = stringResource(Res.string.source_tidal_country_code_description),
                value = settings.tidalCountryCode,
            ) { settings.tidalCountryCode = it.trim().uppercase() }
        }
        group("tidalServers", serversTitle) {
            sourceInstances("tidalInstances", settings.tidalCustomInstances) { settings.tidalCustomInstances = it }
        }
    }
    page(SettingsPageId.INTEGRATION_QOBUZ, stringResource(Res.string.source_qobuz), null, icon, SettingsTone.BLUE) {
        group("qobuzAccounts", accountsTitle) {
            action("qobuzAddAccount", stringResource(Res.string.source_qobuz_add_account)) { addingQobuzAccount = true }
            qobuzAccounts.forEachIndexed { index, account ->
                val label = account.label.ifBlank { stringResource(Res.string.source_qobuz_manual_account, index + 1) }
                action(
                    id = "qobuzRemoveAccount$index",
                    title = label,
                    valueLabel = stringResource(Res.string.remove),
                    confirmationMessage = stringResource(Res.string.source_qobuz_remove_account, label),
                ) {
                    saveQobuzAccounts(decodeQobuzAccounts(settings.qobuzTokens).filterNot { it.token == account.token })
                }
            }
        }
        group("qobuzServers", serversTitle) {
            sourceInstances("qobuzInstances", settings.qobuzCustomInstances) { settings.qobuzCustomInstances = it }
        }
    }
    page(SettingsPageId.INTEGRATION_DEEZER, stringResource(Res.string.source_deezer), null, icon, SettingsTone.BLUE) {
        group("deezerServers", serversTitle) {
            sourceInstances("deezerInstances", settings.deezerCustomInstances) { settings.deezerCustomInstances = it }
        }
    }
    page(SettingsPageId.INTEGRATION_AMAZON, stringResource(Res.string.source_amazon_music), null, icon, SettingsTone.BLUE) {
        group("amazonAccount", accountsTitle) {
            sourceCredential("amazonToken", Res.string.source_amazon_operator_token, settings.amazonOperatorToken) {
                settings.amazonOperatorToken = it
            }
        }
        group("amazonServers", serversTitle) {
            sourceInstances("amazonInstances", settings.amazonCustomInstances) { settings.amazonCustomInstances = it }
        }
    }
    page(SettingsPageId.INTEGRATION_QQ, stringResource(Res.string.source_qq_music), null, icon, SettingsTone.BLUE) {
        group("qqAccount", accountsTitle) {
            sourceCredential("qqUin", Res.string.source_qq_uin, settings.qqMusicUin) { settings.qqMusicUin = it }
            sourceCredential("qqKey", Res.string.source_qq_key, settings.qqMusicKey) { settings.qqMusicKey = it }
            choice(
                id = "qqLoginType",
                title = stringResource(Res.string.source_qq_login_type),
                choices =
                    listOf(
                        SettingsChoice("1", stringResource(Res.string.source_qq_login_qq)),
                        SettingsChoice("2", stringResource(Res.string.source_qq_login_wechat)),
                    ),
                selectedChoiceId = if (settings.qqMusicLoginType == 2) "2" else "1",
            ) { settings.qqMusicLoginType = it.toInt() }
        }
    }
    page(SettingsPageId.INTEGRATION_MONOCHROME, stringResource(Res.string.source_monochrome), null, icon, SettingsTone.BLUE) {
        group("monochromeServers", serversTitle) {
            text(
                id = "monochromeRelayUrls",
                title = stringResource(Res.string.monochrome_relay_servers),
                description = stringResource(Res.string.monochrome_relay_servers_description),
                value = settings.monochromeRelayUrls,
                multiline = true,
            ) { settings.monochromeRelayUrls = it.trim() }
        }
    }
    rootGroup(
        stringResource(Res.string.playback_sources),
        SettingsPageId.INTEGRATION_TIDAL,
        SettingsPageId.INTEGRATION_QOBUZ,
        SettingsPageId.INTEGRATION_DEEZER,
        SettingsPageId.INTEGRATION_AMAZON,
        SettingsPageId.INTEGRATION_QQ,
        SettingsPageId.INTEGRATION_MONOCHROME,
    )

    if (addingQobuzAccount) {
        QobuzAccountDialog(
            onDismiss = { addingQobuzAccount = false },
            onSave = { account ->
                val existing = decodeQobuzAccounts(settings.qobuzTokens)
                saveQobuzAccounts(existing.filterNot { it.token == account.token } + account)
                addingQobuzAccount = false
            },
        )
    }
}

@Composable
private fun SettingsGroupRegistryBuilder.sourceCredential(
    id: String,
    title: StringResource,
    value: String,
    onSave: (String) -> Unit,
) {
    text(
        id = id,
        title = stringResource(title),
        description = stringResource(if (value.isBlank()) Res.string.source_credential_empty else Res.string.source_credential_configured),
        value = value,
        secret = true,
    ) { onSave(it.trim()) }
}

@Composable
private fun SettingsGroupRegistryBuilder.sourceInstances(
    id: String,
    value: String,
    onSave: (String) -> Unit,
) {
    text(
        id = id,
        title = stringResource(Res.string.source_custom_instances),
        description = stringResource(Res.string.source_custom_instances_description),
        value = value,
        multiline = true,
    ) { onSave(it.trim()) }
}

@Composable
private fun QobuzAccountDialog(
    onDismiss: () -> Unit,
    onSave: (QobuzPersonalAccount) -> Unit,
) {
    var appId by remember { mutableStateOf("") }
    var appSecret by remember { mutableStateOf("") }
    var token by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.source_qobuz_add_account)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = appId,
                    onValueChange = { appId = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(Res.string.source_qobuz_app_id)) },
                    singleLine = true,
                )
                QobuzSecretField(appSecret, { appSecret = it }, Res.string.source_qobuz_app_secret)
                QobuzSecretField(token, { token = it }, Res.string.source_qobuz_auth_token)
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(QobuzPersonalAccount(token.trim(), appId.trim(), appSecret.trim())) },
                enabled = token.isNotBlank() && appId.isNotBlank() && appSecret.isNotBlank(),
            ) { Text(stringResource(Res.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) }
        },
    )
}

@Composable
private fun QobuzSecretField(
    value: String,
    onValueChange: (String) -> Unit,
    label: StringResource,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(label)) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
    )
}
