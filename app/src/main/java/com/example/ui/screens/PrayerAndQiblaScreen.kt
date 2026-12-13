package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.IslamicData
import com.example.model.AppLanguage
import com.example.model.PrayerTimesData
import com.example.ui.localization.AppStrings
import com.example.ui.theme.LocalIslamicPalette
import com.example.utils.PrayerTimeCalculator
import com.google.android.gms.location.LocationServices
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerTimesScreen(
  strings: AppStrings,
  language: AppLanguage,
  prayerTimes: PrayerTimesData,
  onSelectCity: (String) -> Unit,
  onUseLocationCoordinates: (Double, Double) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val palette = LocalIslamicPalette.current
  val context = LocalContext.current
  var showCityDialog by remember { mutableStateOf(false) }

  @SuppressLint("MissingPermission")
  fun fetchCoarseLocation() {
    val client = LocationServices.getFusedLocationProviderClient(context)
    client.lastLocation.addOnSuccessListener { location ->
      if (location != null) {
        onUseLocationCoordinates(location.latitude, location.longitude)
      }
    }
  }

  val permissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) {
        fetchCoarseLocation()
      } else {
        showCityDialog = true
      }
    }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(strings.prayerTimesTitle) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
      )
    }
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      item {
        Card(
          modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
          shape = RoundedCornerShape(24.dp),
          border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.5f)),
        ) {
          Column(
            modifier =
              Modifier.fillMaxWidth()
                .background(
                  Brush.linearGradient(
                    listOf(palette.emeraldGradientStart, palette.emeraldGradientEnd)
                  )
                )
                .padding(20.dp)
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Filled.LocationOn, contentDescription = null, tint = palette.goldAccent)
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text =
                  if (language == AppLanguage.BENGALI) prayerTimes.cityLabelBn
                  else prayerTimes.cityLabelEn,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
              )
            }
            Spacer(modifier = Modifier.height(10.dp))
            val nextLabel =
              when (prayerTimes.nextPrayerKey) {
                "fajr" -> strings.fajr
                "sunrise" -> strings.sunrise
                "dhuhr" -> strings.dhuhr
                "asr" -> strings.asr
                "maghrib" -> strings.maghrib
                else -> strings.isha
              }
            Text(
              text = "${strings.nextPrayer}: $nextLabel",
              style = MaterialTheme.typography.headlineMedium,
              color = palette.goldAccent,
            )
            Text(
              text =
                if (language == AppLanguage.BENGALI) prayerTimes.countdownTextBn
                else prayerTimes.countdownTextEn,
              style = MaterialTheme.typography.bodyLarge,
              color = Color.White.copy(alpha = 0.9f),
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              Button(
                onClick = {
                  val granted =
                    ContextCompat.checkSelfPermission(
                      context,
                      Manifest.permission.ACCESS_COARSE_LOCATION,
                    ) == PackageManager.PERMISSION_GRANTED
                  if (granted) fetchCoarseLocation()
                  else permissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                },
                modifier = Modifier.weight(1f).testTag("use_gps_button"),
              ) {
                Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.useGpsLocation)
              }
              OutlinedButton(
                onClick = { showCityDialog = true },
                modifier = Modifier.weight(1f).testTag("select_city_button"),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)),
              ) {
                Text(strings.selectCity, color = Color.White)
              }
            }
          }
        }
      }

      val rows =
        listOf(
          Triple("fajr", strings.fajr, prayerTimes.fajr),
          Triple("sunrise", strings.sunrise, prayerTimes.sunrise),
          Triple("dhuhr", strings.dhuhr, prayerTimes.dhuhr),
          Triple("asr", strings.asr, prayerTimes.asr),
          Triple("maghrib", strings.maghrib, prayerTimes.maghrib),
          Triple("isha", strings.isha, prayerTimes.isha),
        )
      items(rows, key = { it.first }) { (key, label, time) ->
        val isNext = prayerTimes.nextPrayerKey == key
        Card(
          modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          colors =
            CardDefaults.cardColors(
              containerColor =
                if (isNext) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                else MaterialTheme.colorScheme.surface
            ),
          border =
            BorderStroke(
              width = if (isNext) 1.5.dp else 1.dp,
              color = if (isNext) palette.goldAccent else palette.cardBorder,
            ),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = label,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium,
            )
            Text(
              text = time,
              style = MaterialTheme.typography.titleLarge,
              color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }

  if (showCityDialog) {
    AlertDialog(
      onDismissRequest = { showCityDialog = false },
      title = { Text(strings.selectCity) },
      text = {
        LazyColumn(modifier = Modifier.height(320.dp)) {
          items(IslamicData.cityPresets, key = { it.id }) { city ->
            Surface(
              modifier =
                Modifier.fillMaxWidth().clickable {
                  onSelectCity(city.id)
                  showCityDialog = false
                },
              color = Color.Transparent,
            ) {
              Text(
                text = if (language == AppLanguage.BENGALI) city.nameBn else city.nameEn,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
              )
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showCityDialog = false }) { Text("Close") }
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QiblaCompassScreen(
  strings: AppStrings,
  language: AppLanguage,
  prayerTimes: PrayerTimesData,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val context = LocalContext.current
  val palette = LocalIslamicPalette.current
  val haptic = LocalHapticFeedback.current

  val qiblaBearing =
    remember(prayerTimes.latitude, prayerTimes.longitude) {
      PrayerTimeCalculator.calculateQiblaBearing(prayerTimes.latitude, prayerTimes.longitude)
    }

  var azimuth by remember { mutableFloatStateOf(0f) }
  var hasSensor by remember { mutableStateOf(true) }
  var wasAligned by remember { mutableStateOf(false) }

  DisposableEffect(Unit) {
    val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    val accel = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    val mag = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    if (accel == null || mag == null) {
      hasSensor = false
      onDispose {}
    } else {
      val gravity = FloatArray(3)
      val geomagnetic = FloatArray(3)
      var hasG = false
      var hasM = false
      val listener =
        object : SensorEventListener {
          override fun onSensorChanged(event: SensorEvent) {
            if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
              System.arraycopy(event.values, 0, gravity, 0, 3)
              hasG = true
            } else if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
              System.arraycopy(event.values, 0, geomagnetic, 0, 3)
              hasM = true
            }
            if (hasG && hasM) {
              val r = FloatArray(9)
              val i = FloatArray(9)
              if (SensorManager.getRotationMatrix(r, i, gravity, geomagnetic)) {
                val orientation = FloatArray(3)
                SensorManager.getOrientation(r, orientation)
                val deg = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
                azimuth = azimuth + 0.18f * shortestAngleDiff(azimuth, deg)
              }
            }
          }

          override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
      sensorManager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
      sensorManager.registerListener(listener, mag, SensorManager.SENSOR_DELAY_UI)
      onDispose { sensorManager.unregisterListener(listener) }
    }
  }

  val relativeQiblaAngle = ((qiblaBearing - azimuth) + 360f) % 360f
  val isAligned = hasSensor && (relativeQiblaAngle < 7f || relativeQiblaAngle > 353f)
  if (isAligned && !wasAligned) {
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    wasAligned = true
  } else if (!isAligned) {
    wasAligned = false
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(strings.qiblaTitle) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
      )
    }
  ) { innerPadding ->
    Column(
      modifier = Modifier.fillMaxSize().padding(innerPadding).padding(20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Text(
        text =
          if (language == AppLanguage.BENGALI) prayerTimes.cityLabelBn
          else prayerTimes.cityLabelEn,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.secondary,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = "${strings.qiblaBearing}: ${qiblaBearing.toInt()}°",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
      )
      Spacer(modifier = Modifier.height(24.dp))

      val primaryColor = MaterialTheme.colorScheme.primary
      val goldColor = palette.goldAccent
      val borderColor = if (isAligned) goldColor else palette.cardBorder

      Box(modifier = Modifier.size(280.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val center = Offset(size.width / 2f, size.height / 2f)
          val radius = size.minDimension / 2f - 10.dp.toPx()

          drawCircle(
            color = borderColor,
            radius = radius,
            center = center,
            style = Stroke(width = if (isAligned) 5.dp.toPx() else 2.dp.toPx()),
          )
          drawCircle(
            color = primaryColor.copy(alpha = 0.08f),
            radius = radius - 14.dp.toPx(),
            center = center,
          )

          // Tick marks around compass dial rotated by -azimuth
          rotate(degrees = -azimuth, pivot = center) {
            for (deg in 0 until 360 step 15) {
              rotate(degrees = deg.toFloat(), pivot = center) {
                val len = if (deg % 90 == 0) 16.dp.toPx() else 8.dp.toPx()
                drawLine(
                  color = if (deg == 0) Color(0xFFD94A38) else primaryColor.copy(alpha = 0.5f),
                  start = Offset(center.x, center.y - radius),
                  end = Offset(center.x, center.y - radius + len),
                  strokeWidth = if (deg % 90 == 0) 3.dp.toPx() else 1.5.dp.toPx(),
                )
              }
            }
          }

          // Qibla needle rotated to relativeQiblaAngle
          rotate(degrees = if (hasSensor) relativeQiblaAngle else qiblaBearing, pivot = center) {
            val needlePath = Path().apply {
              moveTo(center.x, center.y - radius + 24.dp.toPx())
              lineTo(center.x - 16.dp.toPx(), center.y + 10.dp.toPx())
              lineTo(center.x, center.y - 4.dp.toPx())
              lineTo(center.x + 16.dp.toPx(), center.y + 10.dp.toPx())
              close()
            }
            drawPath(needlePath, color = goldColor)
          }

          drawCircle(color = primaryColor, radius = 10.dp.toPx(), center = center)
        }
      }

      Spacer(modifier = Modifier.height(20.dp))
      if (isAligned) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = palette.goldSubtle,
          border = BorderStroke(1.dp, palette.goldAccent),
        ) {
          Text(
            text = strings.qiblaAligned,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
          )
        }
      } else if (!hasSensor) {
        Text(
          text = strings.sensorUnavailable,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}

private fun shortestAngleDiff(from: Float, to: Float): Float {
  var diff = (to - from + 540f) % 360f - 180f
  if (abs(diff) < 0.2f) diff = 0f
  return diff
}
