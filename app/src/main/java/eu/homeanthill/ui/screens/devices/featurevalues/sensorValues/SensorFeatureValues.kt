package eu.homeanthill.ui.screens.devices.featurevalues.sensorValues

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Hvac
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

import eu.homeanthill.R
import eu.homeanthill.api.model.Device
import eu.homeanthill.api.model.Feature
import eu.homeanthill.api.model.FeatureValue
import eu.homeanthill.ui.theme.AppTheme

@Composable
fun SensorFeatureValues(
  device: Device?,
  featureValues: List<FeatureValue>?,
  sensorFeatureValuesViewModel: SensorFeatureValuesViewModel,
  onNotificationUpdated: (notificationSilenced: Boolean) -> Unit = {},
  onNotificationRefresh: () -> Unit = {},
) {
  val filteredValues = featureValues?.filter {
    it.feature.enable && it.feature.name.lowercase() != "online"
  }

  if (!filteredValues.isNullOrEmpty()) {
    Column {
      filteredValues.forEach { featureValue ->
        SensorCard(
          featureValue = featureValue,
          displayValue = sensorFeatureValuesViewModel.getValue(featureValue),
          lastUpdated = sensorFeatureValuesViewModel.getPrettyDateFromUnixEpoch(featureValue.modifiedAt),
          thermostatMode = sensorFeatureValuesViewModel.getThermostatMode(featureValue),
          device = device,
          sensorFeatureValuesViewModel = sensorFeatureValuesViewModel,
          onNotificationUpdated = onNotificationUpdated,
          onNotificationRefresh = onNotificationRefresh,
        )
      }
    }
  }
}

@Composable
fun SensorCard(
  featureValue: FeatureValue,
  displayValue: String,
  lastUpdated: String,
  thermostatMode: SensorFeatureValuesViewModel.ThermostatMode? = null,
  device: Device? = null,
  sensorFeatureValuesViewModel: SensorFeatureValuesViewModel? = null,
  onNotificationUpdated: (notificationSilenced: Boolean) -> Unit = {},
  onNotificationRefresh: () -> Unit = {},
) {
  val type = featureValue.feature.type.lowercase()
  val name = featureValue.feature.name.lowercase()
  val supportsNotifications =
    sensorFeatureValuesViewModel?.supportsNotifications(featureValue) == true
  var notificationSilenced by remember(
    device?.id,
    featureValue.feature.uuid,
    featureValue.feature.notificationSilenced,
  ) {
    mutableStateOf(featureValue.feature.notificationSilenced)
  }
  var notificationUpdating by remember(device?.id, featureValue.feature.uuid) {
    mutableStateOf(false)
  }

  val icon = when {
    name == "vocindex" -> ImageVector.vectorResource(R.drawable.labs_24px)
    name == "noxindex" -> ImageVector.vectorResource(R.drawable.biotech_24px)
    name in setOf("pm1", "pm25", "pm4", "pm10") -> ImageVector.vectorResource(R.drawable.grain_24px)
    name == "temperaturestatus" -> if (featureValue.value == 0.0) Icons.Filled.CheckCircle else Icons.Filled.Error
    name == "altitude" -> ImageVector.vectorResource(R.drawable.compress_24px)
    name == "iaq" || name == "voc" || name == "eco2" || name == "co2" -> ImageVector.vectorResource(R.drawable.eco_24px)
    name == "level" || name == "ph" -> ImageVector.vectorResource(R.drawable.invert_colors_24px)
    name == "mode" -> Icons.Filled.Hvac
    type.contains("temperature") || name.contains("temperature") -> ImageVector.vectorResource(R.drawable.device_thermostat_24px)
    type.contains("humidity") || name.contains("humidity") || name.contains("humidty") -> ImageVector.vectorResource(R.drawable.invert_colors_24px)
    type.contains("light") || name.contains("light") -> ImageVector.vectorResource(R.drawable.light_mode_24px)
    type.contains("pressure") || name.contains("pressure") -> ImageVector.vectorResource(R.drawable.compress_24px)
    type.contains("air quality") || name.contains("air quality") || type.contains("eco") || name.contains(
      "eco"
    ) || name.contains("airquality") -> ImageVector.vectorResource(R.drawable.eco_24px)

    type.contains("motion") || name.contains("motion") || type.contains("motion") || name.contains("motion") -> ImageVector.vectorResource(R.drawable.directions_run_24px)
    else -> ImageVector.vectorResource(R.drawable.question_mark_24px)
  }

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 8.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
  ) {
    Box {
      // Orange top border accent
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(4.dp)
          .background(MaterialTheme.colorScheme.secondary)
          .align(Alignment.TopCenter)
      )

      // sensor card
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(20.dp)
      ) {
        // header
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
          ) {
            Box(
              modifier = Modifier
                .size(48.dp)
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp)),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = icon,
                contentDescription = featureValue.feature.displayName ?: featureValue.feature.name,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
              )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Text(
              text = featureValue.feature.displayName ?: featureValue.feature.name,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.tertiary
            )
          }
          if (supportsNotifications) {
            IconButton(
              onClick = notification@{
                val currentDevice = device ?: return@notification
                val viewModel = sensorFeatureValuesViewModel
                val nextNotificationSilenced = !notificationSilenced

                notificationSilenced = nextNotificationSilenced
                notificationUpdating = true
                viewModel.setFeatureNotificationSilenced(
                  device = currentDevice,
                  featureUuid = featureValue.feature.uuid,
                  notificationSilenced = nextNotificationSilenced,
                  onSuccess = {
                    notificationUpdating = false
                    onNotificationUpdated(nextNotificationSilenced)
                        onNotificationRefresh()
                  },
                  onError = {
                    onNotificationRefresh()
                        notificationSilenced = !nextNotificationSilenced
                    notificationUpdating = false
                  },
                )
              },
              enabled = device != null && !notificationUpdating,
              modifier = Modifier
                .size(40.dp)
                .background(MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
            ) {
              Icon(
                imageVector = if (notificationSilenced) {
                  Icons.Default.NotificationsOff
                } else {
                  Icons.Default.Notifications
                },
                contentDescription = if (notificationSilenced) {
                  stringResource(R.string.enable_notifications)
                } else {
                  stringResource(R.string.silence_notifications)
                },
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // value
        if (thermostatMode != null) {
          val (modeIcon, modeDescription) = when (thermostatMode) {
            SensorFeatureValuesViewModel.ThermostatMode.ERROR -> Icons.Filled.Error to "Error"
            SensorFeatureValuesViewModel.ThermostatMode.SLEEP -> Icons.Filled.Snooze to "Sleep"
            SensorFeatureValuesViewModel.ThermostatMode.COLD -> Icons.Filled.AcUnit to "Cold"
            SensorFeatureValuesViewModel.ThermostatMode.HEAT -> Icons.Filled.LocalFireDepartment to "Heat"
          }
          Icon(
            imageVector = modeIcon,
            contentDescription = modeDescription,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(42.dp)
          )
        } else {
          Text(
            text = displayValue,
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
          )
        }

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline, thickness = 1.dp)
        Spacer(modifier = Modifier.height(16.dp))

        // date
        Text(
          text = stringResource(R.string.updated_at, lastUpdated),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
        )
      }
    }
  }
}

@Preview(showBackground = true)
@Composable
fun SensorCardPreview() {
  AppTheme {
    SensorCard(
      featureValue = FeatureValue(
        feature = Feature("1", "sensor", "temperature", true, 1, "C"),
        value = 24.5,
        createdAt = 0L,
        modifiedAt = 1713000000L
      ),
      displayValue = "24.5 °C",
      lastUpdated = "12:34:21 13/04/2026"
    )
  }
}
