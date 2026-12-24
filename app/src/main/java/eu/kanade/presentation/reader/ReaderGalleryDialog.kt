package eu.kanade.presentation.reader

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Rect
import android.util.LruCache
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.ui.reader.model.ReaderPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.components.FastScrollLazyVerticalGrid
import tachiyomi.presentation.core.i18n.stringResource

private const val THUMBNAIL_WIDTH = 360
private const val CACHE_BYTES = 24 * 1024 * 1024

@Composable
fun ReaderGalleryDialog(
    pages: List<ReaderPage>,
    currentPageIndex: Int,
    chapterTitle: String,
    hasPreviousChapter: Boolean,
    hasNextChapter: Boolean,
    isLoadingChapter: Boolean,
    onPreviousChapter: () -> Unit,
    onNextChapter: () -> Unit,
    onPageClick: (ReaderPage) -> Unit,
    onDismissRequest: () -> Unit,
) {
    var chapterChanged by remember { mutableStateOf(false) }
    val cache = remember(pages) {
        object : LruCache<Int, ImageBitmap>(CACHE_BYTES) {
            override fun sizeOf(key: Int, value: ImageBitmap) = value.asAndroidBitmap().byteCount
        }
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.92f))
                .safeDrawingPadding(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        chapterChanged = true
                        onPreviousChapter()
                    },
                    enabled = hasPreviousChapter && !isLoadingChapter,
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                        stringResource(MR.strings.action_previous_chapter),
                        tint = Color.White.copy(alpha = if (hasPreviousChapter && !isLoadingChapter) 1f else 0.3f),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = chapterTitle,
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!isLoadingChapter) {
                        Text(
                            text = stringResource(AYMR.strings.gallery_page_count, pages.size),
                            color = Color.White.copy(alpha = 0.7f),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
                IconButton(
                    onClick = {
                        chapterChanged = true
                        onNextChapter()
                    },
                    enabled = hasNextChapter && !isLoadingChapter,
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        stringResource(MR.strings.action_next_chapter),
                        tint = Color.White.copy(alpha = if (hasNextChapter && !isLoadingChapter) 1f else 0.3f),
                    )
                }
                IconButton(onClick = onDismissRequest) {
                    Icon(Icons.Outlined.Close, stringResource(MR.strings.action_close), tint = Color.White)
                }
            }
            if (isLoadingChapter) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(150.dp),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    userScrollEnabled = false,
                ) {
                    items(6) {
                        Box(modifier = Modifier.aspectRatio(9f / 16f)) { Skeleton() }
                    }
                }
            } else {
                key(pages) {
                    FastScrollLazyVerticalGrid(
                        columns = GridCells.Adaptive(150.dp),
                        state = rememberLazyGridState(
                            initialFirstVisibleItemIndex = if (chapterChanged) {
                                0
                            } else {
                                currentPageIndex.coerceIn(0, pages.lastIndex.coerceAtLeast(0))
                            },
                        ),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(pages, key = { it.index }) { page ->
                            GalleryItem(
                                page = page,
                                cache = cache,
                                isCurrent = page.index == currentPageIndex,
                                onClick = { onPageClick(page) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GalleryItem(
    page: ReaderPage,
    cache: LruCache<Int, ImageBitmap>,
    isCurrent: Boolean,
    onClick: () -> Unit,
) {
    val status by page.statusFlow.collectAsState()
    var model by remember(page) { mutableStateOf<Any?>(cache.get(page.index)) }

    LaunchedEffect(page) {
        // Skip pages that are only passed by while scrolling fast
        delay(150)
        page.chapter.pageLoader?.loadThumbnailPage(page)
    }
    LaunchedEffect(page, status) {
        if (status == Page.State.READY && model == null) {
            model = withContext(Dispatchers.IO) { decodeThumbnail(page) }
            (model as? ImageBitmap)?.let { cache.put(page.index, it) }
        }
    }

    Box(
        modifier = Modifier
            .aspectRatio(9f / 16f)
            .background(Color(0xFF151515))
            .then(if (isCurrent) Modifier.border(2.dp, MaterialTheme.colorScheme.primary) else Modifier)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        when (val image = model) {
            is ImageBitmap -> Image(
                bitmap = image,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
            )
            // Formats the region decoder can't read go through Coil
            is ByteArray -> AsyncImage(
                model = image,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
            )
            else -> if (status == Page.State.ERROR) {
                IconButton(onClick = { page.chapter.pageLoader?.retryPage(page) }) {
                    Icon(Icons.Outlined.Refresh, stringResource(MR.strings.action_retry), tint = Color.White)
                }
            } else {
                Skeleton()
                if (status == Page.State.LOAD_PAGE || status == Page.State.DOWNLOAD_IMAGE) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                }
            }
        }
        Text(
            text = "${page.index + 1}",
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(4.dp)
                .background(Color.Black.copy(alpha = 0.6f))
                .padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun Skeleton() {
    val alpha by rememberInfiniteTransition(label = "skeleton").animateFloat(
        initialValue = 0.04f,
        targetValue = 0.14f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "skeletonAlpha",
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White.copy(alpha = alpha)),
    )
}

/** Decodes only the top 9:16 part, so very tall pages don't get loaded whole. */
@Suppress("DEPRECATION")
private fun decodeThumbnail(page: ReaderPage): Any? {
    val bytes = runCatching { page.stream?.invoke()?.use { it.readBytes() } }.getOrNull() ?: return null
    return runCatching<Any> {
        val decoder = BitmapRegionDecoder.newInstance(bytes, 0, bytes.size, false)!!
        try {
            val region = Rect(0, 0, decoder.width, minOf(decoder.height, decoder.width * 16 / 9))
            var sample = 1
            while (decoder.width / (sample * 2) >= THUMBNAIL_WIDTH) sample *= 2
            val options = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            decoder.decodeRegion(region, options)!!.asImageBitmap()
        } finally {
            decoder.recycle()
        }
    }.getOrDefault(bytes)
}
