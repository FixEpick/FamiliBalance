package com.example.familibalance.feature.child.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.ui.theme.*
import com.example.familibalance.ui.components.appOutlinedFieldColorsNeon
import com.example.familibalance.MainViewModel
import com.example.familibalance.viewmodel.actions.*

/**
 * Сворачиваемая панель отладки «🛠 Пульт тестирования» — показывается
 * ТОЛЬКО для встроенного тестового профиля (child.isSandbox == true).
 * Все действия локальны: push в Supabase для sandbox пропускается
 * в FamilyRepositoryImpl.pushChildProfile.
 */
@Composable
fun SandboxDebugPanel(
    child: ChildProfileState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    var levelXpInput by remember { mutableStateOf("") }
    var moneyInput by remember { mutableStateOf("") }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = GlassCardShape,
        colors = CardDefaults.cardColors(containerColor = GlassBackground),
        border = BorderStroke(1.dp, LocalAppPalette.current.primaryNeon.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Заголовок-аккордеон
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .let { m ->
                        // Клик по всей строке разворачивает/сворачивает панель
                        m
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.sandbox_panel_title),
                    color = LocalAppPalette.current.primaryNeon,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { expanded = !expanded }) {
                    Text(
                        text = if (expanded) "▲" else "▼",
                        color = TextSecondary,
                        fontSize = 14.sp
                    )
                }
            }

            if (expanded) {
                Spacer(modifier = Modifier.height(8.dp))

                // ===== Блок 1: уровень и XP =====
                Text(
                    text = stringResource(R.string.sandbox_level_section),
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SandboxSmallButton(
                        text = stringResource(R.string.sandbox_btn_level_plus1),
                        onClick = { viewModel.sandboxAddLevels(child.id, 1) }
                    )
                    SandboxSmallButton(
                        text = stringResource(R.string.sandbox_btn_level_plus10),
                        onClick = { viewModel.sandboxAddLevels(child.id, 10) }
                    )
                    SandboxSmallButton(
                        text = stringResource(R.string.sandbox_btn_level_reset),
                        onClick = { viewModel.sandboxResetLevel(child.id) }
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = levelXpInput,
                        onValueChange = { levelXpInput = it.filter(Char::isDigit) },
                        placeholder = { Text(stringResource(R.string.sandbox_number_hint), fontSize = 12.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = appOutlinedFieldColorsNeon(),
                        modifier = Modifier.weight(1f)
                    )
                    SandboxSmallButton(
                        text = stringResource(R.string.sandbox_btn_add_levels),
                        onClick = {
                            levelXpInput.toIntOrNull()?.let { viewModel.sandboxAddLevels(child.id, it) }
                        }
                    )
                    SandboxSmallButton(
                        text = stringResource(R.string.sandbox_btn_add_xp),
                        onClick = {
                            levelXpInput.toIntOrNull()?.let { viewModel.sandboxAddXp(child.id, it) }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // ===== Блок 2: баланс =====
                Text(
                    text = stringResource(R.string.sandbox_balance_section),
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SandboxSmallButton(
                        text = stringResource(R.string.sandbox_btn_money_plus1k),
                        onClick = { viewModel.sandboxAddMoney(child.id, 1_000) }
                    )
                    SandboxSmallButton(
                        text = stringResource(R.string.sandbox_btn_money_plus50k),
                        onClick = { viewModel.sandboxAddMoney(child.id, 50_000) }
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = moneyInput,
                        onValueChange = { moneyInput = it.filter(Char::isDigit) },
                        placeholder = { Text(stringResource(R.string.sandbox_money_hint), fontSize = 12.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = appOutlinedFieldColorsNeon(),
                        modifier = Modifier.weight(1f)
                    )
                    SandboxSmallButton(
                        text = stringResource(R.string.sandbox_btn_add_money),
                        onClick = {
                            moneyInput.toIntOrNull()?.let { viewModel.sandboxAddMoney(child.id, it) }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SandboxSmallButton(text: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        border = BorderStroke(1.dp, LocalAppPalette.current.primaryNeon.copy(alpha = 0.5f)),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = LocalAppPalette.current.primaryNeon
        ),
        shape = RoundedCornerShape(8.dp),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        modifier = Modifier.height(32.dp)
    ) {
        Text(text = text, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
