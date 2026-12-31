package com.example.ioslauncher

import android.content.Context
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DesktopCell(
    item: DesktopItem, appMap: Map<String, AppInfo>,
    isEditMode: Boolean, isSelected: Boolean,
    onTap: () -> Unit, onLongPress: () -> Unit, onGroupWithSelected: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.combinedClickable(onClick = onTap, onLongClick = onLongPress)
    ) {
        if (item.isFolder) {
            val preview = item.packageNames.take(4).mapNotNull { appMap[it] }
            Box(Modifier.size(60.dp).liquidGlass(15).padding(7.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    preview.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            row.forEach { AppIconBox(it, 21, 5) }
                        }
                    }
                }
            }
            Spacer(Modifier.height(5.dp))
            Text(item.folderName, color = Color.White, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        } else {
            appMap[item.packageNames.firstOrNull()]?.let { AppIconVisual(it, true) }
        }
        if (isEditMode && !isSelected) {
            Text("+ В папку", color = Color(0xFFFFD60A), fontSize = 10.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, modifier = Modifier.padding(top = 2.dp).clickable { onGroupWithSelected() })
        }
    }
}

@Composable
fun AppIconVisual(app: AppInfo, showLabel: Boolean, onClick: (() -> Unit)? = null) {
    val mod = if (onClick != null) Modifier.clickable { onClick() } else Modifier
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = mod) {
        AppIconBox(app, 60, 15)
        if (showLabel) {
            Spacer(Modifier.height(5.dp))
            Text(app.label, color = Color.White, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun AppIconBox(app: AppInfo, sizeDp: Int, radiusDp: Int) {
    val custom = remember(app.packageName) { getIosStyleIcon(app.packageName, app.label) }
    if (custom != null) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(sizeDp.dp).clip(RoundedCornerShape(radiusDp.dp)).background(Brush.verticalGradient(custom.gradientColors))) {
            Icon(custom.vector, null, tint = Color.White, modifier = Modifier.size((sizeDp * 0.56).dp))
        }
    } else {
        val bmp = remember(app.packageName) { try { app.icon.toBitmap(140, 140).asImageBitmap() } catch (_: Exception) { null } }
        if (bmp != null) Image(bmp, null, modifier = Modifier.size(sizeDp.dp).clip(RoundedCornerShape(radiusDp.dp)))
    }
}

@Composable
fun IosGlassClockWidget() {
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) { while (true) { now = Date(); delay(1000L) } }
    Row(Modifier.fillMaxWidth().liquidGlass(26).padding(20.dp, 16.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Column {
            Text(SimpleDateFormat("EEEE, d MMMM", Locale("ru")).format(now).replaceFirstChar { it.uppercase() }, color = Color.White.copy(0.85f), fontSize = 14.sp)
            Text(SimpleDateFormat("HH:mm", Locale.getDefault()).format(now), color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Bold)
        }
        Icon(Icons.Rounded.WbSunny, null, tint = Color(0xFFFFD60A), modifier = Modifier.size(42.dp))
    }
}

fun launchApp(context: Context, packageName: String) {
    try { context.packageManager.getLaunchIntentForPackage(packageName)?.let { context.startActivity(it) } } catch (_: Exception) {}
}
