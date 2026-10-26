package eu.homeanthill.ui.screens.devices.featurevalues

import android.util.Log
import java.io.IOException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

import eu.homeanthill.api.model.DeviceFeatureValueResponse
import eu.homeanthill.repository.DevicesRepository
import eu.homeanthill.api.model.Device
import eu.homeanthill.api.model.DeviceValue
import eu.homeanthill.api.model.FeatureValue
import eu.homeanthill.api.model.Home
import eu.homeanthill.api.model.PutDevice
import eu.homeanthill.repository.HomesRepository

class FeaturesViewModel(
  private val devicesRepository: DevicesRepository,
  private val homesRepository: HomesRepository
) : ViewModel() {
  companion object {
    private const val TAG = "FeaturesViewModel"
    private const val LOAD_DELAY_MS = 500L
  }

  sealed class FeatureValuesUiState {
    data class Idle(val deviceValue: DeviceValue?, val homes: List<Home> = emptyList()) :
      FeatureValuesUiState()

    data object Loading : FeatureValuesUiState()
    data class Error(val errorMessage: String) : FeatureValuesUiState()
  }

  private val _featureValuesUiState =
    MutableStateFlow<FeatureValuesUiState>(FeatureValuesUiState.Idle(null))
  val featureValuesUiState: StateFlow<FeatureValuesUiState> = _featureValuesUiState

  fun initDeviceValues(device: Device) {
    viewModelScope.launch {
      _featureValuesUiState.emit(FeatureValuesUiState.Loading)
      delay(LOAD_DELAY_MS)
      try {
        val devices: List<Device> = devicesRepository.repoGetDevices()
        val metadata = devices.find { it.id == device.id } ?: device
        val preferences = devicesRepository.repoGetNotificationPreferences(metadata.id).associateBy { it.featureUuid }
        val currentDevice = metadata.copy(features = metadata.features.map { feature ->
          feature.copy(notificationSilenced = preferences[feature.uuid]?.notificationSilenced ?: false)
        })
        val values: List<DeviceFeatureValueResponse> =
          devicesRepository.repoGetDeviceValues(currentDevice.id)
        val homes: List<Home> = homesRepository.repoGetHomes()
        val deviceValue = DeviceValue(
          device = currentDevice,
          sensorFeatureValues = getFeatureValues(currentDevice, values, "sensor"),
          controllerFeatureValues = getFeatureValues(currentDevice, values, "controller"),
        )
        _featureValuesUiState.emit(FeatureValuesUiState.Idle(deviceValue, homes))
      } catch (err: IOException) {
        _featureValuesUiState.emit(FeatureValuesUiState.Error(err.message.toString()))
        Log.e(TAG, "initDeviceValues - err = $err")
      }
    }
  }

  fun updateDeviceSettings(id: String, name: String, homeId: String, roomId: String) {
    viewModelScope.launch {
      try {
        devicesRepository.repoAssignDeviceToHomeRoom(
          id = id,
          body = PutDevice(name = name, homeId = homeId, roomId = roomId)
        )
        // Refresh values after update
        _featureValuesUiState.value.let { state ->
          if (state is FeatureValuesUiState.Idle && state.deviceValue != null) {
            initDeviceValues(state.deviceValue.device.copy(name = name))
          }
        }
      } catch (err: IOException) {
        _featureValuesUiState.emit(FeatureValuesUiState.Error(err.message.toString()))
      }
    }
  }

  fun deleteDevice(id: String, onDeleted: () -> Unit) {
    viewModelScope.launch {
      try {
        devicesRepository.repoDeleteDevice(id)
        onDeleted()
      } catch (err: IOException) {
        _featureValuesUiState.emit(FeatureValuesUiState.Error(err.message.toString()))
      }
    }
  }

  private fun getFeatureValues(
    device: Device,
    values: List<DeviceFeatureValueResponse>,
    type: String,
  ): List<FeatureValue> {
    // order by 'order'
    val sortedFeatures = device.features.sortedBy { it.order }
    val featureValues = sortedFeatures
      .filter { feature -> feature.enable && feature.type == type }
      .map { feature ->
        val sensorValue: DeviceFeatureValueResponse? =
          values.find { value -> value.featureUuid == feature.uuid }
        val featureValue = FeatureValue(
          feature = feature,
          value = sensorValue?.value ?: -999.0,
          createdAt = sensorValue?.createdAt ?: 0L,
          modifiedAt = sensorValue?.modifiedAt ?: 0L,
        )
        return@map featureValue
      }
    return featureValues
  }
}
