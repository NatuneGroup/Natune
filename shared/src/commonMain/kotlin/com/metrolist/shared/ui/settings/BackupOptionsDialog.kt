/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.shared.backup.BackupCategory
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.backup_account_password
import com.metrolist.shared.generated.resources.backup_account_password_confirm
import com.metrolist.shared.generated.resources.backup_account_password_create_desc
import com.metrolist.shared.generated.resources.backup_account_password_enter_desc
import com.metrolist.shared.generated.resources.backup_account_password_mismatch
import com.metrolist.shared.generated.resources.backup_category_account
import com.metrolist.shared.generated.resources.backup_category_account_desc
import com.metrolist.shared.generated.resources.backup_category_library
import com.metrolist.shared.generated.resources.backup_category_library_desc
import com.metrolist.shared.generated.resources.backup_category_settings
import com.metrolist.shared.generated.resources.backup_category_settings_desc
import com.metrolist.shared.generated.resources.cancel
import com.metrolist.shared.ui.icons.MetrolistIcons
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

enum class AccountPasswordMode {
    CREATE,
    ENTER,
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BackupOptionsDialog(
    title: String,
    confirmLabel: String,
    availableCategories: List<BackupCategory> = BackupCategory.entries,
    accountPassword: AccountPasswordMode? = null,
    requireAccountPasswordOnRestore: Boolean = false,
    message: String? = null,
    onConfirm: (selected: Set<BackupCategory>, password: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var selected by remember(availableCategories, accountPassword) {
        mutableStateOf(
            if (accountPassword == AccountPasswordMode.CREATE) {
                availableCategories.toSet() - BackupCategory.ACCOUNT
            } else {
                availableCategories.toSet()
            },
        )
    }
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    val showPasswordFields = accountPassword != null && BackupCategory.ACCOUNT in selected
    val passwordReady =
        when {
            !showPasswordFields -> true
            accountPassword == AccountPasswordMode.CREATE -> password.isNotEmpty() && password == confirmation
            requireAccountPasswordOnRestore -> password.isNotEmpty()
            else -> true
        }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                message?.let { Text(it, Modifier.padding(bottom = 8.dp)) }
                availableCategories.forEach { category ->
                    val checked = category in selected
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .clickable {
                                    selected = if (checked) selected - category else selected + category
                                }.heightIn(min = 68.dp)
                                .padding(horizontal = 4.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            modifier = Modifier.size(40.dp),
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = category.icon(),
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = stringResource(category.titleResource()),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = stringResource(category.descriptionResource()),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { isChecked ->
                                selected = if (isChecked) selected + category else selected - category
                            },
                        )
                    }
                }
                if (showPasswordFields) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text =
                            stringResource(
                                if (accountPassword == AccountPasswordMode.CREATE) {
                                    Res.string.backup_account_password_create_desc
                                } else {
                                    Res.string.backup_account_password_enter_desc
                                },
                            ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    val passwordKeyboard = KeyboardOptions(keyboardType = KeyboardType.Password)
                    val visual = PasswordVisualTransformation()
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(stringResource(Res.string.backup_account_password)) },
                        singleLine = true,
                        visualTransformation = visual,
                        keyboardOptions = passwordKeyboard,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (accountPassword == AccountPasswordMode.CREATE) {
                        Spacer(Modifier.height(8.dp))
                        val mismatch = confirmation.isNotEmpty() && confirmation != password
                        OutlinedTextField(
                            value = confirmation,
                            onValueChange = { confirmation = it },
                            label = { Text(stringResource(Res.string.backup_account_password_confirm)) },
                            singleLine = true,
                            visualTransformation = visual,
                            keyboardOptions = passwordKeyboard,
                            isError = mismatch,
                            supportingText =
                                if (mismatch) {
                                    { Text(stringResource(Res.string.backup_account_password_mismatch)) }
                                } else {
                                    null
                                },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(selected, password.takeIf { showPasswordFields && it.isNotEmpty() }) },
                shapes = ButtonDefaults.shapes(),
                enabled = selected.isNotEmpty() && passwordReady,
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shapes = ButtonDefaults.shapes(),
            ) {
                Text(stringResource(Res.string.cancel))
            }
        },
    )
}

private fun BackupCategory.titleResource(): StringResource =
    when (this) {
        BackupCategory.LIBRARY -> Res.string.backup_category_library
        BackupCategory.ACCOUNT -> Res.string.backup_category_account
        BackupCategory.SETTINGS -> Res.string.backup_category_settings
    }

private fun BackupCategory.descriptionResource(): StringResource =
    when (this) {
        BackupCategory.LIBRARY -> Res.string.backup_category_library_desc
        BackupCategory.ACCOUNT -> Res.string.backup_category_account_desc
        BackupCategory.SETTINGS -> Res.string.backup_category_settings_desc
    }

private fun BackupCategory.icon(): ImageVector =
    when (this) {
        BackupCategory.LIBRARY -> MetrolistIcons.Outlined.LibraryMusic
        BackupCategory.ACCOUNT -> MetrolistIcons.Outlined.AccountCircle
        BackupCategory.SETTINGS -> MetrolistIcons.Outlined.Settings
    }
