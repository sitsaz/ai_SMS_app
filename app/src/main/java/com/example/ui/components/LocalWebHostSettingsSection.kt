package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.localization.DateUtils
import com.example.core.localization.LocalIsPersian
import com.example.core.localization.LocalStrings
import com.example.core.webhost.WebHostStatus
import com.example.core.webhost.WebHostUtils
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun LocalWebHostSettingsSection(
    webHostStatus: WebHostStatus,
    savedPort: Int,
    savedPin: String,
    savedAllowLan: Boolean,
    onToggleServer: (enable: Boolean, port: Int, allowLan: Boolean, pin: String) -> Unit,
    onSavePort: (Int) -> Unit,
    onSavePin: (String) -> Unit,
    onRegeneratePin: () -> Unit,
    onSaveAllowLan: (Boolean) -> Unit
) {
    val strings = LocalStrings.current
    val isPersian = LocalIsPersian.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    var portInput by remember(savedPort) { mutableStateOf(savedPort.toString()) }
    var pinInput by remember(savedPin) { mutableStateOf(savedPin) }
    var showPin by remember { mutableStateOf(false) }

    LaunchedEffect(savedPin) {
        if (savedPin.isNotBlank() && pinInput != savedPin) {
            pinInput = savedPin
        }
    }

    val parsedPort = portInput.toIntOrNull()
    val portError = parsedPort == null || !WebHostUtils.isValidPort(parsedPort)
    val pinError = pinInput.isNotBlank() && !WebHostUtils.isValidPin(pinInput)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Dns,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = strings.sectionWebHost,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (webHostStatus.isRunning) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    }
                ) {
                    Text(
                        text = if (webHostStatus.isRunning) strings.webHostStatusRunning else strings.webHostStatusStopped,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (webHostStatus.isRunning) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = strings.webHostSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(strings.webHostEnableToggle, style = MaterialTheme.typography.titleSmall)
                    if (webHostStatus.isRunning) {
                        Text(
                            text = "${strings.webHostActiveConnections}: ${DateUtils.formatNumber(webHostStatus.activeRequests, isPersian)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Switch(
                    checked = webHostStatus.isRunning,
                    onCheckedChange = { wantOn ->
                        if (wantOn) {
                            val targetPort = parsedPort?.takeIf { WebHostUtils.isValidPort(it) } ?: savedPort
                            val effectivePin = pinInput.trim().takeIf { WebHostUtils.isValidPin(it) }
                                ?: savedPin.takeIf { WebHostUtils.isValidPin(it) }
                                ?: WebHostUtils.generateSecurePin(6)
                            if (portInput != targetPort.toString()) portInput = targetPort.toString()
                            if (pinInput != effectivePin) pinInput = effectivePin
                            onSavePort(targetPort)
                            onSavePin(effectivePin)
                            onToggleServer(true, targetPort, savedAllowLan, effectivePin)
                        } else {
                            onToggleServer(false, savedPort, savedAllowLan, savedPin)
                        }
                    },
                    modifier = Modifier.testTag("web_host_enable_switch")
                )
            }

            AnimatedVisibility(visible = webHostStatus.isRunning && webHostStatus.urls.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = strings.webHostUrlLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    webHostStatus.urls.forEachIndexed { idx, url ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = url,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(url))
                                        Toast.makeText(context, strings.webHostUrlCopiedToast, Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.testTag("web_host_copy_url_$idx")
                                ) {
                                    Icon(
                                        Icons.Default.ContentCopy,
                                        contentDescription = strings.webHostCopyUrl,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                            )
                                        }
                                    },
                                    modifier = Modifier.testTag("web_host_open_url_$idx")
                                ) {
                                    Icon(
                                        Icons.Default.OpenInBrowser,
                                        contentDescription = strings.webHostOpenBrowser,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }

            webHostStatus.lastError?.takeIf { it.isNotBlank() }?.let { err ->
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                OutlinedTextField(
                    value = portInput,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(5)
                        portInput = digits
                        digits.toIntOrNull()?.takeIf { WebHostUtils.isValidPort(it) }?.let { valid ->
                            onSavePort(valid)
                        }
                    },
                    label = { Text(strings.webHostPortLabel) },
                    isError = portError,
                    supportingText = if (portError) {
                        { Text(strings.webHostPortError) }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(0.42f)
                        .testTag("web_host_port_input")
                )

                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { raw ->
                        val clean = raw.take(24)
                        pinInput = clean
                        if (WebHostUtils.isValidPin(clean)) onSavePin(clean)
                    },
                    label = { Text(strings.webHostPinLabel) },
                    placeholder = { Text(strings.webHostPinHint) },
                    isError = pinError,
                    singleLine = true,
                    visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPin = !showPin }) {
                            Icon(
                                imageVector = if (showPin) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = strings.webHostPinLabel
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(0.58f)
                        .testTag("web_host_pin_input")
                )
            }

            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onRegeneratePin()
                        showPin = true
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("web_host_regen_pin_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.webHostRegeneratePin)
                }
                FilledTonalButton(
                    onClick = {
                        val toCopy = pinInput.ifBlank { savedPin }
                        if (toCopy.isNotBlank()) {
                            clipboard.setText(AnnotatedString(toCopy))
                            Toast.makeText(context, strings.webHostPinCopiedToast, Toast.LENGTH_SHORT).show()
                        }
                    },
                    enabled = pinInput.isNotBlank() || savedPin.isNotBlank(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("web_host_copy_pin_button")
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.copyToClipboard)
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(strings.webHostAllowLanToggle, style = MaterialTheme.typography.titleSmall)
                    Text(
                        strings.webHostAllowLanSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = savedAllowLan,
                    onCheckedChange = { allow ->
                        onSaveAllowLan(allow)
                        if (webHostStatus.isRunning) {
                            val targetPort = parsedPort?.takeIf { WebHostUtils.isValidPort(it) } ?: savedPort
                            val effectivePin = pinInput.trim().takeIf { WebHostUtils.isValidPin(it) } ?: savedPin
                            onToggleServer(true, targetPort, allow, effectivePin)
                        }
                    },
                    modifier = Modifier.testTag("web_host_allow_lan_switch")
                )
            }

            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = strings.webHostSecurityNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = strings.webHostFutureNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
