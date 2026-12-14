package com.fasalvaidya

/**
 * @param spoken text to read aloud (and show)
 * @param pickCrop if non-null the UI should open the tap picker on that crop
 */
data class Advice(val title: String, val spoken: String, val pickCrop: String? = null)

/**
 * Builds the answer. Products and doses come ONLY from the knowledge base;
 * this class just wraps them in localized sentences, so nothing can be invented.
 * (A local LLM can later rephrase this text, but must be given exactly these facts.)
 */
object Advisor {
    const val MIN_CONFIDENCE = 0.60f

    fun answer(lang: Lang, pred: Prediction?, query: String?): Advice {
        if (pred != null && pred.confidence >= MIN_CONFIDENCE) {
            fromLabel(pred.label, lang)?.let { return it }
        }
        if (!query.isNullOrBlank()) {
            val hits = Retriever.search(query, lang)
            if (hits.isNotEmpty()) {
                val top = hits[0]
                val tie = hits.size > 1 && hits[1].second >= top.second
                if (!tie) return fromDisease(top.first, lang)
                val crop = Retriever.cropMentioned(query) ?: top.first.crop
                return Advice(Strings.t("pick_symptom", lang), Strings.t("pick_symptom", lang), pickCrop = crop)
            }
        }
        return Advice(Strings.t("not_sure", lang), Strings.t("not_sure", lang))
    }

    fun fromLabel(label: String, lang: Lang): Advice? {
        KnowledgeBase.byLabel(label)?.let { return fromDisease(it, lang) }
        val crop = Crops.fromLabel(label)
        return if (label.endsWith("healthy") && crop != null) {
            val text = Crops.name(crop, lang) + ": " + Strings.t("healthy", lang)
            Advice(text, text)
        } else {
            Advice(Strings.t("unknown_disease", lang), Strings.t("unknown_disease", lang))
        }
    }

    fun fromDisease(d: Disease, lang: Lang): Advice {
        val crop = Crops.name(d.crop, lang)
        val name = d.name[lang.code] ?: d.name.getValue("en")
        val first = d.treatments.first()
        val alt = d.treatments.getOrNull(1)
        val cultural = d.cultural[lang.code] ?: d.cultural.getValue("en")

        val intro = when (lang) {
            Lang.EN -> "On your $crop, this looks like $name."
            Lang.HI -> "आपकी $crop की फसल में $name के लक्षण हैं।"
            Lang.KN -> "ನಿಮ್ಮ $crop ಬೆಳೆಯಲ್ಲಿ $name ಲಕ್ಷಣಗಳಿವೆ."
            Lang.MR -> "तुमच्या $crop पिकात $name ची लक्षणे आहेत."
        }
        val spray = when (lang) {
            Lang.EN -> "Spray ${first.product}, ${dose(lang, first)}. Repeat after ${first.intervalDays} days if needed."
            Lang.HI -> "${first.product} का छिड़काव करें, मात्रा ${dose(lang, first)}। ज़रूरत हो तो ${first.intervalDays} दिन बाद दोबारा छिड़कें।"
            Lang.KN -> "${first.product} ಸಿಂಪಡಿಸಿ, ಪ್ರಮಾಣ ${dose(lang, first)}. ಅಗತ್ಯವಿದ್ದರೆ ${first.intervalDays} ದಿನಗಳ ನಂತರ ಮತ್ತೆ ಸಿಂಪಡಿಸಿ."
            Lang.MR -> "${first.product} फवारा, प्रमाण ${dose(lang, first)}. गरज असल्यास ${first.intervalDays} दिवसांनी पुन्हा फवारा."
        }
        val alternative = alt?.let {
            when (lang) {
                Lang.EN -> "Alternative: ${it.product}, ${dose(lang, it)}."
                Lang.HI -> "विकल्प: ${it.product}, ${dose(lang, it)}।"
                Lang.KN -> "ಪರ್ಯಾಯ: ${it.product}, ${dose(lang, it)}."
                Lang.MR -> "पर्याय: ${it.product}, ${dose(lang, it)}."
            }
        } ?: ""
        val caution = when (lang) {
            Lang.EN -> "Caution: wear gloves, mask and full-sleeve clothes while spraying. Do not spray against the wind or near drinking water. Keep children and animals away. Follow the label and never increase the dose."
            Lang.HI -> "सावधानी: छिड़काव करते समय दस्ताने, मास्क और पूरी बाँह के कपड़े पहनें। हवा के विपरीत या पीने के पानी के पास छिड़काव न करें। बच्चों और पशुओं को दूर रखें। लेबल के निर्देश मानें और मात्रा कभी न बढ़ाएँ।"
            Lang.KN -> "ಎಚ್ಚರಿಕೆ: ಸಿಂಪಡಿಸುವಾಗ ಕೈಗವಸು, ಮಾಸ್ಕ್ ಮತ್ತು ಪೂರ್ಣ ತೋಳಿನ ಬಟ್ಟೆ ಧರಿಸಿ. ಗಾಳಿಗೆ ವಿರುದ್ಧವಾಗಿ ಅಥವಾ ಕುಡಿಯುವ ನೀರಿನ ಬಳಿ ಸಿಂಪಡಿಸಬೇಡಿ. ಮಕ್ಕಳು ಮತ್ತು ಪ್ರಾಣಿಗಳನ್ನು ದೂರವಿಡಿ. ಲೇಬಲ್ ಸೂಚನೆ ಪಾಲಿಸಿ, ಪ್ರಮಾಣ ಎಂದೂ ಹೆಚ್ಚಿಸಬೇಡಿ."
            Lang.MR -> "सावधानता: फवारणी करताना हातमोजे, मास्क आणि पूर्ण बाह्यांचे कपडे घाला. वाऱ्याच्या विरुद्ध दिशेने किंवा पिण्याच्या पाण्याजवळ फवारू नका. मुले व जनावरे दूर ठेवा. लेबलवरील सूचना पाळा आणि मात्रा कधीही वाढवू नका."
        }
        val footer = when (lang) {
            Lang.EN -> "If it keeps spreading, ask your agriculture officer."
            Lang.HI -> "अगर फैलता रहे तो कृषि अधिकारी से पूछें।"
            Lang.KN -> "ಹರಡುತ್ತಲೇ ಇದ್ದರೆ ಕೃಷಿ ಅಧಿಕಾರಿಯನ್ನು ಕೇಳಿ."
            Lang.MR -> "पसरत राहिल्यास कृषी अधिकाऱ्यांना विचारा."
        }
        val spoken = listOf(intro, spray, alternative, cultural, caution, footer)
            .filter { it.isNotBlank() }.joinToString(" ")
        return Advice("$crop · $name", spoken)
    }

    private fun dose(lang: Lang, t: Treatment): String {
        val a = if (t.amount % 1.0 == 0.0) t.amount.toInt().toString() else t.amount.toString()
        val grams = t.unit == "g_per_l"
        return when (lang) {
            Lang.EN -> "$a ${if (grams) "grams" else "millilitres"} per litre of water"
            Lang.HI -> "$a ${if (grams) "ग्राम" else "मिलीलीटर"} प्रति लीटर पानी"
            Lang.KN -> "ಪ್ರತಿ ಲೀಟರ್ ನೀರಿಗೆ $a ${if (grams) "ಗ್ರಾಂ" else "ಮಿಲಿ"}"
            Lang.MR -> "प्रति लिटर पाण्यात $a ${if (grams) "ग्रॅम" else "मिलि"}"
        }
    }
}
