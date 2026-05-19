package com.webgrip.kotlin.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Suppress("FunctionName")
@Composable
@Preview
fun App() {
    MaterialTheme {
        val store = remember { FintechWorkbenchStore() }
        val scope = rememberCoroutineScope()
        val state = store.state

        Surface {
            Column(
                modifier =
                    Modifier
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .safeContentPadding()
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Fintech Workbench")
                Text("${getPlatform().name} client for the local payments API")

                OutlinedTextField(
                    value = state.baseUrl,
                    onValueChange = store::updateBaseUrl,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Base URL") },
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = store::useLocalhost) {
                        Text("Localhost")
                    }
                    Button(onClick = store::useAndroidEmulator) {
                        Text("Android emulator")
                    }
                }

                OutlinedTextField(
                    value = state.debtorAccountId,
                    onValueChange = store::updateDebtorAccountId,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Debtor account ID") },
                )
                OutlinedTextField(
                    value = state.creditorAccountId,
                    onValueChange = store::updateCreditorAccountId,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Creditor account ID") },
                )
                OutlinedTextField(
                    value = state.amount,
                    onValueChange = store::updateAmount,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Amount") },
                )
                OutlinedTextField(
                    value = state.currency,
                    onValueChange = store::updateCurrency,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Currency") },
                )
                OutlinedTextField(
                    value = state.idempotencyKey,
                    onValueChange = store::updateIdempotencyKey,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Idempotency key") },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = store::refreshIdempotencyKey) {
                        Text("New key")
                    }
                    Button(onClick = {
                        scope.launch {
                            store.checkHealth()
                        }
                    }) {
                        Text("Health")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        scope.launch {
                            store.createPayment()
                        }
                    }) {
                        Text("Create payment")
                    }
                    Button(onClick = {
                        scope.launch {
                            store.fetchPayment()
                        }
                    }) {
                        Text("Fetch payment")
                    }
                }

                OutlinedTextField(
                    value = state.paymentId,
                    onValueChange = store::updatePaymentId,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Payment ID") },
                )

                Spacer(modifier = Modifier.height(8.dp))
                Text(if (state.isBusy) "Working..." else state.statusMessage)

                state.latestPayment?.let { payment ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text("Latest payment: ${payment.id.value}")
                            Text("Status: ${payment.status}")
                            Text("Amount: ${payment.amount.value} ${payment.currency.value}")
                        }
                    }
                }

                if (state.activityLog.isNotEmpty()) {
                    Text("Activity")
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            state.activityLog.forEachIndexed { index, entry ->
                                if (index > 0) {
                                    HorizontalDivider()
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(entry.action)
                                    Text(entry.detail)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
