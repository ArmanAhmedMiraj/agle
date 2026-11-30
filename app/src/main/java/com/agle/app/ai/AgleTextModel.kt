package com.agle.app.ai

import android.content.Context
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.exp
import kotlin.math.sqrt

/**
 * Agle's on-device text model (agle_text_v1).
 * Character n-grams (2, 3, 4) are hashed with FNV-1a into 65,536 buckets,
 * then one logistic-regression layer per label gives a probability.
 * This must match model/train_agle.py exactly.
 */
class AgleTextModel private constructor(
    val labels: List<String>,
    private val buckets: Int,
    private val ngrams: IntArray,
    private val weights: Array<FloatArray>,
    private val bias: DoubleArray,
    val thresholds: DoubleArray
) {

    /** Probability (0 to 1) for each label: abuse, sexual, threat. */
    fun predict(text: String): Map<String, Double> {
        val feats = features(text)
        if (feats.isEmpty()) return labels.associateWith { 0.0 }
        val value = 1.0 / sqrt(feats.size.toDouble())
        return labels.indices.associate { i ->
            var z = bias[i]
            for (f in feats) z += weights[i][f] * value
            labels[i] to 1.0 / (1.0 + exp(-z))
        }
    }

    /** True for each label whose probability passes its tuned threshold. */
    fun flagged(probs: Map<String, Double>): Map<String, Boolean> =
        labels.indices.associate { labels[it] to ((probs[labels[it]] ?: 0.0) >= thresholds[it]) }

    private fun features(text: String): Set<Int> {
        val t = normalize(text)
        val out = HashSet<Int>()
        for (n in ngrams) {
            if (t.length < n) continue
            for (i in 0..t.length - n) {
                out.add((fnv1a(t.substring(i, i + n)) % buckets).toInt())
            }
        }
        return out
    }

    companion object {
        private val nonText = Regex("[^a-z0-9\\u0980-\\u09ff]+")
        private val spaces = Regex("\\s+")

        fun normalize(text: String): String {
            val t = text.lowercase().replace(nonText, " ").replace(spaces, " ").trim()
            return " $t "
        }

        fun fnv1a(s: String): Long {
            var h = 0x811C9DC5L
            for (b in s.toByteArray(Charsets.UTF_8)) {
                h = h xor (b.toLong() and 0xFFL)
                h = (h * 0x01000193L) and 0xFFFFFFFFL
            }
            return h
        }

        fun load(context: Context): AgleTextModel {
            val meta = JSONObject(
                context.assets.open("agle_text_v1.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            )
            val labelsJson = meta.getJSONArray("labels")
            val labels = List(labelsJson.length()) { labelsJson.getString(it) }
            val buckets = meta.getInt("buckets")
            val ngramsJson = meta.getJSONArray("ngrams")
            val ngrams = IntArray(ngramsJson.length()) { ngramsJson.getInt(it) }
            val biasJson = meta.getJSONArray("bias")
            val bias = DoubleArray(biasJson.length()) { biasJson.getDouble(it) }
            val thJson = meta.getJSONArray("thresholds")
            val thresholds = DoubleArray(thJson.length()) { thJson.getDouble(it) }

            val bytes = context.assets.open("agle_text_v1.bin").use { it.readBytes() }
            val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer()
            val weights = Array(labels.size) { FloatArray(buckets).also { row -> buffer.get(row) } }

            return AgleTextModel(labels, buckets, ngrams, weights, bias, thresholds)
        }
    }
}