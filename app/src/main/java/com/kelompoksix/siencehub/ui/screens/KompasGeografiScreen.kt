package com.kelompoksix.siencehub.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kelompoksix.siencehub.ui.components.EksperimenScaffold
import com.kelompoksix.siencehub.ui.components.LabMetricItem
import com.kelompoksix.siencehub.ui.components.LabMetricRow
import com.kelompoksix.siencehub.ui.components.LabSensorSwitchCard
import com.kelompoksix.siencehub.ui.components.PilihanChip
import com.kelompoksix.siencehub.ui.theme.BorderSubtle
import com.kelompoksix.siencehub.ui.theme.StatusDanger
import com.kelompoksix.siencehub.ui.theme.StatusSuccess
import com.kelompoksix.siencehub.ui.theme.SurfaceOffWhite
import com.kelompoksix.siencehub.ui.theme.SurfaceWhite
import com.kelompoksix.siencehub.ui.theme.TextPrimary
import com.kelompoksix.siencehub.ui.theme.TextSecondary
import com.kelompoksix.siencehub.ui.theme.rememberResponsiveMetrics
import com.kelompoksix.siencehub.utils.AppSettingsManager
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private fun arahMataAngin(derajat: Float): String {
    val norm = ((derajat % 360f) + 360f) % 360f
    return when {
        norm >= 337.5f || norm < 22.5f -> "U (Utara)"
        norm < 67.5f -> "TL (Timur Laut)"
        norm < 112.5f -> "T (Timur)"
        norm < 157.5f -> "TG (Tenggara)"
        norm < 202.5f -> "S (Selatan)"
        norm < 247.5f -> "BD (Barat Daya)"
        norm < 292.5f -> "B (Barat)"
        else -> "BL (Barat Laut)"
    }
}

@Composable
fun KompasGeografiScreen(onBackClick: () -> Unit) {
    val context = LocalContext.current
    val metrics = rememberResponsiveMetrics()
    val geoTeal = Color(0xFF0D9488)
    val textMeasurer = rememberTextMeasurer()

    var modeSensor by remember { mutableStateOf(true) }
    var sensorTersedia by remember { mutableStateOf(true) }

    var sensorAzimuth by remember { mutableFloatStateOf(0f) }
    var sensorMicroTesla by remember { mutableFloatStateOf(46f) }

    var manualAzimuth by remember { mutableFloatStateOf(25f) }
    var manualMicroTesla by remember { mutableFloatStateOf(46f) }
    var modeVisualisasi by remember { mutableIntStateOf(0) } // 0 = Kompas Navigasi, 1 = Geodinamo Bumi

    // Integrasi Sensor Fisik ke-3: TYPE_MAGNETIC_FIELD + TYPE_ACCELEROMETER
    DisposableEffect(modeSensor) {
        if (!modeSensor) {
            onDispose { }
        } else {
            val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
            val magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
            val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

            if (magnetometer == null) {
                sensorTersedia = false
                onDispose { }
            } else {
                sensorTersedia = true
                val gravity = FloatArray(3) { 0f }
                val geomagnetic = FloatArray(3) { 0f }
                val rotationMatrix = FloatArray(9)
                val orientationAngles = FloatArray(3)
                var hasGravity = false
                var hasMagnetic = false

                val listener = object : SensorEventListener {
                    override fun onSensorChanged(event: SensorEvent) {
                        val alpha = 0.16f
                        if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                            if (!hasGravity) {
                                gravity[0] = event.values[0]
                                gravity[1] = event.values[1]
                                gravity[2] = event.values[2]
                                hasGravity = true
                            } else {
                                gravity[0] = gravity[0] + alpha * (event.values[0] - gravity[0])
                                gravity[1] = gravity[1] + alpha * (event.values[1] - gravity[1])
                                gravity[2] = gravity[2] + alpha * (event.values[2] - gravity[2])
                            }
                        } else if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
                            val mx = event.values[0]
                            val my = event.values[1]
                            val mz = event.values[2]
                            if (!hasMagnetic) {
                                geomagnetic[0] = mx
                                geomagnetic[1] = my
                                geomagnetic[2] = mz
                                hasMagnetic = true
                            } else {
                                geomagnetic[0] = geomagnetic[0] + alpha * (mx - geomagnetic[0])
                                geomagnetic[1] = geomagnetic[1] + alpha * (my - geomagnetic[1])
                                geomagnetic[2] = geomagnetic[2] + alpha * (mz - geomagnetic[2])
                            }

                            val kuatMedan = sqrt(
                                geomagnetic[0] * geomagnetic[0] +
                                    geomagnetic[1] * geomagnetic[1] +
                                    geomagnetic[2] * geomagnetic[2]
                            )
                            sensorMicroTesla = kuatMedan.coerceIn(0f, 999f)

                            if (hasGravity && SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)) {
                                SensorManager.getOrientation(rotationMatrix, orientationAngles)
                                val deg = Math.toDegrees(orientationAngles[0].toDouble()).toFloat()
                                sensorAzimuth = ((deg % 360f) + 360f) % 360f
                            } else {
                                val fallbackDeg = Math.toDegrees(atan2(-geomagnetic[0].toDouble(), geomagnetic[1].toDouble())).toFloat()
                                sensorAzimuth = ((fallbackDeg % 360f) + 360f) % 360f
                            }
                        }
                    }

                    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
                }

                sensorManager.registerListener(listener, magnetometer, SensorManager.SENSOR_DELAY_UI)
                if (accelerometer != null) {
                    sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
                }

                onDispose {
                    sensorManager.unregisterListener(listener)
                }
            }
        }
    }

    val azimuthAktif = if (modeSensor && sensorTersedia) sensorAzimuth else manualAzimuth
    val microTeslaAktif = if (modeSensor && sensorTersedia) sensorMicroTesla else manualMicroTesla

    // Unwrap sudut rotasi agar transisi 359° <-> 0° tidak berputar balik 360°
    var continuousTargetDeg by remember { mutableFloatStateOf(azimuthAktif) }
    LaunchedEffect(azimuthAktif) {
        val currentMod = ((continuousTargetDeg % 360f) + 360f) % 360f
        var delta = azimuthAktif - currentMod
        if (delta > 180f) delta -= 360f
        if (delta < -180f) delta += 360f
        continuousTargetDeg += delta
    }

    val animatedAzimuth by animateFloatAsState(
        targetValue = continuousTargetDeg,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "compassAzimuth"
    )
    val animatedField by animateFloatAsState(
        targetValue = microTeslaAktif,
        animationSpec = tween(durationMillis = 300),
        label = "magneticField"
    )

    val isAnomali = microTeslaAktif > 75f || microTeslaAktif < 18f
    val statusMedan = when {
        microTeslaAktif > 75f -> "Anomali Magnet"
        microTeslaAktif < 18f -> "Medan Lemah"
        else -> "Geomagnet Normal"
    }
    val statusColor = if (isAnomali) StatusDanger else StatusSuccess
    val kodeArahSingkat = arahMataAngin(azimuthAktif).substringBefore(" ")

    EksperimenScaffold(
        judul = "KOMPAS & GEOMAGNETIK",
        subjudul = "Navigasi Mata Angin • Medan Magnet Inti Bumi",
        sensorBadge = "MAGNETOMETER",
        headerColor = geoTeal,
        onBackClick = onBackClick
    ) {
        // 1. Sakelar Sensor Magnetometer HP
        LabSensorSwitchCard(
            title = "Sensor Kompas (TYPE_MAGNETIC_FIELD)",
            activeSubtitle = "Putar arah HP secara mendatar atau dekatkan benda logam kecil untuk mengamati perubahan μT",
            manualSubtitle = "Mode simulasi manual aktif — putar sudut kompas & kuat medan magnet lewat slider di bawah",
            sensorEnabled = modeSensor,
            sensorAvailable = sensorTersedia,
            onSensorToggle = { modeSensor = it },
            accentColor = geoTeal
        )

        // 2. Indikator Metrik Real-Time
        LabMetricRow(
            items = listOf(
                LabMetricItem(
                    label = "Azimuth ($kodeArahSingkat)",
                    value = "${azimuthAktif.roundToInt()}°",
                    highlightColor = geoTeal
                ),
                LabMetricItem(
                    label = "Medan Magnet",
                    value = "${microTeslaAktif.roundToInt()} μT",
                    highlightColor = Color(0xFF2563EB)
                ),
                LabMetricItem(
                    label = "Status Medan",
                    value = statusMedan,
                    highlightColor = statusColor
                )
            )
        )

        // 3. Kartu Visualisasi Utama: Kompas Navigasi vs Penampang Geodinamo Bumi
        Card(
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, BorderSubtle),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PilihanChip(
                            teks = "Kompas Navigasi",
                            terpilih = modeVisualisasi == 0,
                            accentColor = geoTeal,
                            onClick = { modeVisualisasi = 0 }
                        )
                        PilihanChip(
                            teks = "Geodinamo Bumi",
                            terpilih = modeVisualisasi == 1,
                            accentColor = geoTeal,
                            onClick = { modeVisualisasi = 1 }
                        )
                    }
                }

                val isDark = AppSettingsManager.isDarkMode
                val dialBg = if (isDark) Color(0xFF141D1B) else Color(0xFFF1F5F9)
                val ringBorder = if (isAnomali) StatusDanger else geoTeal
                val primaryTickColor = if (isDark) Color(0xFFE2E8F0) else Color(0xFF1E293B)
                val secondaryTickColor = if (isDark) Color(0xFF64748B) else Color(0xFF94A3B8)

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (metrics.isShortScreen) 230.dp else 260.dp)
                ) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxRadius = (minOf(size.width, size.height) * 0.43f)

                    if (modeVisualisasi == 0) {
                        // Penanda segitiga tetap di puncak atas (arah hadap HP)
                        val pointerTipY = center.y - maxRadius - 4.dp.toPx()
                        val pointerPath = Path().apply {
                            moveTo(center.x, pointerTipY + 8.dp.toPx())
                            lineTo(center.x - 7.dp.toPx(), pointerTipY - 4.dp.toPx())
                            lineTo(center.x + 7.dp.toPx(), pointerTipY - 4.dp.toPx())
                            close()
                        }
                        drawPath(pointerPath, color = ringBorder)

                        // Halo luar jika terdeteksi anomali feromagnetik
                        val fieldIntensity = ((animatedField - 25f) / 85f).coerceIn(0.08f, 1f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    ringBorder.copy(alpha = 0.18f * fieldIntensity),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = maxRadius * 1.18f
                            ),
                            radius = maxRadius * 1.18f,
                            center = center
                        )

                        // Piringan dasar kompas
                        drawCircle(
                            color = dialBg,
                            radius = maxRadius,
                            center = center
                        )
                        drawCircle(
                            color = ringBorder.copy(alpha = 0.55f),
                            radius = maxRadius,
                            center = center,
                            style = Stroke(width = 2.5.dp.toPx())
                        )

                        // Putar piringan skala mata angin berlawanan arah azimuth HP
                        rotate(degrees = -animatedAzimuth, pivot = center) {
                            for (deg in 0 until 360 step 10) {
                                val rad = Math.toRadians((deg - 90).toDouble())
                                val isCardinal = deg % 90 == 0
                                val isMajor = deg % 30 == 0
                                val outerR = maxRadius - 7.dp.toPx()
                                val innerR = when {
                                    isCardinal -> outerR - 13.dp.toPx()
                                    isMajor -> outerR - 9.dp.toPx()
                                    else -> outerR - 5.dp.toPx()
                                }
                                drawLine(
                                    color = when {
                                        deg == 0 -> Color(0xFFDC2626)
                                        isMajor -> primaryTickColor
                                        else -> secondaryTickColor
                                    },
                                    start = Offset(
                                        x = center.x + (outerR * cos(rad)).toFloat(),
                                        y = center.y + (outerR * sin(rad)).toFloat()
                                    ),
                                    end = Offset(
                                        x = center.x + (innerR * cos(rad)).toFloat(),
                                        y = center.y + (innerR * sin(rad)).toFloat()
                                    ),
                                    strokeWidth = if (isCardinal) 2.4.dp.toPx() else if (isMajor) 1.6.dp.toPx() else 1.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }

                            // Label arah mata angin (U, T, S, B)
                            val cardinals = listOf(
                                Triple("U", 0, Color(0xFFDC2626)),
                                Triple("T", 90, primaryTickColor),
                                Triple("S", 180, primaryTickColor),
                                Triple("B", 270, primaryTickColor)
                            )
                            val labelRadius = maxRadius - 30.dp.toPx()
                            cardinals.forEach { (huruf, sudut, warna) ->
                                val rad = Math.toRadians((sudut - 90).toDouble())
                                val lx = center.x + (labelRadius * cos(rad)).toFloat()
                                val ly = center.y + (labelRadius * sin(rad)).toFloat()
                                val layout = textMeasurer.measure(
                                    text = huruf,
                                    style = TextStyle(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = warna
                                    )
                                )
                                drawText(
                                    textLayoutResult = layout,
                                    topLeft = Offset(lx - layout.size.width / 2f, ly - layout.size.height / 2f)
                                )
                            }

                            // Jarum magnetik Utara (Merah) & Selatan (Perak)
                            val needleLen = maxRadius * 0.56f
                            val needleHalfW = 7.5.dp.toPx()

                            val northNeedle = Path().apply {
                                moveTo(center.x, center.y - needleLen)
                                lineTo(center.x - needleHalfW, center.y)
                                lineTo(center.x + needleHalfW, center.y)
                                close()
                            }
                            drawPath(northNeedle, color = Color(0xFFDC2626))

                            val southNeedle = Path().apply {
                                moveTo(center.x, center.y + needleLen)
                                lineTo(center.x - needleHalfW, center.y)
                                lineTo(center.x + needleHalfW, center.y)
                                close()
                            }
                            drawPath(southNeedle, color = Color(0xFF94A3B8))
                        }

                        // Poros tengah kompas
                        drawCircle(color = primaryTickColor, radius = 7.dp.toPx(), center = center)
                        drawCircle(color = SurfaceWhite, radius = 3.dp.toPx(), center = center)
                    } else {
                        // Mode 1: Visualisasi Penampang Geodinamo Bumi & Garis Medan Magnet
                        val earthRadius = maxRadius * 0.52f
                        val fieldScale = (animatedField / 50f).coerceIn(0.45f, 1.85f)

                        // Garis gaya medan magnet dipol kiri & kanan mengelilingi Bumi
                        val loopMultipliers = listOf(1.35f, 1.75f, 2.15f)
                        loopMultipliers.forEachIndexed { idx, mult ->
                            val loopW = earthRadius * mult * (0.82f + 0.18f * fieldScale)
                            val loopH = earthRadius * (1.15f + idx * 0.22f)
                            val lineAlpha = (0.28f + 0.22f * fieldScale - idx * 0.08f).coerceIn(0.12f, 0.75f)
                            val fieldColor = if (isAnomali) StatusDanger.copy(alpha = lineAlpha) else geoTeal.copy(alpha = lineAlpha)

                            // Lengkung garis gaya kanan
                            val rightArc = Path().apply {
                                moveTo(center.x, center.y + earthRadius * 0.86f)
                                cubicTo(
                                    center.x + loopW, center.y + loopH,
                                    center.x + loopW, center.y - loopH,
                                    center.x, center.y - earthRadius * 0.86f
                                )
                            }
                            drawPath(rightArc, color = fieldColor, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))

                            // Lengkung garis gaya kiri
                            val leftArc = Path().apply {
                                moveTo(center.x, center.y + earthRadius * 0.86f)
                                cubicTo(
                                    center.x - loopW, center.y + loopH,
                                    center.x - loopW, center.y - loopH,
                                    center.x, center.y - earthRadius * 0.86f
                                )
                            }
                            drawPath(leftArc, color = fieldColor, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                        }

                        // Lapisan Bumi (Kerak/Samudra -> Mantel -> Inti Luar Cair -> Inti Dalam Padat)
                        drawCircle(color = Color(0xFF0284C7), radius = earthRadius, center = center)
                        drawCircle(color = Color(0xFF16A34A), radius = earthRadius * 0.90f, center = center, style = Stroke(width = 4.dp.toPx()))
                        drawCircle(color = Color(0xFFB45309), radius = earthRadius * 0.78f, center = center)
                        drawCircle(color = Color(0xFFF97316), radius = earthRadius * 0.50f, center = center)
                        drawCircle(color = Color(0xFFFEF08A), radius = earthRadius * 0.24f, center = center)

                        // Sumbu kemiringan dipol magnet Bumi (~11.5°)
                        rotate(degrees = 11.5f, pivot = center) {
                            drawLine(
                                color = primaryTickColor.copy(alpha = 0.55f),
                                start = Offset(center.x, center.y - maxRadius * 0.95f),
                                end = Offset(center.x, center.y + maxRadius * 0.95f),
                                strokeWidth = 1.5.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }

                // Keterangan ringkas kontekstual di bawah kanvas
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceOffWhite,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (modeVisualisasi == 0) Icons.Default.Explore else Icons.Default.Public,
                            contentDescription = null,
                            tint = geoTeal,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (modeVisualisasi == 0) {
                                "Arah hadap: ${arahMataAngin(azimuthAktif)} (${azimuthAktif.roundToInt()}°). Jarum merah selalu menunjuk kutub magnetik Utara."
                            } else {
                                "Konveksi besi-nikel cair pada Inti Luar Bumi menghasilkan medan geomagnetik (~25–65 μT) pelindung Bumi."
                            },
                            fontSize = 12.sp,
                            color = TextSecondary,
                            lineHeight = 17.sp
                        )
                    }
                }
            }
        }

        // 4. Panel Kontrol Manual (Aktif saat mode manual atau sensor tidak tersedia) + Edukasi Anomali
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            border = BorderStroke(1.dp, BorderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!modeSensor || !sensorTersedia) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Sudut Arah Kompas Manual",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = TextPrimary
                        )
                        Text(
                            text = "${manualAzimuth.roundToInt()}° ($kodeArahSingkat)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = geoTeal
                        )
                    }
                    Slider(
                        value = manualAzimuth,
                        onValueChange = { manualAzimuth = it },
                        valueRange = 0f..359f,
                        colors = SliderDefaults.colors(
                            thumbColor = geoTeal,
                            activeTrackColor = geoTeal
                        )
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "Utara (0°)" to 0f,
                            "Timur (90°)" to 90f,
                            "Selatan (180°)" to 180f,
                            "Barat (270°)" to 270f
                        ).forEach { (label, sudut) ->
                            PilihanChip(
                                teks = label,
                                terpilih = kotlin.math.abs(manualAzimuth - sudut) < 5f,
                                accentColor = geoTeal
                            ) {
                                manualAzimuth = sudut
                            }
                        }
                    }

                    HorizontalDivider(color = BorderSubtle, modifier = Modifier.padding(vertical = 4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Intensitas Medan Magnet",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = TextPrimary
                        )
                        Text(
                            text = "${manualMicroTesla.roundToInt()} μT",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = if (manualMicroTesla > 75f) StatusDanger else geoTeal
                        )
                    }
                    Slider(
                        value = manualMicroTesla,
                        onValueChange = { manualMicroTesla = it },
                        valueRange = 15f..140f,
                        colors = SliderDefaults.colors(
                            thumbColor = geoTeal,
                            activeTrackColor = geoTeal
                        )
                    )
                } else {
                    Text(
                        text = "Catatan Pengukuran Geomagnetik",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        color = TextPrimary
                    )
                    Text(
                        text = if (isAnomali) {
                            "Terdeteksi interferensi magnetik (${microTeslaAktif.roundToInt()} μT). Jauhkan HP dari casing bermagnet, speaker, atau logam lalu gerakkan membentuk angka 8 untuk kalibrasi."
                        } else {
                            "Medan magnet sekitar stabil (${microTeslaAktif.roundToInt()} μT) dalam rentang normal permukaan Bumi (25–65 μT). Posisikan HP mendatar untuk akurasi kompas terbaik."
                        },
                        fontSize = 12.5.sp,
                        color = if (isAnomali) StatusDanger else TextSecondary,
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
}
