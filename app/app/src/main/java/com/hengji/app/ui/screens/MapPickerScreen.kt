package com.hengji.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hengji.app.map.GaodeTileSource
import com.hengji.app.map.MapConfig
import com.hengji.app.ui.theme.Moss
import com.hengji.app.viewmodel.AppViewModel
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Polygon
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MapPickerScreen(
    vm: AppViewModel,
    initialName: String,
    initialLat: Double,
    initialLon: Double,
    initialRadius: Int,
    onBack: () -> Unit,
    onConfirm: (placeName: String, lat: Double, lon: Double, radius: Int) -> Unit
) {
    val context = LocalContext.current
    val point by vm.location.collectAsStateWithLifecycle()
    var radius by remember { mutableStateOf(initialRadius) }
    var mapView by remember { mutableStateOf<MapView?>(null) }
    var circle by remember { mutableStateOf<Polygon?>(null) }
    val radiusNow = rememberUpdatedState(radius)

    MapConfig.ensure(context)

    DisposableEffect(Unit) {
        onDispose { mapView?.onDetach() }
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                MapView(ctx).apply {
                    setTileSource(GaodeTileSource())
                    setMultiTouchControls(true)
                    setUseDataConnection(true)
                    controller.setZoom(16.0)
                    controller.setCenter(GeoPoint(initialLat, initialLon))

                    val poly = Polygon().apply {
                        fillPaint.color = 0x33177E63
                        outlinePaint.color = 0xFF177E63.toInt()
                        outlinePaint.strokeWidth = 5f
                        points = circlePoints(initialLat, initialLon, radiusNow.value)
                    }
                    overlays.add(poly)
                    circle = poly

                    addMapListener(object : MapListener {
                        override fun onScroll(event: ScrollEvent?): Boolean {
                            val c = mapCenter ?: return false
                            circle?.let {
                                it.points = circlePoints(c.latitude, c.longitude, radiusNow.value)
                                invalidate()
                            }
                            return false
                        }

                        override fun onZoom(event: ZoomEvent?): Boolean {
                            val c = mapCenter ?: return false
                            circle?.let {
                                it.points = circlePoints(c.latitude, c.longitude, radiusNow.value)
                                invalidate()
                            }
                            return false
                        }
                    })
                    mapView = this
                }
            },
            update = { map ->
                circle?.let {
                    it.points = circlePoints(map.mapCenter.latitude, map.mapCenter.longitude, radius)
                    map.invalidate()
                }
            }
        )

        // 中心准星：地图中心即为选点位置
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(38.dp)) {
                val r = size.minDimension / 2f
                drawCircle(color = Color.White, radius = r)
                drawCircle(color = Moss, radius = r * 0.74f)
                drawCircle(color = Color.White, radius = r * 0.24f)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.94f))
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    initialName.ifEmpty { "选择打卡地点" },
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    "拖动地图，让准星对准打卡场景",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(14.dp)
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp))
                .padding(16.dp)
        ) {
            Text(
                "打卡半径",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(2.dp))
            Text("$radius 米 · 圆内才算到达", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Slider(
                value = radius.toFloat(),
                onValueChange = { radius = ((it / 10).toInt() * 10).coerceAtLeast(50) },
                valueRange = 50f..500f,
                steps = 44
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        point?.let { p ->
                            mapView?.controller?.setCenter(GeoPoint(p.lat, p.lon))
                            mapView?.controller?.setZoom(16.5)
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("我的位置", style = MaterialTheme.typography.labelLarge)
                }
                Button(
                    onClick = {
                        val c = mapView?.mapCenter ?: GeoPoint(initialLat, initialLon)
                        onConfirm(initialName, c.latitude, c.longitude, radius)
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Moss),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        "使用此位置",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

/** 以 (lat, lon) 为圆心、半径 meters 画一圈点，供 osmdroid 的 Polygon 围栏使用。 */
private fun circlePoints(lat: Double, lon: Double, meters: Int): List<GeoPoint> {
    val dLat = meters / 111_320.0
    val dLon = meters / (111_320.0 * cos(Math.toRadians(lat)).coerceAtLeast(0.01))
    return (0 until 64).map { i ->
        val theta = 2 * Math.PI * i / 64.0
        GeoPoint(lat + dLat * sin(theta), lon + dLon * cos(theta))
    }
}
