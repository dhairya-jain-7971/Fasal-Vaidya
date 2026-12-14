package com.fasalvaidya

import android.content.Context
import org.json.JSONObject

data class Treatment(val product: String, val amount: Double, val unit: String, val intervalDays: Int)

data class Disease(
    val id: String,
    val crop: String,
    val label: String,
    val name: Map<String, String>,
    val symptoms: Map<String, String>,
    val keywords: Map<String, List<String>>,
    val cultural: Map<String, String>,
    val treatments: List<Treatment>
)

object Crops {
    val ids = listOf("tomato", "potato", "maize", "grape", "pepper")

    private val names: Map<String, Map<Lang, String>> = mapOf(
        "tomato" to mapOf(Lang.EN to "Tomato", Lang.HI to "टमाटर", Lang.KN to "ಟೊಮೇಟೊ", Lang.MR to "टोमॅटो"),
        "potato" to mapOf(Lang.EN to "Potato", Lang.HI to "आलू", Lang.KN to "ಆಲೂಗಡ್ಡೆ", Lang.MR to "बटाटा"),
        "maize" to mapOf(Lang.EN to "Maize", Lang.HI to "मक्का", Lang.KN to "ಮೆಕ್ಕೆಜೋಳ", Lang.MR to "मका"),
        "grape" to mapOf(Lang.EN to "Grape", Lang.HI to "अंगूर", Lang.KN to "ದ್ರಾಕ್ಷಿ", Lang.MR to "द्राक्ष"),
        "pepper" to mapOf(Lang.EN to "Bell pepper", Lang.HI to "शिमला मिर्च", Lang.KN to "ದೊಣ್ಣೆ ಮೆಣಸಿನಕಾಯಿ", Lang.MR to "ढोबळी मिरची")
    )

    /** Prefix of PlantVillage class names, e.g. "Corn_(maize)___Common_rust_" -> maize. */
    private val labelPrefix = mapOf(
        "Tomato" to "tomato",
        "Potato" to "potato",
        "Corn_(maize)" to "maize",
        "Grape" to "grape",
        "Pepper,_bell" to "pepper"
    )

    fun name(crop: String, lang: Lang): String = names[crop]?.get(lang) ?: crop
    fun allNames(crop: String): List<String> = names[crop]?.values?.toList().orEmpty()
    fun fromLabel(label: String): String? = labelPrefix[label.substringBefore("___")]
}

object KnowledgeBase {
    var diseases: List<Disease> = emptyList()
        private set

    fun load(ctx: Context) {
        val text = ctx.assets.open("knowledge_base.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        val arr = JSONObject(text).getJSONArray("diseases")
        diseases = (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val tr = o.getJSONArray("treatments")
            Disease(
                id = o.getString("id"),
                crop = o.getString("crop"),
                label = o.getString("label"),
                name = o.getJSONObject("name").strMap(),
                symptoms = o.getJSONObject("symptoms").strMap(),
                keywords = o.getJSONObject("keywords").listMap(),
                cultural = o.getJSONObject("cultural").strMap(),
                treatments = (0 until tr.length()).map { j ->
                    val t = tr.getJSONObject(j)
                    Treatment(t.getString("product"), t.getDouble("amount"), t.getString("unit"), t.getInt("interval_days"))
                }
            )
        }
    }

    fun byLabel(label: String): Disease? = diseases.firstOrNull { it.label == label }
    fun forCrop(crop: String): List<Disease> = diseases.filter { it.crop == crop }

    private fun JSONObject.strMap(): Map<String, String> {
        val out = HashMap<String, String>()
        val it = keys()
        while (it.hasNext()) { val k = it.next(); out[k] = getString(k) }
        return out
    }

    private fun JSONObject.listMap(): Map<String, List<String>> {
        val out = HashMap<String, List<String>>()
        val it = keys()
        while (it.hasNext()) {
            val k = it.next()
            val a = getJSONArray(k)
            out[k] = (0 until a.length()).map { i -> a.getString(i) }
        }
        return out
    }
}

/**
 * Lexical retriever over the knowledge base. Kept behind this small object so an
 * on-device embedding model can replace [search] later without touching callers.
 */
object Retriever {
    // \p{M} keeps Indic vowel signs / viramas inside words.
    private val splitter = Regex("[^\\p{L}\\p{M}\\p{N}]+")

    fun tokens(s: String): List<String> = s.lowercase().split(splitter).filter { it.length >= 2 }

    private fun match(a: String, b: String) =
        a.length >= 3 && b.length >= 3 && (a.startsWith(b) || b.startsWith(a))

    /** Returns diseases with a positive score, best first. */
    fun search(query: String, lang: Lang): List<Pair<Disease, Double>> {
        val q = tokens(query)
        if (q.isEmpty()) return emptyList()
        return KnowledgeBase.diseases.map { d ->
            val kws = (d.keywords[lang.code].orEmpty() + d.keywords["en"].orEmpty()).flatMap { tokens(it) }
            val nameToks = tokens(d.name[lang.code].orEmpty()) + tokens(d.name["en"].orEmpty())
            val cropToks = Crops.allNames(d.crop).flatMap { tokens(it) }
            var score = 0.0
            for (t in q) {
                if (kws.any { match(t, it) }) score += 1.0
                if (nameToks.any { match(t, it) }) score += 2.0
                if (cropToks.any { match(t, it) }) score += 1.5
            }
            d to score
        }.filter { it.second > 0 }.sortedByDescending { it.second }
    }

    fun cropMentioned(query: String): String? {
        val q = tokens(query)
        return Crops.ids.firstOrNull { c -> Crops.allNames(c).flatMap { tokens(it) }.any { n -> q.any { match(it, n) } } }
    }
}
