package com.hilal.fochat

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The gallery: only pictures the person actually sent, each one still tied to its chat. */
@Composable
internal fun ImagesWorkspace(
    images: List<ChatImage> = emptyList(),
    status: String? = null,
    open: Pair<ChatImage, ImageBitmap?>? = null,
    onBack: () -> Unit = {},
    onOpen: (ChatImage) -> Unit = {},
    onCloseOne: () -> Unit = {},
    onOpenChat: (ChatImage) -> Unit = {},
) {
    BackHandler { if (open != null) onCloseOne() else onBack() }
    if (open != null) {
        val (image, bitmap) = open
        Column(Modifier.fillMaxSize().background(Light.page).windowInsetsPadding(WindowInsets.safeDrawing)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButtonTint(AIcons.back, "Back to the gallery", onClick = onCloseOne)
                Column(Modifier.weight(1f).padding(start = 6.dp)) {
                    Text(image.title, color = Light.ink, fontSize = 17.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(image.localTime(), color = Light.textSecondary, fontSize = 13.sp)
                }
                Box(Modifier.height(38.dp).clip(CircleShape).background(Light.accent).pressable { onOpenChat(image) }.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                    Text("Open chat", color = Light.white, fontSize = 14.sp)
                }
            }
            Box(Modifier.fillMaxWidth().weight(1f).padding(12.dp), contentAlignment = Alignment.Center) {
                if (bitmap != null) {
                    Image(bitmap, contentDescription = "Picture from " + image.title, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                } else {
                    Text("Loading the picture…", color = Light.textSecondary, fontSize = 14.sp)
                }
            }
        }
        return
    }
    Column(Modifier.fillMaxSize().background(Light.page).windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 24.dp)) {
        Spacer(Modifier.height(17.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButtonTint(AIcons.back, "Back", onClick = onBack)
            Text("Images", color = Light.ink, fontSize = 19.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 6.dp))
        }
        status?.let { Text(it, color = Light.textSecondary, fontSize = 14.sp, modifier = Modifier.padding(vertical = 10.dp)) }
        if (images.isEmpty() && status == null) {
            Text("No pictures yet. Pictures you send in a chat are kept here, with the chat they came from.", color = Light.textSecondary, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(vertical = 14.dp))
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(images, key = { it.id }) { image ->
                    ThumbnailTile(image, onOpen = { onOpen(image) })
                }
            }
        }
    }
}

/** One tile: its own real picture, fetched once and remembered while the screen is open. */
@Composable
private fun ThumbnailTile(image: ChatImage, onOpen: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var bitmap by remember(image.id) { mutableStateOf(ThumbnailCache.get(image.id)) }
    LaunchedEffect(image.id) {
        if (bitmap != null) return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) { Api.imageThumb(ctx, image.id) }
        if (loaded is ApiResult.Ok && loaded.value != null) {
            ThumbnailCache.put(image.id, loaded.value)
            bitmap = loaded.value
        }
    }
    Box(
        Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(12.dp)).background(Light.tile).pressable(onClick = onOpen),
        contentAlignment = Alignment.Center,
    ) {
        val shown = bitmap
        if (shown != null) {
            Image(shown, contentDescription = "Picture from " + image.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            AIcon(AIcons.image, tint = Light.textSecondary, size = 22.dp)
        }
    }
}

/** Kept in memory only, so closing the screen frees every picture. */
private object ThumbnailCache {
    private val entries = LinkedHashMap<String, ImageBitmap>()
    fun get(id: String): ImageBitmap? = entries[id]
    fun put(id: String, picture: ImageBitmap) {
        entries[id] = picture
        while (entries.size > 60) entries.remove(entries.keys.first())
    }
}

/** Loads the gallery and one picture at a time; the list itself never invents a tile. */
@Composable
internal fun ImagesHost(onExit: () -> Unit, onOpenChat: (String) -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var images by remember { mutableStateOf<List<ChatImage>>(emptyList()) }
    var status by remember { mutableStateOf<String?>("Loading…") }
    var open by remember { mutableStateOf<Pair<ChatImage, ImageBitmap?>?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        when (val result = withContext(Dispatchers.IO) { Api.imageList(ctx) }) {
            is ApiResult.Ok -> { images = result.value; status = null }
            is ApiResult.Failure -> status = result.message
        }
    }
    ImagesWorkspace(
        images = images,
        status = status,
        open = open,
        onBack = onExit,
        onCloseOne = { open = null },
        onOpen = { image ->
            open = image to null
            scope.launch {
                val result = withContext(Dispatchers.IO) { Api.imageOpen(ctx, image.id) }
                if (result is ApiResult.Ok) open = image to result.value
            }
        },
        onOpenChat = { image -> onOpenChat(image.conversationId) },
    )
}
