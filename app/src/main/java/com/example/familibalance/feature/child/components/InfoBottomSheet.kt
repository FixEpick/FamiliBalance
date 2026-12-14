package com.example.familibalance.feature.child.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.ui.components.AppBottomSheet
import com.example.familibalance.ui.theme.AccentColor
import com.example.familibalance.ui.theme.AccentOnColor
import com.example.familibalance.ui.theme.GlassBackground
import com.example.familibalance.ui.theme.GlassStroke
import com.example.familibalance.ui.theme.LocalAppPalette
import com.example.familibalance.ui.theme.SpaceBgStart
import com.example.familibalance.ui.theme.TextSecondary

/**
 * Единое окно «Информация» с двумя вкладками:
 * [Правила | Тарифы и награды]. Заменяет отдельные кнопки
 * «Свиток правил» и «Экономика» на главном экране — открывается
 * по иконке ? в шапке.
 *
 * Обёртка шторки — общий [AppBottomSheet]: единые фон, ручка,
 * затемнение и отступы с остальными шторками приложения.
 */
@Composable
fun InfoBottomSheet(
    child: ChildProfileState,
    onDismissRequest: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    AppBottomSheet(onDismissRequest = onDismissRequest) {
        // Переключатель вкладок
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(GlassBackground)
                .border(1.dp, GlassStroke, RoundedCornerShape(50))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                0 to R.string.info_sheet_tab_rules,
                1 to R.string.info_sheet_tab_economy
            ).forEach { (index, labelRes) ->
                val selected = selectedTab == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (selected) LocalAppPalette.current.primaryNeon
                            else Color.Transparent
                        )
                        .clickable { selectedTab = index }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(labelRes),
                        color = if (selected) SpaceBgStart else TextSecondary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
        ) {
            when (selectedTab) {
                0 -> Column(
                    modifier = Modifier
                        // fillMaxWidth, а не fillMaxSize: иначе короткий текст
                        // прижимался к верхнему краю блока.
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(top = 4.dp, bottom = 4.dp)
                ) {
                    RulesSheetContent(
                        wardrobeReward = child.wardrobeReward,
                        roomReward = child.roomReward
                    )
                }
                else -> EconomySheetContent(child = child)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onDismissRequest,
            colors = ButtonDefaults.buttonColors(
                containerColor = AccentColor,
                contentColor = AccentOnColor
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                stringResource(R.string.rules_understood),
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }
    }
}
