package com.example.ioslauncher

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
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

        setContent {
            val apps = remember { loadInstalledApps(packageManager) }
            IosHomeScreen(apps = apps)
        }
    }

    private fun loadInstalledApps(pm: PackageManager): List<AppInfo> {
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        return try {
            pm.queryIntentActivities(intent, 0)
                .filter { it.activityInfo.packageName != packageName }
                .map { resolveInfo ->
                    AppInfo(
                        label = resolveInfo.loadLabel(pm).toString(),
                        packageName = resolveInfo.activityInfo.packageName,
                        icon = resolveInfo.loadIcon(pm)
                    )
                }
                .sortedBy { it.label.lowercase() }
        } catch (e: Exception) {
            emptyList()
        }
    }
}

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

fun Modifier.liquidGlass(cornerRadius: Int = 28): Modifier = this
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

    val priorityPackages = listOf("dialer", "contacts", "mms", "browser", "chrome", "camera")
    val dockApps = remember(apps) {
        val found = priorityPackages.mapNotNull { key ->
            apps.find { it.packageName.lowercase().contains(key) }
        }.distinct().take(4)
        if (found.size == 4) found else (found + apps.filterNot { it in found }).take(4)
    }

    val remainingApps = remember(apps, dockApps) { apps.filterNot { it in dockApps } }

    val pages = remember(remainingApps) {
        val result = mutableListOf<List<AppInfo>>()
        val firstPageCount = 12
        val otherPageCount = 20

        result.add(remainingApps.take(firstPageCount))
        val rest = remainingApps.drop(firstPageCount)
        if (rest.isNotEmpty()) {
            result.addAll(rest.chunked(otherPageCount))
        }
        if (result.isEmpty()) result.add(emptyList())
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
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f)
        ) { pageIndex ->
            val pageApps = pages.getOrElse(pageIndex) { emptyList() }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp)
            ) {
                if (pageIndex == 0) {
                    IosGlassClockWidget()
                    Spacer(modifier = Modifier.height(20.dp))
                }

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
                            repeat(4 - rowApps.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        if (pages.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(pages.size) { index ->
                    val isSelected = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .size(if (isSelected) 8.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) Color.White else Color.White.copy(alpha = 0.4f))
                    )
                }
            }
        }

        if (dockApps.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .liquidGlass(cornerRadius = 30)
                    .padding(vertical = 14.dp, horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                dockApps.forEach { app ->
                    AppIconItem(app = app, showLabel = false) {
                        launchApp(context, app.packageName)
                    }
                }
            }
        }
    }
}

@Composable
fun IosGlassClockWidget() {
    var currentTime by remember { mutableStateOf(Date()) }

    LaunchedEffect(Unit) {
        while (true) {
            currentTime = Date()
            delay(1000L)
        }
    }

    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dateFormat = remember { SimpleDateFormat("EEEE, d MMMM", Locale("ru")) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(cornerRadius = 26)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = dateFormat.format(currentTime).replaceFirstChar { it.uppercase() },
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = timeFormat.format(currentTime),
                color = Color.White,
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Icon(
            imageVector = Icons.Rounded.WbSunny,
            contentDescription = null,
            tint = Color(0xFFFFD60A),
            modifier = Modifier.size(42.dp)
        )
    }
}

@Composable
fun AppIconItem(app: AppInfo, showLabel: Boolean, onClick: () -> Unit) {
    val customIcon = remember(app.packageName) { getIosStyleIcon(app.packageName, app.label) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }
    ) {
        if (customIcon != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(Brush.verticalGradient(customIcon.gradientColors))
            ) {
                Icon(
                    imageVector = customIcon.vector,
                    contentDescription = app.label,
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
            }
        } else {
            val bitmap = remember(app.packageName) {
                try {
                    app.icon.toBitmap(width = 140, height = 140).asImageBitmap()
                } catch (e: Exception) {
                    null
                }
            }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = app.label,
                    modifier = Modifier
                        .size(60.dp)
                        .clip(RoundedCornerShape(15.dp))
                )
            }
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = app.label,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

fun launchApp(context: android.content.Context, packageName: String) {
    try {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
        launchIntent?.let { context.startActivity(it) }
    } catch (e: Exception) {
        e.printStackTrace()
    }
}
