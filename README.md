# Fasal Vaidya – offline crop doctor (Android)

> ## ⚠️ Work in progress
> **This app is still under construction and may not be in a working condition right now.**
> It has not yet been compiled or tested on a real device. Expect build errors, missing features and incorrect behaviour.
> **Do not use any advice from this app on a real crop yet.** The pesticide doses in it are sample data and unverified.

Point your phone at a sick leaf, ask in your own language *"What is wrong and what should I spray?"*, and get a spoken answer with treatment, dose and a safety caution. It runs fully on the phone with no internet.

---

## Why this is needed

Small farmers lose a large share of their harvest to crop disease and pests.

- **ICAR** estimates that pests destroy **30–35%** of India's annual crop yield.
- **ICAR-NRRI** puts the average loss from insect pests and diseases at about **37%**.

The problem behind those numbers:

- **Late identification.** Farmers can't recognise a disease early, and the nearest agri-expert is hours away.
- **Guesswork and dealer advice.** They guess or follow a shop dealer's advice, which leads to the wrong pesticide, the wrong dose, wasted money and damaged soil.
- **No connectivity.** Many fields have no network, so cloud-based tools don't help when they're needed.
- **Typing is a barrier.** Many farmers can't type queries, and most apps aren't in Kannada, Marathi or Hindi.

**Target users:** smallholder farmers (1–5 acres) in Karnataka, Maharashtra and the Hindi-belt states who speak Kannada, Marathi or Hindi. They own a smartphone but lack reliable connectivity.

**Why on-device:** there is no network in the field, and per-frame cloud inference is too slow. Existing disease classifiers need the internet. Fasal Vaidya combines detection, retrieval and a local LLM to give a spoken, grounded treatment plan offline.

---

## Planned features

1. **Live leaf scanning.** The camera identifies the disease using a lightweight open-source CNN fine-tuned on public PlantVillage data and quantized for NPU/GPU.
2. **Voice in, in 3 languages.** On-device speech recognition for Hindi, Kannada and Marathi.
3. **Voice out.** On-device text-to-speech reads the diagnosis, treatment, dose and safety caution in the farmer's language.
4. **Grounded advice only.** An embedding model retrieves passages from a curated agri-advisory knowledge base. A quantized 1–4B local LLM writes the answer from those passages only, so it cannot invent doses.
5. **Tap fallback.** If speech isn't understood, the farmer taps a crop and then a symptom.
6. **Fully offline.** No cloud calls, and no INTERNET permission in the manifest.
7. **Scope:** 5–8 crops and their top diseases.
8. **Benchmarks on the iQOO 16.** We will measure FPS, time to first token, tokens/sec, latency and thermals.

---

## Status

### ✅ Done (written, not yet compiled or tested)
- Android project: Kotlin, Jetpack Compose, CameraX and TFLite. No INTERNET permission.
- UI in Hindi, Kannada, Marathi and English, with a language switcher.
- Knowledge base: 5 crops (tomato, potato, maize, grape, bell pepper) and 9 diseases, with products, doses, intervals and safety text. These are **sample values**.
- Tap flow: pick a crop, then a symptom, and get spoken advice.
- Voice question through the phone's speech recognizer, set to prefer offline.
- Voice answer through the phone's text-to-speech, with a text fallback if the voice isn't installed.
- Keyword retriever over the knowledge base.
- Answer builder that fills localized templates from knowledge-base facts, so doses can't be invented.
- Live camera pipeline, with classifier code that loads a TFLite model if one is present.
- On-screen inference-time/FPS overlay, also logged to Logcat (tag `FV-Metrics`).
- Training and export script for the leaf model: `ml/train_tflite.py`.

### 🚧 Remaining
- [ ] Build in Android Studio, fix any compile or sync errors, and run on the iQOO 16.
- [ ] Train the leaf model and add `plant_disease.tflite` and `labels.txt` to `app/src/main/assets/`. Until then the app falls back to tap mode.
- [ ] Collect real field leaf photos. PlantVillage is lab imagery, so accuracy on field photos will be lower.
- [ ] Agronomist review of every product and dose against ICAR or state agricultural university recommendations.
- [ ] Native-speaker review of all Hindi, Kannada and Marathi text.
- [ ] Add the on-device 1–4B LLM (MediaPipe LLM Inference or llama.cpp), constrained to retrieved facts.
- [ ] Replace the keyword retriever with an embedding model.
- [ ] Move inference to NPU/GPU. It currently runs on CPU.
- [ ] Test offline speech recognition and text-to-speech for hi, kn and mr on the target phone.
- [ ] Measure FPS, time to first token, tokens/sec, latency and thermals.
- [ ] Expand the crop and disease coverage, add a launcher icon, and test in the field with farmers.

---

## Build and run (for developers)
1. Android Studio (Ladybug 2024.2 or newer) → **Open** → select this folder.
2. Let Gradle sync. It downloads Gradle 8.9 itself and Studio creates `local.properties`.
   Set Settings → Build Tools → Gradle → Gradle JDK to Studio's bundled JDK (17 or 21), not a system Java 25.
3. Connect a phone with USB debugging, press Run, and allow Camera and Microphone.
4. If sync complains about a version, accept Studio's suggested AGP/Gradle upgrade.

**Offline voice on the phone:** install the offline speech packs (Settings → Speech services → Offline speech recognition) and the text-to-speech voices (Settings → Text-to-speech) for Hindi, Kannada and Marathi.

**Train the leaf model:**
```
pip install tensorflow pillow
python ml/train_tflite.py --data <PlantVillage/color folder>
```

## Safety notice
`app/src/main/assets/knowledge_base.json` contains **sample** pesticide products and doses. They must be verified by an agronomist before any real use.
