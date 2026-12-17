package com.shlok.salesbook.voice

import com.shlok.salesbook.data.PaymentMode

/**
 * Turns plain spoken text into a sale, without any AI.
 *
 * Examples it understands:
 *  "school bag 2 piece 900 rupees cash"
 *  "2 lunch box 300 online"
 *  "पानी की बोतल तीन 150 रुपये नकद"
 *  "tiffin do sau pachas upi"   (Hindi number words)
 *
 * Rules:
 *  - Payment: words like cash / nakad / नकद mean cash; online / upi / gpay / phonepe / paytm mean online.
 *  - Amount: the number next to rupees / rs / ₹ / रुपये, otherwise the last (or largest) number.
 *  - Quantity: the number next to piece / pcs / nag / qty / quantity, otherwise the other number, otherwise 1.
 *  - Item name: the words that are left.
 */
object VoiceParser {

    data class Result(
        val itemName: String,
        val quantity: Double?,
        val amount: Double?,
        val payment: PaymentMode?,
    )

    private val cashWords = setOf(
        "cash", "kash", "nakad", "nakd", "naqad", "naqd", "nagad", "nagd", "नकद", "नगद", "कैश", "कॅश", "केश",
    )
    private val onlineWords = setOf(
        "online", "onlain", "upi", "gpay", "googlepay", "phonepe", "phonepay", "paytm", "bhim", "scan", "qr",
        "ऑनलाइन", "ओनलाइन", "आनलाइन", "ऑनलाईन", "यूपीआई", "पेटीएम", "फोनपे", "गूगलपे",
    )
    // "google pay" / "phone pe" spoken as two words
    private val onlinePairs = setOf("google pay", "phone pe", "phone pay", "गूगल पे", "फोन पे")

    private val amountWords = setOf(
        "rupees", "rupee", "rupaye", "rupaiye", "rupay", "rupiya", "rupaya", "rs", "inr", "₹", "rate",
        "amount", "total", "price", "रुपये", "रुपए", "रूपये", "रूपए", "रुपया", "रुपय", "रु", "दाम", "कीमत",
    )
    private val qtyWords = setOf(
        "piece", "pieces", "pcs", "pc", "peace", "nag", "qty", "quantity", "unit", "units", "items", "item",
        "pis", "pees", "पीस", "नग", "पिस", "नंग", "दर्जन", "dozen", "dazan", "darjan",
    )
    private val dozenWords = setOf("dozen", "dazan", "darjan", "दर्जन")

    private val fillerWords = setOf(
        "ka", "ki", "ke", "ko", "and", "aur", "of", "for", "the", "a", "an", "me", "mein", "se", "hai", "hain",
        "diya", "diye", "liya", "liye", "becha", "beche", "sold", "sale", "payment", "pay", "mode", "by", "in",
        "का", "की", "के", "को", "और", "में", "से", "है", "हैं", "दिया", "दिए", "लिया", "लिए", "बेचा", "बेचे",
        "पेमेंट", "भुगतान",
    )

    private val ones = mapOf(
        "zero" to 0, "one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5, "six" to 6, "seven" to 7,
        "eight" to 8, "nine" to 9, "ten" to 10, "eleven" to 11, "twelve" to 12, "thirteen" to 13,
        "fourteen" to 14, "fifteen" to 15, "sixteen" to 16, "seventeen" to 17, "eighteen" to 18,
        "nineteen" to 19, "twenty" to 20, "thirty" to 30, "forty" to 40, "fifty" to 50, "sixty" to 60,
        "seventy" to 70, "eighty" to 80, "ninety" to 90,
        // Hindi (romanised)
        "ek" to 1, "do" to 2, "teen" to 3, "tin" to 3, "char" to 4, "chaar" to 4, "panch" to 5, "paanch" to 5,
        "chhe" to 6, "chhah" to 6, "che" to 6, "saat" to 7, "sat" to 7, "aath" to 8, "aat" to 8, "nau" to 9,
        "das" to 10, "gyarah" to 11, "barah" to 12, "baarah" to 12, "terah" to 13, "chaudah" to 14,
        "pandrah" to 15, "solah" to 16, "satrah" to 17, "atharah" to 18, "unnis" to 19,
        "bees" to 20, "tees" to 30, "chalis" to 40, "chaalis" to 40, "pachas" to 50, "pachaas" to 50,
        "saath" to 60, "sattar" to 70, "assi" to 80, "nabbe" to 90,
        // Hindi (Devanagari)
        "शून्य" to 0, "एक" to 1, "दो" to 2, "तीन" to 3, "चार" to 4, "पांच" to 5, "पाँच" to 5, "छह" to 6,
        "छः" to 6, "छे" to 6, "सात" to 7, "आठ" to 8, "नौ" to 9, "दस" to 10, "ग्यारह" to 11, "बारह" to 12,
        "तेरह" to 13, "चौदह" to 14, "पंद्रह" to 15, "सोलह" to 16, "सत्रह" to 17, "अठारह" to 18,
        "उन्नीस" to 19, "बीस" to 20, "पच्चीस" to 25, "तीस" to 30, "चालीस" to 40, "पचास" to 50,
        "साठ" to 60, "सत्तर" to 70, "अस्सी" to 80, "नब्बे" to 90,
    )
    private val multipliers = mapOf(
        "hundred" to 100, "sau" to 100, "so" to 100, "सौ" to 100,
        "thousand" to 1000, "hazar" to 1000, "hazaar" to 1000, "hajar" to 1000, "हज़ार" to 1000, "हजार" to 1000,
        "lakh" to 100000, "lac" to 100000, "लाख" to 100000,
    )
    // "dedh sau" = 150, "dhai sau" = 250, "saade teen sau" = 350
    private val halfWords = mapOf("dedh" to 1.5, "डेढ़" to 1.5, "डेढ" to 1.5, "dhai" to 2.5, "ढाई" to 2.5)
    private val saadeWords = setOf("saade", "sade", "साढ़े", "साढे")

    private sealed interface Tok {
        data class Num(val value: Double) : Tok
        data class Word(val text: String) : Tok
    }

    fun parse(spoken: String): Result {
        var text = spoken.lowercase()
            .map { c -> if (c in '०'..'९') '0' + (c - '०') else c }
            .joinToString("")
            .replace("₹", " ₹ ")
            .replace(Regex("(?<=\\d),(?=\\d)"), "")
            .replace(Regex("(\\d)([^\\d\\s.])"), "$1 $2")
            .replace(Regex("([^\\d\\s.])(\\d)"), "$1 $2")
            .replace(Regex("[,;:!?।|\"'/()-]"), " ")

        var payment: PaymentMode? = null
        for (pair in onlinePairs) {
            if (text.contains(pair)) {
                payment = PaymentMode.ONLINE
                text = text.replace(pair, " ")
            }
        }

        val raw = text.split(Regex("\\s+")).filter { it.isNotBlank() }.map { it.trim('.') }.filter { it.isNotEmpty() }
        val toks = tokenize(raw)

        // Payment
        val words = mutableListOf<Tok>()
        for (t in toks) {
            if (t is Tok.Word && t.text in cashWords) { payment = payment ?: PaymentMode.CASH; continue }
            if (t is Tok.Word && t.text in onlineWords) { payment = PaymentMode.ONLINE; continue }
            words += t
        }

        // Find numbers tagged by a neighbouring unit word.
        var amount: Double? = null
        var quantity: Double? = null
        val used = BooleanArray(words.size)
        for (i in words.indices) {
            val t = words[i] as? Tok.Num ?: continue
            val prev = (words.getOrNull(i - 1) as? Tok.Word)?.text
            val next = (words.getOrNull(i + 1) as? Tok.Word)?.text
            when {
                amount == null && (next in amountWords || prev in amountWords) -> {
                    amount = t.value; used[i] = true
                }
                quantity == null && (next in qtyWords || prev in setOf("qty", "quantity")) -> {
                    quantity = if (next in dozenWords) t.value * 12 else t.value
                    used[i] = true
                }
            }
        }

        // Untagged numbers: the amount is the last one, the quantity the one before it.
        val free = words.indices.filter { words[it] is Tok.Num && !used[it] }.toMutableList()
        if (amount == null && free.isNotEmpty()) {
            val idx = if (quantity == null && free.size >= 2) {
                // Prefer the larger one as the amount when there are exactly two.
                if (free.size == 2) free.maxBy { (words[it] as Tok.Num).value } else free.last()
            } else free.last()
            amount = (words[idx] as Tok.Num).value
            used[idx] = true
            free.remove(idx)
        }
        if (quantity == null && free.isNotEmpty()) {
            val idx = free.first()
            quantity = (words[idx] as Tok.Num).value
            used[idx] = true
            free.remove(idx)
        }

        val name = words.withIndex()
            .filter { (i, t) -> !used[i] && t is Tok.Word }
            .map { (it.value as Tok.Word).text }
            .filter { it !in amountWords && it !in qtyWords && it !in fillerWords }
            .joinToString(" ")
            .trim()

        return Result(
            itemName = name.split(" ").joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }.trim(),
            quantity = quantity,
            amount = amount,
            payment = payment,
        )
    }

    /** Words that are numbers only when next to another number ("tin box" vs "tin sau"). */
    private val ambiguous = setOf("tin", "sat", "che", "so", "saath", "das", "char", "nau", "bees")

    private fun valueOf(w: String): Double? = w.toDoubleOrNull() ?: ones[w]?.toDouble()

    private fun isNumberish(w: String?): Boolean =
        w != null && (w.toDoubleOrNull() != null || w in ones || w in multipliers || w in halfWords || w in saadeWords)

    /**
     * Joins digits and number words ("do sau pachas", "1 hazar 200", "dedh sau") into single numbers.
     * After a plain value only a multiplier may follow, so "teen 150" stays two numbers.
     */
    private fun tokenize(raw: List<String>): List<Tok> {
        val out = mutableListOf<Tok>()
        var i = 0
        while (i < raw.size) {
            var total = 0.0
            var current = 0.0
            var sawNumber = false
            var needMultiplier = false
            var lastMultiplier = Double.MAX_VALUE
            var saade = false
            val start = i
            while (i < raw.size) {
                val w = raw[i]
                val prevNum = i > start
                val nextNum = isNumberish(raw.getOrNull(i + 1))
                val v = valueOf(w)
                if (w in saadeWords && i + 1 < raw.size && raw[i + 1] in ones && !needMultiplier) {
                    saade = true
                } else if (w in halfWords && raw.getOrNull(i + 1) in multipliers && !needMultiplier) {
                    current += halfWords.getValue(w); sawNumber = true; needMultiplier = true
                } else if (w in multipliers && (sawNumber || (w != "so" && nextNum)) &&
                    (w != "so" || sawNumber)
                ) {
                    val m = multipliers.getValue(w).toDouble()
                    if (current == 0.0) current = 1.0
                    if (m >= 1000) { total += current * m; current = 0.0 } else current *= m
                    sawNumber = true; needMultiplier = false; lastMultiplier = m
                } else if (v != null && !needMultiplier && v < lastMultiplier &&
                    (w !in ambiguous || prevNum || nextNum)
                ) {
                    current += if (saade) v + 0.5 else v
                    saade = false; sawNumber = true; needMultiplier = true
                } else {
                    break
                }
                i++
            }
            if (sawNumber) {
                out += Tok.Num(total + current)
            } else {
                out += Tok.Word(raw[start])
                i = start + 1
            }
        }
        return out
    }
}
