package com.example.familibalance.feature.child.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.data.model.CashoutRequest
import com.example.familibalance.data.model.CashoutStatus
import com.example.familibalance.ui.components.AppDialog
import com.example.familibalance.ui.theme.AccentColor
import com.example.familibalance.ui.theme.GlassBackground
import com.example.familibalance.ui.theme.GlassCardShape
import com.example.familibalance.ui.theme.PenaltyRed
import com.example.familibalance.ui.theme.StatusYellow
import com.example.familibalance.ui.theme.TextPrimary
import com.example.familibalance.ui.theme.TextSecondary
import com.example.familibalance.ui.theme.glassCard
import com.example.familibalance.util.cashoutCommentDisplay
import com.example.familibalance.util.currencyString

/**
 * Компактные баннеры активных заявок на вывод под карточкой баланса.
 * Пустое состояние на главной не показывается — оно только шумит.
 */
@Composable
fun CashoutStatusSection(
    cashoutRequests: List<CashoutRequest>,
    onDismissRejected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val active = cashoutRequests.filter {
        it.status == CashoutStatus.PENDING || it.status == CashoutStatus.REJECTED
    }
    if (active.isEmpty()) return

    var reasonDialogRequest by remember { mutableStateOf<CashoutRequest?>(null) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        active.forEach { request ->
            val isRejected = request.status == CashoutStatus.REJECTED
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassCard(),
                shape = GlassCardShape,
                colors = CardDefaults.cardColors(
                    containerColor = if (isRejected) {
                        PenaltyRed.copy(alpha = 0.10f)
                    } else {
                        GlassBackground
                    }
                ),
                border = BorderStroke(
                    1.dp,
                    if (isRejected) PenaltyRed.copy(alpha = 0.45f) else StatusYellow.copy(alpha = 0.35f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currencyString(R.string.child_cashout_amount, request.amount),
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (request.comment.isNotBlank()) {
                            Text(
                                text = stringResource(
                                    R.string.child_cashout_comment,
                                    cashoutCommentDisplay(request.comment)
                                ),
                                color = TextSecondary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    if (isRejected) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = stringResource(R.string.child_cashout_rejected),
                                color = PenaltyRed,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.child_cashout_why),
                                color = AccentColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable { reasonDialogRequest = request }
                            )
                        }
                    } else {
                        Surface(
                            color = StatusYellow.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, StatusYellow.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.child_cashout_waiting),
                                color = StatusYellow,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }

    reasonDialogRequest?.let { request ->
        AppDialog(
            onDismissRequest = { reasonDialogRequest = null },
            title = {
                Text(
                    stringResource(R.string.child_cashout_rejected),
                    color = PenaltyRed
                )
            },
            text = {
                Text(
                    text = request.rejectReason.orEmpty().ifBlank {
                        stringResource(R.string.admin_reject_default_reason)
                    },
                    color = TextPrimary,
                    fontSize = 15.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDismissRejected(request.id)
                        reasonDialogRequest = null
                    }
                ) {
                    Text(stringResource(R.string.child_cashout_reason_ok))
                }
            }
        )
    }
}
