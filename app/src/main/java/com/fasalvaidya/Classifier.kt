package com.fasalvaidya

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel

data class Prediction(val label: String, val confidence: Float, val inferenceMs: Long)

/**
 * Loads assets/plant_disease.tflite + assets/labels.txt (produced by ml/train_tflite.py).
 * Expected model: input float32 [1,H,W,3] with RAW 0..255 pixel values (preprocessing is
 * baked into the model), output float32 [1,N] softmax probabilities in labels.txt order.
 * Construction throws if the files are missing; callers treat that as "model not installed".
 */
class Classifier(ctx: Context) {
    private val interpreter: Interpreter
    private val labels: List<String>
    private val width: Int
    private val height: Int
    private val input: ByteBuffer
    private val output: Array<FloatArray>

    init {
        labels = ctx.assets.open("labels.txt").bufferedReader().readLines().map { it.trim() }.filter { it.isNotEmpty() }
        val afd = ctx.assets.openFd("plant_disease.tflite")
        val mapped = FileInputStream(afd.fileDescriptor).channel
            .map(FileChannel.MapMode.READ_ONLY, afd.startOffset, afd.declaredLength)
        interpreter = Interpreter(mapped, Interpreter.Options().apply { setNumThreads(4) })
        val shape = interpreter.getInputTensor(0).shape() // [1,H,W,3]
        height = shape[1]; width = shape[2]
        val outN = interpreter.getOutputTensor(0).shape()[1]
        require(outN == labels.size) { "labels.txt has ${labels.size} lines but model outputs $outN classes" }
        input = ByteBuffer.allocateDirect(4 * width * height * 3).order(ByteOrder.nativeOrder())
        output = arrayOf(FloatArray(outN))
    }

    @Synchronized
    fun classify(frame: Bitmap): Prediction {
        val t0 = System.nanoTime()
        val side = minOf(frame.width, frame.height)
        val square = Bitmap.createBitmap(frame, (frame.width - side) / 2, (frame.height - side) / 2, side, side)
        val scaled = Bitmap.createScaledBitmap(square, width, height, true)
        val px = IntArray(width * height)
        scaled.getPixels(px, 0, width, 0, 0, width, height)
        input.rewind()
        for (p in px) {
            input.putFloat(((p shr 16) and 0xFF).toFloat())
            input.putFloat(((p shr 8) and 0xFF).toFloat())
            input.putFloat((p and 0xFF).toFloat())
        }
        input.rewind()
        interpreter.run(input, output)
        val probs = output[0]
        var best = 0
        for (i in probs.indices) if (probs[i] > probs[best]) best = i
        val ms = (System.nanoTime() - t0) / 1_000_000
        return Prediction(labels[best], probs[best], ms)
    }

    fun close() = interpreter.close()
}

fun Bitmap.rotated(degrees: Int): Bitmap {
    if (degrees == 0) return this
    val m = Matrix().apply { postRotate(degrees.toFloat()) }
    return Bitmap.createBitmap(this, 0, 0, width, height, m, true)
}
