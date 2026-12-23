package com.madblocker.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madblocker.R
import com.madblocker.data.model.ProtectionState
import com.madblocker.ui.components.HalftoneBackdrop
import com.madblocker.ui.components.MadBlockerHeader
import com.madblocker.ui.components.PowerButtonCapsule
import com.madblocker.ui.components.StatCard
import com.madblocker.ui.theme.MbError
import com.madblocker.ui.theme.MbTealAccent
import com.madblocker.ui.theme.MbWarning
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    isDarkTheme: Boolean,
    onPowerToggle: (ProtectionState, Int) -> Unit,
    onOpenApps: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val stats by viewModel.stats.collectAsState()
    val errorMsg by viewModel.errorMessage.collectAsState()

    var elapsedSeconds by remember { mutableLongStateOf(0L) }
    LaunchedEffect(stats.state, stats.connectedSinceMs) {
        val since = stats.connectedSinceMs
        if (stats.state == ProtectionState.PROTECTED && since != null) {
            while (true) {
                elapsedSeconds = ((System.currentTimeMillis() - since) / 1000L).coerceAtLeast(0L)
                delay(1000L)
            }
        } else {
            elapsedSeconds = 0L
        }
    }

    val statusText = when (stats.state) {
        ProtectionState.PROTECTED -> "// " + stringResource(R.string.status_protected)
        ProtectionState.CONNECTING -> "// " + stringResource(R.string.status_connecting)
        ProtectionState.DISCONNECTED -> "// " + stringResource(R.string.status_disconnected)
        ProtectionState.ERROR -> "// " + stringResource(R.string.status_error)
    }

    val statusColor = when (stats.state) {
        ProtectionState.PROTECTED -> MbTealAccent
        ProtectionState.CONNECTING -> MbWarning
        ProtectionState.DISCONNECTED -> MaterialTheme.colorScheme.onSurfaceVariant
        ProtectionState.ERROR -> MbError
    }

    val timerText = remember(elapsedSeconds) {
        val hours = elapsedSeconds / 3600
        val mins = (elapsedSeconds % 3600) / 60
        val secs = elapsedSeconds % 60
        if (hours > 0) String.format("%02d:%02d:%02d", hours, mins, secs)
        else String.format("%02d:%02d", mins, secs)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        HalftoneBackdrop(
            isActive = stats.state == ProtectionState.PROTECTED,
            isDarkTheme = isDarkTheme
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MadBlockerHeader(onSettingsClick = onOpenSettings)

            Spacer(modifier = Modifier.height(14.dp))

            AnimatedContent(
                targetState = statusText,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "statusAnim"
            ) { text ->
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleMedium.copy(
                        letterSpacing = 2.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = statusColor
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = timerText,
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Quick selected-apps pill chip (like location pill in reference design)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outline,
                        RoundedCornerShape(24.dp)
                    )
                    .clickable(onClick = onOpenApps)
                    .padding(horizontal = 20.dp, vertical = 9.dp)
            ) {
                Text(
                    text = stringResource(R.string.apps_selected_count, stats.selectedAppCount) + "  ↗",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            PowerButtonCapsule(
                state = stats.state,
                onClick = { onPowerToggle(stats.state, stats.selectedAppCount) }
            )

            Spacer(modifier = Modifier.weight(1f))

            if (!errorMsg.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MbError.copy(alpha = 0.14f))
                        .border(1.dp, MbError.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .clickable { viewModel.clearError() }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = errorMsg ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MbError,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Exactly three real statistics as requested
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    label = stringResource(R.string.stat_blocked),
                    value = stats.blockedCount.toString(),
                    accentColor = MbTealAccent,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    label = stringResource(R.string.stat_allowed),
                    value = stats.allowedCount.toString(),
                    accentColor = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    label = stringResource(R.string.stat_selected_apps),
                    value = stats.selectedAppCount.toString(),
                    accentColor = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
