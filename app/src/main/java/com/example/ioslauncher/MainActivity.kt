package com.example.ioslauncher

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

data class AppInfo(
    val label: String,
    val packageName: String,
    val icon: Drawable
)

data class IosCustomIcon(
    val vector: ImageVector,
    val gradientColors: List<Color>
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setBackgroundDrawableResource(android.R.color.transparent)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            window.setBackgroundBlurRadius(40)
        }

        setContent {
            val apps = remember { loadInstalledApps(packageManager) }
            IosHomeScreen(apps = apps)
        }
    }

    private fun loadInstalledApps(pm: PackageManager): List<AppInfo> {
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        return pm.queryIntentActivities(intent, 0)
            .filter { it.activityInfo.packageName != packageName }
            .map { resolveInfo ->
                AppInfo(
                    label = resolveInfo.loadLabel(pm).toString(),
                    packageName = resolveInfo.activityInfo.packageName,
                    icon = resolveInfo.loadIcon(pm)
                )
            }
            .sortedBy { it.label.lowercase() }
    }
}

// Замена системных иконок Xiaomi / HyperOS на иконки в стиле iOS
fun getIosStyleIcon(packageName: String, label: String): IosCustomIcon? {
    val pkg = packageName.lowercase()
    val name = label.lowercase()
    return when {
        pkg.contains("contacts") || pkg.contains("dialer") || name.contains("телефон") ->
            IosCustomIcon(Icons.Rounded.Call, listOf(Color(0xFF34C759), Color(0xFF248A3D)))
        pkg.contains("mms") || pkg.contains("messaging") || name.contains("сообщения") ->
            IosCustomIcon(Icons.Rounded.ChatBubble, listOf(Color(0xFF30D158), Color(0xFF28A745)))
        pkg.contains("camera") || name.contains("камера") ->
            IosCustomIcon(Icons.Rounded.PhotoCamera, listOf(Color(0xFF8E8E93), Color(0xFF48484A)))
        pkg.contains("gallery") || pkg.contains("photos") || name.contains("галерея") ->
            IosCustomIcon(Icons.Rounded.PhotoLibrary, listOf(Color(0xFFFF9500), Color(0xFFFF2D55)))
        pkg.contains("settings") || name.contains("настройки") ->
            IosCustomIcon(Icons.Rounded.Settings, listOf(Color(0xFFAEAEB2), Color(0xFF636366)))
        pkg.contains("browser") || pkg.contains("chrome") || name.contains("браузер") ->
            IosCustomIcon(Icons.Rounded.Explore, listOf(Color(0xFF007AFF), Color(0xFF5AC8FA)))
        pkg.contains("calculator") || name.contains("калькулятор") ->
            IosCustomIcon(Icons.Rounded.Calculate, listOf(Color(0xFFFF9F0A), Color(0xFFFF6B00)))
        pkg.contains("deskclock") || pkg.contains("clock") || name.contains("часы") ->
            IosCustomIcon(Icons.Rounded.Schedule, listOf(Color(0xFF2C2C2E), Color(0xFF1C1C1E)))
        pkg.contains("music") || pkg.contains("player") || name.contains("музыка") ->
            IosCustomIcon(Icons.Rounded.MusicNote, listOf(Color(0xFFFF2D55), Color(0xFFFF375F)))
        pkg.contains("notes") || name.contains("заметки") ->
            IosCustomIcon(Icons.Rounded.EditNote, listOf(Color(0xFFFFCC00), Color(0xFFFF9500)))
        pkg.contains("weather") || name.contains("погода") ->
            IosCustomIcon(Icons.Rounded.WbSunny, listOf(Color(0xFF32ADE6), Color(0xFF007AFF)))
        pkg.contains("fileexplorer") || pkg.contains("documents") || name.contains("проводник") ->
            IosCustomIcon(Icons.Rounded.Folder, listOf(Color(0xFF5AC8FA), Color(0xFF007AFF)))
        pkg.contains("maps") || name.contains("карты") ->
            IosCustomIcon(Icons.Rounded.Map, listOf(Color(0xFF34C759), Color(0xFF00C7BE)))
        else -> null
    }
}

// Стиль "Жидкое стекло" (Liquid Glass)
fun Modifier.liquidGlass(cornerRadius: Int = 28): Modifier = this
    .shadow(elevation = 10.dp, shape = RoundedCornerShape(cornerRadius.dp), spotColor = Color.Black.copy(alpha = 0.25f))
    .clip(RoundedCornerShape(cornerRadius.dp))
    .background(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.34f),
                Color.White.copy(alpha = 0.14f)
            )
        )
    )
    .border(
        BorderStroke(
            width = 1.2.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.70f),
                    Color.White.copy(alpha = 0.18f)
                )
            )
        ),
        shape = RoundedCornerShape(cornerRadius.dp)
    )

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun IosHomeScreen(apps: List<AppInfo>) {
    val context = LocalContext.current

    // 4 главных приложения для нижнего дока
    val priorityPackages = listOf("dialer", "contacts", "mms", "browser", "chrome", "camera")
    val dockApps = remember(apps) {
        val found = priorityPackages.mapNotNull { key ->
            apps.find { it.packageName.lowercase().contains(key) }
        }.distinct().take(4)
        if (found.size == 4) found else (found + apps.filterNot { it in found }).take(4)
    }

    val remainingApps = remember(apps, dockApps) { apps.filterNot { it in dockApps } }

    // Разбиваем приложения по страницам: 1-я страница (12 иконок + виджет), остальные по 20 иконок (5x4)
    val pages = remember(remainingApps) {
        val result = mutableListOf<List<AppInfo>>()
        val firstPageCount = 12
        val otherPageCount = 20

        result.add(remainingApps.take(firstPageCount))
        val rest = remainingApps.drop(firstPageCount)
        if (rest.isNotEmpty()) {
            result.addAll(rest.chunked(otherPageCount))
        }
        result
    }

    val pagerState = rememberPagerState(pageCount = { pages.size })

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Горизонтальный пейджер рабочих столов
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f)
        ) { pageIndex ->
            val pageApps = pages[pageIndex]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp)
            ) {
                // Виджет часов отображается на первом рабочем столе
                if (pageIndex == 0) {
                    IosGlassClockWidget()
                    Spacer(modifier = Modifier.height(20.dp))
                }

                // Сетка 4 колонки на текущей странице
                val rows = pageApps.chunked(4)
                Column(
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    rows.forEach { rowApps ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            rowApps.forEach { app ->
                                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                    AppIconItem(app = app, showLabel = true) {
                                        launchApp(context, app.packageName)
                                    }
                                }
                            }
                            // Заполняем пустые ячейки в неполном ряду, чтобы сетка не съезжала
                            repeat(4 - rowApps.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Точки-индикаторы страниц над доком (как в iOS)
        if (pages.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
