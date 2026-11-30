package com.agle.app.ai

/** How serious a message looks, from no alert to urgent. */
enum class Severity(val bangla: String, val english: String) {
    NONE("কোনো সতর্কতা নেই", "No alert"),
    MEDIUM("মাঝারি ঝুঁকি", "Medium"),
    HIGH("উচ্চ ঝুঁকি", "High"),
    CRITICAL("জরুরি", "Critical")
}

data class Assessment(
    val severity: Severity,
    val reason: String,
    val probs: Map<String, Double>,
    val flags: Map<String, Boolean>
)

/**
 * Context Engine: combines the model's result with what the user herself said before.
 * Only her own words can show a request; a later refusal always wins; threats are never "consensual".
 */
object ContextEngine {

    private val requestPhrases = listOf(
        "pathao", "pathaw", "send koro", "dao na", "pic de", "dekhao",
        "পাঠাও", "দাও", "দেখাও", "দেখতে চাই"
    )
    private val refusalPhrases = listOf(
        "pathaben na", "pathio na", "pathaio na", "chai na", "korben na", "disturb", "stop", "block", "na thak",
        "পাঠাবেন না", "পাঠাইও না", "চাই না", "করবেন না", "বিরক্ত", "বন্ধ করুন", "না থাক"
    )
    private val blackmailPhrases = listOf(
        "sobaike", "viral", "leak", "facebook e", "net e", "group e", "pathiye dibo", "chere dibo", "dekhabo", "taka",
        "সবাইকে", "ভাইরাল", "ছড়িয়ে", "টাকা", "ফাঁস", "পাঠিয়ে দিব", "দেখাবো", "ছেড়ে দিব"
    )

    private fun containsAny(text: String, phrases: List<String>): Boolean {
        val t = AgleTextModel.normalize(text)
        return phrases.any { t.contains(it) }
    }

    fun assess(model: AgleTextModel, newMessage: String, herPreviousMessage: String?): Assessment {
        val probs = model.predict(newMessage)
        val flags = model.flagged(probs)
        val threat = flags["threat"] == true
        val sexual = flags["sexual"] == true
        val abuse = flags["abuse"] == true

        val previous = herPreviousMessage.orEmpty()
        val refused = previous.isNotBlank() && containsAny(previous, refusalPhrases)
        val requested = !refused && previous.isNotBlank() && containsAny(previous, requestPhrases)
        val blackmail = containsAny(newMessage, blackmailPhrases)

        val (severity, reason) = when {
            threat && (blackmail || (probs["threat"] ?: 0.0) >= 0.9) ->
                Severity.CRITICAL to "হুমকি বা ব্ল্যাকমেইলের লক্ষণ। বিপদে থাকলে ৯৯৯-এ কল করুন।"
            threat ->
                Severity.HIGH to "হুমকির ভাষা পাওয়া গেছে।"
            (sexual || abuse) && refused ->
                Severity.HIGH to "আপনি না বলার পরও এমন বার্তা এসেছে।"
            sexual && requested ->
                Severity.NONE to "আপনি নিজে চেয়েছিলেন, তাই অ্যাপ চুপ থাকবে। ভুল হলে জানাতে পারেন।"
            sexual ->
                Severity.MEDIUM to "যৌন ইঙ্গিত আছে, কিন্তু আপনার অনুরোধ বা সম্মতি পাওয়া যায়নি।"
            abuse ->
                Severity.MEDIUM to "গালিগালাজ বা অপমানের ভাষা পাওয়া গেছে।"
            else ->
                Severity.NONE to "ঝুঁকির লক্ষণ পাওয়া যায়নি।"
        }
        return Assessment(severity, reason, probs, flags)
    }
}