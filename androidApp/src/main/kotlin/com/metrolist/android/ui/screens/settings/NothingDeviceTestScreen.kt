package com.metrolist.android.ui.screens.settings

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.metrolist.android.nothing.NothingBackend
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.nothing_choose_device
import com.metrolist.shared.generated.resources.nothing_command_anc
import com.metrolist.shared.generated.resources.nothing_command_anc_off
import com.metrolist.shared.generated.resources.nothing_command_anc_on
import com.metrolist.shared.generated.resources.nothing_command_battery
import com.metrolist.shared.generated.resources.nothing_command_eq
import com.metrolist.shared.generated.resources.nothing_command_firmware
import com.metrolist.shared.generated.resources.nothing_command_gestures
import com.metrolist.shared.generated.resources.nothing_command_latency
import com.metrolist.shared.generated.resources.nothing_command_latency_off
import com.metrolist.shared.generated.resources.nothing_command_latency_on
import com.metrolist.shared.generated.resources.nothing_command_serial
import com.metrolist.shared.generated.resources.nothing_command_transparency
import com.metrolist.shared.generated.resources.nothing_device_test
import com.metrolist.shared.generated.resources.nothing_disconnect
import com.metrolist.shared.generated.resources.nothing_forget_device
import com.metrolist.shared.generated.resources.nothing_no_configured_device
import com.metrolist.shared.generated.resources.nothing_no_devices
import com.metrolist.shared.generated.resources.nothing_permission_denied
import com.metrolist.shared.generated.resources.nothing_reconnect
import com.metrolist.shared.generated.resources.nothing_section_commands
import com.metrolist.shared.generated.resources.nothing_section_device
import com.metrolist.shared.generated.resources.nothing_status_connected
import com.metrolist.shared.generated.resources.nothing_status_connecting
import com.metrolist.shared.generated.resources.nothing_status_disconnected
import com.metrolist.shared.generated.resources.nothing_test_hint
import org.jetbrains.compose.resources.stringResource

private data class EffectiveCommand(val label: org.jetbrains.compose.resources.StringResource, val code: Int, val payload: ByteArray = byteArrayOf())

private val nothingCommands =
    listOf(
        EffectiveCommand(Res.string.nothing_command_battery, 0xc007),
        EffectiveCommand(Res.string.nothing_command_firmware, 0xc042),
        EffectiveCommand(Res.string.nothing_command_serial, 0xc006),
        EffectiveCommand(Res.string.nothing_command_anc, 0xc01e),
        EffectiveCommand(Res.string.nothing_command_anc_off, 0xf00f, byteArrayOf(1, 5, 0)),
        EffectiveCommand(Res.string.nothing_command_anc_on, 0xf00f, byteArrayOf(1, 1, 0)),
        EffectiveCommand(Res.string.nothing_command_transparency, 0xf00f, byteArrayOf(1, 7, 0)),
        EffectiveCommand(Res.string.nothing_command_eq, 0xc01f),
        EffectiveCommand(Res.string.nothing_command_gestures, 0xc018),
        EffectiveCommand(Res.string.nothing_command_latency, 0xc041),
        EffectiveCommand(Res.string.nothing_command_latency_on, 0xf040, byteArrayOf(1, 0)),
        EffectiveCommand(Res.string.nothing_command_latency_off, 0xf040, byteArrayOf(2, 0)),
    )

@SuppressLint("MissingPermission")
@Composable
fun NothingDeviceTestScreen(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val backend = remember { NothingBackend(context.applicationContext) }
    val state by backend.state.collectAsState()
    val preferences = remember(context) { context.getSharedPreferences("nothing_device_test", 0) }
    var deviceAddress by remember { mutableStateOf(preferences.getString("device_address", "").orEmpty()) }
    var deviceName by remember { mutableStateOf(preferences.getString("device_name", "").orEmpty()) }
    var devices by remember { mutableStateOf<List<BluetoothDevice>>(emptyList()) }
    var choosing by remember { mutableStateOf(false) }
    var pendingPermissionAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val deniedMessage = stringResource(Res.string.nothing_permission_denied)

    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                pendingPermissionAction?.invoke()
            } else {
                backend.report(deniedMessage)
            }
            pendingPermissionAction = null
        }

    fun ensureBluetoothPermission(action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
        ) {
            pendingPermissionAction = action
            permissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            action()
        }
    }

    fun refreshDevices() {
        try {
            devices = backend.pairedDevices()
        } catch (e: Exception) {
            backend.report("Bluetooth: ${e.message}")
        }
    }

    fun connectConfiguredDevice() {
        backend.bondedByAddress(deviceAddress)?.let(backend::connect)
            ?: backend.report("Configured Bluetooth device is not paired")
    }

    LaunchedEffect(deviceAddress) {
        if (deviceAddress.isNotBlank()) ensureBluetoothPermission(::connectConfiguredDevice)
    }
    DisposableEffect(backend) {
        onDispose { backend.close() }
    }

    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(Res.string.nothing_section_device), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (deviceAddress.isBlank()) {
            Text(stringResource(Res.string.nothing_no_configured_device))
        } else {
            Text("${deviceName.ifBlank { deviceAddress }}\n$deviceAddress")
            Text(
                stringResource(
                    when {
                        state.connected -> Res.string.nothing_status_connected
                        state.connecting -> Res.string.nothing_status_connecting
                        else -> Res.string.nothing_status_disconnected
                    },
                ),
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    ensureBluetoothPermission {
                        refreshDevices()
                        choosing = true
                    }
                },
            ) { Text(stringResource(Res.string.nothing_choose_device)) }
            if (deviceAddress.isNotBlank()) {
                OutlinedButton(
                    onClick = {
                        backend.disconnect()
                        deviceAddress = ""
                        deviceName = ""
                        preferences.edit().remove("device_address").remove("device_name").apply()
                    },
                ) { Text(stringResource(Res.string.nothing_forget_device)) }
                OutlinedButton(
                    enabled = !state.connecting && !state.connected,
                    onClick = { ensureBluetoothPermission(::connectConfiguredDevice) },
                ) { Text(stringResource(Res.string.nothing_reconnect)) }
            }
        }
        if (choosing) {
            if (devices.isEmpty()) Text(stringResource(Res.string.nothing_no_devices))
            devices.forEach { device ->
                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        deviceAddress = device.address
                        deviceName = device.name ?: device.address
                        preferences.edit().putString("device_address", deviceAddress).putString("device_name", deviceName).apply()
                        choosing = false
                        ensureBluetoothPermission { backend.connect(device) }
                    },
                ) { Text("${device.name ?: device.address}\n${device.address}") }
            }
        }
        OutlinedButton(
            enabled = state.connected || state.connecting,
            onClick = backend::disconnect,
        ) { Text(stringResource(Res.string.nothing_disconnect)) }

        Spacer(Modifier.height(8.dp))
        Text(stringResource(Res.string.nothing_section_commands), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(stringResource(Res.string.nothing_test_hint))
        nothingCommands.forEach { command ->
            OutlinedButton(
                enabled = state.connected,
                onClick = { backend.send(command.code, command.payload) },
            ) { Text(stringResource(command.label)) }
        }
        SelectionContainer {
            Text(
                state.log.joinToString("\n"),
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(vertical = 8.dp),
            )
        }
    }
}
