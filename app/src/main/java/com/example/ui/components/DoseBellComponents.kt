package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Healing
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalPharmacy
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Vaccines
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.DoseStatus
import com.example.i18n.AppStrings
import java.io.File

data class MedicinePresetIcon(
  val key: String,
  val label: String,
  val icon: ImageVector,
  val containerColor: Color,
  val tintColor: Color,
)

@Composable
fun medicinePresets(): List<MedicinePresetIcon> = listOf(
  MedicinePresetIcon(
    key = "pill_blue",
    label = "Tablet",
    icon = Icons.Rounded.Medication,
    containerColor = MaterialTheme.colorScheme.primaryContainer,
    tintColor = MaterialTheme.colorScheme.onPrimaryContainer,
  ),
  MedicinePresetIcon(
    key = "capsule_lavender",
    label = "Capsule",
    icon = Icons.Rounded.LocalPharmacy,
    containerColor = MaterialTheme.colorScheme.secondaryContainer,
    tintColor = MaterialTheme.colorScheme.onSecondaryContainer,
  ),
  MedicinePresetIcon(
    key = "softgel_mint",
    label = "Softgel",
    icon = Icons.Rounded.Healing,
    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
    tintColor = MaterialTheme.colorScheme.onTertiaryContainer,
  ),
  MedicinePresetIcon(
    key = "drops_sky",
    label = "Drops",
    icon = Icons.Rounded.WaterDrop,
    containerColor = MaterialTheme.colorScheme.primaryContainer,
    tintColor = MaterialTheme.colorScheme.primary,
  ),
  MedicinePresetIcon(
    key = "injection_care",
    label = "Pen",
    icon = Icons.Rounded.Vaccines,
    containerColor = MaterialTheme.colorScheme.secondaryContainer,
    tintColor = MaterialTheme.colorScheme.secondary,
  ),
  MedicinePresetIcon(
    key = "heart_care",
    label = "Care",
    icon = Icons.Rounded.Favorite,
    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
    tintColor = MaterialTheme.colorScheme.tertiary,
  ),
)

@Composable
fun MedicineAvatar(
  imageKey: String,
  contentDescription: String,
  size: Dp = 52.dp,
) {
  val presets = medicinePresets()
  val isLocalFile = imageKey.startsWith("file:")
  val isUri = imageKey.startsWith("uri:")

  if (isLocalFile) {
    val file = File(imageKey.removePrefix("file:"))
    if (file.exists()) {
      AsyncImage(
        model = file,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .size(size)
          .clip(RoundedCornerShape(16.dp)),
      )
      return
    }
  } else if (isUri) {
    AsyncImage(
      model = Uri.parse(imageKey.removePrefix("uri:")),
      contentDescription = contentDescription,
      contentScale = ContentScale.Crop,
      modifier = Modifier
        .size(size)
        .clip(RoundedCornerShape(16.dp)),
    )
    return
  }

  val preset = presets.firstOrNull { it.key == imageKey } ?: presets.first()
  Box(
    modifier = Modifier
      .size(size)
      .clip(RoundedCornerShape(16.dp))
      .background(preset.containerColor),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = preset.icon,
      contentDescription = contentDescription,
      tint = preset.tintColor,
      modifier = Modifier.size(size * 0.56f),
    )
  }
}

@Composable
fun DoseStatusBadge(
  status: DoseStatus,
  strings: AppStrings,
) {
  val (bg, fg, icon, text) = when (status) {
    DoseStatus.TAKEN -> Quad(
      MaterialTheme.colorScheme.tertiaryContainer,
      MaterialTheme.colorScheme.onTertiaryContainer,
      Icons.Rounded.CheckCircle,
      strings.takenLabel,
    )
    DoseStatus.PENDING -> Quad(
      MaterialTheme.colorScheme.primaryContainer,
      MaterialTheme.colorScheme.onPrimaryContainer,
      Icons.Rounded.Schedule,
      strings.pendingLabel,
    )
    DoseStatus.SKIPPED -> Quad(
      MaterialTheme.colorScheme.secondaryContainer,
      MaterialTheme.colorScheme.onSecondaryContainer,
      Icons.Rounded.SkipNext,
      strings.skippedLabel,
    )
    DoseStatus.MISSED -> Quad(
      MaterialTheme.colorScheme.errorContainer,
      MaterialTheme.colorScheme.onErrorContainer,
      Icons.Rounded.WarningAmber,
      strings.missedLabel,
    )
  }

  Surface(
    color = bg,
    shape = CircleShape,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = fg,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = fg,
        fontWeight = FontWeight.SemiBold,
      )
    }
  }
}

@Composable
fun SafetyNoticeCard(
  title: String,
  body: String,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
    ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
  ) {
    Row(
      modifier = Modifier.padding(16.dp),
      verticalAlignment = Alignment.Top,
    ) {
      Icon(
        imageVector = Icons.Rounded.Info,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(22.dp),
      )
      Spacer(modifier = Modifier.width(12.dp))
      Column {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = body,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
fun OfflineStatusPill(label: String) {
  Surface(
    color = MaterialTheme.colorScheme.tertiaryContainer,
    shape = CircleShape,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.NotificationsActive,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onTertiaryContainer,
      )
    }
  }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
