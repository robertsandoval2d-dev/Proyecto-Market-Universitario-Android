package com.market.univpe.feature.chatbot.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.market.univpe.R
import com.market.univpe.feature.chatbot.domain.models.BusinessGateReason

@Composable
fun BusinessGateCard(
    reason: BusinessGateReason,
    onGoToBusinessClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onGoToBusinessClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(
            text = when (reason) {
                BusinessGateReason.NO_BUSINESS -> stringResource(R.string.chatbot_gate_no_business)
                BusinessGateReason.SUSPENDED -> stringResource(R.string.chatbot_gate_suspended)
            },
            style = MaterialTheme.typography.labelLarge
        )
    }
}
