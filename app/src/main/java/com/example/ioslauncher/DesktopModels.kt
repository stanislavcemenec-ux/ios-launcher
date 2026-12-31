package com.example.ioslauncher

import android.content.Context
import android.graphics.drawable.Drawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

data class AppInfo(val label: String, val packageName: String, val icon: Drawable)
data class IosCustomIcon(val vector: ImageVector, val gradientColors: List<Color>)
data class DesktopItem(
    val id: String,
    val isFolder: Boolean = false,
    val folderName: String = "Папка",
    val packageNames: List<String> = emptyList()
)

fun saveDesktopLayout(context: Context, items: List<DesktopItem>) {
    context.getSharedPreferences("ios_launcher_prefs", Context.MODE_PRIVATE)
        .edit().putString("desktop_items", Gson().toJson(items)).apply()
}

fun loadDesktopLayout(context: Context, allApps: List<AppInfo>, dockPackages: Set<String>): List<DesktopItem> {
    val json = context.getSharedPreferences("ios_launcher_prefs", Context.MODE_PRIVATE)
        .getString("desktop_items", null)
    val valid = allApps.map { it.packageName }.toSet()

    if (json != null) {
        try {
            val type = object : TypeToken<List<DesktopItem>>() {}.type
            val saved: List<DesktopItem> = Gson().fromJson(json, type)
            val cleaned = saved.mapNotNull { item ->
                val existing = item.packageNames.filter { it in valid && it !in dockPackages }
                if (existing.isEmpty()) null else item.copy(packageNames = existing)
            }.toMutableList()

            val placed = cleaned.flatMap { it.packageNames }.toSet()
            allApps.filter { it.packageName !in placed && it.packageName !in dockPackages }
                .forEach { cleaned.add(DesktopItem(it.packageName, false, packageNames = listOf(it.packageName))) }
            return cleaned
        } catch (_: Exception) {}
    }
    return allApps.filter { it.packageName !in dockPackages }
        .map { DesktopItem(it.packageName, false, packageNames = listOf(it.packageName)) }
}

fun getIosStyleIcon(packageName: String, label: String): IosCustomIcon? {
    val p = packageName.lowercase()
    val n = label.lowercase()
    return when {
        p.contains("contacts") || p.contains("dialer") || n.contains("телефон") -> IosCustomIcon(Icons.Rounded.Call, listOf(Color(0xFF34C759), Color(0xFF248A3D)))
        p.contains("mms") || p.contains("messaging") || n.contains("сообщения") -> IosCustomIcon(Icons.Rounded.ChatBubble, listOf(Color(0xFF30D158), Color(0xFF28A745)))
        p.contains("camera") || n.contains("камера") -> IosCustomIcon(Icons.Rounded.PhotoCamera, listOf(Color(0xFF8E8E93), Color(0xFF48484A)))
        p.contains("gallery") || p.contains("photos") || n.contains("галерея") -> IosCustomIcon(Icons.Rounded.PhotoLibrary, listOf(Color(0xFFFF9500), Color(0xFFFF2D55)))
        p.contains("settings") || n.contains("настройки") -> IosCustomIcon(Icons.Rounded.Settings, listOf(Color(0xFFAEAEB2), Color(0xFF636366)))
        p.contains("browser") || p.contains("chrome") || n.contains("браузер") -> IosCustomIcon(Icons.Rounded.Explore, listOf(Color(0xFF007AFF), Color(0xFF5AC8FA)))
        p.contains("calculator") || n.contains("калькулятор") -> IosCustomIcon(Icons.Rounded.Calculate, listOf(Color(0xFFFF9F0A), Color(0xFFFF6B00)))
        p.contains("clock") || n.contains("часы") -> IosCustomIcon(Icons.Rounded.Schedule, listOf(Color(0xFF2C2C2E), Color(0xFF1C1C1E)))
        p.contains("music") || n.contains("музыка") -> IosCustomIcon(Icons.Rounded.MusicNote, listOf(Color(0xFFFF2D55), Color(0xFFFF375F)))
        p.contains("notes") || n.contains("заметки") -> IosCustomIcon(Icons.Rounded.EditNote, listOf(Color(0xFFFFCC00), Color(0xFFFF9500)))
        p.contains("weather") || n.contains("погода") -> IosCustomIcon(Icons.Rounded.WbSunny, listOf(Color(0xFF32ADE6), Color(0xFF007AFF)))
        p.contains("fileexplorer") || n.contains("проводник") -> IosCustomIcon(Icons.Rounded.Folder, listOf(Color(0xFF5AC8FA), Color(0xFF007AFF)))
        p.contains("maps") || n.contains("карты") -> IosCustomIcon(Icons.Rounded.Map, listOf(Color(0xFF34C759), Color(0xFF00C7BE)))
        else -> null
    }
}

fun Modifier.liquidGlass(cornerRadius: Int = 28): Modifier = this
    .clip(RoundedCornerShape(cornerRadius.dp))
    .background(Brush.verticalGradient(listOf(Color.White.copy(0.34f), Color.White.copy(0.14f))))
    .border(BorderStroke(1.2.dp, Brush.verticalGradient(listOf(Color.White.copy(0.70f), Color.White.copy(0.18f)))), RoundedCornerShape(cornerRadius.dp))
