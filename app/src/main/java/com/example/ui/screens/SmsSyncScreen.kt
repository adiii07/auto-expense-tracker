package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import com.example.data.BankFilterManager

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmsSyncScreen(
    isScanning: Boolean,
    scanCount: Int,
    lastStatusMessage: String?,
    onScanInbox: () -> Unit,
    onSimulateSms: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var testSmsText by remember { mutableStateOf("") }

    // Bank Sender Filter States
    var isBankFilterEnabled by remember { mutableStateOf(BankFilterManager.isFilterEnabled(context)) }
    var selectedBankIds by remember { mutableStateOf(BankFilterManager.getSelectedBankIds(context)) }
    var customBankInput by remember { mutableStateOf("") }
    var customKeywords by remember { mutableStateOf(BankFilterManager.getCustomBankKeywords(context)) }

    // Permission state check
    var hasSmsPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
        )
    }

    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasSmsPermission = (results[Manifest.permission.READ_SMS] == true || ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED)
        hasNotificationPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            (results[Manifest.permission.POST_NOTIFICATIONS] == true || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)
        } else true
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Permissions Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Sms, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Auto SMS Reader Permissions",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // SMS Status
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (hasSmsPermission) Icons.Default.CheckCircle else Icons.Default.Warning,
                        contentDescription = null,
                        tint = if (hasSmsPermission) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (hasSmsPermission) "SMS Read/Receive: Granted" else "SMS Read/Receive: Not Granted",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Notification Status
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (hasNotificationPermission) Icons.Default.CheckCircle else Icons.Default.Warning,
                        contentDescription = null,
                        tint = if (hasNotificationPermission) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (hasNotificationPermission) "Uncategorised Alerts: Granted" else "Uncategorised Alerts: Not Granted",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                if (!hasSmsPermission || !hasNotificationPermission) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            val perms = mutableListOf(
                                Manifest.permission.READ_SMS,
                                Manifest.permission.RECEIVE_SMS
                            )
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                perms.add(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            permissionLauncher.launch(perms.toTypedArray())
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Grant Required Permissions")
                    }
                }
            }
        }

        // Bank Sender Selection Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.AccountBalance, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Bank Sender Filters",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Switch(
                        checked = isBankFilterEnabled,
                        onCheckedChange = { enabled ->
                            isBankFilterEnabled = enabled
                            BankFilterManager.setFilterEnabled(context, enabled)
                        }
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = if (isBankFilterEnabled)
                        "Select which bank SMS chats to read (e.g. JX-SBIBNK-S, AX-AXISBK-S). Only selected banks will be parsed."
                    else
                        "Bank sender filter is disabled. All financial SMS will be read regardless of bank sender code.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (isBankFilterEnabled) {
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Supported Bank Senders:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        BankFilterManager.DEFAULT_BANKS.forEach { bank ->
                            val isSelected = selectedBankIds.contains(bank.id)
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    val newSet = if (isSelected) {
                                        selectedBankIds - bank.id
                                    } else {
                                        selectedBankIds + bank.id
                                    }
                                    selectedBankIds = newSet
                                    BankFilterManager.setSelectedBankIds(context, newSet)
                                },
                                label = { Text("${bank.id} (${bank.senderPrefix})") },
                                leadingIcon = if (isSelected) {
                                    { Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null
                            )
                        }
                    }

                    if (customKeywords.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Custom Bank Sender Keywords:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            customKeywords.forEach { kw ->
                                SuggestionChip(
                                    onClick = {
                                        val updated = customKeywords - kw
                                        customKeywords = updated
                                        BankFilterManager.setCustomBankKeywords(context, updated)
                                    },
                                    label = { Text("$kw ✕") }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = customBankInput,
                            onValueChange = { customBankInput = it },
                            label = { Text("Add Custom Bank Sender/Keyword") },
                            placeholder = { Text("e.g. MYBANK") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        IconButton(
                            onClick = {
                                val trimmed = customBankInput.trim().uppercase()
                                if (trimmed.isNotBlank() && !customKeywords.contains(trimmed)) {
                                    val updated = customKeywords + trimmed
                                    customKeywords = updated
                                    BankFilterManager.setCustomBankKeywords(context, updated)
                                    customBankInput = ""
                                }
                            }
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add custom bank keyword")
                        }
                    }
                }
            }
        }

        // Scan Inbox Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Sync, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Scan Device SMS Inbox", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Reads your device's SMS inbox for past bank, UPI, card, and subscription payment SMS messages.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = onScanInbox,
                    enabled = !isScanning,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Scanning Device Inbox...")
                    } else {
                        Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Scan Past SMS Messages")
                    }
                }
            }
        }

        // SMS Simulator / Test Bench Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("SMS Parser & Alert Simulator", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Test auto-categorisation & uncategorised notifications with real sample Indian SMS templates:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Template Chips
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SuggestionChip(
                        onClick = {
                            testSmsText = "INR 2011.00 debited\nA/c no. XX5576\n02-08-26, 10:47:41\nUPI/P2A/212206133709/SIVA KUMARI VALLABH\nNot you? SMS BLOCKUPI Cust ID to 919951860002\nAxis Bank"
                        },
                        label = { Text("Axis Debit: Siva Kumari Vallabh ₹2011") }
                    )

                    SuggestionChip(
                        onClick = {
                            testSmsText = "Dear UPI User, your A/c XXXXXX6177-credited by Rs.50.00 on 05-08-26 transfer from ADITYA VASANT  NAMBIDI Ref No 621755642536 -SBI"
                        },
                        label = { Text("SBI Credit: Aditya Vasant Nambidi ₹50") }
                    )

                    SuggestionChip(
                        onClick = {
                            testSmsText = "Paid Rs 500.00 to RAHUL SHARMA via UPI ref 432198. JX-SBIBNK-S A/c **4321 debited."
                        },
                        label = { Text("Person: Rahul Sharma (SBI)") }
                    )

                    SuggestionChip(
                        onClick = {
                            testSmsText = "Transferred INR 1,200.00 to Priya Patel via VPA priya.patel@okaxis AX-AXISBK-S"
                        },
                        label = { Text("Person: Priya Patel (Axis)") }
                    )

                    SuggestionChip(
                        onClick = {
                            testSmsText = "Paid Rs. 340.00 to Swiggy via UPI ref 432198. JX-SBIBNK-S"
                        },
                        label = { Text("Swiggy UPI ₹340") }
                    )

                    SuggestionChip(
                        onClick = {
                            testSmsText = "Spent Rs 1,499.00 on HDFC Credit Card xx8899 at Amazon India. VM-HDFCBK"
                        },
                        label = { Text("HDFC Amazon ₹1499") }
                    )

                    SuggestionChip(
                        onClick = {
                            testSmsText = "INR 649.00 auto-debited from A/c **4321 for Netflix subscription. AD-ICICIB"
                        },
                        label = { Text("Netflix Auto-Debit ₹649") }
                    )

                    SuggestionChip(
                        onClick = {
                            testSmsText = "Debited Rs 250.00 via UPI to CHAI CORNER INDIRANAGAR. Ref: 981273."
                        },
                        label = { Text("Uncategorised Vendor ₹250") }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = testSmsText,
                    onValueChange = { testSmsText = it },
                    label = { Text("Type or Paste SMS Text") },
                    placeholder = { Text("e.g. Paid Rs 500 to Zomato via UPI...") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        if (testSmsText.isNotBlank()) {
                            onSimulateSms(testSmsText)
                        }
                    },
                    enabled = testSmsText.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Parse & Process SMS Test", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Status Card
        if (!lastStatusMessage.isNullOrBlank()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Text(
                    text = lastStatusMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}
