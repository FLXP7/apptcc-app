package com.example.apptcc.ui.theme

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun DesignSettingsItem(title: String, icon: ImageVector, enabled: Boolean = true, onClick: () -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick).padding(vertical = 16.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Icon(icon, null, tint = IdentidadeRoxoForte, modifier = Modifier.size(24.dp))
            Text(title, Modifier.weight(1f), color = Color(0xFF1E293B), fontFamily = BricolageGrotesqueFontFamily, fontWeight = FontWeight.Medium, style = MaterialTheme.typography.bodyLarge)
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = IdentidadeRoxoForte, modifier = Modifier.size(24.dp))
        }
        HorizontalDivider(color = White.copy(alpha = .65f))
    }
}
