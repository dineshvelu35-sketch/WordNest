package com.wordnest.dailyvocabulary.ui.components

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ShortText
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wordnest.dailyvocabulary.R
import com.wordnest.dailyvocabulary.data.local.entity.WordEntity
import com.wordnest.dailyvocabulary.data.repository.LanguagePackState
import com.wordnest.dailyvocabulary.ui.LocalAppContainer
import com.wordnest.dailyvocabulary.ui.theme.LocalIsDark
import com.wordnest.dailyvocabulary.ui.theme.LogoPageLight
import com.wordnest.dailyvocabulary.ui.theme.LogoPageMint
import com.wordnest.dailyvocabulary.ui.theme.LogoPageTeal
import com.wordnest.dailyvocabulary.ui.theme.LogoViolet
import com.wordnest.dailyvocabulary.ui.theme.LogoVioletDeep
import com.wordnest.dailyvocabulary.ui.theme.LogoVioletLight
import com.wordnest.dailyvocabulary.ui.theme.success
import com.wordnest.dailyvocabulary.ui.util.AppLinks
import com.wordnest.dailyvocabulary.ui.util.ShareActions
import com.wordnest.dailyvocabulary.ui.util.ShareCardRenderer
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------------------------------
// Logo
// ---------------------------------------------------------------------------------------------

private object LogoPaths {
    private fun p(d: String): Path = PathParser().parsePathString(d).toPath()
    val square = p("M34,18 L74,18 Q90,18 90,34 L90,74 Q90,90 74,90 L34,90 Q18,90 18,74 L18,34 Q18,18 34,18 Z")
    val pageBackL = p("M54,51 C50.5,41 44,34 36.4,30.9 Q33.6,30 33.5,32.8 L33.8,42 Z")
    val pageMidL = p("M54,52.5 C48.5,43.5 40.5,37.6 30.6,35.4 Q28,35 28.1,37.6 L28.6,46 L45,62 Z")
    val pageInL = p("M54,52.5 C46.5,45.8 37.5,42.2 27.5,42 L33,45 L45,66 Z")
    val pageBackR = p("M54,51 C57.5,41 64,34 71.6,30.9 Q74.4,30 74.5,32.8 L74.2,42 Z")
    val pageMidR = p("M54,52.5 C59.5,43.5 67.5,37.6 77.4,35.4 Q80,35 79.9,37.6 L79.4,46 L63,62 Z")
    val pageInR = p("M54,52.5 C61.5,45.8 70.5,42.2 80.5,42 L75,45 L63,66 Z")
    val sideL = p("M24.6,42.4 L38.6,43.9 L46.6,76.4 L36.2,76.4 Z")
    val sideR = p("M83.4,42.4 L69.4,43.9 L61.4,76.4 L71.8,76.4 Z")
    val middle = p("M37.2,76.4 L51.6,49.6 Q54,46.6 56.4,49.6 L70.8,76.4 L61.6,76.4 L54,63.6 L46.4,76.4 Z")
}

/**
 * The WordNest logo drawn in code, so it takes the app's theme: the bright violet of the launcher
 * icon on the paper (light) theme, and a deeper night violet on the dark theme.
 */
@Composable
fun LogoMark(size: Dp, modifier: Modifier = Modifier) {
    val dark = LocalIsDark.current
    val ground = if (dark) listOf(Color(0xFF8E5BDF), Color(0xFF4A1AAE), Color(0xFF1C0860))
    else listOf(LogoVioletLight, LogoViolet, LogoVioletDeep)
    Canvas(modifier.size(size)) {
        val k = this.size.width / 72f
        scale(k, pivot = Offset.Zero) {
            translate(-18f, -18f) {
                drawPath(LogoPaths.square, Brush.linearGradient(listOf(ground[0], ground[1], ground[2]), Offset(90f, 18f), Offset(18f, 90f)))
                val round = Stroke(width = 0.8f, join = StrokeJoin.Round)
                listOf(LogoPaths.pageBackL to LogoPageLight, LogoPaths.pageMidL to LogoPageMint,
                    LogoPaths.pageBackR to LogoPageLight, LogoPaths.pageMidR to Color(0xFF6CEABB)).forEach { (path, c) ->
                    drawPath(path, c); drawPath(path, c, style = round)
                }
                drawPath(LogoPaths.pageInL, LogoPageTeal)
                drawPath(LogoPaths.pageInR, LogoPageTeal)
                val sideBrush = Brush.verticalGradient(listOf(Color.White, Color(0xFFD9CFF6)), 42f, 78f)
                val midBrush = Brush.verticalGradient(listOf(Color.White, Color(0xFFECE6FB)), 48f, 78f)
                val wStroke = Stroke(width = 2.2f, join = StrokeJoin.Round)
                listOf(LogoPaths.sideL, LogoPaths.sideR).forEach { drawPath(it, sideBrush); drawPath(it, sideBrush, style = wStroke) }
                drawPath(LogoPaths.middle, midBrush); drawPath(LogoPaths.middle, midBrush, style = wStroke)
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Meanings in the learner's language
// ---------------------------------------------------------------------------------------------

@Composable
fun languageName(code: String): String = stringResource(
    when (code) {
        "ta" -> R.string.lang_name_ta
        "te" -> R.string.lang_name_te
        "hi" -> R.string.lang_name_hi
        else -> R.string.lang_name_en
    }
)

/** A meaning in the learner's language: hand-written when we have it, otherwise translated on the
 *  phone. [isAuto] marks machine translation; [text] is null while the language pack is missing. */
data class RegionalText(val text: String?, val isAuto: Boolean)

@Composable
fun rememberRegional(sourceEnglish: String, handWritten: String?, lang: String): RegionalText {
    if (lang == "en") return RegionalText(null, false)
    if (!handWritten.isNullOrBlank()) return RegionalText(handWritten, false)
    val translator = LocalAppContainer.current.translationRepository
    val states by translator.states.collectAsState()
    val ready = states[lang] == LanguagePackState.READY
    val translated by produceState<String?>(null, sourceEnglish, lang, ready) {
        val result = translator.translate(sourceEnglish, lang)
        this.value = result
    }
    return RegionalText(translated, true)
}

/** Shows [word]'s meaning in [lang] under the English one, with a quiet "Auto-translated" tag,
 *  or a one-tap download when the language pack is not on the phone yet. */
@Composable
fun RegionalMeaning(word: WordEntity, lang: String, style: TextStyle = MaterialTheme.typography.bodyLarge, modifier: Modifier = Modifier) {
    if (lang == "en") return
    RegionalLine(word.meaningEnglish, word.regionalMeaning(lang), lang, style, modifier)
}

@Composable
fun RegionalLine(english: String, handWritten: String?, lang: String, style: TextStyle, modifier: Modifier = Modifier) {
    if (lang == "en" || english.isBlank()) return
    val regional = rememberRegional(english, handWritten, lang)
    val container = LocalAppContainer.current
    val scope = rememberCoroutineScope()
    val states by container.translationRepository.states.collectAsState()
    Column(modifier) {
        when {
            regional.text != null -> {
                Text(regional.text, style = style, color = MaterialTheme.colorScheme.primary)
                if (regional.isAuto) {
                    Text(
                        stringResource(R.string.translation_auto),
                        style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            states[lang] == LanguagePackState.DOWNLOADING -> Text(
                stringResource(R.string.settings_pack_downloading),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            else -> {
                val name = languageName(lang)
                Text(
                    stringResource(R.string.translation_pending, name),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = { scope.launch { container.translationRepository.ensurePack(lang) } }) {
                    Text(stringResource(R.string.translation_download))
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Small layout pieces
// ---------------------------------------------------------------------------------------------

/** A section title with a short mint rule under it, like the guide line of a dictionary page. */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: @Composable (() -> Unit)? = null) {
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            trailing?.invoke()
        }
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier
                .width(36.dp)
                .height(3.dp)
                .background(MaterialTheme.colorScheme.secondary, RoundedCornerShape(2.dp))
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Sharing (SmartSip-style: card or text, WhatsApp first)
// ---------------------------------------------------------------------------------------------

@Composable
fun ShareButtons(onWhatsApp: (() -> Unit)?, onCard: () -> Unit, onText: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (onWhatsApp != null) {
            OutlinedButton(onClick = onWhatsApp, modifier = Modifier.weight(1f)) {
                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.share_whatsapp), maxLines = 1)
            }
        }
        OutlinedButton(onClick = onCard, modifier = Modifier.weight(1f)) {
            Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.share_card), maxLines = 1)
        }
        OutlinedButton(onClick = onText, modifier = Modifier.weight(1f)) {
            Icon(Icons.AutoMirrored.Filled.ShortText, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.share_text), maxLines = 1)
        }
    }
}

/** Share buttons for one word, idiom or phrasal verb. [label] says what it is ("Word of the day"). */
@Composable
fun WordShareButtons(word: WordEntity, lang: String, label: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val regional = rememberRegional(word.meaningEnglish, word.regionalMeaning(lang), lang)
    val whatsApp = remember { ShareActions.whatsAppPackage(context) }
    val text = remember(word.id, lang, regional.text, label) { wordShareText(context, word, lang, label, regional.text) }
    fun card(pkg: String?) {
        val uri = ShareCardRenderer.renderWord(
            context,
            ShareCardRenderer.WordCard(
                label = label,
                word = word.word,
                ipa = word.ipa,
                partOfSpeech = word.partOfSpeech,
                meaning = word.meaningEnglish,
                regionalMeaning = regional.text,
                regionalLanguageCode = lang,
                example = word.exampleSimple.takeIf { it.isNotBlank() },
                footer = context.getString(R.string.share_card_footer, AppLinks.getAppUrl)
            )
        )
        if (uri == null) {
            Toast.makeText(context, context.getString(R.string.share_card_failed), Toast.LENGTH_SHORT).show()
        } else {
            ShareActions.shareImage(context, uri, text, pkg)
        }
    }
    ShareButtons(
        onWhatsApp = whatsApp?.let { pkg -> { card(pkg) } },
        onCard = { card(null) },
        onText = { ShareActions.shareText(context, text) },
        modifier = modifier
    )
}

fun wordShareText(context: Context, word: WordEntity, lang: String, label: String, regional: String?): String =
    buildList {
        add("$label: ${word.word}")
        val sub = listOf(word.ipa, word.partOfSpeech.takeIf { it.isNotBlank() }?.let { "($it)" }).filterNot { it.isNullOrBlank() }
        if (sub.isNotEmpty()) add(sub.joinToString(" "))
        add(context.getString(R.string.share_meaning, word.meaningEnglish))
        if (lang != "en" && !regional.isNullOrBlank()) add(regional)
        if (word.exampleSimple.isNotBlank()) add(context.getString(R.string.share_example, word.exampleSimple))
        add("")
        add(context.getString(R.string.share_get_app_line, AppLinks.getAppUrl))
    }.joinToString("\n")

// ---------------------------------------------------------------------------------------------
// Answer options (quiz and games)
// ---------------------------------------------------------------------------------------------

enum class OptionState { IDLE, RIGHT, WRONG }

/** One answer: a paper row with a thin rule; it turns green or red once answered. */
@Composable
fun OptionRow(text: String, state: OptionState, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val good = MaterialTheme.success
    val border = when (state) {
        OptionState.RIGHT -> good
        OptionState.WRONG -> scheme.error
        OptionState.IDLE -> scheme.outline
    }
    val fill = when (state) {
        OptionState.RIGHT -> good.copy(alpha = 0.12f)
        OptionState.WRONG -> scheme.error.copy(alpha = 0.10f)
        OptionState.IDLE -> scheme.surfaceContainerLow
    }
    androidx.compose.material3.Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = fill,
        border = androidx.compose.foundation.BorderStroke(if (state == OptionState.IDLE) 1.dp else 2.dp, border),
        modifier = modifier.fillMaxWidth().padding(vertical = 5.dp)
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text, style = MaterialTheme.typography.bodyLarge, color = scheme.onSurface, modifier = Modifier.weight(1f))
            when (state) {
                OptionState.RIGHT -> Icon(Icons.Filled.Check, contentDescription = null, tint = good)
                OptionState.WRONG -> Icon(Icons.Filled.Close, contentDescription = null, tint = scheme.error)
                OptionState.IDLE -> Unit
            }
        }
    }
}
