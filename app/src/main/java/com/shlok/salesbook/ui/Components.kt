package com.shlok.salesbook.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shlok.salesbook.data.PaymentMode
import com.shlok.salesbook.data.Totals
import com.shlok.salesbook.ui.theme.CashBg
import com.shlok.salesbook.ui.theme.CashColor
import com.shlok.salesbook.ui.theme.OnlineBg
import com.shlok.salesbook.ui.theme.OnlineColor
import com.shlok.salesbook.util.rupees

@Composable
fun PaymentTag(mode: PaymentMode, modifier: Modifier = Modifier) {
    val (fg, bg, label) = when (mode) {
        PaymentMode.CASH -> Triple(CashColor, CashBg, "Cash")
        PaymentMode.ONLINE -> Triple(OnlineColor, OnlineBg, "Online")
    }
    Text(
        label,
        color = fg,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier
            .background(bg, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 3.dp),
    )
}

/** The three totals at the foot of a page: overall, cash and online. */
@Composable
fun TotalsCard(totals: Totals, modifier: Modifier = Modifier, title: String = "Total sale") {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        rupees(totals.total),
                        color = Color.White,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    "${totals.count} ${if (totals.count == 1) "sale" else "sales"}",
                    color = Color.White.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.25f))
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TotalPill("Cash", totals.cash, Modifier.weight(1f))
                TotalPill("Online", totals.online, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun TotalPill(label: String, value: Double, modifier: Modifier) {
    Column(
        modifier
            .background(Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(label, color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp)
        Text(rupees(value), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}

/** Small cash/online split line used in history cards. */
@Composable
fun SplitLine(cash: Double, online: Double) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Cash ${rupees(cash)}", color = CashColor, style = MaterialTheme.typography.bodyMedium)
        Text("Online ${rupees(online)}", color = OnlineColor, style = MaterialTheme.typography.bodyMedium)
    }
}
