package com.korgnote.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import com.korgnote.app.data.DevicePairing
import com.korgnote.app.data.InMemorySettingsRepository
import com.korgnote.app.data.PairedServer
import com.korgnote.app.data.PairingConfirmation
import com.korgnote.app.data.PairingResult
import com.korgnote.app.data.SettingsRepository
import com.korgnote.app.data.confirmationFor
import com.korgnote.app.data.parseServerAddresses
import com.korgnote.common.pairing.PairingLink
import com.korgnote.common.pairing.PairingLinkCheck
import korgnote.composeapp.generated.resources.Res
import korgnote.composeapp.generated.resources.save
import korgnote.composeapp.generated.resources.settings_address_text
import korgnote.composeapp.generated.resources.settings_address_title
import korgnote.composeapp.generated.resources.settings_addresses
import korgnote.composeapp.generated.resources.settings_change_address
import korgnote.composeapp.generated.resources.settings_error_addresses
import korgnote.composeapp.generated.resources.settings_error_port
import korgnote.composeapp.generated.resources.settings_forget
import korgnote.composeapp.generated.resources.settings_port
import korgnote.composeapp.generated.resources.settings_forget_text
import korgnote.composeapp.generated.resources.settings_forget_title
import korgnote.composeapp.generated.resources.settings_pair
import korgnote.composeapp.generated.resources.settings_pair_how_to
import korgnote.composeapp.generated.resources.settings_pair_not_a_link
import korgnote.composeapp.generated.resources.ok
import korgnote.composeapp.generated.resources.settings_pair_confirm_outside
import korgnote.composeapp.generated.resources.settings_pair_confirm_title
import korgnote.composeapp.generated.resources.settings_pair_failed_title
import korgnote.composeapp.generated.resources.settings_pair_replace
import korgnote.composeapp.generated.resources.settings_pair_replace_text
import korgnote.composeapp.generated.resources.settings_pair_replace_title
import korgnote.composeapp.generated.resources.settings_pair_incomplete
import korgnote.composeapp.generated.resources.settings_pair_no_address
import korgnote.composeapp.generated.resources.settings_pair_title
import korgnote.composeapp.generated.resources.settings_paired_as
import korgnote.composeapp.generated.resources.settings_paired_with
import korgnote.composeapp.generated.resources.settings_pairing_unreadable
import korgnote.composeapp.generated.resources.settings_pair_allow_text
import korgnote.composeapp.generated.resources.settings_pair_allow_title
import korgnote.composeapp.generated.resources.settings_paste_link
import korgnote.composeapp.generated.resources.settings_reached_at
import korgnote.composeapp.generated.resources.settings_scan_again
import korgnote.composeapp.generated.resources.settings_scan_code
import korgnote.composeapp.generated.resources.settings_the_computer
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/**
 * Pairing this device with the computer its notes are on: scanning the QR code from the server's
 * Devices page, or pasting the link under it. Once paired, the app syncs with that computer over
 * TLS, at whichever of its addresses answers, trusting its certificate and no other.
 */
@Composable
fun PairingSettings(
    repo: SettingsRepository,
    pairing: DevicePairing?,
    /** After pairing or forgetting, so that syncing starts again against what is now set. */
    onChanged: () -> Unit,
    /**
     * A link that arrived from outside — another app opened one: the camera, but as well a web page
     * or a message — to pair with once it is agreed to.
     */
    incomingLink: String? = null,
    onIncomingLinkUsed: () -> Unit = {},
    /** Says where the code is shown; off where the screen around it already says so. */
    showHowTo: Boolean = true,
    /** Its own heading; off where a section around it already has one. */
    showTitle: Boolean = true,
) {
    val scope = rememberCoroutineScope()
    var paired by remember { mutableStateOf(repo.getPairedServer()) }
    var pasted by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    /** Why the last try did not pair, with what to do: a dialog, as pairing is not to fail unnoticed. */
    var failure by remember { mutableStateOf<String?>(null) }
    var forgetting by remember { mutableStateOf(false) }
    /** The paired computer's addresses being typed anew, as when it has moved to another network. */
    var addressing by remember { mutableStateOf(false) }
    /** A link waiting to be agreed to, with why it must be. */
    var confirming by remember { mutableStateOf<Pair<PairingLink, PairingConfirmation>?>(null) }
    /**
     * The computer a pairing is waiting on, by name. It answers only once someone there has pressed
     * Allow on its Devices page, which nothing on this device does: a dialog says so, and stays in
     * the way, as leaving this screen would end the wait without a word.
     */
    var waitingFor by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableStateOf<Job?>(null) }
    val deviceName = rememberDeviceName()

    suspend fun pairNow(link: PairingLink) {
        if (pairing == null) return
        busy = true
        message = null
        attempt = currentCoroutineContext()[Job]
        waitingFor = link.serverName.ifBlank { getString(Res.string.settings_the_computer) }
        try {
            when (val result = pairing.pair(link, deviceName)) {
                is PairingResult.Paired -> {
                    paired = result.server
                    pasted = ""
                    onChanged()
                    message = getString(Res.string.settings_paired_with, result.server.serverName)
                }
                is PairingResult.Failed -> failure = result.reason
            }
        } finally {
            // Also when it is cancelled, which ends the request the computer is holding.
            waitingFor = null
            attempt = null
            busy = false
        }
    }

    /** [fromOutside]: another app opened the link, rather than this one's scanner or paste box. */
    fun pairWith(text: String, fromOutside: Boolean = false) = scope.launch {
        message = null
        val link = when (val check = PairingLink.check(text)) {
            is PairingLinkCheck.Valid -> check.link
            PairingLinkCheck.NotALink -> {
                val shown = text.trim().let { if (it.length > 80) it.take(80) + "…" else it }
                failure = getString(Res.string.settings_pair_not_a_link, shown)
                return@launch
            }
            is PairingLinkCheck.NoAddress -> {
                failure = getString(Res.string.settings_pair_no_address, check.serverName.ifBlank { getString(Res.string.settings_the_computer) })
                return@launch
            }
            PairingLinkCheck.Incomplete -> {
                failure = getString(Res.string.settings_pair_incomplete)
                return@launch
            }
        }
        if (pairing == null) return@launch
        when (val needed = confirmationFor(link, repo.getPairedServer(), fromOutside)) {
            null -> pairNow(link)
            else -> confirming = link to needed
        }
    }

    LaunchedEffect(incomingLink) {
        incomingLink?.let {
            onIncomingLinkUsed()
            pairWith(it, fromOutside = true)
        }
    }
    val scan = rememberPairingScanner { pairWith(it) }

    waitingFor?.let { computer ->
        ThemedAlertDialog(
            // Only Cancel closes it: a tap beside it or Back would hide what is being waited for.
            onDismissRequest = {},
            title = { Text(stringResource(Res.string.settings_pair_allow_title, computer)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(stringResource(Res.string.settings_pair_allow_text, computer.replaceFirstChar { it.uppercase() }, deviceName))
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                }
            },
            confirmButton = { CancelButton(onClick = { attempt?.cancel() }) },
        )
    }

    failure?.let { reason ->
        ThemedAlertDialog(
            onDismissRequest = { failure = null },
            title = { Text(stringResource(Res.string.settings_pair_failed_title)) },
            text = { Text(reason) },
            confirmButton = {
                if (scan != null && pairing != null) {
                    ThemedTextButton(onClick = { failure = null; scan() }) { Text(stringResource(Res.string.settings_scan_again)) }
                }
            },
            dismissButton = { ThemedTextButton(onClick = { failure = null }) { Text(stringResource(Res.string.ok)) } },
        )
    }

    confirming?.let { (link, why) ->
        val theComputer = stringResource(Res.string.settings_the_computer)
        val name = link.serverName.ifBlank { theComputer }
        val where = link.addresses.joinToString(", ") + ":" + link.port
        val current = repo.getPairedServer()
        ThemedAlertDialog(
            onDismissRequest = { confirming = null },
            title = {
                Text(
                    when (why) {
                        PairingConfirmation.ReplacesAnother -> stringResource(Res.string.settings_pair_replace_title, current?.serverName ?: theComputer, name)
                        PairingConfirmation.FromOutside -> stringResource(Res.string.settings_pair_confirm_title, name)
                    },
                )
            },
            text = {
                Text(
                    when (why) {
                        PairingConfirmation.ReplacesAnother -> stringResource(Res.string.settings_pair_replace_text, current?.serverName ?: theComputer, name, where)
                        PairingConfirmation.FromOutside -> stringResource(Res.string.settings_pair_confirm_outside, name, where)
                    },
                )
            },
            confirmButton = {
                ThemedTextButton(onClick = {
                    confirming = null
                    scope.launch { pairNow(link) }
                }) {
                    Text(stringResource(if (why == PairingConfirmation.ReplacesAnother) Res.string.settings_pair_replace else Res.string.settings_pair))
                }
            },
            dismissButton = { CancelButton(onClick = { confirming = null }) },
        )
    }

    if (forgetting) {
        ThemedAlertDialog(
            onDismissRequest = { forgetting = false },
            title = { Text(stringResource(Res.string.settings_forget_title, paired?.serverName ?: stringResource(Res.string.settings_the_computer))) },
            text = { Text(stringResource(Res.string.settings_forget_text)) },
            confirmButton = {
                ThemedTextButton(onClick = {
                    repo.setPairedServer(null)
                    paired = null
                    forgetting = false
                    message = null
                    onChanged()
                }) { Text(stringResource(Res.string.settings_forget)) }
            },
            dismissButton = { CancelButton(onClick = { forgetting = false }) },
        )
    }

    paired?.takeIf { addressing }?.let { server ->
        AddressDialog(
            server,
            onSave = { moved ->
                repo.setPairedServer(moved)
                paired = moved
                addressing = false
                message = null
                onChanged()
            },
            onDismiss = { addressing = false },
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (showTitle) Text(stringResource(Res.string.settings_pair_title), style = MaterialTheme.typography.titleSmall)
        val current = paired
        if (current != null) {
            Text(stringResource(Res.string.settings_paired_as, current.serverName, deviceName), style = MaterialTheme.typography.bodyMedium)
            Text(
                stringResource(
                    Res.string.settings_reached_at,
                    current.addresses.joinToString(", "),
                    current.port,
                    current.fingerprint.chunked(4).take(4).joinToString(" "),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline,
            )
        } else if (repo.isPairingUnreadable()) {
            Text(
                stringResource(Res.string.settings_pairing_unreadable),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        } else if (showHowTo) {
            Text(
                stringResource(Res.string.settings_pair_how_to),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline,
            )
        }
        // Wraps: three buttons are wider than a phone.
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (scan != null) {
                ThemedButton(onClick = scan, enabled = !busy && pairing != null) {
                    Icon(Icons.Filled.QrCodeScanner, contentDescription = null)
                    Text("  " + stringResource(if (current == null) Res.string.settings_scan_code else Res.string.settings_scan_again))
                }
            }
            if (current != null) {
                ThemedOutlinedButton(onClick = { addressing = true }, enabled = !busy) { Text(stringResource(Res.string.settings_change_address)) }
                ThemedOutlinedButton(onClick = { forgetting = true }, enabled = !busy) { Text(stringResource(Res.string.settings_forget)) }
            }
        }
        ThemedTextField(
            value = pasted,
            onValueChange = { pasted = it },
            label = { Text(stringResource(Res.string.settings_paste_link)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false),
            trailingIcon = {
                // Held off the field's edge where the theme draws the button with one of its own.
                ThemedTextButton(
                    onClick = { pairWith(pasted) },
                    modifier = Modifier.padding(end = if (LocalAppTheme.current.isDesktop) 8.dp else 0.dp),
                    enabled = pasted.isNotBlank() && !busy && pairing != null,
                ) { Text(stringResource(Res.string.settings_pair)) }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        message?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}

/**
 * Where [server] is reached, to type again when the computer has moved: its laptop on another
 * network, say, with another address there. Only where to look changes: the pairing stays, so no
 * code is scanned and nothing is allowed again at the computer.
 */
@Composable
private fun AddressDialog(server: PairedServer, onSave: (PairedServer) -> Unit, onDismiss: () -> Unit) {
    var addresses by remember { mutableStateOf(server.addresses.joinToString(", ")) }
    var port by remember { mutableStateOf(server.port.toString()) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    ThemedAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.settings_address_title, server.serverName)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(Res.string.settings_address_text, server.serverName))
                ThemedTextField(
                    value = addresses,
                    onValueChange = { addresses = it; error = null },
                    label = { Text(stringResource(Res.string.settings_addresses)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.None,
                        autoCorrectEnabled = false,
                        keyboardType = KeyboardType.Uri,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                ThemedTextField(
                    value = port,
                    onValueChange = { port = it; error = null },
                    label = { Text(stringResource(Res.string.settings_port)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            ThemedTextButton(onClick = {
                val typed = parseServerAddresses(addresses)
                val typedPort = port.trim().toIntOrNull()?.takeIf { it in 1..65535 }
                when {
                    typed == null -> scope.launch { error = getString(Res.string.settings_error_addresses) }
                    typedPort == null -> scope.launch { error = getString(Res.string.settings_error_port) }
                    else -> onSave(server.reachedAt(typed, typedPort))
                }
            }) { Text(stringResource(Res.string.save)) }
        },
        dismissButton = { CancelButton(onClick = onDismiss) },
    )
}

/**
 * The camera's QR code scanner: a function that opens it, after which [onScanned] receives what the
 * code says. Null where there is none here, and the link is pasted instead.
 */
@Composable
expect fun rememberPairingScanner(onScanned: (String) -> Unit): (() -> Unit)?

/** What the Devices page lists this device as: its own name, as its owner set it, where there is one. */
@Composable
expect fun rememberDeviceName(): String

// Previews

@Composable
private fun PairingSettingsUnpairedPreview(dark: Boolean) = PreviewTheme(dark) {
    val repo = remember { InMemorySettingsRepository() }
    Column(Modifier.padding(16.dp)) {
        PairingSettings(repo, pairing = null, onChanged = {})
    }
}

@Preview(name = "Light")
@Composable
private fun PairingSettingsUnpairedLightPreview() = PairingSettingsUnpairedPreview(dark = false)

@Preview(name = "Dark")
@Composable
private fun PairingSettingsUnpairedDarkPreview() = PairingSettingsUnpairedPreview(dark = true)

@Preview
@Composable
private fun PairingSettingsUnpairedThemesPreview(@PreviewParameter(DesignedThemes::class) theme: AppTheme) =
    InPreviewTheme(theme) { PairingSettingsUnpairedPreview(dark = false) }

/** Made up: no real computer, address or token. */
private val previewPairedServer = PairedServer(
    serverId = "server-1",
    serverName = "Desk computer",
    addresses = listOf("192.168.1.20", "notes.example.com"),
    port = 8443,
    fingerprint = "a1b2c3d4e5f60718293a4b5c6d7e8f90",
    deviceId = "device-1",
    token = "not-a-real-token",
)

@Composable
private fun PairingSettingsPairedPreview(dark: Boolean) = PreviewTheme(dark) {
    val repo = remember { InMemorySettingsRepository(initialPairedServer = previewPairedServer) }
    Column(Modifier.padding(16.dp)) {
        PairingSettings(repo, pairing = null, onChanged = {})
    }
}

@Preview(name = "Light")
@Composable
private fun PairingSettingsPairedLightPreview() = PairingSettingsPairedPreview(dark = false)

@Preview(name = "Dark")
@Composable
private fun PairingSettingsPairedDarkPreview() = PairingSettingsPairedPreview(dark = true)

@Preview
@Composable
private fun PairingSettingsPairedThemesPreview(@PreviewParameter(DesignedThemes::class) theme: AppTheme) =
    InPreviewTheme(theme) { PairingSettingsPairedPreview(dark = false) }
