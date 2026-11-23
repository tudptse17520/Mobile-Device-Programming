package com.example.uthsmarttasks.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalDensity

internal val Blue: Color @Composable get() = MaterialTheme.colorScheme.primary
internal val PaleBlue: Color @Composable get() = if (MaterialTheme.colorScheme.background == Color.Black) Color(0xFF1E2A4D) else Color(0xFFE6EDFF)
internal val LinkBlue: Color @Composable get() =
    if (MaterialTheme.colorScheme.background == Color.Black && Blue == Color(0xFF2F5BEA)) Color(0xFF7C9BFF) else Blue
internal val Ink: Color @Composable get() = MaterialTheme.colorScheme.onSurface
internal val Muted: Color @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
internal val SurfaceGray: Color @Composable get() = MaterialTheme.colorScheme.surfaceVariant
internal val RowDivider: Color @Composable get() =
    if (MaterialTheme.colorScheme.background == Color.Black) SurfaceGray else Color(0xFFEDEDF0)

@Composable
internal fun topAfterStatusBar(target: Dp): Dp = with(LocalDensity.current) {
    (target - WindowInsets.statusBars.getTop(this).toDp()).coerceAtLeast(0.dp)
}

@Composable
internal fun SettingsToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Box(
        Modifier.size(51.dp, 31.dp)
            .semantics { contentDescription = label }
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .background(if (checked) Color(0xFF34C759) else Color(0xFFD1D1D6), CircleShape).padding(2.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Box(Modifier.size(27.dp).shadow(2.dp, CircleShape).background(Color.White, CircleShape))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Avatar(name: String, size: androidx.compose.ui.unit.Dp = 34.dp, onClick: (() -> Unit)? = null) {
    val initials = name.trim().split(Regex("\\s+")).mapNotNull { it.firstOrNull() }.takeLast(2).joinToString("").uppercase().ifBlank { "K" }
    Box(
        Modifier.size(size).clip(CircleShape).background(PaleBlue)
            .then(if (onClick != null) Modifier.semantics { contentDescription = "Hồ sơ của bạn" }.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Text(initials, color = if (MaterialTheme.colorScheme.background == Color.Black) Color(0xFF9DB5FF) else Color(0xFF1F4FD1),
            fontWeight = FontWeight.Bold, fontSize = if (size >= 88.dp) 32.sp else 16.sp)
    }
}
