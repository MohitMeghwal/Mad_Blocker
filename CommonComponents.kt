package com.madblocker.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madblocker.R
import com.madblocker.data.model.ProtectionState
import com.madblocker.ui.theme.MbTealAccent
import com.madblocker.ui.theme.MbTealDeepGlow
import kotlin.math.cos
import kotlin.math.sin

enum class NavDestination(val route: String, val labelRes: Int) {
    HOME("home", R.string.nav_home),
    APPS("apps", R.string.nav_apps),
    BLOCKLIST("blocklist", R.string.nav_blocklist),
    SETTINGS("settings", R.string.nav_settings)
}

@Composable
fun MadBlockerBottomBar(
    currentRoute: String,
    onNavigate: (NavDestination) -> Unit
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        tonalElevation = 0.dp
    ) {
        NavDestination.entries.forEach { dest ->
            val selected = currentRoute == dest.route
            val icon = when (dest) {
                NavDestination.HOME -> Icons.Rounded.Home
                NavDestination.APPS -> Icons.Rounded.Apps
                NavDestination.BLOCKLIST -> Icons.Rounded.Block
                NavDestination.SETTINGS -> Icons.Rounded.Settings
            }
            NavigationBarItem(
                selected = selected,
                onClick = { onNavigate(dest) },
                icon = {
                    Icon(
                        imageVector = icon,
                        contentDescription = stringResource(dest.labelRes)
                    )
                },
                label = {
                    Text(
                        text = stringResource(dest.labelRes),
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}

@Composable
fun MadBlockerHeader(
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(id = R.drawable.ic_shield_logo),
                contentDescription = stringResource(R.string.app_name),
                tint = Color.Unspecified,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp
                ),
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        IconButton(onClick = onSettingsClick) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = stringResource(R.string.nav_settings),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Subtle halftone dot matrix and soft teal gradient backdrop inspired by the reference UI.
 */
@Composable
fun HalftoneBackdrop(
    isActive: Boolean,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "bgGlow")
    val glowShift by infinite.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.42f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowShift"
    )
    val baseBg = MaterialTheme.colorScheme.background
    val accent = MaterialTheme.colorScheme.primary

    Canvas(modifier = modifier.fillMaxSize()) {
        // Subtle top gradient atmosphere
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    if (isDarkTheme) MbTealDeepGlow.copy(alpha = if (isActive) glowShift else 0.22f)
                    else accent.copy(alpha = 0.08f),
                    baseBg,
                    if (isDarkTheme) MbTealDeepGlow.copy(alpha = if (isActive) 0.34f else 0.14f)
                    else accent.copy(alpha = 0.05f)
                )
            )
        )

        // Subtle halftone grid dots at top & bottom corners (lightweight draw pass)
        val dotSpacing = 22.dp.toPx()
        val cols = (size.width / dotSpacing).toInt()
        val maxTopRows = 9
        for (r in 0..maxTopRows) {
            val fade = 1f - (r.toFloat() / maxTopRows)
            for (c in 0..cols) {
                if ((r + c) % 2 == 0) {
                    drawCircle(
                        color = accent.copy(alpha = 0.07f * fade),
                        radius = 1.6.dp.toPx(),
                        center = Offset(c * dotSpacing, r * dotSpacing + 8.dp.toPx())
                    )
                }
            }
        }
    }
}

/**
 * Tactile capsule + circular power button with concentric dotted teal rings
 * matching the aesthetic language of the reference cybersecurity interface.
 */
@Composable
fun PowerButtonCapsule(
    state: ProtectionState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isActive = state == ProtectionState.PROTECTED
    val isConnecting = state == ProtectionState.CONNECTING
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.6f),
        label = "pressScale"
    )
    val knobOffset by animateDpAsState(
        targetValue = if (isActive || isConnecting) 58.dp else (-10).dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f),
        label = "knobOffset"
    )
    val accentColor by animateColorAsState(
        targetValue = when (state) {
            ProtectionState.PROTECTED -> MbTealAccent
            ProtectionState.CONNECTING -> MbTealAccent.copy(alpha = 0.7f)
            ProtectionState.ERROR -> MaterialTheme.colorScheme.error
            ProtectionState.DISCONNECTED -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "accentColor"
    )

    val infinite = rememberInfiniteTransition(label = "rings")
    val pulsePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulsePhase"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(250.dp)
    ) {
        // Concentric dotted teal connection rings
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f + 18.dp.toPx())
            val ringRadii = listOf(66.dp.toPx(), 82.dp.toPx(), 98.dp.toPx(), 114.dp.toPx())
            ringRadii.forEachIndexed { index, radius ->
                val ringAlpha = when {
                    isActive -> (0.58f - index * 0.12f).coerceAtLeast(0.12f)
                    isConnecting -> ((0.35f + 0.3f * ((pulsePhase + index * 0.25f) % 1f)) - index * 0.08f)
                        .coerceIn(0.08f, 0.7f)
                    else -> (0.16f - index * 0.03f).coerceAtLeast(0.04f)
                }
                val dotCount = 34 + index * 8
                for (i in 0 until dotCount) {
                    val angle = (i.toFloat() / dotCount) * (2.0 * Math.PI)
                    val x = center.x + (radius * cos(angle)).toFloat()
                    val y = center.y + (radius * sin(angle)).toFloat()
                    drawCircle(
                        color = accentColor.copy(alpha = ringAlpha),
                        radius = if (index == 0) 2.2.dp.toPx() else 1.7.dp.toPx(),
                        center = Offset(x, y)
                    )
                }
            }
        }

        // Tactile capsule housing
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .scale(scale)
                .width(96.dp)
                .height(176.dp)
                .clip(RoundedCornerShape(48.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF20262A),
                            Color(0xFF14181B)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    color = accentColor.copy(alpha = if (isActive) 0.55f else 0.22f),
                    shape = RoundedCornerShape(48.dp)
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
        ) {
            // Subtle directional chevrons at the top of the housing
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowUp,
                contentDescription = null,
                tint = Color.White.copy(alpha = if (isActive) 0.45f else 0.18f),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 18.dp)
                    .size(22.dp)
            )

            // Sliding metallic circular knob
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .padding(top = if (isActive || isConnecting) 48.dp else 0.dp, bottom = if (isActive || isConnecting) 0.dp else 44.dp)
                    .width(78.dp)
                    .height(98.dp)
                    .clip(RoundedCornerShape(39.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF91989B),
                                Color(0xFF5D6467)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.28f),
                        shape = RoundedCornerShape(39.dp)
                    )
            ) {
                Box(
                    modifier = Modifier
                        .width(18.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(accentColor)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isActive || isConnecting) stringResource(R.string.btn_stop)
                    else stringResource(R.string.btn_start),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    ),
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.18f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = null,
                        tint = if (isActive) accentColor else Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun StatCard(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
                shape = RoundedCornerShape(16.dp)
            )
            .padding(vertical = 14.dp, horizontal = 8.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 22.sp),
            color = accentColor,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}
