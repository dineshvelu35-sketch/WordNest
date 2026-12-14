package com.wordnest.dailyvocabulary.ui.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.wordnest.dailyvocabulary.R
import com.wordnest.dailyvocabulary.data.local.entity.WordEntity
import java.io.File

/**
 * Draws a shareable 1080x1350 word card (purple-to-teal gradient, word, pronunciation, meaning,
 * example) entirely on-device and hands it to the system share sheet. Nothing is uploaded; the
 * image only leaves the app if the user picks a target in the chooser.
 */
object WordCardRenderer {
    private const val W = 1080
    private const val H = 1350

    private fun typefaceFor(context: Context, languageCode: String, bold: Boolean): Typeface {
        val res = when (languageCode) {
            "ta" -> if (bold) R.font.noto_sans_tamil_bold else R.font.noto_sans_tamil_regular
            "te" -> if (bold) R.font.noto_sans_telugu_bold else R.font.noto_sans_telugu_regular
            "hi" -> if (bold) R.font.noto_sans_devanagari_bold else R.font.noto_sans_devanagari_regular
            else -> null
        }
        val loaded = res?.let { ResourcesCompat.getFont(context, it) }
        return loaded ?: Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
    }

    private fun paint(size: Float, color: Int, tf: Typeface) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size; this.color = color; typeface = tf
    }

    fun render(context: Context, word: WordEntity, languageCode: String): Bitmap {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val bg = Paint().apply {
            shader = LinearGradient(0f, 0f, W.toFloat(), H.toFloat(), 0xFF635BFF.toInt(), 0xFF14B8A6.toInt(), Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), bg)

        val card = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xF2FFFFFF.toInt() }
        c.drawRoundRect(RectF(60f, 150f, W - 60f, H - 170f), 48f, 48f, card)

        val latinBold = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val latin = Typeface.DEFAULT
        val local = typefaceFor(context, languageCode, bold = false)
        val localBold = typefaceFor(context, languageCode, bold = true)

        c.drawText(context.getString(R.string.app_name), 60f, 105f, paint(48f, 0xFFFFFFFF.toInt(), latinBold))

        var y = 290f
        val textWidth = W - 2 * 120

        fun block(text: String, p: TextPaint, gap: Float) {
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, p, textWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(6f, 1f).setMaxLines(5).build()
            c.save(); c.translate(120f, y); layout.draw(c); c.restore()
            y += layout.height + gap
        }

        block(word.word, paint(88f, 0xFF3B36B8.toInt(), latinBold), 10f)
        block(word.ipa, paint(40f, 0xFF6B7280.toInt(), latin), 40f)
        block(word.meaningEnglish, paint(44f, 0xFF111827.toInt(), latin), 30f)
        if (languageCode != "en") {
            val regional = word.meaningFor(languageCode)
            if (regional.isNotBlank() && regional != word.meaningEnglish) block(regional, paint(44f, 0xFF0F766E.toInt(), localBold), 30f)
        }
        block("“${word.exampleSimple}”", paint(38f, 0xFF374151.toInt(), Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)), 0f)

        val footer = paint(40f, 0xFFFFFFFF.toInt(), local)
        c.drawText(context.getString(R.string.share_card_tagline), 60f, H - 95f, footer)
        return bmp
    }

    fun share(context: Context, word: WordEntity, languageCode: String) {
        val bmp = render(context, word, languageCode)
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val safe = word.word.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifEmpty { "word" }
        val file = File(dir, "wordnest_$safe.png")
        file.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "${word.word} — ${word.meaningEnglish}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
