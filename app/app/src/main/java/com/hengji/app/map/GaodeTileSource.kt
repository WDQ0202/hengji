package com.hengji.app.map

import android.content.Context
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.util.MapTileIndex
import java.io.File

/**
 * 高德栅格瓦片源。osmdroid 的 MapTileIndex 里 y 已经是 XYZ 语义（原点左上、向下增长），
 * 与高德一致，因此这里不做 TMS 翻转——若按 2^z-1-y 翻转，会取到镜像位置的瓦片，
 * 表现为一整屏空白。
 */
class GaodeTileSource : OnlineTileSourceBase(
    "Gaode",
    3,
    18,
    256,
    ".png",
    arrayOf("https://webrd01.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=8")
) {
    override fun getTileURLString(pMapTileIndex: Long): String {
        val z = MapTileIndex.getZoom(pMapTileIndex)
        val x = MapTileIndex.getX(pMapTileIndex)
        val y = MapTileIndex.getY(pMapTileIndex)
        return baseUrl + "&x=" + x + "&y=" + y + "&z=" + z
    }
}

/** osmdroid 全局配置：缓存目录放到应用私有目录（API 29+ 必须），并设置 UA。 */
object MapConfig {
    fun ensure(context: Context) {
        val cfg = Configuration.getInstance()
        cfg.userAgentValue = context.packageName
        val base = File(context.getExternalFilesDir(null), "osmdroid")
        cfg.osmdroidBasePath = base
        cfg.osmdroidTileCache = File(base, "tiles")
    }
}
