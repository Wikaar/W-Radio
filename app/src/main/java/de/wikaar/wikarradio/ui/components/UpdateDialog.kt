package de.wikaar.wikarradio.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.wikaar.wikarradio.R
import de.wikaar.wikarradio.currentLanguageTag
import de.wikaar.wikarradio.data.ReleaseParser
import de.wikaar.wikarradio.data.UpdateInfo
import de.wikaar.wikarradio.update.UpdateError
import de.wikaar.wikarradio.update.UpdateState
import de.wikaar.wikarradio.ui.theme.WikarTheme
import java.util.Locale

@Composable
fun UpdateDialog(
    state: UpdateState,
    onInstall: () -> Unit,
    onOpenPermission: () -> Unit,
    onDismiss: () -> Unit
) {
    val accent = WikarTheme.colors.accent
    when (state) {
        is UpdateState.Available -> UpdateAlert(
            title = stringResource(R.string.update_available_title, state.info.version),
            info = state.info,
            extra = sizeLabel(state.info.apkSize),
            confirm = stringResource(R.string.update_action_update), onConfirm = onInstall,
            dismiss = stringResource(R.string.update_action_later), onDismiss = onDismiss
        )
        is UpdateState.Ready -> UpdateAlert(
            title = stringResource(R.string.update_ready_title, state.info.version),
            info = state.info,
            extra = stringResource(R.string.update_ready_hint),
            confirm = stringResource(R.string.update_action_install), onConfirm = onInstall,
            dismiss = stringResource(R.string.update_action_later), onDismiss = onDismiss
        )
        is UpdateState.Downloading -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.update_downloading_title, state.info.version)) },
            text = {
                Column {
                    LinearProgressIndicator(progress = { state.progress }, color = accent, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    Text("${(state.progress * 100).toInt()} %", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.update_action_hide)) } }
        )
        is UpdateState.Installing -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.update_installing_title)) },
            text = {
                Column {
                    LinearProgressIndicator(color = accent, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.update_installing_hint))
                }
            },
            confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.update_action_hide)) } }
        )
        is UpdateState.NeedsPermission -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.update_permission_title)) },
            text = { Text(stringResource(R.string.update_permission_text)) },
            confirmButton = {
                TextButton(onClick = onOpenPermission) { Text(stringResource(R.string.update_action_open_settings)) }
            },
            dismissButton = { TextButton(onClick = onInstall) { Text(stringResource(R.string.update_action_install)) } }
        )
        is UpdateState.Failed -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.update_failed_title)) },
            text = {
                Text(
                    stringResource(
                        when (state.error) {
                            UpdateError.NETWORK -> R.string.update_error_network
                            UpdateError.BAD_APK -> R.string.update_error_bad_apk
                            UpdateError.INSTALL -> R.string.update_error_install
                        }
                    )
                )
            },
            confirmButton = {
                if (state.info != null) TextButton(onClick = onInstall) { Text(stringResource(R.string.update_action_retry)) }
                else TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_ok)) }
            },
            dismissButton = if (state.info != null) {
                { TextButton(onClick = onDismiss) { Text(stringResource(R.string.update_action_later)) } }
            } else null
        )
        UpdateState.UpToDate -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.update_up_to_date_title)) },
            text = { Text(stringResource(R.string.update_up_to_date_text)) },
            confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_ok)) } }
        )
        UpdateState.Checking -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.update_checking)) },
            text = { LinearProgressIndicator(color = accent, modifier = Modifier.fillMaxWidth()) },
            confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.update_action_hide)) } }
        )
        UpdateState.Idle -> Unit
    }
}

@Composable
private fun UpdateAlert(
    title: String,
    info: UpdateInfo,
    extra: String?,
    confirm: String,
    onConfirm: () -> Unit,
    dismiss: String,
    onDismiss: () -> Unit
) {
    val notes = ReleaseParser.notesFor(info.notes, currentLanguageTag().ifEmpty { Locale.getDefault().language })
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                if (notes.isNotBlank()) {
                    Text(stringResource(R.string.update_whats_new), style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(4.dp))
                    Text(notes, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(12.dp))
                }
                if (extra != null) Text(extra, style = MaterialTheme.typography.bodySmall, color = WikarTheme.colors.textSecondary)
            }
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(dismiss) } }
    )
}

@Composable
private fun sizeLabel(bytes: Long): String? {
    if (bytes <= 0) return null
    val mb = String.format(Locale.getDefault(), "%.1f", bytes / 1_048_576.0)
    return stringResource(R.string.update_size, mb)
}

/** Short status for the settings row. */
@Composable
fun updateStatusLabel(state: UpdateState): String = when (state) {
    is UpdateState.Available -> stringResource(R.string.update_status_available, state.info.version)
    is UpdateState.Ready, is UpdateState.NeedsPermission -> stringResource(R.string.update_status_ready)
    is UpdateState.Downloading -> stringResource(R.string.update_status_downloading, (state.progress * 100).toInt())
    is UpdateState.Installing -> stringResource(R.string.update_installing_title)
    UpdateState.Checking -> stringResource(R.string.update_checking)
    UpdateState.UpToDate -> stringResource(R.string.update_status_latest)
    is UpdateState.Failed, UpdateState.Idle -> stringResource(R.string.update_status_check)
}
