package com.example.automation

import android.content.ClipData
import android.content.ContentValues
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Log
import androidx.core.content.FileProvider
import com.example.data.model.MarketConfig
import com.example.data.model.PostFormat
import com.example.data.model.ScheduledPost
import com.example.data.model.VisualStyle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

object FacebookShareHelper {

    private const val TAG = "FacebookShareHelper"
    private const val FB_MAIN_PACKAGE = "com.facebook.katana"
    private const val FB_GROUPS_FEED_URL = "https://www.facebook.com/groups/feed/"
    private const val FB_GROUPS_DEEPLINK = "fb://groups"
    private const val FB_LITE_PACKAGE = "com.facebook.lite"
    private const val WA_MAIN_PACKAGE = "com.whatsapp"
    private const val WA_BUSINESS_PACKAGE = "com.whatsapp.w4b"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    fun copyPostText(context: Context, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("MaxBot Copy", text))
    }

    private fun isPackageInstalled(context: Context, pkg: String): Boolean {
        val pm = context.packageManager
        return try {
            pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
            true
        } catch (_: NoSuchMethodError) {
            @Suppress("DEPRECATION")
            try {
                pm.getPackageInfo(pkg, 0)
                true
            } catch (_: Exception) {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun findTargetPackage(context: Context, format: PostFormat): String? {
        val candidates = when (format) {
            PostFormat.WHATSAPP_STATUS -> listOf(WA_MAIN_PACKAGE, WA_BUSINESS_PACKAGE)
            PostFormat.REVOLICO -> emptyList() // Revolico no se abre: solo se copia el texto.
            PostFormat.FEED, PostFormat.MARKETPLACE, PostFormat.DIASPORA, PostFormat.REELS ->
                listOf(FB_MAIN_PACKAGE, FB_LITE_PACKAGE)
        }
        return candidates.firstOrNull { isPackageInstalled(context, it) }
    }

private fun openFacebookGroupsFeed(context: Context): Result<Boolean> {
    try {
        val deepLink = Intent(Intent.ACTION_VIEW, Uri.parse(FB_GROUPS_DEEPLINK)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (deepLink.resolveActivity(context.packageManager) != null) {
            context.startActivity(deepLink)
            return Result.success(true)
        }
    } catch (_: Exception) {
    }
    return try {
        val web = Intent(Intent.ACTION_VIEW, Uri.parse(FB_GROUPS_FEED_URL)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(web)
        Result.success(true)
    } catch (e: Exception) {
        Result.failure(e)
    }
}

    suspend fun launchFacebookShare(
        context: Context,
        post: ScheduledPost,
        format: PostFormat = PostFormat.FEED,
        marketConfig: MarketConfig = MarketConfig(),
        visualStyle: VisualStyle = VisualStyle.COLLAGE_CARD
    ): Result<Boolean> {
        val fullCopy = post.formattedCopyFor(format, marketConfig)
        copyPostText(context, fullCopy)

        // Revolico: no hay app a la que compartir; el título y la
        // descripción ya están en el portapapeles para pegarlos en
        // revolico.com. No se genera imagen ni se abre el chooser.
        if (format == PostFormat.REVOLICO) {
            return Result.success(false)
        }

        val (imageUri, promoImageFile) = prepareShareableImageUri(
            context = context,
            post = post,
            marketConfig = marketConfig,
            visualStyle = visualStyle
        )
        // Si el anuncio tiene fotos pero no se pudo preparar ninguna
        // imagen, no abrir un compositor de solo texto: Facebook ignora
        // EXTRA_TEXT y el compositor quedaría vacío, aunque el flujo
        // devolvería éxito y el anuncio se marcaría como publicado.
        if (post.allImageUrls.isNotEmpty() && imageUri == null) return Result.failure(Exception("No se pudo cargar la foto, revisa la conexión e inténtalo de nuevo."))
        // Como en TiendaMax, la foto queda también en la galería para elegirla en Facebook.
        if ((format == PostFormat.FEED || format == PostFormat.MARKETPLACE) && promoImageFile != null) {
            savePromoImageToGallery(context, promoImageFile, post.productId.toString())
        }
        val targetPackage = findTargetPackage(context, format)

        return withContext(Dispatchers.Main) {
            try {
                // Como en TiendaMax: en FEED y Marketplace se abre la lista de
                // grupos y NO el compositor del muro. El compositor que abre otra
                // app no muestra la opción de compartir en varios grupos; el
                // compositor nativo que se abre desde dentro de Facebook sí.
                // La foto ya quedó en la galería y el texto copiado.
                if (format == PostFormat.FEED || format == PostFormat.MARKETPLACE) {
                    return@withContext openFacebookGroupsFeed(context)
                }
                val baseIntent = if (imageUri != null) {
                    Intent(Intent.ACTION_SEND).apply {
                        type = "image/jpeg"
                        putExtra(Intent.EXTRA_STREAM, imageUri)
                        putExtra(Intent.EXTRA_TEXT, fullCopy)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                } else {
                    Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, fullCopy)
                    }
                }

                if (targetPackage != null) {
                    baseIntent.setPackage(targetPackage)
                    baseIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(baseIntent)
                    Result.success(true)
                } else {
                    val chooserTitle = when (format) {
                        PostFormat.WHATSAPP_STATUS -> "Compartir en Estado de WhatsApp"
                        PostFormat.MARKETPLACE -> "Publicar en Facebook Marketplace"
                        PostFormat.DIASPORA -> "Publicar para cubanos en el exterior"
                        PostFormat.REELS -> "Compartir guion / Reel en Facebook"
                        PostFormat.REVOLICO -> "Copiar texto para Revolico"
                        PostFormat.FEED -> "Publicar en Facebook o Grupos"
                    }
                    val chooser = Intent.createChooser(baseIntent, chooserTitle).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(chooser)
                    Result.success(false)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Error launching share", e)
                try {
                    val fallback = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, fullCopy)
                    }
                    val chooser = Intent.createChooser(fallback, "Compartir anuncio").apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(chooser)
                    Result.success(false)
                } catch (inner: Exception) {
                    Result.failure(inner)
                }
            }
        }
    }

    suspend fun preparePromoPreviewFile(
        context: Context,
        post: ScheduledPost,
        marketConfig: MarketConfig,
        visualStyle: VisualStyle = VisualStyle.COLLAGE_CARD
    ): File? = withContext(Dispatchers.IO) {
        val urls = post.allImageUrls
        if (urls.isEmpty()) return@withContext null
        // Reutilizar la vista previa ya generada por PostPreviewSheet:
        // si el archivo de caché ya existe y no está vacío, usarlo
        // directamente sin volver a descargar las fotos del producto.
        val cachedFile = File(File(context.cacheDir, "share"), "tiendamax_" + visualStyle.name.lowercase() + "_" + post.productId + ".jpg")
        if (cachedFile.exists() && cachedFile.length() > 0L) return@withContext cachedFile
        try {
            val loaded = when (visualStyle) {
                VisualStyle.COLLAGE_CARD -> urls.take(4).mapNotNull { downloadBitmap(it) }
                VisualStyle.PROMO_CARD, VisualStyle.CLEAN_PHOTO -> listOfNotNull(downloadBitmap(urls.first()))
            }
            if (loaded.isEmpty()) return@withContext null

            val rendered = renderStyledBitmap(loaded, post, marketConfig, visualStyle)
            val shareDir = File(context.cacheDir, "share").apply { mkdirs() }
            val outFile = File(shareDir, "tiendamax_${visualStyle.name.lowercase()}_${post.productId}.jpg")
            FileOutputStream(outFile).use { fos ->
                rendered.compress(Bitmap.CompressFormat.JPEG, 92, fos)
            }
            loaded.forEach { if (it !== rendered) it.recycle() }
            if (rendered !in loaded) rendered.recycle()
            outFile
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Promo card preview error: ${e.message}")
            null
        }
    }

    private suspend fun prepareShareableImageUri(
        context: Context,
        post: ScheduledPost,
        marketConfig: MarketConfig,
        visualStyle: VisualStyle
    ): Pair<Uri?, File?> = withContext(Dispatchers.IO) {
        val outFile = preparePromoPreviewFile(context, post, marketConfig, visualStyle)
            ?: return@withContext null to null
        try {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            ) to outFile
        } catch (e: Exception) {
            Log.w(TAG, "Could not prepare FileProvider URI: ${e.message}")
            null to outFile
        }
    }

        /**
     * Guarda una copia de la imagen promocional en la galería pública
     * (Pictures/TiendaMax, tiendamax_<productId>.jpg) para que aparezca en el
     * selector de fotos de la app de Facebook. Si no se puede guardar, solo se
     * registra un log y el flujo sigue con la imagen de caché.
     */
    @Suppress("DEPRECATION")
    private suspend fun savePromoImageToGallery(
        context: Context,
        imageFile: File,
        productId: String,
    ) = withContext(Dispatchers.IO) {
        try {
            val fileName = "tiendamax_" + productId + ".jpg"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/TiendaMax")
                } else {
                    val galleryDir = File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                        "TiendaMax",
                    ).apply { mkdirs() }
                    put(MediaStore.Images.Media.DATA, File(galleryDir, fileName).absolutePath)
                }
            }
            val galleryUri = context.contentResolver.insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                values,
            )
            if (galleryUri == null) {
                Log.w(TAG, "No se pudo guardar la imagen promocional en la galería.")
            } else {
                val outputStream = context.contentResolver.openOutputStream(galleryUri)
                if (outputStream == null) {
                    context.contentResolver.delete(galleryUri, null, null)
                    Log.w(TAG, "No se pudo guardar la imagen promocional en la galería.")
                } else {
                    outputStream.use { output ->
                        FileInputStream(imageFile).use { input -> input.copyTo(output) }
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo guardar la imagen promocional en la galería: " + e.message)
        }
    }

    private fun downloadBitmap(imageUrl: String): Bitmap? {
        if (imageUrl.isBlank()) return null
        return try {
            val request = Request.Builder().url(imageUrl).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val bytes = response.body?.bytes() ?: return@use null
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun renderStyledBitmap(
        sources: List<Bitmap>,
        post: ScheduledPost,
        marketConfig: MarketConfig,
        visualStyle: VisualStyle
    ): Bitmap {
        val first = sources.first()
        if (visualStyle == VisualStyle.CLEAN_PHOTO) return first

        val size = 1080
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.parseColor("#0F1218"))

        val imagePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        if (visualStyle == VisualStyle.COLLAGE_CARD && sources.size >= 2) {
            if (sources.size == 2) {
                // 2-panel side-by-side split (great for Combo or 2-angle showcase)
                drawCenterCropped(canvas, sources[0], RectF(0f, 0f, 534f, 1080f), imagePaint)
                drawCenterCropped(canvas, sources[1], RectF(546f, 0f, 1080f, 1080f), imagePaint)
            } else if (sources.size == 4) {
                // 2x2 grid (collage de 4 productos)
                drawCenterCropped(canvas, sources[0], RectF(0f, 0f, 534f, 534f), imagePaint)
                drawCenterCropped(canvas, sources[1], RectF(546f, 0f, 1080f, 534f), imagePaint)
                drawCenterCropped(canvas, sources[2], RectF(0f, 546f, 534f, 1080f), imagePaint)
                drawCenterCropped(canvas, sources[3], RectF(546f, 546f, 1080f, 1080f), imagePaint)
            } else {
                // 3-panel hero + 2 side tiles
                drawCenterCropped(canvas, sources[0], RectF(0f, 0f, 694f, 1080f), imagePaint)
                drawCenterCropped(canvas, sources[1], RectF(706f, 0f, 1080f, 534f), imagePaint)
                drawCenterCropped(canvas, sources[2], RectF(706f, 546f, 1080f, 1080f), imagePaint)
            }
        } else {
            drawCenterCropped(canvas, first, RectF(0f, 0f, size.toFloat(), size.toFloat()), imagePaint)
        }

        // Top subtle scrim
        val topScrim = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, 240f,
                Color.argb(190, 11, 13, 18),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, size.toFloat(), 240f, topScrim)

        // Bottom strong scrim
        val bottomScrim = Paint().apply {
            shader = LinearGradient(
                0f, 520f, 0f, size.toFloat(),
                Color.TRANSPARENT,
                Color.argb(242, 11, 13, 18),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 520f, size.toFloat(), size.toFloat(), bottomScrim)

        // Top-right TiendaMax pill
        val brandText = "TiendaMax.org"
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0E131B")
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val brandBounds = Rect()
        brandPaint.getTextBounds(brandText, 0, brandText.length, brandBounds)
        val brandRect = RectF(size - brandBounds.width() - 100f, 44f, size - 44f, 110f)
        val brandBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F59E0B")
        }
        canvas.drawRoundRect(brandRect, 28f, 28f, brandBg)
        canvas.drawText(brandText, brandRect.left + 28f, 90f, brandPaint)

        // Bottom-left Price pill
        val priceText = marketConfig.formatCompactOverlayPrice(post.productPrice)
        val pricePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111318")
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val priceBounds = Rect()
        pricePaint.getTextBounds(priceText, 0, priceText.length, priceBounds)
        val priceRect = RectF(
            48f,
            size - 122f,
            48f + priceBounds.width() + 56f,
            size - 48f
        )
        val priceBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F59E0B")
        }
        canvas.drawRoundRect(priceRect, 20f, 20f, priceBg)
        canvas.drawText(priceText, priceRect.left + 28f, priceRect.centerY() + 12f, pricePaint)

        // Solution Headline above price pill
        val headline = post.solutionHeadline.ifBlank { post.productName }
        val headlinePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 52f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(8f, 0f, 3f, Color.BLACK)
        }
        val layout = StaticLayout.Builder
            .obtain(headline, 0, headline.length, headlinePaint, size - 96)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setMaxLines(2)
            .setLineSpacing(0f, 1.08f)
            .build()
        canvas.save()
        canvas.translate(48f, size - 152f - layout.height)
        layout.draw(canvas)
        canvas.restore()

        return out
    }

    private fun drawCenterCropped(
        canvas: Canvas,
        bitmap: Bitmap,
        target: RectF,
        paint: Paint
    ) {
        canvas.save()
        canvas.clipRect(target)
        val srcW = bitmap.width.toFloat()
        val srcH = bitmap.height.toFloat()
        val scale = maxOf(target.width() / srcW, target.height() / srcH)
        val drawW = srcW * scale
        val drawH = srcH * scale
        val left = target.left + (target.width() - drawW) / 2f
        val top = target.top + (target.height() - drawH) / 2f
        canvas.drawBitmap(bitmap, null, RectF(left, top, left + drawW, top + drawH), paint)
        canvas.restore()
    }
}
