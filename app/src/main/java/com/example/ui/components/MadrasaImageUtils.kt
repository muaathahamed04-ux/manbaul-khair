package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.model.MadrasaInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

suspend fun encodePickedImageToBase64(
    context: Context,
    uri: Uri,
    maxDimensionPx: Int = 900,
    maxBase64Length: Int = 260_000
): String = withContext(Dispatchers.IO) {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, bounds)
    } ?: throw IllegalArgumentException("Unable to read selected photo")

    val origW = bounds.outWidth
    val origH = bounds.outHeight
    if (origW <= 0 || origH <= 0) {
        throw IllegalArgumentException("Invalid image file selected")
    }

    var inSample = 1
    while (max(origW / inSample, origH / inSample) > maxDimensionPx * 2) {
        inSample *= 2
    }

    val decodeOpts = BitmapFactory.Options().apply {
        inSampleSize = inSample
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    val decoded = resolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, decodeOpts)
    } ?: throw IllegalArgumentException("Unable to decode selected photo")

    val maxSide = max(decoded.width, decoded.height)
    val scaled = if (maxSide > maxDimensionPx) {
        val scale = maxDimensionPx.toFloat() / maxSide.toFloat()
        val targetW = (decoded.width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (decoded.height * scale).roundToInt().coerceAtLeast(1)
        Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
            if (it !== decoded) decoded.recycle()
        }
    } else {
        decoded
    }

    try {
        val qualities = intArrayOf(75, 62, 50, 38)
        for (q in qualities) {
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, q, baos)
            val encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
            if (encoded.length <= maxBase64Length) {
                return@withContext encoded
            }
        }
        // Final smaller downscale fallback
        val smallerW = (scaled.width * 0.65f).roundToInt().coerceAtLeast(1)
        val smallerH = (scaled.height * 0.65f).roundToInt().coerceAtLeast(1)
        val smaller = Bitmap.createScaledBitmap(scaled, smallerW, smallerH, true)
        try {
            val baos = ByteArrayOutputStream()
            smaller.compress(Bitmap.CompressFormat.JPEG, 45, baos)
            val encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
            if (encoded.length > 440_000) {
                throw IllegalArgumentException("Photo is still too large after compression. Pick a smaller image.")
            }
            encoded
        } finally {
            if (smaller !== scaled) smaller.recycle()
        }
    } finally {
        scaled.recycle()
    }
}

@Composable
fun rememberDecodedImageBitmap(base64: String): ImageBitmap? {
    return remember(base64) {
        if (base64.isBlank()) {
            null
        } else {
            runCatching {
                val bytes = Base64.decode(base64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            }.getOrNull()
        }
    }
}

@Composable
fun MadrasaBannerImage(
    bannerBase64: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val decoded = rememberDecodedImageBitmap(bannerBase64)
    if (decoded != null) {
        Image(
            bitmap = decoded,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        Image(
            painter = painterResource(id = R.drawable.img_madrasa_banner),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    }
}

@Composable
fun PremiumTranslucentBackdrop(
    madrasaInfo: MadrasaInfo,
    modifier: Modifier = Modifier
) {
    val bgImage = rememberDecodedImageBitmap(madrasaInfo.backgroundImageBase64)
    val imageAlpha = (madrasaInfo.backgroundOpacity.coerceIn(0, 55) / 100f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Subtle emerald & gold ambient aura so cards always look rich & layered
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.05f),
                            MaterialTheme.colorScheme.background.copy(alpha = 0.92f)
                        )
                    )
                )
        )

        if (bgImage != null && imageAlpha > 0f) {
            Image(
                bitmap = bgImage,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = imageAlpha,
                modifier = Modifier.fillMaxSize()
            )
            // Soft readability veil
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.background.copy(alpha = 0.16f),
                                MaterialTheme.colorScheme.background.copy(alpha = 0.06f),
                                MaterialTheme.colorScheme.background.copy(alpha = 0.22f)
                            )
                        )
                    )
            )
        }
    }
}
