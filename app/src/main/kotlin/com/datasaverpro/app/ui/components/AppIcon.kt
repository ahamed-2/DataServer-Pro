package com.datasaverpro.app.ui.components

import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.datasaverpro.app.ui.theme.DspColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object AppIconCache {
    private val cache = LruCache<String, ImageBitmap>(160)
    operator fun get(pkg: String): ImageBitmap? = cache.get(pkg)
    fun put(pkg: String, icon: ImageBitmap) = cache.put(pkg, icon)
}

/**
 * Real installed-app icon loaded from PackageManager off the main thread and
 * cached in memory. Falls back to a neon letter avatar only when the package
 * manager cannot provide an icon.
 */
@Composable
fun AppIcon(
    packageName: String,
    label: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
) {
    val context = LocalContext.current
    val icon by produceState<ImageBitmap?>(
        initialValue = AppIconCache[packageName],
        packageName,
    ) {
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                runCatching {
                    context.packageManager.getApplicationIcon(packageName)
                        .toBitmap(96, 96)
                        .asImageBitmap()
                        .also { AppIconCache.put(packageName, it) }
                }.getOrNull()
            }
        }
    }

    val shape = RoundedCornerShape(14.dp)
    val loaded = icon
    if (loaded != null) {
        Box(
            modifier
                .size(size)
                .clip(shape)
                .background(DspColors.GlassFill)
                .border(1.dp, DspColors.GlassBorderEnd, shape)
                .padding(1.dp),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                bitmap = loaded,
                contentDescription = null,
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(13.dp)),
            )
        }
    } else {
        Box(
            modifier
                .size(size)
                .clip(shape)
                .background(Brush.linearGradient(listOf(DspColors.Neon, DspColors.DeepGreen)))
                .border(1.dp, DspColors.Neon.copy(alpha = 0.45f), shape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                label.firstOrNull()?.uppercase() ?: "?",
                style = MaterialTheme.typography.titleMedium,
                color = DspColors.OnNeon,
            )
        }
    }
}
