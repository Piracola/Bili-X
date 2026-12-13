package com.android.bilix.app.feature.dynamic.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.android.bilix.app.core.ui.AppShapes
import com.android.bilix.app.core.ui.ContainerLevel

internal class CommentImagePreview {
    private class Request(
        val images: List<String>,
        val index: Int,
        val anchor: ImagePreviewSourceAnchor?,
        val text: ImagePreviewTextContent?,
        val motion: ImagePreviewPageMotion?,
    )

    private var current by mutableStateOf<Request?>(null)

    fun show(images: List<String>, index: Int, anchor: ImagePreviewSourceAnchor?, text: ImagePreviewTextContent?) {
        showWithMotion(images, index, anchor, text, null)
    }

    fun showWithMotion(
        images: List<String>,
        index: Int,
        anchor: ImagePreviewSourceAnchor?,
        text: ImagePreviewTextContent?,
        motion: ImagePreviewPageMotion?,
    ) {
        current = if (images.isEmpty()) null else Request(images, index, anchor, text, motion)
    }

    @Composable
    fun Host(useSourceKey: Boolean = false, pageMotion: ImagePreviewPageMotion? = null) {
        val request = current ?: return
        val anchor = request.anchor
        ImagePreviewDialog(
            images = request.images,
            initialIndex = request.index,
            sourceRect = anchor?.rect,
            sourceRects = anchor?.galleryRects.orEmpty(),
            sourceKey = if (useSourceKey) anchor?.sourceKey else null,
            sourcePageMotion = request.motion ?: pageMotion,
            sourceCornerRadiusDp = anchor?.cornerRadiusDp ?: AppShapes.containerCornerDp(ContainerLevel.Field).value,
            textContent = request.text,
            onDismiss = { current = null },
        )
    }
}
