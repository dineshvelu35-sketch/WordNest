package com.wordnest.dailyvocabulary.ui.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.wordnest.dailyvocabulary.R
import java.io.File
import java.io.FileOutputStream

/** Where a shared card or message sends people. Switch [PLAY_STORE_LIVE] on once the listing is public. */
object AppLinks {
    private const val PLAY_STORE_LIVE = false
    private const val PLAY_STORE_URL = "https://play.google.com/store/apps/details?id=com.wordnest.dailyvocabulary"
    private const val RELEASES_URL = "https://github.com/dineshvelu35-sketch/WordNest/releases"
    val getAppUrl: String get() = if (PLAY_STORE_LIVE) PLAY_STORE_URL else RELEASES_URL

    /** Our other apps on Google Play (developer page "Super Apps for India"). */
    private const val MORE_APPS_URL = "https://play.google.com/store/apps/developer?id=Super+Apps+for+India"

    fun openMoreApps(context: Context) {
        val view = Intent(Intent.ACTION_VIEW, Uri.parse(MORE_APPS_URL)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(view) }.onFailure {
            android.widget.Toast.makeText(context, context.getString(R.string.open_link_failed), android.widget.Toast.LENGTH_SHORT).show()
        }
    }
}

/**
 * "Share as card" images, drawn on a plain Canvas like SmartSip's share cards: the logo and app
 * name on the violet field, a paper panel with the content, and a footer with the install link.
 * Nothing is uploaded; the PNG goes to this app's cache and is handed to the share sheet through
 * the FileProvider.
 */
object ShareCardRenderer {

    /** One word, idiom or phrasal verb. [regionalMeaning] is already in the learner's language. */
    data class WordCard(
        val label: String,
        val word: String,
        val ipa: String,
        val partOfSpeech: String,
        val meaning: String,
        val regionalMeaning: String?,
        val regionalLanguageCode: String,
        val example: String?,
        val footer: String
    )

    data class ScoreCard(
        val label: String,
        val score: String,
        val scoreCaption: String,
        val message: String,
        val footer: String
    )

    private const val W = 1080
    private const val H = 1350
    private const val M = 72f

    private const val VIOLET = 0xFF4A17B3.toInt()
    private const val PAPER = 0xFFFAF7F1.toInt()
    private const val INK = 0xFF1D1530.toInt()
    private const val INK_SOFT = 0xFF5B5269.toInt()
    private const val VIOLET_INK = 0xFF5A1FCB.toInt()
    private const val TEAL = 0xFF26776D.toInt()
    private const val MINT = 0xFF78EAC2.toInt()
    private const val WHITE = 0xFFFFFFFF.toInt()

    fun renderWord(context: Context, card: WordCard): Uri? = runCatching {
        save(context, drawWord(context, card), "word")
    }.getOrNull()

    fun renderScore(context: Context, card: ScoreCard): Uri? = runCatching {
        save(context, drawScore(context, card), "quiz")
    }.getOrNull()

    private fun base(context: Context): Pair<Bitmap, Canvas> {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(VIOLET)
        // a thin mint rule along the top, like the edge of a dictionary's thumb index
        c.drawRect(0f, 0f, W.toFloat(), 14f, Paint().apply { color = MINT })
        ResourcesCompat.getDrawable(context.resources, R.drawable.ic_splash_logo, null)?.let { logo ->
            val size = 190
            logo.setBounds((W - size) / 2, 20, (W + size) / 2, 20 + size)
            logo.draw(c)
        }
        c.drawText(context.getString(R.string.app_name), W / 2f, 250f, text(WHITE, 52f, serif(context, 700), center = true))
        return bmp to c
    }

    private fun drawWord(context: Context, d: WordCard): Bitmap {
        val (bmp, c) = base(context)
        val panel = RectF(M, 300f, W - M, H - 150f)
        c.drawRoundRect(panel, 40f, 40f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PAPER })

        val left = panel.left + 64f
        val width = (panel.width() - 128f).toInt()
        var y = panel.top + 70f

        fun block(s: String, p: TextPaint, gap: Float, maxLines: Int = 6) {
            val layout = StaticLayout.Builder.obtain(s, 0, s.length, p, width)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(8f, 1f).setMaxLines(maxLines)
                .setEllipsize(android.text.TextUtils.TruncateAt.END).build()
            c.save(); c.translate(left, y); layout.draw(c); c.restore()
            y += layout.height + gap
        }

        block(d.label.uppercase(), text(TEAL, 30f, sans(context, true)), 18f, 1)
        val wordSize = when {
            d.word.length > 22 -> 70f
            d.word.length > 14 -> 86f
            else -> 104f
        }
        block(d.word, text(INK, wordSize, serif(context, 800)), 8f, 2)
        val sub = listOf(d.ipa, d.partOfSpeech).filter { it.isNotBlank() }.joinToString("   ")
        if (sub.isNotBlank()) block(sub, text(INK_SOFT, 36f, sans(context, false)), 34f, 1)
        // divider
        c.drawRect(left, y, left + 120f, y + 6f, Paint().apply { color = MINT })
        y += 40f
        block(d.meaning, text(INK, 44f, sans(context, false)), 26f, 4)
        d.regionalMeaning?.takeIf { it.isNotBlank() && it != d.meaning }?.let {
            block(it, text(VIOLET_INK, 42f, regional(context, d.regionalLanguageCode)), 26f, 4)
        }
        d.example?.takeIf { it.isNotBlank() }?.let {
            if (y < panel.bottom - 200f) block("\u201C$it\u201D", text(INK_SOFT, 38f, serif(context, 500, italic = true)), 0f, 3)
        }
        c.drawText(d.footer, W / 2f, H - 70f, text(WHITE, 32f, sans(context, true), center = true))
        return bmp
    }

    private fun drawScore(context: Context, d: ScoreCard): Bitmap {
        val (bmp, c) = base(context)
        val panel = RectF(M, 300f, W - M, H - 150f)
        c.drawRoundRect(panel, 40f, 40f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PAPER })
        c.drawText(d.label.uppercase(), W / 2f, panel.top + 110f, text(TEAL, 32f, sans(context, true), center = true))
        c.drawText(d.score, W / 2f, panel.top + 380f, text(VIOLET_INK, 240f, serif(context, 800), center = true))
        c.drawText(d.scoreCaption, W / 2f, panel.top + 460f, text(INK_SOFT, 38f, sans(context, false), center = true))
        c.drawRect(W / 2f - 60f, panel.top + 520f, W / 2f + 60f, panel.top + 526f, Paint().apply { color = MINT })
        val p = text(INK, 46f, serif(context, 700))
        val layout = StaticLayout.Builder.obtain(d.message, 0, d.message.length, p, (panel.width() - 140f).toInt())
            .setAlignment(Layout.Alignment.ALIGN_CENTER).setMaxLines(4).build()
        c.save(); c.translate(panel.left + 70f, panel.top + 600f); layout.draw(c); c.restore()
        c.drawText(d.footer, W / 2f, H - 70f, text(WHITE, 32f, sans(context, true), center = true))
        return bmp
    }

    private fun text(color: Int, size: Float, tf: Typeface, center: Boolean = false) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = size
        typeface = tf
        if (center) textAlign = Paint.Align.CENTER
    }

    private fun serif(context: Context, weight: Int, italic: Boolean = false): Typeface {
        val base = ResourcesCompat.getFont(context, if (italic) R.font.alegreya_italic_variable else R.font.alegreya_variable)
            ?: Typeface.SERIF
        return Typeface.create(base, weight, italic)
    }

    private fun sans(context: Context, bold: Boolean): Typeface =
        ResourcesCompat.getFont(context, if (bold) R.font.alegreya_sans_bold else R.font.alegreya_sans_regular)
            ?: Typeface.DEFAULT

    private fun regional(context: Context, lang: String): Typeface {
        val res = when (lang) {
            "ta" -> R.font.noto_sans_tamil_bold
            "te" -> R.font.noto_sans_telugu_bold
            "hi" -> R.font.noto_sans_devanagari_bold
            else -> R.font.alegreya_sans_bold
        }
        return ResourcesCompat.getFont(context, res) ?: Typeface.DEFAULT_BOLD
    }

    private fun save(context: Context, bitmap: Bitmap, prefix: String): Uri {
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(6)?.forEach { it.delete() }
        val file = File(dir, "wordnest_${prefix}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }
}

/** Share sheet helpers: the phone's own share sheet, so the person picks any app. */
object ShareActions {

    fun shareText(context: Context, text: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        launch(context, send)
    }

    /**
     * Shares the picture card on its own. No caption text is attached: several apps send only the
     * text when both are present, which made "Share as card" look like "Share as text". The image
     * is also put in ClipData so the chosen app is allowed to read it and the share sheet can show
     * a preview.
     */
    fun shareImage(context: Context, uri: Uri) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri(null, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        launch(context, send)
    }

    private fun launch(context: Context, intent: Intent) {
        val chooser = Intent.createChooser(intent, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (intent.clipData != null) {
            chooser.clipData = intent.clipData
            chooser.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { context.startActivity(chooser) }
    }
}
