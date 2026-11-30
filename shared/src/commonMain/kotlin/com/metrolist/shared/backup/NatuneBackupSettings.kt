package com.metrolist.shared.backup

import com.metrolist.shared.api.lyrics.parseXml
import com.metrolist.shared.settings.PortableSettings
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.settings.secureSettingsKeys
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long

const val NATUNE_SETTINGS_XML_ENTRY = "settings.xml"

fun Settings.readNatuneSettingsXml(text: String): PortableSettings {
    val root = parseXml(text)
    require(root.tagName == "ArchiveTuneBackup")
    val entries = root.children.single { it.tagName == "Settings" }.children
    require(entries.size <= 10_000)
    val values =
        buildMap<String, Any> {
            for (row in entries) {
                val name = row.attributes.getValue("name")
                require(name.length in 1..1024 && !containsKey(name))
                if (name in secureSettingsKeys) continue
                val raw = row.attributes["value"]
                val value: Any =
                    when (row.tagName) {
                        "boolean" -> {
                            requireNotNull(raw).toBooleanStrict()
                        }

                        "int" -> {
                            requireNotNull(raw).toInt()
                        }

                        "long" -> {
                            requireNotNull(raw).toLong()
                        }

                        "float" -> {
                            requireNotNull(raw).toFloat().takeIf(Float::isFinite) ?: continue
                        }

                        "double" -> {
                            requireNotNull(raw).toDouble().takeIf(Double::isFinite) ?: continue
                        }

                        "string" -> {
                            requireNotNull(raw)
                        }

                        "string-set" -> {
                            row.children
                                .map {
                                    require(it.tagName == "item")
                                    it.textContent
                                }.toSet()
                        }

                        else -> {
                            continue
                        }
                    }
                put(name, value)
            }
        }
    return portableSettingsFromLegacy(values).copy(includesAccountData = false).also(::validatePortableSettings)
}

fun Settings.readBackupSettings(
    json: Json,
    text: String,
    manifest: BackupManifest?,
): PortableSettings {
    if (manifest?.format != "natune.android.backup") {
        return json.decodeFromString(PortableSettings.serializer(), text).also(::validatePortableSettings)
    }
    manifest.requireSupportedFormat()
    val data = json.parseToJsonElement(text).jsonObject
    require(data.getValue("formatVersion").jsonPrimitive.int == 1)
    val entries = data.getValue("entries") as JsonArray
    require(entries.size <= 10_000)
    val seen = mutableSetOf<String>()
    val values =
        buildMap {
            for (entry in entries) {
                val row = entry as JsonObject
                val name = row.getValue("name").jsonPrimitive
                require(name.isString && name.content.length in 1..1024 && seen.add(name.content))
                if (name.content in secureSettingsKeys) continue
                val raw = row.getValue("value")
                val value: Any =
                    when (row.getValue("kind").jsonPrimitive.content) {
                        "BOOLEAN" -> {
                            raw.jsonPrimitive.boolean
                        }

                        "STRING" -> {
                            raw.jsonPrimitive.also { require(it.isString) }.content
                        }

                        "INT" -> {
                            raw.jsonPrimitive.int
                        }

                        "LONG" -> {
                            raw.jsonPrimitive.long
                        }

                        "FLOAT" -> {
                            Float.fromBits(raw.jsonPrimitive.int).takeIf(Float::isFinite) ?: continue
                        }

                        "DOUBLE" -> {
                            Double.fromBits(raw.jsonPrimitive.long).takeIf(Double::isFinite) ?: continue
                        }

                        "STRING_SET" -> {
                            (raw as JsonArray)
                                .also { require(it.size <= 10_000) }
                                .map {
                                    (it as JsonPrimitive).also { item -> require(item.isString) }.content
                                }.toSet()
                        }

                        else -> {
                            continue
                        }
                    }
                put(name.content, value)
            }
        }
    return portableSettingsFromLegacy(values).copy(includesAccountData = false).also(::validatePortableSettings)
}
