package com.metrolist.shared.backup

import com.metrolist.shared.api.lyrics.parseXml
import com.metrolist.shared.settings.PortableSetting
import com.metrolist.shared.settings.PortableSettings
import com.metrolist.shared.settings.SettingType
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.settings.secureSettingsKeys
import com.metrolist.shared.settings.withCurrentNavigationSettings
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

const val NATUNE_SETTINGS_XML_ENTRY = "settings.xml"

fun Settings.readNatuneSettingsXml(text: String): PortableSettings =
    portableSettingsFromLegacy(natuneXmlValues(text).withNatuneUpdateDefault() - secureSettingsKeys)
        .copy(includesAccountData = false)
        .also(::validatePortableSettings)

/** The names and values in Natune's older XML settings. */
internal fun natuneXmlValues(text: String): Map<String, Any> {
    val root = parseXml(text)
    require(root.tagName == "ArchiveTuneBackup")
    val entries = root.children.single { it.tagName == "Settings" }.children
    require(entries.size <= 10_000)
    return buildMap {
        for (row in entries) {
            // Like Natune, leave out a damaged or repeated setting and restore the rest.
            val name = row.attributes["name"] ?: continue
            if (name.length !in 1..1024 || containsKey(name)) continue
            val raw = row.attributes["value"]
            val value: Any =
                when (row.tagName) {
                    "boolean" -> {
                        raw?.toBooleanStrictOrNull()
                    }

                    "int" -> {
                        raw?.toIntOrNull()
                    }

                    "long" -> {
                        raw?.toLongOrNull()
                    }

                    "float" -> {
                        raw?.toFloatOrNull()?.takeIf(Float::isFinite)
                    }

                    "double" -> {
                        raw?.toDoubleOrNull()?.takeIf(Double::isFinite)
                    }

                    "string" -> {
                        raw
                    }

                    "string-set" -> {
                        row.children
                            .filter { it.tagName == "item" }
                            .map { it.textContent }
                            .toSet()
                    }

                    else -> {
                        null
                    }
                } ?: continue
            put(name, value)
        }
    }
}

fun Settings.readBackupSettings(
    json: Json,
    text: String,
    manifest: BackupManifest?,
): PortableSettings {
    if (manifest?.format != "natune.android.backup") {
        return json
            .decodeFromString(PortableSettings.serializer(), text)
            .withCurrentNavigationSettings()
            .also(::validatePortableSettings)
    }
    manifest.requireSupportedFormat()
    val values = natuneSettingValues(json, text).withNatuneUpdateDefault() - secureSettingsKeys
    return portableSettingsFromLegacy(values).copy(includesAccountData = false).also(::validatePortableSettings)
}

// Natune leaves update notifications off until they are turned on, while this app starts with them on.
private fun Map<String, Any>.withNatuneUpdateDefault(): Map<String, Any> =
    if ("enableUpdateNotification" in this) this else this + ("enableUpdateNotification" to false)

/** Null when the value does not match its kind. Natune stores floats and doubles as raw bits. */
private fun natuneSettingValue(row: JsonObject): Any? {
    val kind = (row["kind"] as? JsonPrimitive)?.content
    val raw = row["value"]
    if (kind == "STRING_SET") {
        val items = (raw as? JsonArray)?.takeIf { it.size <= 10_000 } ?: return null
        return items.map { item -> (item as? JsonPrimitive)?.takeIf { it.isString }?.content ?: return null }.toSet()
    }
    val value = raw as? JsonPrimitive ?: return null
    return when (kind) {
        "BOOLEAN" -> value.booleanOrNull
        "STRING" -> value.content.takeIf { value.isString }
        "INT" -> value.intOrNull
        "LONG" -> value.longOrNull
        "FLOAT" -> value.intOrNull?.let { Float.fromBits(it) }?.takeIf(Float::isFinite)
        "DOUBLE" -> value.longOrNull?.let { Double.fromBits(it) }?.takeIf(Double::isFinite)
        else -> null
    }
}

/** The names and values in a Natune settings file. Like Natune, it skips a damaged or repeated one. */
internal fun natuneSettingValues(
    json: Json,
    text: String,
): Map<String, Any> {
    val data = json.parseToJsonElement(text).jsonObject
    require(data.getValue("formatVersion").jsonPrimitive.int == 1)
    val entries = data.getValue("entries") as JsonArray
    require(entries.size <= 10_000)
    return buildMap {
        for (entry in entries) {
            val row = entry as? JsonObject ?: continue
            val name = (row["name"] as? JsonPrimitive)?.takeIf { it.isString }?.content ?: continue
            if (name.length !in 1..1024 || containsKey(name)) continue
            natuneSettingValue(row)?.let { put(name, it) }
        }
    }
}

/** Writes settings the way Natune stores them. */
internal fun encodeNatuneSettings(entries: List<PortableSetting>): String =
    buildJsonObject {
        put("formatVersion", 1)
        putJsonArray("entries") {
            entries.sortedBy(PortableSetting::key).forEach { entry ->
                addJsonObject {
                    put("name", entry.key)
                    put("kind", entry.type.name)
                    when (entry.type) {
                        SettingType.STRING -> put("value", entry.value)
                        SettingType.BOOLEAN -> put("value", entry.value.toBooleanStrict())
                        SettingType.INT -> put("value", entry.value.toInt())
                        SettingType.LONG -> put("value", entry.value.toLong())
                        SettingType.FLOAT -> put("value", entry.value.toFloat().toRawBits())
                    }
                }
            }
        }
    }.toString()
