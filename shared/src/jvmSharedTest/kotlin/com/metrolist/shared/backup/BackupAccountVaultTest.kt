package com.metrolist.shared.backup

import com.metrolist.shared.settings.PortableSetting
import com.metrolist.shared.settings.SettingType
import com.metrolist.shared.settings.Settings
import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class BackupAccountVaultTest {
    private val settings = Settings(MapSettings())

    // Made outside this code, with fake sign-ins, from Natune's file format.
    private val natuneEnvelope =
        (
            "{'format':'natune.accounts','version':1,'kdf':'PBKDF2WithHmacSHA256','iterations':1000," +
                "'salt':'AAECAwQFBgcICQoLDA0ODw==','nonce':'ZGVmZ2hpamtsbW5v','ciphertext':'" +
                "OwkDBglAIxHzkxzQxgPuhd0eAp53ZIOxBvLTsLVXKW5s+eghrZLQtbCXp4i2ytH6RmSVx4ydXjGvgOYWzdJhK+cyMg+jZYEMlG6z" +
                "rAvAJ4SpCb9ysgEUdBxCjMdTXACSii2kBCiq7oAZlBoV/XrL4PIbNkFPvc2NweeVPgcfnkBHRw1RGPcuJmXMyhvGLHCpKKstbNmT" +
                "VFPxPtOMKTOZNOz6Fe/OZ/crEJ8zycDtDKRwhbmQ+99wVowiYW1iS/tHbMb+jjN7vwwFeVXspAMEhW6QWAIyxd5221phnd2kVqp1" +
                "F69NYweS" +
                "'}"
        ).replace('\'', '"')

    @Test
    fun opensNatuneSignInsAndRejectsChangedOnes() {
        val expected =
            listOf(
                PortableSetting("accountName", SettingType.STRING, "Fixture"),
                PortableSetting("innerTubeCookie", SettingType.STRING, "SAPISID=fixture"),
            )
        assertEquals(expected, settings.openBackupAccounts(natuneEnvelope.encodeToByteArray(), "fixture password"))
        assertFailsWith<BackupPasswordException> {
            settings.openBackupAccounts(natuneEnvelope.encodeToByteArray(), "wrong password")
        }
        for ((original, changed) in listOf("iterations\":1000" to "iterations\":1001", "version\":1" to "version\":2")) {
            assertFailsWith<BackupPasswordException> {
                settings.openBackupAccounts(natuneEnvelope.replace(original, changed).encodeToByteArray(), "fixture password")
            }
        }
        val sealed = BackupAccountVault.seal(expected, "another password")
        assertEquals(expected, settings.openBackupAccounts(sealed, "another password"))
    }
}
