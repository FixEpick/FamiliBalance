package com.example.familibalance.feature.child

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.familibalance.R
import com.example.familibalance.data.model.QuestFrequency

/** Подпись частоты для встроенных квестов. */
@Composable
internal fun builtInFreqBadge(frequency: QuestFrequency): String = when (frequency) {
    QuestFrequency.DAILY -> stringResource(R.string.freq_daily)
    QuestFrequency.WEEKLY -> stringResource(R.string.freq_weekly)
    QuestFrequency.ONCE -> stringResource(R.string.freq_once)
}
