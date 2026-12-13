package com.example.familibalance.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.currentStateAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.familibalance.BuildConfig
import com.example.familibalance.MainViewModel
import com.example.familibalance.R
import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.data.supabase.ProfileSync
import com.example.familibalance.ui.components.GameButton
import com.example.familibalance.ui.components.GameButtonVariant
import com.example.familibalance.ui.components.GameIcon
import com.example.familibalance.ui.components.GameIconType
import com.example.familibalance.ui.theme.CloudAvatar
import com.example.familibalance.viewmodel.PendingRequestsViewModel
import com.example.familibalance.viewmodel.PendingState

private val PendingTextPrimary = Color(0xFFE2E8F0)
private val PendingTextSecondary = Color(0xFF94A3B8)
private val PendingLime = Color(0xFFA3E635)
private val PendingRed = Color(0xFFEF4444)

/**
 * Экран ожидания подтверждения родителем.
 * Каждые 5 секунд опрашивает family_profiles: как только status станет "active" —
 * обновляет локальный профиль и вызывает [onApproved] (переход в ChildRoute).
 */
@Composable
fun PendingRequestScreen(
    child: ChildProfileState,
    mainViewModel: MainViewModel,
    onApproved: () -> Unit,
    syncFailed: Boolean = false,
    onRetrySync: (() -> Unit)? = null
) {
    // MVI: вся логика polling/backoff — в PendingRequestsViewModel.
    // UI только транслирует lifecycle и реагирует на State.
    val pendingVm: PendingRequestsViewModel = viewModel { PendingRequestsViewModel(mainViewModel) }
    val pendingState by pendingVm.state.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current
    val lifecycleState by lifecycleOwner.lifecycle.currentStateAsState()
    LaunchedEffect(lifecycleState) {
        if (lifecycleState.isAtLeast(Lifecycle.State.RESUMED)) {
            pendingVm.onResume(child)
        } else {
            pendingVm.onPause()
        }
    }
    LaunchedEffect(pendingState) {
        if (pendingState is PendingState.Approved) onApproved()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CloudAvatar(avatarId = child.avatar, size = 64.dp)
        Spacer(modifier = Modifier.height(16.dp))
        GameIcon(icon = GameIconType.Hourglass, tint = PendingLime, size = 40.dp)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.pending_title),
            color = PendingLime,
            fontSize = 18.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 2.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.pending_waiting_name, child.name),
            color = PendingTextPrimary,
            fontSize = 15.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.pending_hint),
            color = PendingTextSecondary,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )
        if (syncFailed) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.pending_sync_error),
                color = PendingRed,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
            // В DEBUG показываем ответ сервера: без него невозможно отличить
            // RLS-политику (42501) от отсутствующей RPC или выключенного
            // Anonymous Sign-Ins.
            if (BuildConfig.DEBUG) {
                val detail = ProfileSync.lastPendingRegistrationError
                if (!detail.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "[DEBUG] $detail",
                        color = PendingTextSecondary,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
            if (onRetrySync != null) {
                Spacer(modifier = Modifier.height(12.dp))
                GameButton(
                    text = stringResource(R.string.pending_retry),
                    icon = GameIconType.Refresh,
                    variant = GameButtonVariant.Electric,
                    onClick = onRetrySync
                )
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.pending_checking),
            color = PendingTextSecondary,
            fontSize = 12.sp
        )
    }
}
