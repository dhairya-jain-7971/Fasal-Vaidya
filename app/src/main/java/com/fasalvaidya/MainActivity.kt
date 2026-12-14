package com.fasalvaidya

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Bundle
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        KnowledgeBase.load(this)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF2E7D32))) {
                FasalVaidyaApp()
            }
        }
    }
}

private fun granted(ctx: android.content.Context, perm: String) =
    ContextCompat.checkSelfPermission(ctx, perm) == PackageManager.PERMISSION_GRANTED

@Composable
fun FasalVaidyaApp() {
    val ctx = LocalContext.current
    val classifier = remember { runCatching { Classifier(ctx) }.getOrNull() }
    val voiceIn = remember { VoiceInput(ctx) }
    val voiceOut = remember { VoiceOutput(ctx) }
    DisposableEffect(Unit) {
        onDispose { voiceIn.stop(); voiceOut.shutdown(); classifier?.close() }
    }

    var lang by remember { mutableStateOf(Lang.HI) }
    var live by remember { mutableStateOf<Prediction?>(null) }
    var stats by remember { mutableStateOf("") }
    var advice by remember { mutableStateOf<Advice?>(null) }
    var notice by remember { mutableStateOf("") }
    var heard by remember { mutableStateOf("") }
    var listening by remember { mutableStateOf(false) }
    var pickerOpen by remember { mutableStateOf(false) }
    var pickerCrop by remember { mutableStateOf<String?>(null) }

    var camOk by remember { mutableStateOf(granted(ctx, Manifest.permission.CAMERA)) }
    var micOk by remember { mutableStateOf(granted(ctx, Manifest.permission.RECORD_AUDIO)) }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        camOk = r[Manifest.permission.CAMERA] == true || camOk
        micOk = r[Manifest.permission.RECORD_AUDIO] == true || micOk
    }
    LaunchedEffect(Unit) {
        if (!camOk || !micOk) permLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
    }

    fun present(a: Advice) {
        notice = ""
        if (a.pickCrop != null) {
            pickerCrop = a.pickCrop
            pickerOpen = true
            advice = null
        } else {
            advice = a
            pickerOpen = false
            if (!voiceOut.speak(a.spoken, lang)) notice = Strings.t("tts_missing", lang)
        }
    }

    fun diagnose(query: String?) {
        if (classifier == null && query.isNullOrBlank()) {
            notice = Strings.t("no_model", lang)
            pickerOpen = true
            return
        }
        present(Advisor.answer(lang, live, query))
    }

    fun startListening() {
        voiceOut.stop()
        if (!micOk || !voiceIn.available()) {
            notice = Strings.t("voice_unavailable", lang); pickerOpen = true; return
        }
        listening = true
        heard = ""
        notice = Strings.t("listening", lang)
        voiceIn.listen(lang, onPartial = { heard = it }) { text, err ->
            listening = false
            if (text != null) {
                heard = text
                diagnose(text)
            } else {
                notice = if (err == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED ||
                    err == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE
                ) Strings.t("voice_unavailable", lang) else Strings.t("voice_fail", lang)
                pickerOpen = true
            }
        }
    }

    Column(
        Modifier.fillMaxSize().background(Color(0xFFF4F8F1)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(Strings.t("title", lang), fontSize = 26.sp, color = MaterialTheme.colorScheme.primary)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Lang.values().forEach { l ->
                FilterChip(selected = l == lang, onClick = { lang = l; notice = "" }, label = { Text(l.label, fontSize = 16.sp) })
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (pickerOpen) {
                Picker(lang, pickerCrop, onCrop = { pickerCrop = it }, onBack = {
                    if (pickerCrop != null) pickerCrop = null else pickerOpen = false
                }, onDisease = { present(Advisor.fromDisease(it, lang)) })
            } else if (camOk) {
                CameraPreview(Modifier.fillMaxSize(), onFrame = { bmp ->
                    val c = classifier ?: return@CameraPreview
                    val p = c.classify(bmp)
                    live = p
                    Metrics.record(p.inferenceMs) { stats = it }
                })
                Column(Modifier.align(Alignment.TopStart).background(Color(0x99000000)).padding(8.dp)) {
                    val p = live
                    Text(
                        if (classifier == null) Strings.t("no_model", lang)
                        else if (p == null) Strings.t("hint", lang)
                        else "${p.label.replace("___", " · ").replace('_', ' ')}  ${(p.confidence * 100).toInt()}%",
                        color = Color.White, fontSize = 16.sp
                    )
                    if (stats.isNotEmpty()) Text(stats, color = Color(0xFFB9F6CA), fontSize = 12.sp)
                }
            } else {
                Text(Strings.t("perm_needed", lang), Modifier.align(Alignment.Center), fontSize = 18.sp)
            }
        }

        if (notice.isNotEmpty()) Text(notice, color = Color(0xFFB26A00), fontSize = 15.sp)
        if (heard.isNotEmpty()) Text("“$heard”", fontSize = 15.sp, color = Color.DarkGray)

        advice?.let { a ->
            Card(Modifier.fillMaxWidth().heightIn(max = 240.dp)) {
                Column(Modifier.padding(12.dp).verticalScroll(rememberScrollState())) {
                    Text(a.title, fontSize = 20.sp, color = MaterialTheme.colorScheme.primary)
                    Text(a.spoken, fontSize = 17.sp, modifier = Modifier.padding(top = 6.dp))
                    OutlinedButton(onClick = {
                        if (!voiceOut.speak(a.spoken, lang)) notice = Strings.t("tts_missing", lang)
                    }) { Text(Strings.t("speak", lang), fontSize = 16.sp) }
                    Text(Strings.t("disclaimer", lang), fontSize = 12.sp, color = Color.Gray)
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { if (!listening) startListening() }, modifier = Modifier.weight(1f).heightIn(min = 56.dp)) {
                Text(Strings.t("ask", lang), fontSize = 18.sp)
            }
            Button(onClick = { diagnose(null) }, modifier = Modifier.weight(1f).heightIn(min = 56.dp)) {
                Text(Strings.t("diagnose", lang), fontSize = 18.sp)
            }
            OutlinedButton(onClick = {
                pickerCrop = null; pickerOpen = true; advice = null
            }, modifier = Modifier.weight(1f).heightIn(min = 56.dp)) {
                Text(Strings.t("tap", lang), fontSize = 16.sp)
            }
        }
    }
}

@Composable
private fun Picker(lang: Lang, crop: String?, onCrop: (String) -> Unit, onBack: () -> Unit, onDisease: (Disease) -> Unit) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            if (crop == null) Strings.t("pick_crop", lang) else Strings.t("pick_symptom", lang),
            fontSize = 20.sp
        )
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            if (crop == null) {
                items(Crops.ids) { c ->
                    Card(Modifier.fillMaxWidth().clickable { onCrop(c) }, shape = RoundedCornerShape(12.dp)) {
                        Text(Crops.name(c, lang), fontSize = 22.sp, modifier = Modifier.padding(18.dp))
                    }
                }
            } else {
                items(KnowledgeBase.forCrop(crop)) { d ->
                    Card(Modifier.fillMaxWidth().clickable { onDisease(d) }, shape = RoundedCornerShape(12.dp)) {
                        Column(Modifier.padding(14.dp)) {
                            Text(d.name[lang.code] ?: d.name.getValue("en"), fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
                            Text(d.symptoms[lang.code] ?: d.symptoms.getValue("en"), fontSize = 16.sp)
                        }
                    }
                }
            }
        }
        OutlinedButton(onClick = onBack) { Text(Strings.t("back", lang), fontSize = 16.sp) }
    }
}

/** Rolling latency/FPS numbers for the on-device benchmark requirement; also logged to Logcat (tag FV-Metrics). */
object Metrics {
    private var last = 0L
    private var emaMs = 0.0
    private var emaFps = 0.0

    fun record(inferenceMs: Long, publish: (String) -> Unit) {
        val now = System.nanoTime()
        if (last != 0L) {
            val fps = 1e9 / (now - last)
            emaFps = if (emaFps == 0.0) fps else 0.9 * emaFps + 0.1 * fps
        }
        last = now
        emaMs = if (emaMs == 0.0) inferenceMs.toDouble() else 0.9 * emaMs + 0.1 * inferenceMs
        val s = "infer %.0f ms · %.1f FPS".format(emaMs, emaFps)
        publish(s)
        Log.d("FV-Metrics", "inference_ms=$inferenceMs avg_ms=%.1f fps=%.2f".format(emaMs, emaFps))
    }
}

@Composable
private fun CameraPreview(modifier: Modifier, onFrame: (Bitmap) -> Unit) {
    val ctx = LocalContext.current
    val owner = ctx as ComponentActivity
    val executor = remember { Executors.newSingleThreadExecutor() }
    var provider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    DisposableEffect(Unit) {
        onDispose { provider?.unbindAll(); (executor as ExecutorService).shutdown() }
    }
    AndroidView(modifier = modifier, factory = { c ->
        val view = PreviewView(c)
        val future = ProcessCameraProvider.getInstance(c)
        future.addListener({
            val p = future.get()
            provider = p
            val preview = Preview.Builder().build().also { it.setSurfaceProvider(view.surfaceProvider) }
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                .build()
            var lastRun = 0L
            analysis.setAnalyzer(executor) { proxy ->
                try {
                    val now = System.currentTimeMillis()
                    if (now - lastRun >= 250) { // ~4 fps cap keeps the phone cool
                        lastRun = now
                        onFrame(proxy.toBitmap().rotated(proxy.imageInfo.rotationDegrees))
                    }
                } catch (t: Throwable) {
                    Log.e("FV", "frame failed", t)
                } finally {
                    proxy.close()
                }
            }
            p.unbindAll()
            p.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
        }, ContextCompat.getMainExecutor(c))
        view
    })
}
