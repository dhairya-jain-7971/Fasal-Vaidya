package com.fasalvaidya

enum class Lang(val code: String, val tag: String, val label: String) {
    HI("hi", "hi-IN", "हिन्दी"),
    KN("kn", "kn-IN", "ಕನ್ನಡ"),
    MR("mr", "mr-IN", "मराठी"),
    EN("en", "en-IN", "English")
}

private fun m(en: String, hi: String, kn: String, mr: String): Map<Lang, String> =
    mapOf(Lang.EN to en, Lang.HI to hi, Lang.KN to kn, Lang.MR to mr)

/** All on-screen text. Needs native-speaker review before field use. */
object Strings {
    private val table: Map<String, Map<Lang, String>> = mapOf(
        "title" to m("Fasal Vaidya", "फसल वैद्य", "ಬೆಳೆ ವೈದ್ಯ", "पीक वैद्य"),
        "hint" to m(
            "Point the camera at one sick leaf",
            "बीमार पत्ती पर कैमरा रखें",
            "ರೋಗಪೀಡಿತ ಎಲೆಯತ್ತ ಕ್ಯಾಮೆರಾ ಹಿಡಿಯಿರಿ",
            "आजारी पानावर कॅमेरा धरा"
        ),
        "ask" to m("🎤 Ask", "🎤 पूछें", "🎤 ಕೇಳಿ", "🎤 विचारा"),
        "diagnose" to m("Diagnose", "जाँच करें", "ಪರೀಕ್ಷಿಸಿ", "तपासा"),
        "tap" to m("Tap instead", "छूकर चुनें", "ಒತ್ತಿ ಆಯ್ಕೆಮಾಡಿ", "स्पर्श करून निवडा"),
        "listening" to m(
            "Listening… ask: what is wrong and what should I spray?",
            "सुन रहा हूँ… पूछें: क्या बीमारी है और क्या छिड़कूँ?",
            "ಆಲಿಸುತ್ತಿದ್ದೇನೆ… ಕೇಳಿ: ಏನು ರೋಗ, ಏನು ಸಿಂಪಡಿಸಬೇಕು?",
            "ऐकत आहे… विचारा: कोणता रोग आहे आणि काय फवारू?"
        ),
        "voice_fail" to m(
            "Could not understand. Please tap your crop.",
            "समझ नहीं आया। कृपया अपनी फसल चुनें।",
            "ಅರ್ಥವಾಗಲಿಲ್ಲ. ದಯವಿಟ್ಟು ನಿಮ್ಮ ಬೆಳೆಯನ್ನು ಆರಿಸಿ.",
            "समजले नाही. कृपया तुमचे पीक निवडा."
        ),
        "voice_unavailable" to m(
            "Offline speech recognition is not available for this language. Download the offline language pack in phone Settings, or tap instead.",
            "इस भाषा के लिए ऑफ़लाइन आवाज़ पहचान उपलब्ध नहीं है। फ़ोन सेटिंग्स में ऑफ़लाइन भाषा पैक डाउनलोड करें, या छूकर चुनें।",
            "ಈ ಭಾಷೆಗೆ ಆಫ್‌ಲೈನ್ ಧ್ವನಿ ಗುರುತಿಸುವಿಕೆ ಲಭ್ಯವಿಲ್ಲ. ಫೋನ್ ಸೆಟ್ಟಿಂಗ್ಸ್‌ನಲ್ಲಿ ಆಫ್‌ಲೈನ್ ಭಾಷಾ ಪ್ಯಾಕ್ ಡೌನ್‌ಲೋಡ್ ಮಾಡಿ, ಅಥವಾ ಒತ್ತಿ ಆಯ್ಕೆಮಾಡಿ.",
            "या भाषेसाठी ऑफलाइन आवाज ओळख उपलब्ध नाही. फोन सेटिंग्जमध्ये ऑफलाइन भाषा पॅक डाउनलोड करा, किंवा स्पर्श करून निवडा."
        ),
        "no_model" to m(
            "Leaf-scan model not installed. Use \"Tap instead\".",
            "पत्ती स्कैन मॉडल उपलब्ध नहीं। \"छूकर चुनें\" का उपयोग करें।",
            "ಎಲೆ ಸ್ಕ್ಯಾನ್ ಮಾದರಿ ಲಭ್ಯವಿಲ್ಲ. \"ಒತ್ತಿ ಆಯ್ಕೆಮಾಡಿ\" ಬಳಸಿ.",
            "पान स्कॅन मॉडेल उपलब्ध नाही. \"स्पर्श करून निवडा\" वापरा."
        ),
        "pick_crop" to m("Choose your crop", "अपनी फसल चुनें", "ನಿಮ್ಮ ಬೆಳೆಯನ್ನು ಆರಿಸಿ", "तुमचे पीक निवडा"),
        "pick_symptom" to m(
            "Which looks like your leaf?",
            "आपकी पत्ती कैसी दिखती है?",
            "ನಿಮ್ಮ ಎಲೆ ಹೇಗೆ ಕಾಣುತ್ತದೆ?",
            "तुमचे पान कसे दिसते?"
        ),
        "back" to m("Back", "वापस", "ಹಿಂದೆ", "मागे"),
        "speak" to m("🔊 Play", "🔊 सुनें", "🔊 ಕೇಳಿ", "🔊 ऐका"),
        "tts_missing" to m(
            "Voice for this language is not installed. Install it in phone Settings > Text-to-speech. Showing text instead.",
            "इस भाषा की आवाज़ फ़ोन में नहीं है। सेटिंग्स > टेक्स्ट-टू-स्पीच में इंस्टॉल करें। अभी लिखित सलाह दिख रही है।",
            "ಈ ಭಾಷೆಯ ಧ್ವನಿ ಫೋನ್‌ನಲ್ಲಿ ಇಲ್ಲ. ಸೆಟ್ಟಿಂಗ್ಸ್ > ಟೆಕ್ಸ್ಟ್-ಟು-ಸ್ಪೀಚ್‌ನಲ್ಲಿ ಇನ್‌ಸ್ಟಾಲ್ ಮಾಡಿ. ಈಗ ಪಠ್ಯ ತೋರಿಸಲಾಗಿದೆ.",
            "या भाषेचा आवाज फोनमध्ये नाही. सेटिंग्ज > टेक्स्ट-टू-स्पीचमध्ये इन्स्टॉल करा. सध्या मजकूर दाखवला आहे."
        ),
        "not_sure" to m(
            "I am not sure. Bring the camera close to one leaf in good light, or tap to choose.",
            "मुझे पक्का नहीं पता। अच्छी रोशनी में एक पत्ती के पास कैमरा लाएँ, या छूकर चुनें।",
            "ಖಚಿತವಿಲ್ಲ. ಉತ್ತಮ ಬೆಳಕಿನಲ್ಲಿ ಒಂದು ಎಲೆಗೆ ಕ್ಯಾಮೆರಾ ಹತ್ತಿರ ತನ್ನಿ, ಅಥವಾ ಒತ್ತಿ ಆಯ್ಕೆಮಾಡಿ.",
            "मला खात्री नाही. चांगल्या प्रकाशात एका पानाजवळ कॅमेरा न्या, किंवा स्पर्श करून निवडा."
        ),
        "healthy" to m(
            "The leaf looks healthy. Keep checking every few days.",
            "पत्ती स्वस्थ दिखती है। हर कुछ दिन में जाँचते रहें।",
            "ಎಲೆ ಆರೋಗ್ಯಕರವಾಗಿ ಕಾಣುತ್ತದೆ. ಕೆಲವು ದಿನಗಳಿಗೊಮ್ಮೆ ಪರಿಶೀಲಿಸುತ್ತಿರಿ.",
            "पान निरोगी दिसते. दर काही दिवसांनी तपासत रहा."
        ),
        "unknown_disease" to m(
            "This problem is not in my advisory list. Please contact your nearest Krishi Vigyan Kendra or the Kisan Call Centre on 1800 180 1551.",
            "यह समस्या मेरी सलाह सूची में नहीं है। कृपया नज़दीकी कृषि विज्ञान केंद्र या किसान कॉल सेंटर 1800 180 1551 पर संपर्क करें।",
            "ಈ ಸಮಸ್ಯೆ ನನ್ನ ಸಲಹಾ ಪಟ್ಟಿಯಲ್ಲಿ ಇಲ್ಲ. ದಯವಿಟ್ಟು ಹತ್ತಿರದ ಕೃಷಿ ವಿಜ್ಞಾನ ಕೇಂದ್ರ ಅಥವಾ ಕಿಸಾನ್ ಕಾಲ್ ಸೆಂಟರ್ 1800 180 1551 ಸಂಪರ್ಕಿಸಿ.",
            "ही समस्या माझ्या सल्ला यादीत नाही. कृपया जवळचे कृषी विज्ञान केंद्र किंवा किसान कॉल सेंटर 1800 180 1551 शी संपर्क साधा."
        ),
        "disclaimer" to m(
            "TEST VERSION – sample, unverified advice. Do not rely on these doses. Confirm with your agriculture officer.",
            "परीक्षण संस्करण – नमूना, असत्यापित सलाह। इन मात्राओं पर भरोसा न करें। कृषि अधिकारी से पुष्टि करें।",
            "ಪರೀಕ್ಷಾ ಆವೃತ್ತಿ – ಮಾದರಿ, ಪರಿಶೀಲಿಸದ ಸಲಹೆ. ಈ ಪ್ರಮಾಣಗಳನ್ನು ನಂಬಬೇಡಿ. ಕೃಷಿ ಅಧಿಕಾರಿಯಿಂದ ಖಚಿತಪಡಿಸಿ.",
            "चाचणी आवृत्ती – नमुना, पडताळणी न केलेला सल्ला. या मात्रांवर विसंबू नका. कृषी अधिकाऱ्यांकडून खात्री करा."
        ),
        "perm_needed" to m(
            "Camera permission is needed to scan leaves.",
            "पत्ती स्कैन के लिए कैमरा की अनुमति चाहिए।",
            "ಎಲೆ ಸ್ಕ್ಯಾನ್ ಮಾಡಲು ಕ್ಯಾಮೆರಾ ಅನುಮತಿ ಬೇಕು.",
            "पान स्कॅन करण्यासाठी कॅमेरा परवानगी हवी."
        )
    )

    fun t(key: String, lang: Lang): String = table[key]?.get(lang) ?: key
}
