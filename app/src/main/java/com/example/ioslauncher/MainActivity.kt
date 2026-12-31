package com.example.ioslauncher

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        window.setBackgroundDrawableResource(android.R.color.transparent)
        setContent {
            val apps = remember { loadInstalledApps(packageManager) }
            IosHomeScreen(apps, remember(apps) { apps.associateBy { it.packageName } })
        }
    }

    private fun loadInstalledApps(pm: PackageManager): List<AppInfo> {
        val intent = Intent(Intent.ACTION_MAIN, null).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        return try {
            pm.queryIntentActivities(intent, 0).filter { it.activityInfo.packageName != packageName }
                .map { AppInfo(it.loadLabel(pm).toString(), it.activityInfo.packageName, it.loadIcon(pm)) }
                .sortedBy { it.label.lowercase() }
        } catch (_: Exception) { emptyList() }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun IosHomeScreen(apps: List<AppInfo>, appMap: Map<String, AppInfo>) {
    val context = LocalContext.current
    val dockApps = remember(apps) {
        val keys = listOf("dialer", "contacts", "mms", "browser", "chrome", "camera")
        val found = keys.mapNotNull { k -> apps.find { it.packageName.lowercase().contains(k) } }.distinct().take(4)
        if (found.size == 4) found else (found + apps.filterNot { it in found }).take(4)
    }
    var items by remember(apps) { mutableStateOf(loadDesktopLayout(context, apps, dockApps.map { it.packageName }.toSet())) }
    var isEdit by remember { mutableStateOf(false) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var folderId by remember { mutableStateOf<String?>(null) }

    val angle by rememberInfiniteTransition("").animateFloat(-2.2f, 2.2f, infiniteRepeatable(tween(130), RepeatMode.Reverse), "")
    BackHandler(enabled = folderId != null || isEdit) {
        if (folderId != null) folderId = null else { isEdit = false; selectedId = null }
    }

    val pages = remember(items) {
        val res = mutableListOf(items.take(12))
        val rest = items.drop(12)
        if (rest.isNotEmpty()) res.addAll(rest.chunked(20))
        res
    }
    val pagerState = rememberPagerState { pages.size }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(vertical = 8.dp), Arrangement.SpaceBetween) {
            if (isEdit) {
                Row(Modifier.fillMaxWidth().padding(18.dp, 4.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text(if (selectedId == null) "Выберите иконку" else "Нажмите куда переместить", color = Color.White, fontSize = 13.sp, modifier = Modifier.liquidGlass(16).padding(12.dp, 6.dp))
                    Box(Modifier.liquidGlass(16).clickable { isEdit = false; selectedId = null }.padding(14.dp, 6.dp)) {
                        Text("Готово", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
            HorizontalPager(pagerState, Modifier.weight(1f)) { page ->
                Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
                    if (page == 0 && !isEdit) { IosGlassClockWidget(); Spacer(Modifier.height(18.dp)) }
                    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                        pages.getOrElse(page) { emptyList() }.chunked(4).forEach { row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                row.forEach { item ->
                                    val sel = selectedId == item.id
                                    Box(Modifier.weight(1f).graphicsLayer { rotationZ = if (isEdit) angle else 0f; scaleX = if (sel) 1.12f else 1f; scaleY = if (sel) 1.12f else 1f }, contentAlignment = Alignment.Center) {
                                        DesktopCell(item, appMap, isEdit, sel,
                                            onTap = {
                                                if (!isEdit) {
                                                    if (item.isFolder) folderId = item.id else item.packageNames.firstOrNull()?.let { launchApp(context, it) }
                                                } else if (selectedId == null) selectedId = item.id
                                                else if (selectedId == item.id) selectedId = null
                                                else {
                                                    val i1 = items.indexOfFirst { it.id == selectedId }
                                                    val i2 = items.indexOfFirst { it.id == item.id }
                                                    if (i1 != -1 && i2 != -1) {
                                                        val m = items.toMutableList(); val tmp = m[i1]; m[i1] = m[i2]; m[i2] = tmp
                                                        items = m; saveDesktopLayout(context, m)
                                                    }
                                                    selectedId = null
                                                }
                                            },
                                            onLongPress = { isEdit = true; selectedId = item.id },
                                            onGroupWithSelected = {
                                                val i1 = items.indexOfFirst { it.id == selectedId }
                                                val i2 = items.indexOfFirst { it.id == item.id }
                                                if (i1 != -1 && i2 != -1 && i1 != i2) {
                                                    val m = items.toMutableList()
                                                    val merged = (m[i2].packageNames + m[i1].packageNames).distinct()
                                                    m[i2] = DesktopItem("folder_${System.currentTimeMillis()}", true, if (m[i2].isFolder) m[i2].folderName else "Папка", merged)
                                                    m.removeAt(i1); items = m; saveDesktopLayout(context, m); selectedId = null
                                                }
                                            }
                                        )
                                    }
                                }
                                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
            if (pages.size > 1) {
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), Arrangement.Center) {
                    repeat(pages.size) { i -> Box(Modifier.padding(4.dp).size(if (pagerState.currentPage == i) 8.dp else 6.dp).clip(CircleShape).background(if (pagerState.currentPage == i) Color.White else Color.White.copy(0.4f))) }
                }
            }
            if (dockApps.isNotEmpty()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp).liquidGlass(30).padding(16.dp, 14.dp), Arrangement.SpaceAround) {
                    dockApps.forEach { app -> AppIconVisual(app, false) { launchApp(context, app.packageName) } }
                }
            }
        }
        items.find { it.id == folderId }?.let { folder ->
            FolderModalOverlay(folder, appMap, context, onClose = { folderId = null }) { pkg ->
                val m = items.toMutableList(); val idx = m.indexOfFirst { it.id == folder.id }
                if (idx != -1) {
                    val left = folder.packageNames.filter { it != pkg }
                    if (left.isEmpty()) { m.removeAt(idx); folderId = null } else m[idx] = folder.copy(packageNames = left)
                    m.add(DesktopItem(pkg, false, packageNames = listOf(pkg)))
                    items = m; saveDesktopLayout(context, m)
                }
            }
        }
    }
}
