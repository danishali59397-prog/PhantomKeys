package com.phantom.keys.engine

/**
 * 100% offline bilingual English + Roman Urdu suggestion engine.
 * Never forces awkward English autocorrection over Roman Urdu words.
 */
object LocalDictionaryEngine {

    private val ROMAN_URDU_CORE: List<String> = listOf(
        "assalam", "walaikum", "salam", "allah", "hafiz", "inshallah", "mashallah", "alhamdulillah",
        "shukriya", "meherbani", "kya", "haal", "hai", "hain", "hoon", "ho", "nahi", "nhi", "haan",
        "han", "acha", "achha", "theek", "thik", "kaise", "kaisi", "kaisa", "raha", "rahi", "rahe",
        "kar", "karo", "karen", "karna", "karta", "karti", "kiya", "kiye", "mera", "meri", "mere",
        "tera", "teri", "tere", "hamara", "hum", "tum", "aap", "apna", "apni", "apne", "mujhe",
        "mujhko", "tujhe", "tumhein", "unko", "unhe", "usko", "isko", "bhai", "yaar", "dost", "jaani",
        "bohot", "bohat", "bahut", "zyada", "thora", "thoda", "kam", "abhi", "phir", "bhi", "aaj",
        "kal", "parso", "subah", "dopahar", "shaam", "raat", "waqt", "din", "ghar", "paise", "paisa",
        "kaam", "baat", "sun", "suno", "dekh", "dekho", "milte", "milna", "chalo", "chal", "jao",
        "aao", "baitho", "ruko", "batao", "bata", "samajh", "pata", "matlab", "sach", "jhooth",
        "bilkul", "zaroor", "shayad", "lekin", "magar", "kyun", "kyunki", "agar", "jab", "tab",
        "yahan", "wahan", "kahan", "kaun", "kitna", "kitne", "kitni", "sab", "kuch", "koi", "khana",
        "paani", "chai", "dil", "khush", "dukh", "dunya", "duniya", "zindagi", "pyaar", "pyar",
        "mohabbat", "yaad", "dua", "khayal", "khuda", "rabb", "subhanallah", "astaghfirullah",
        "mubarak", "eid", "ramzan", "jummah", "namaz", "bhejo", "bhej", "deta", "deti", "dena",
        "lelo", "lena", "leta", "milgaya", "gaya", "gayi", "gaye", "aaya", "aayi", "aaye", "hona",
        "hua", "hui", "hue", "pehle", "baad", "saath", "bina", "liye", "wala", "wali", "wale",
        "seedha", "ulta", "bara", "chota", "naya", "purana", "sahi", "galat", "mushkil", "aasaan",
        "jaldi", "der", "aaram", "sehat", "tabiyat", "school", "office", "raaste", "pohanch",
        "pohch", "call", "msg", "message", "waise", "kher", "khair", "theekh", "okie", "jee", "ji",
        "na", "ne", "ko", "ka", "ki", "ke", "mein", "main", "se", "par", "pe", "tak", "aur", "ya",
        "toh", "to", "hi", "woh", "wo", "yeh", "ye", "is", "us", "in", "un", "ek", "do", "teen",
        "char", "paanch", "kuchh", "darr", "himmat", "sabar", "rizq", "barkat", "izzat", "wada",
        "guzar", "waapas", "wapas", "shuru", "khatam", "masla", "hal", "jawab", "sawal", "tayar",
        "tayyar", "socho", "soch", "yaqeen", "bharosa", "apna", "khayal", "rakhna", "rakho",
        "milenge", "baith", "uth", "utho", "so", "sona", "neend", "bhook", "pyaas", "barish",
        "garmi", "sardi", "mausam", "shehar", "mulk", "pakistan", "karachi", "lahore", "islamabad"
    )

    private val ENGLISH_CORE: List<String> = listOf(
        "the", "be", "to", "of", "and", "a", "in", "that", "have", "I", "it", "for", "not", "on",
        "with", "he", "as", "you", "do", "at", "this", "but", "his", "by", "from", "they", "we",
        "say", "her", "she", "or", "an", "will", "my", "one", "all", "would", "there", "their",
        "what", "so", "up", "out", "if", "about", "who", "get", "which", "go", "me", "when", "make",
        "can", "like", "time", "no", "just", "him", "know", "take", "people", "into", "year", "your",
        "good", "some", "could", "them", "see", "other", "than", "then", "now", "look", "only",
        "come", "its", "over", "think", "also", "back", "after", "use", "two", "how", "our", "work",
        "first", "well", "way", "even", "new", "want", "because", "any", "these", "give", "day",
        "most", "us", "hello", "hey", "hi", "thanks", "thank", "please", "sorry", "great", "awesome",
        "perfect", "done", "ready", "send", "sent", "check", "today", "tomorrow", "tonight", "now",
        "later", "soon", "here", "where", "why", "meeting", "update", "project", "message", "reply",
        "phone", "call", "email", "address", "location", "number", "password", "secret", "secure",
        "private", "encrypted", "cipher", "vault", "locked", "phantom", "keys", "confirm", "approved",
        "wait", "stop", "start", "open", "close", "save", "delete", "copy", "paste", "share", "note",
        "link", "file", "photo", "video", "home", "office", "morning", "afternoon", "evening", "night",
        "friend", "family", "brother", "sister", "love", "happy", "amazing", "cool", "nice", "yes",
        "yeah", "sure", "okay", "right", "wrong", "true", "false", "always", "never", "maybe", "really",
        "very", "much", "more", "less", "better", "best", "fast", "slow", "safe", "clean", "clear",
        "help", "need", "let", "let's", "I'm", "you're", "don't", "can't", "won't", "it's", "that's",
        "what's", "we're", "haven't", "going", "coming", "working", "waiting", "talking", "looking",
        "making", "doing", "saying", "getting", "trying", "having", "being", "finding", "sending",
        "running", "building", "testing", "shipping", "checking", "reading", "writing", "typing",
        "question", "answer", "money", "price", "total", "payment", "received", "pending", "schedule",
        "minute", "minutes", "hour", "hours", "week", "month", "second", "seconds", "remember",
        "tomorrow", "weekend", "everything", "nothing", "something", "anything", "everyone", "someone",
        "important", "urgent", "quick", "simple", "direct", "offline", "local", "system", "android"
    )

    private val NEXT_WORD_MAP: Map<String, List<String>> = mapOf(
        "assalam" to listOf("o Alaikum", "alaikum"),
        "walaikum" to listOf("assalam", "salam"),
        "allah" to listOf("hafiz", "khair", "kare"),
        "kya" to listOf("haal hai", "hua", "baat hai"),
        "haal" to listOf("hai", "chal"),
        "theek" to listOf("hoon", "hai", "tha"),
        "kaise" to listOf("ho", "hain", "karo"),
        "inshallah" to listOf("zaroor", "jaldi", "kal"),
        "apna" to listOf("khayal", "kaam", "number"),
        "khayal" to listOf("rakhna", "rakho"),
        "bohot" to listOf("shukriya", "acha", "zyada"),
        "bohat" to listOf("shukriya", "acha", "zyada"),
        "shukriya" to listOf("bhai", "yaar", "bohot"),
        "how" to listOf("are you", "is it", "much"),
        "are" to listOf("you", "we", "they"),
        "thank" to listOf("you", "you so much"),
        "see" to listOf("you", "you soon", "you tomorrow"),
        "on" to listOf("my way", "the way", "time"),
        "let" to listOf("me know", "us", "it"),
        "no" to listOf("problem", "worries", "way"),
        "good" to listOf("morning", "night", "job"),
        "i" to listOf("am", "will", "have"),
        "i'm" to listOf("on my way", "ready", "coming"),
        "mera" to listOf("kaam", "ghar", "bhai"),
        "meri" to listOf("baat", "taraf"),
        "abhi" to listOf("aa raha", "bhejta hoon", "nahi")
    )

    private val COMBINED_LOWER: List<Pair<String, Boolean>> = buildList {
        val seen = HashSet<String>()
        for (w in ROMAN_URDU_CORE) {
            if (seen.add(w.lowercase())) add(w to true)
        }
        for (w in ENGLISH_CORE) {
            if (seen.add(w.lowercase())) add(w to false)
        }
    }

    fun suggest(
        currentWord: String,
        previousWord: String?,
        userWords: List<String>,
        limit: Int = 3
    ): List<String> {
        val prefix = currentWord.trim()
        if (prefix.isEmpty()) {
            val prev = previousWord?.lowercase()?.trim().orEmpty()
            return NEXT_WORD_MAP[prev]?.take(limit).orEmpty()
        }

        val lower = prefix.lowercase()
        val isCapitalized = prefix.first().isUpperCase()
        val isAllCaps = prefix.length > 1 && prefix.all { it.isUpperCase() || !it.isLetter() }

        val ranked = LinkedHashSet<String>()

        // 1. User's personal dictionary & learned words first
        for (w in userWords) {
            if (w.lowercase().startsWith(lower) && !w.equals(prefix, ignoreCase = false)) {
                ranked.add(applyCase(w, isCapitalized, isAllCaps))
                if (ranked.size >= limit) return ranked.toList()
            }
        }

        // 2. Exact match first so Roman Urdu words stay untouched
        COMBINED_LOWER.firstOrNull { it.first.lowercase() == lower }?.let { (word, _) ->
            ranked.add(applyCase(word, isCapitalized, isAllCaps))
        }

        // 3. Prefix matches (balanced between Roman Urdu and English)
        for ((word, _) in COMBINED_LOWER) {
            if (word.lowercase().startsWith(lower) && word.lowercase() != lower) {
                ranked.add(applyCase(word, isCapitalized, isAllCaps))
                if (ranked.size >= limit) break
            }
        }

        return ranked.take(limit)
    }

    private fun applyCase(word: String, capitalized: Boolean, allCaps: Boolean): String {
        return when {
            allCaps -> word.uppercase()
            capitalized -> word.replaceFirstChar { it.uppercaseChar() }
            else -> word
        }
    }
}
