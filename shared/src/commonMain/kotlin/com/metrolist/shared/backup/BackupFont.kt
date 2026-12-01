package com.metrolist.shared.backup

import com.metrolist.shared.constants.AndroidActiveFontIdKey
import com.metrolist.shared.constants.AndroidCustomFontFileKey
import com.metrolist.shared.constants.AndroidCustomFontNameKey
import com.metrolist.shared.settings.PortableSetting
import com.metrolist.shared.settings.PortableSettings
import com.metrolist.shared.settings.SettingType
import kotlinx.serialization.json.Json

const val BACKUP_FONT_PREFIX = "fonts/"

/**
 * The custom font a backup uses. [entry] is its file in the archive. [alwaysSelected] is true for Natune, which uses
 * its custom font whenever there is one. This app saves whether it is in use as a separate setting.
 */
data class BackupFont(
    val entry: String,
    val name: String,
    val alwaysSelected: Boolean,
) {
    val fileName: String get() = entry.removePrefix(BACKUP_FONT_PREFIX)
}

/** The custom font in the settings file [text], or null when there is none. */
fun readBackupFont(
    json: Json,
    text: String,
    manifest: BackupManifest?,
): BackupFont? {
    if (manifest?.format == "natune.android.backup") return natuneFont(natuneSettingValues(json, text))
    val entries = json.decodeFromString(PortableSettings.serializer(), text).entries.associateBy(PortableSetting::key)
    val file = entries[AndroidCustomFontFileKey]?.value?.takeIf(String::isNotBlank) ?: return null
    val name = entries[AndroidCustomFontNameKey]?.value?.takeIf(String::isNotBlank) ?: file
    return BackupFont(BACKUP_FONT_PREFIX + file, name, alwaysSelected = false)
}

fun readNatuneXmlBackupFont(text: String): BackupFont? = natuneFont(natuneXmlValues(text))

/** Natune names its copy of the font after the hash of the address it was picked from. */
private fun natuneFont(values: Map<String, Any>): BackupFont? {
    val address = (values["customFontUri"] as? String)?.takeIf(String::isNotBlank) ?: return null
    val file = "${address.hashCode().toUInt().toString(16)}.ttf"
    val name = (values["customFontName"] as? String)?.takeIf(String::isNotBlank) ?: file
    return BackupFont(BACKUP_FONT_PREFIX + file, name, alwaysSelected = true)
}

/** Points Android's settings at a restored font. A null [activeFontId] keeps the backup's choice of font. */
fun PortableSettings.withAndroidFont(
    fileName: String,
    displayName: String,
    activeFontId: String?,
): PortableSettings {
    val values =
        buildMap {
            put(AndroidCustomFontFileKey, fileName)
            put(AndroidCustomFontNameKey, displayName)
            activeFontId?.let { put(AndroidActiveFontIdKey, it) }
        }
    return copy(
        entries =
            entries.filterNot { it.key in values } +
                values.map { (key, value) -> PortableSetting(key, SettingType.STRING, value) },
    )
}
