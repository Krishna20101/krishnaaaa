package com.krishna.assistant.util

/**
 * Devanagari → Latin (Hinglish) transliteration.
 *
 * Phone ke apps, search boxes, contacts — sab English me hain. STT Hindi me
 * Devanagari deta hai ("यूट्यूब"), jisse kuch match nahi hota. Isliye har
 * command pehle Latin me convert hoti hai: "youtube".
 */
object Translit {

    private val consonants = mapOf(
        'क' to "k", 'ख' to "kh", 'ग' to "g", 'घ' to "gh", 'ङ' to "ng",
        'च' to "ch", 'छ' to "chh", 'ज' to "j", 'झ' to "jh", 'ञ' to "n",
        'ट' to "t", 'ठ' to "th", 'ड' to "d", 'ढ' to "dh", 'ण' to "n",
        'त' to "t", 'थ' to "th", 'द' to "d", 'ध' to "dh", 'न' to "n",
        'प' to "p", 'फ' to "ph", 'ब' to "b", 'भ' to "bh", 'म' to "m",
        'य' to "y", 'र' to "r", 'ल' to "l", 'व' to "v", 'श' to "sh",
        'ष' to "sh", 'स' to "s", 'ह' to "h", 'ळ' to "l",
        'क़' to "q", 'ख़' to "kh", 'ग़' to "g", 'ज़' to "z", 'ड़' to "r",
        'ढ़' to "rh", 'फ़' to "f", 'य़' to "y"
    )

    private val independentVowels = mapOf(
        'अ' to "a", 'आ' to "aa", 'इ' to "i", 'ई' to "ee", 'उ' to "u",
        'ऊ' to "oo", 'ऋ' to "ri", 'ए' to "e", 'ऐ' to "ai", 'ओ' to "o",
        'औ' to "au", 'ऍ' to "e", 'ऑ' to "o"
    )

    private val matras = mapOf(
        'ा' to "aa", 'ि' to "i", 'ी' to "ee", 'ु' to "u", 'ू' to "oo",
        'ृ' to "ri", 'े' to "e", 'ै' to "ai", 'ो' to "o", 'ौ' to "au",
        'ॅ' to "e", 'ॉ' to "o"
    )

    private val digits = mapOf(
        '०' to '0', '१' to '1', '२' to '2', '३' to '3', '४' to '4',
        '५' to '5', '६' to '6', '७' to '7', '८' to '8', '९' to '9'
    )

    private const val VIRAMA = '\u094D'   // ्
    private const val NUKTA = '\u093C'    // ़

    /** STT Devanagari me app/tech naam aise likhta hai — seedha English me badlo. */
    private val loanwords = listOf(
        "यूट्यूब" to "youtube", "यू ट्यूब" to "youtube", "यूट्यूब म्यूजिक" to "youtube music",
        "व्हाट्सएप" to "whatsapp", "वाट्सअप" to "whatsapp", "व्हाट्सऐप" to "whatsapp",
        "इंस्टाग्राम" to "instagram", "इंस्टग्राम" to "instagram", "फेसबुक" to "facebook",
        "टेलीग्राम" to "telegram", "कैमरा" to "camera", "गूगल" to "google", "क्रोम" to "chrome",
        "प्ले स्टोर" to "play store", "प्लेस्टोर" to "play store", "मैप्स" to "maps",
        "गूगल मैप्स" to "google maps", "सेटिंग्स" to "settings", "सेटिंग" to "settings",
        "गैलरी" to "gallery", "स्पॉटिफाई" to "spotify", "नेटफ्लिक्स" to "netflix",
        "हॉटस्टार" to "hotstar", "अमेज़न" to "amazon", "फ्लिपकार्ट" to "flipkart",
        "पेटीएम" to "paytm", "ट्रूकॉलर" to "truecaller", "कैलकुलेटर" to "calculator",
        "क्लॉक" to "clock", "अलार्म" to "alarm", "टॉर्च" to "torch", "कांटेक्ट" to "contacts",
        "म्यूजिक" to "music", "वीडियो" to "video", "फोटो" to "photos", "जीमेल" to "gmail",
        "ईमेल" to "email", "मैसेज" to "message", "नोटिफिकेशन" to "notification",
        "स्क्रीनशॉट" to "screenshot", "बैटरी" to "battery", "वॉल्यूम" to "volume",
        "ब्राइटनेस" to "brightness", "ब्लूटूथ" to "bluetooth", "वाईफाई" to "wifi"
    )

    fun toLatin(input: String): String {
        if (input.none { it.code in 0x0900..0x097F }) return input

        var pre = input
        loanwords.forEach { (devanagari, english) ->
            pre = pre.replace(devanagari, " $english ")
        }
        if (pre.any { it.code in 0x0900..0x097F }) {
            pre = transliterate(pre)
        }

        return pre.replace(Regex("\\s+"), " ").trim()
    }

    private fun transliterate(input: String): String {

        val out = StringBuilder(input.length + 8)
        var i = 0

        while (i < input.length) {
            val ch = input[i]

            // nukta combine: base + ़
            if (i + 1 < input.length && input[i + 1] == NUKTA) {
                val combined = String(charArrayOf(ch, NUKTA))
                val mapped = consonants[ch]
                if (mapped != null) {
                    out.append(mapped)
                    i += 2
                    if (i < input.length && input[i] in matras) {
                        out.append(matras[input[i]]); i++
                    } else if (i < input.length && input[i] == VIRAMA) {
                        i++
                    } else {
                        out.append('a')
                    }
                    continue
                }
                if (combined.isNotEmpty()) { /* fall through */ }
            }

            val consonant = consonants[ch]
            if (consonant != null) {
                out.append(consonant)
                i++
                if (i < input.length) {
                    val next = input[i]
                    when {
                        next in matras -> { out.append(matras[next]); i++ }
                        next == VIRAMA -> i++
                        next == NUKTA -> i++
                        else -> out.append('a')
                    }
                } else {
                    out.append('a')
                }
                continue
            }

            val vowel = independentVowels[ch]
            if (vowel != null) { out.append(vowel); i++; continue }

            val matra = matras[ch]
            if (matra != null) { out.append(matra); i++; continue }

            when (ch) {
                'ं', 'ँ' -> out.append('n')
                'ः' -> out.append('h')
                'ऽ' -> out.append('\'')
                VIRAMA, NUKTA -> Unit
                else -> {
                    val d = digits[ch]
                    out.append(d ?: ch)
                }
            }
            i++
        }

        return out.toString()
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
