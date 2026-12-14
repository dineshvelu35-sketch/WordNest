package com.wordnest.dailyvocabulary.data.seed

import android.content.Context
import com.wordnest.dailyvocabulary.data.local.entity.WordEntity
import org.json.JSONArray
import java.io.BufferedReader
import java.io.InputStreamReader

/**
 * Loads app/src/main/assets/seed/seed_words.json into [WordEntity] rows.
 *
 * The JSON is generated — never hand-edited — by tools/seed/build_seed_dataset.py
 * from tools/seed/words_data.py; see docs/DATABASE_VALIDATION_REPORT.md for the
 * real entry count and the validation this dataset passed.
 *
 * Uses org.json (built into Android, no extra Gradle dependency) rather than
 * kotlinx.serialization/Moshi/Gson, since this parses a small, local, fully
 * trusted asset once per install — a full serialization library would be
 * unjustified weight for that.
 */
object SeedDataLoader {

    private const val SEED_ASSET_PATH = "seed/seed_words.json"

    fun readAsset(context: Context): String =
        context.assets.open(SEED_ASSET_PATH).use { stream ->
            BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readText()
        }

    fun loadWords(context: Context): List<WordEntity> = parseWords(readAsset(context))

    fun parseWords(json: String): List<WordEntity> {
        val array = JSONArray(json)
        return buildList(array.length()) {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    WordEntity(
                        id = obj.getInt("id"),
                        word = obj.getString("word"),
                        ipa = obj.getString("ipa"),
                        partOfSpeech = obj.getString("partOfSpeech"),
                        meaningEnglish = obj.getString("meaningEnglish"),
                        meaningTamil = obj.getString("meaningTamil"),
                        meaningTelugu = obj.getString("meaningTelugu"),
                        meaningHindi = obj.getString("meaningHindi"),
                        exampleSimple = obj.getString("exampleSimple"),
                        exampleSimpleTamil = obj.optStringOrNull("exampleSimpleTamil"),
                        exampleSimpleTelugu = obj.optStringOrNull("exampleSimpleTelugu"),
                        exampleSimpleHindi = obj.optStringOrNull("exampleSimpleHindi"),
                        exampleProfessional = obj.optStringOrNull("exampleProfessional"),
                        synonyms = obj.optStringOrNull("synonyms"),
                        antonyms = obj.optStringOrNull("antonyms"),
                        relatedWords = obj.optStringOrNull("relatedWords"),
                        commonCombinations = obj.optStringOrNull("commonCombinations"),
                        commonMistakes = obj.optStringOrNull("commonMistakes"),
                        mnemonic = obj.optStringOrNull("mnemonic"),
                        difficulty = obj.getString("difficulty"),
                        category = obj.getString("category"),
                        examTags = obj.optStringOrNull("examTags"),
                        isIdiom = obj.optBoolean("isIdiom", false),
                        isPhrasalVerb = obj.optBoolean("isPhrasalVerb", false)
                    )
                )
            }
        }
    }

    private fun org.json.JSONObject.optStringOrNull(name: String): String? =
        if (isNull(name)) null else optString(name, null)
}
