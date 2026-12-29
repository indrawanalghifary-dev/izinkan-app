package com.izinkan.app

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

data class AppEntry(
    val uid: Int,
    val label: String,
    val packages: List<String>,
    val isSystem: Boolean,
    val icon: Drawable,
)

fun loadApps(context: Context): List<AppEntry> {
    val pm = context.packageManager
    val flags = PackageManager.MATCH_UNINSTALLED_PACKAGES or PackageManager.GET_META_DATA
    val byUid = LinkedHashMap<Int, MutableList<PackageInfo>>()
    for (info in pm.getInstalledPackages(flags)) {
        val app = info.applicationInfo ?: continue
        byUid.getOrPut(app.uid) { ArrayList() }.add(info)
    }
    return byUid.map { (uid, infos) ->
        val primary = infos.firstOrNull { it.applicationInfo?.icon != 0 } ?: infos.first()
        val ai = primary.applicationInfo!!
        val label = runCatching { ai.loadLabel(pm).toString() }
            .getOrDefault(primary.packageName)
        val icon = runCatching { ai.loadUnbadgedIcon(pm) }
            .getOrDefault(pm.defaultActivityIcon)
        val systemFlag = ApplicationInfo.FLAG_SYSTEM or
            ApplicationInfo.FLAG_UPDATED_SYSTEM_APP
        val systemPath = ai.sourceDir?.let { path ->
            listOf("/system/", "/vendor/", "/product/", "/system_ext/", "/apex/", "/odm/", "/oem/")
                .any { path.startsWith(it) }
        } == true
        AppEntry(
            uid = uid,
            label = label,
            packages = infos.map { it.packageName }.sorted(),
            isSystem = (ai.flags and systemFlag) != 0 || systemPath,
            icon = icon,
        )
    }.sortedWith(compareBy<AppEntry> { it.label.lowercase() }.thenBy { it.uid })
}

fun Drawable.toImageBitmap(): ImageBitmap {
    val bmp = if (this is BitmapDrawable && bitmap != null && bitmap.isRecycled.not()) {
        bitmap
    } else {
        val w = intrinsicWidth.coerceIn(1, 256)
        val h = intrinsicHeight.coerceIn(1, 256)
        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also {
            setBounds(0, 0, w, h)
            draw(Canvas(it))
        }
    }
    return bmp.asImageBitmap()
}
