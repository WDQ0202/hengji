package com.hengji.app.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import androidx.core.content.ContextCompat
import com.hengji.app.domain.GeoPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 定位采集：优先 GPS，其次网络定位。
 * 用回调方式把 Location 转成 StateFlow，界面只消费 (纬度, 经度) 与精度，
 * 不直接碰 LocationManager，便于以后换成融合定位或高德 SDK。
 */
class LocationTracker(private val context: Context) {

    private val manager: LocationManager? =
        context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

    private val _point = MutableStateFlow<GeoPoint?>(null)
    val point: StateFlow<GeoPoint?> = _point.asStateFlow()

    private val _accuracy = MutableStateFlow(-1f)
    val accuracy: StateFlow<Float> = _accuracy.asStateFlow()

    private val _provider = MutableStateFlow("")
    val provider: StateFlow<String> = _provider.asStateFlow()

    private val _error = MutableStateFlow("")
    val error: StateFlow<String> = _error.asStateFlow()

    private var listener: LocationListener? = null

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun start() {
        if (!hasPermission()) {
            _error.value = "缺少定位权限"
            return
        }
        val m = manager ?: run {
            _error.value = "本机没有定位服务"
            return
        }
        // 先用最后已知位置顶上，再等实时回调，界面不会长时间空白
        listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER).forEach { p ->
            runCatching {
                m.getLastKnownLocation(p)?.let { publish(it) }
            }
        }
        val l = object : LocationListener {
            override fun onLocationChanged(location: Location) = publish(location)
            override fun onProviderEnabled(provider: String) { _error.value = "" }
            override fun onProviderDisabled(provider: String) {
                // 只有 GPS 被关掉才提示；网络定位在模拟器/室内被禁属常态，不该顶到界面最显眼的位置
                if (provider == LocationManager.GPS_PROVIDER) {
                    _error.value = "GPS 已关闭，请在系统设置中打开定位"
                }
            }
        }
        listener = l
        runCatching {
            m.requestLocationUpdates(LocationManager.GPS_PROVIDER, 2000L, 1f, l, Looper.getMainLooper())
        }
        runCatching {
            m.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 3000L, 3f, l, Looper.getMainLooper())
        }
        _error.value = ""
    }

    fun stop() {
        listener?.let { l -> runCatching { manager?.removeUpdates(l) } }
        listener = null
    }

    private fun publish(location: Location) {
        _point.value = GeoPoint(location.latitude, location.longitude)
        _accuracy.value = if (location.hasAccuracy()) location.accuracy else -1f
        _provider.value = when (location.provider) {
            LocationManager.GPS_PROVIDER -> "gps"
            LocationManager.NETWORK_PROVIDER -> "network"
            else -> location.provider ?: "unknown"
        }
    }
}
