package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.PaymentConstants
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentRequest
import com.example.data.model.PaymentStatus
import com.example.ui.UiState
import com.example.ui.theme.BkashPink
import com.example.ui.theme.NagadOrange
import com.example.ui.theme.StatusApproved
import com.example.ui.theme.StatusApprovedBg
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusPendingBg
import com.example.ui.theme.StatusRejected
import com.example.ui.theme.StatusRejectedBg

@Composable
fun PaymentsTab(
    incomingPaymentsState: UiState<List<PaymentRequest>>,
    myPaymentsState: UiState<List<PaymentRequest>>,
    onApprove: (PaymentRequest) -> Unit,
    onReject: (PaymentRequest) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedSubTab by remember { mutableIntStateOf(0) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(20.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "অফিশিয়াল পেমেন্ট নম্বরসমূহ",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Text(
                            text = "অন্য কেউ আপনার নোট ডাউনলোড করতে চাইলে নিচের বিকাশ বা নগদ নম্বরে পেমেন্ট করে TrxID পাঠাবে। আপনি অনুমোদন করলেই তার ডাউনলোড বাটন চালু হবে।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        PaymentNumberRow(
                            title = "বিকাশ (bKash Personal)",
                            number = PaymentConstants.BKASH_NUMBER,
                            accent = BkashPink,
                            selected = true,
                            onSelect = { copyToClipboard(context, "bKash", PaymentConstants.BKASH_NUMBER) },
                            onCopy = { copyToClipboard(context, "bKash", PaymentConstants.BKASH_NUMBER) }
                        )
                        PaymentNumberRow(
                            title = "নগদ (Nagad Personal)",
                            number = PaymentConstants.NAGAD_NUMBER,
                            accent = NagadOrange,
                            selected = true,
                            onSelect = { copyToClipboard(context, "Nagad", PaymentConstants.NAGAD_NUMBER) },
                            onCopy = { copyToClipboard(context, "Nagad", PaymentConstants.NAGAD_NUMBER) }
                        )
                    }
                }
            }

            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedSubTab == 0,
                        onClick = { selectedSubTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("tab_incoming_payments")
                    ) {
                        Text("আগত পেমেন্ট (যাচাই)")
                    }
                    SegmentedButton(
                        selected = selectedSubTab == 1,
                        onClick = { selectedSubTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("tab_my_payments")
                    ) {
                        Text("আমার পেমেন্ট")
                    }
                }
            }

            val activeState = if (selectedSubTab == 0) incomingPaymentsState else myPaymentsState
            when (activeState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                        ) {
                            Text(
                                text = activeState.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
                is UiState.Success -> {
                    if (activeState.data.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(18.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = if (selectedSubTab == 0)
                                            "এখনো কোনো পেমেন্ট যাচাইয়ের অনুরোধ আসেনি"
                                        else
                                            "আপনি এখনো কোনো নোটের জন্য পেমেন্ট পাঠাননি",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(activeState.data, key = { it.id }) { request ->
                            PaymentRequestCard(
                                request = request,
                                isIncomingOwnerView = selectedSubTab == 0,
                                onApprove = { onApprove(request) },
                                onReject = { onReject(request) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentRequestCard(
    request: PaymentRequest,
    isIncomingOwnerView: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val method = PaymentMethod.fromRaw(request.method)
    val status = PaymentStatus.fromRaw(request.status)
    val methodColor = if (method == PaymentMethod.BKASH) BkashPink else NagadOrange

    val (statusBg, statusFg) = when (status) {
        PaymentStatus.APPROVED -> StatusApprovedBg to StatusApproved
        PaymentStatus.PENDING -> StatusPendingBg to StatusPending
        PaymentStatus.REJECTED -> StatusRejectedBg to StatusRejected
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = methodColor.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(50.dp)
                ) {
                    Text(
                        text = "${method.displayName} • ৳${request.amountBdt}",
                        style = MaterialTheme.typography.labelMedium,
                        color = methodColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Surface(color = statusBg, shape = RoundedCornerShape(50.dp)) {
                    Text(
                        text = status.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = request.fileName,
                style = MaterialTheme.typography.titleMedium
            )

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (isIncomingOwnerView) {
                    Text(
                        text = "ক্রেতা: ${request.buyerName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "প্রেরক নম্বর: ${request.senderNumber}  →  প্রাপক: ${request.receiverNumber}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "TrxID: ${request.transactionId}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                if (request.note.isNotBlank()) {
                    Text(
                        text = "নোট: ${request.note}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isIncomingOwnerView && status == PaymentStatus.PENDING) {
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onReject,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("reject_payment_${request.id}")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("বাতিল")
                    }
                    Button(
                        onClick = onApprove,
                        colors = ButtonDefaults.buttonColors(containerColor = StatusApproved),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(48.dp)
                            .testTag("approve_payment_${request.id}")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("অনুমোদন ও আনলক")
                    }
                }
            }
        }
    }
}
