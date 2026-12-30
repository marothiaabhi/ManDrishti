package com.mindpulse.ai.analyzer

import com.mindpulse.ai.model.AnalysisEngine
import com.mindpulse.ai.model.CommunicationMetrics
import com.mindpulse.ai.model.PsychologyReport
import com.mindpulse.ai.model.SignalScore
import com.mindpulse.ai.model.SpeakerInsight
import com.mindpulse.ai.model.ThinkingProfile
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Offline bilingual (Hindi Devanagari + Hinglish + English) psycholinguistic analyzer.
 * Uses transparent linguistic signals — pronoun focus, hedging, negation-aware clause intent
 * extraction, emotional markers, and time orientation — to estimate communication style,
 * apparent intent, and likely mindset patterns without sending any data off-device.
 */
object OnDevicePsychologyAnalyzer {

    private val positiveIntentPatterns = listOf(
        "चाहता", "चाहती", "चाहते", "करना है", "करेंगे", "करूंगा", "करूंगी",
        "शुरू करना", "आगे बढ़", "सहमत", "तैयार", "कोशिश", "योजना", "प्लान",
        "ज़रूर", "पक्का", "मिलकर", "उम्मीद", "सीखना", "पाना", "बनाना", "लेना है",
        "chahta", "chahti", "chahte", "karna hai", "karenge", "karunga", "karungi",
        "shuru karna", "aage badh", "ready", "agree", "plan", "planning", "goal",
        "want to", "would like", "looking forward", "commit", "try to", "excited to",
        "let's", "milkar", "pakka", "zaroor", "interested", "need to", "will do"
    )

    private val avoidIntentPatterns = listOf(
        "नहीं करना", "नहीं चाहता", "नहीं चाहती", "नहीं चाहते", "नहीं हो पाएगा",
        "नहीं कर सक", "नहीं आ सक", "नहीं दूंगा", "नहीं दूंगी", "मना", "मुश्किल है",
        "डर लग", "डर है", "चिंता है", "परेशान", "समय नहीं", "टाइम नहीं", "पैसे नहीं",
        "बजट नहीं", "बाद में देख", "सोचकर बता", "अविश्वास", "धोखा", "रुकना", "छोड़",
        "nahi karna", "nahi chahta", "nahi chahti", "nahi ho payega", "nahi kar sak",
        "mana", "mushkil hai", "dar lag", "darr", "chinta", "time nahi", "paisa nahi",
        "budget nahi", "baad mein", "soch kar", "sochunga", "dekh lenge", "ruk jao",
        "avoid", "refuse", "can't", "cannot", "won't", "don't want", "do not want",
        "hesitant", "worried", "afraid", "risky", "not ready", "not sure", "no budget",
        "later", "cancel", "quit", "stop", "skip", "doubt", "delay"
    )

    private val hesitationWords = setOf(
        "शायद", "लगता", "शंक", "सकता", "सकती", "देखते", "देखेंगे", "पता नहीं", "सोच",
        "shayad", "lagta", "dekh", "dekhenge", "pata nahi", "soch", "maybe", "perhaps",
        "might", "possibly", "unsure", "probably", "somewhat", "kind of", "sort of", "hmm"
    )

    private val certaintyWords = setOf(
        "पक्का", "बिल्कुल", "ज़रूर", "निश्चित", "हमेशा", "कभी नहीं", "साफ़", "तय", "फ़ाइनल",
        "pakka", "bilkul", "zaroor", "hamesha", "kabhi nahi", "final", "confirm", "definitely",
        "certainly", "absolutely", "always", "never", "sure", "guaranteed", "must", "clearly", "100%"
    )

    private val politenessWords = setOf(
        "जी", "कृपया", "धन्यवाद", "शुक्रिया", "माफ़", "आप", "आदर", "सर", "मैम", "मेहरबानी",
        "ji", "kripya", "please", "sorry", "thank", "thanks", "aap", "sir", "maam", "respect",
        "appreciate", "kindly", "excuse", "maaf"
    )

    private val excitementWords = setOf(
        "बढ़िया", "ज़बरदस्त", "कमाल", "शानदार", "खुश", "उत्साह", "मज़ा", "अच्छा लगा", "जीत",
        "बिल्कुल तैयार", "सुपर", "धमाका",
        "badhiya", "zabardast", "kamaal", "shandaar", "khush", "maza", "super", "awesome",
        "excited", "great", "amazing", "love", "fantastic", "happy", "thrilled", "opportunity"
    )

    private val anxietyWords = setOf(
        "डर", "चिंता", "तनाव", "टेंशन", "परेशान", "दिक्कत", "मुश्किल", "घाटा", "नुकसान", "जोखिम",
        "घबरा", "दबाव", "अकेला", "फँस", "बोझ", "रिस्क",
        "dar", "darr", "chinta", "tension", "pareshan", "dikkat", "mushkil", "ghata", "nuksan",
        "risk", "stress", "stressed", "worried", "worry", "anxious", "nervous", "fear", "scared",
        "pressure", "problem", "issue", "loss", "unsafe", "confused", "overwhelmed"
    )

    private val frustrationWords = setOf(
        "गुस्सा", "नाराज़", "थक गया", "तंग", "गलत", "बेकार", "झूठ", "धोखा", "बर्दाश्त", "बकवास",
        "परेशानी", "शिकायत", "कमी", "कभी नहीं सुन",
        "gussa", "naraz", "thak", "tang", "galat", "bekar", "jhoot", "dhoka", "bakwas",
        "angry", "frustrated", "annoyed", "tired of", "fed up", "unfair", "blame", "hate",
        "wrong", "useless", "lie", "lying", "cheat", "stupid", "worst", "argue", "fight"
    )

    private val positiveToneWords = setOf(
        "अच्छा", "बेहतर", "सहमत", "विश्वास", "भरोसा", "मदद", "साथ", "सफल", "फायदा", "मौका", "उम्मीद",
        "accha", "acha", "behtar", "bharosa", "vishwas", "madad", "saath", "safal", "fayda", "mauka",
        "good", "better", "trust", "help", "support", "together", "success", "profit", "hope",
        "growth", "fair", "clear", "honest", "respect", "win"
    )

    private val logicalWords = setOf(
        "आंकड़", "तर्क", "लॉजिक", "कारण", "बजट", "कीमत", "हिसाब", "प्लान", "योजना", "समय",
        "फायदा", "नुकसान", "डाटा", "तथ्य", "सबूत", "प्रोसेस", "स्टेप", "शर्त", "रिजल्ट", "नतीजा",
        "logic", "reason", "budget", "price", "cost", "hisab", "plan", "data", "fact", "proof",
        "process", "step", "terms", "result", "roi", "profit", "loss", "numbers", "percent", "deadline",
        "calculate", "compare", "contract", "strategy", "analysis", "practical"
    )

    private val emotionalWords = setOf(
        "दिल", "महसूस", "लगता", "प्यार", "डर", "गुस्सा", "दुख", "खुशी", "दर्द", "रिश्ता",
        "अपना", "अकेला", "शांति", "इज़्ज़त", "भावना", "सपना", "भरोसा",
        "dil", "feel", "pyaar", "pyar", "dard", "rishta", "apna", "akela", "shanti", "izzat",
        "bhavna", "sapna", "heart", "emotion", "love", "hurt", "pain", "relationship", "alone",
        "peace", "proud", "sad", "miss", "care", "trust", "hurtful", "family", "dream"
    )

    private val selfPronouns = setOf(
        "मैं", "मुझे", "मेरा", "मेरी", "मेरे", "खुद", "स्वयं",
        "main", "mein", "mujhe", "mera", "meri", "mere", "khud",
        "i", "me", "my", "mine", "myself", "i'm", "i'll", "i've"
    )

    private val wePronouns = setOf(
        "हम", "हमें", "हमारा", "हमारी", "हमारे", "साथ", "मिलकर",
        "hum", "hume", "humein", "hamara", "hamari", "saath", "milkar",
        "we", "us", "our", "ours", "ourselves", "together", "let's"
    )

    private val otherPronouns = setOf(
        "आप", "तुम", "तुम्हें", "तुम्हारा", "आपका", "आपकी", "तेरा", "वो", "वह", "उन्हें",
        "aap", "tum", "tumhe", "tumhara", "aapka", "aapki", "tera", "woh", "unhe",
        "you", "your", "yours", "yourself", "they", "them", "their"
    )

    private val futureMarkers = setOf(
        "आगे", "भविष्य", "कल", "अगले", "करूंगा", "करूंगी", "करेंगे", "बनाऊंगा", "बनाएंगे",
        "प्लान", "लक्ष्य", "टारगेट", "महीने", "साल",
        "aage", "future", "kal", "agle", "karunga", "karenge", "plan", "target", "goal",
        "will", "going to", "tomorrow", "next", "soon", "build", "grow", "want to", "aim"
    )

    private val pastMarkers = setOf(
        "पहले", "पिछले", "था", "थी", "थे", "हुआ", "गया था", "किया था", "याद", "धोखा मिला",
        "pehle", "pichle", "tha", "thi", "the", "hua tha", "yaad", "past", "before", "earlier",
        "previously", "used to", "last year", "last time", "already", "remember", "was", "were"
    )

    private val sarcasmOrDeflectionPhrases = listOf(
        "ठीक है जो मर्ज़ी", "हाँ हाँ पता है", "कोई बात नहीं रहने दो", "देखा जाएगा", "बाद में बात",
        "मुझे याद नहीं", "पता नहीं यार", "छोड़ो भी", "तुम्हारी मर्ज़ी", "जो सही लगे",
        "thik hai jo marzi", "haan haan pata", "dekha jayega", "baad mein baat", "rehne do",
        "tumhari marzi", "whatever", "fine do whatever", "as you wish", "never mind", "forget it"
    )

    private val negationRegex = Regex(
        "(^|\\s|[.,!?;:()\"'“”‘’।\\-/])(नहीं|मत|ना|nahi|nahin|mat|not|never|don't|do not|can't|cannot|won't|wouldn't|shouldn't)(\\s|$|[.,!?;:()\"'“”‘’।\\-/])",
        RegexOption.IGNORE_CASE
    )

    fun analyze(
        rawTranscript: String,
        language: String = "hi-IN",
        wordsPerMinute: Int? = null,
        parseSpeakers: Boolean = true
    ): PsychologyReport {
        val text = rawTranscript.trim()
        val lower = text.lowercase()
        val tokens = tokenize(lower)
        val wordCount = tokens.size

        if (wordCount == 0) {
            return emptyReport(language)
        }

        val hesitationHits = countPhraseMatches(lower, tokens, hesitationWords)
        val certaintyHits = countPhraseMatches(lower, tokens, certaintyWords)
        val politenessHits = countPhraseMatches(lower, tokens, politenessWords)
        val excitementHits = countPhraseMatches(lower, tokens, excitementWords)
        val anxietyHits = countPhraseMatches(lower, tokens, anxietyWords)
        val frustrationHits = countPhraseMatches(lower, tokens, frustrationWords)
        val positiveHits = countPhraseMatches(lower, tokens, positiveToneWords)
        val logicalHits = countPhraseMatches(lower, tokens, logicalWords)
        val emotionalHits = countPhraseMatches(lower, tokens, emotionalWords)

        val selfCount = countTokenHits(tokens, selfPronouns)
        val weCount = countTokenHits(tokens, wePronouns)
        val otherCount = countTokenHits(tokens, otherPronouns)

        val futureHits = countPhraseMatches(lower, tokens, futureMarkers)
        val pastHits = countPhraseMatches(lower, tokens, pastMarkers)

        // Clause-level intent extraction (splits on punctuation + contrastive conjunctions)
        val clauses = splitClauses(text)
        val wants = mutableListOf<String>()
        val avoids = mutableListOf<String>()

        for (clause in clauses) {
            val cLower = clause.lowercase()
            val hasAvoid = avoidIntentPatterns.any { cLower.contains(it) }
            val hasPositive = positiveIntentPatterns.any { cLower.contains(it) }
            val isNegatedPositive = hasPositive && isClauseNegated(cLower)

            when {
                hasAvoid || isNegatedPositive -> {
                    val clean = clause.trim()
                    if (clean.length >= 6 && avoids.none { it == clean }) {
                        avoids.add(clean)
                    }
                }
                hasPositive -> {
                    val clean = clause.trim()
                    if (clean.length >= 6 && wants.none { it == clean }) {
                        wants.add(clean)
                    }
                }
            }
        }

        // Normalize scores (0..100) relative to transcript length so short & long inputs scale cleanly
        val scaleBase = max(4.0, wordCount / 5.5)
        fun scoreFrom(hits: Int, base: Int = 22, weight: Double = 24.0): Int {
            val raw = base + (hits / scaleBase) * weight
            return raw.roundToInt().coerceIn(5, 97)
        }

        val confidenceScore = (48 + (certaintyHits - hesitationHits) * 12 + positiveHits * 4 - anxietyHits * 5)
            .coerceIn(12, 95)
        val anxietyScore = scoreFrom(anxietyHits, base = 14, weight = 30.0)
        val excitementScore = scoreFrom(excitementHits, base = 15, weight = 30.0)
        val frustrationScore = scoreFrom(frustrationHits, base = 10, weight = 32.0)
        val positivityScore = (42 + (positiveHits + excitementHits) * 9 - (frustrationHits * 11 + anxietyHits * 5))
            .coerceIn(10, 96)
        val hesitationScore = scoreFrom(hesitationHits, base = 16, weight = 30.0)

        val directnessScore = (52 + certaintyHits * 10 + frustrationHits * 6 - hesitationHits * 11 - politenessHits * 3)
            .coerceIn(15, 96)
        val politenessScore = (38 + politenessHits * 13 + weCount * 4 - frustrationHits * 10)
            .coerceIn(12, 98)

        // Thinking profile
        val logicalVsEmotional = when {
            logicalHits > emotionalHits + 1 -> "तार्किक व व्यावहारिक (Logical & Practical)"
            emotionalHits > logicalHits + 1 -> "भावनात्मक व संवेदनशील (Emotion-Driven)"
            logicalHits == 0 && emotionalHits == 0 -> "तथ्यपरक व सामान्य (Neutral Everyday)"
            else -> "संतुलित — तर्क और भावना दोनों (Balanced)"
        }

        val focusOrientation = when {
            futureHits > pastHits + 1 -> "भविष्य-केंद्रित (Future & Goal Focused)"
            pastHits > futureHits + 1 -> "अतीत-अनुभव से प्रभावित (Past-Reference Focused)"
            else -> "वर्तमान-केंद्रित (Present Focused)"
        }

        val selfVsOtherFocus = when {
            selfCount >= weCount + 2 && selfCount >= otherCount + 2 -> "आत्म-केंद्रित — 'मैं/मुझे' पर जोर (Self-Focused)"
            weCount >= selfCount && weCount >= 2 -> "सहयोगी — 'हम/साथ' वाली सोच (Collaborative)"
            otherCount > selfCount + 1 -> "सामने वाले पर केंद्रित — 'आप/तुम' (Other-Focused)"
            else -> "संतुलित दृष्टिकोण (Balanced Focus)"
        }

        val riskAppetite = when {
            anxietyHits >= 2 || hesitationHits >= 2 || avoids.size > wants.size ->
                "सतर्क और जोखिम से बचने वाला (Risk-Averse)"
            excitementHits >= 2 && certaintyHits >= 1 && anxietyHits == 0 ->
                "आत्मविश्वासी व पहल करने वाला (Proactive / Risk-Taking)"
            else -> "सोच-समझकर निर्णय लेने वाला (Measured / Balanced)"
        }

        val primaryTone = determinePrimaryTone(
            frustrationHits = frustrationHits,
            anxietyHits = anxietyHits,
            excitementHits = excitementHits,
            politenessHits = politenessHits,
            hesitationHits = hesitationHits,
            certaintyHits = certaintyHits,
            directnessScore = directnessScore
        )

        val (archetype, mentalitySummary) = determineMentality(
            logicalHits = logicalHits,
            emotionalHits = emotionalHits,
            anxietyHits = anxietyHits,
            frustrationHits = frustrationHits,
            excitementHits = excitementHits,
            certaintyHits = certaintyHits,
            hesitationHits = hesitationHits,
            weCount = weCount,
            wantsCount = wants.size,
            avoidsCount = avoids.size
        )

        val currentMindset = buildCurrentMindset(
            anxietyScore = anxietyScore,
            confidenceScore = confidenceScore,
            frustrationScore = frustrationScore,
            excitementScore = excitementScore,
            wantsCount = wants.size,
            avoidsCount = avoids.size,
            focusOrientation = focusOrientation
        )

        val speakingStyleNote = buildSpeakingStyleNote(
            directnessScore = directnessScore,
            politenessScore = politenessScore,
            confidenceScore = confidenceScore,
            hesitationHits = hesitationHits,
            wpm = wordsPerMinute
        )

        val finalWants = if (wants.isNotEmpty()) {
            wants.take(5)
        } else if (positiveHits > 0 || excitementHits > 0) {
            listOf("बातचीत में सकारात्मक रुचि दिखा रहे हैं, लेकिन स्पष्ट अगला कदम अभी नहीं बताया।")
        } else {
            listOf("अभी तक कोई स्पष्ट लक्ष्य या सकारात्मक इच्छा सीधे शब्दों में नहीं दिखी।")
        }

        val finalAvoids = if (avoids.isNotEmpty()) {
            avoids.take(5)
        } else if (hesitationHits >= 2 || anxietyHits >= 2) {
            listOf("अनिश्चितता या दबाव से बचना चाहते हैं — अभी पक्का वादा करने से झिझक रहे हैं।")
        } else {
            listOf("बातचीत में कोई बड़ा सीधा इनकार या विरोध सामने नहीं आया।")
        }

        val unspokenCues = buildUnspokenCues(
            wantsCount = wants.size,
            avoidsCount = avoids.size,
            hesitationHits = hesitationHits,
            certaintyHits = certaintyHits,
            anxietyHits = anxietyHits,
            frustrationHits = frustrationHits,
            selfCount = selfCount,
            weCount = weCount,
            otherCount = otherCount,
            pastHits = pastHits
        )

        val suggestedResponses = buildSuggestedResponses(
            anxietyScore = anxietyScore,
            frustrationScore = frustrationScore,
            logicalHits = logicalHits,
            emotionalHits = emotionalHits,
            hesitationHits = hesitationHits,
            confidenceScore = confidenceScore,
            avoidsCount = avoids.size
        )

        val followUpQuestions = buildFollowUpQuestions(
            avoidsCount = avoids.size,
            anxietyHits = anxietyHits,
            hesitationHits = hesitationHits,
            logicalHits = logicalHits
        )

        val confidenceNote = when {
            wordCount < 15 -> "कम — बहुत छोटा वाक्य है, और बातचीत सुनें तो नतीजा बेहतर होगा"
            wordCount < 45 -> "मध्यम — शुरुआती भाषाई संकेतों पर आधारित अनुमान"
            else -> "अच्छा — पर्याप्त बातचीत के भाषाई पैटर्न पर आधारित अनुमान"
        }

        val thinkingSummary = buildString {
            append("यह व्यक्ति मुख्यतः ")
            append(logicalVsEmotional.substringBefore(" ("))
            append(" तरीके से सोच रहा है। शब्दों का झुकाव ")
            append(focusOrientation.substringBefore(" ("))
            append(" और निर्णय शैली ")
            append(riskAppetite.substringBefore(" ("))
            append(" प्रतीत होती है।")
        }

        val sarcasmHits = sarcasmOrDeflectionPhrases.count { lower.contains(it) }
        val enhancedUnspoken = unspokenCues.toMutableList()
        if (sarcasmHits > 0) {
            enhancedUnspoken.add(
                0,
                "संभावित टालमटोल या व्यंग्य संकेत: 'रहने दो / जो मर्ज़ी / देखा जाएगा' जैसे शब्द अक्सर दबी हुई नाराज़गी या सहमति की कमी दिखाते हैं।"
            )
        }

        val commitmentScore = (52 + wants.size * 11 + certaintyHits * 9 - avoids.size * 12 - hesitationHits * 8 - sarcasmHits * 10)
            .coerceIn(10, 96)

        val doActions = buildList {
            if (frustrationHits >= 1) add("पहले उनकी बात पूरी सुनें और उनकी भावना को स्वीकार करें")
            if (anxietyHits >= 1 || avoids.isNotEmpty()) add("छोटे, सुरक्षित और साफ़ शर्तों वाले कदम प्रस्तावित करें")
            if (logicalHits >= emotionalHits) add("ठोस आंकड़े, समयसीमा और फ़ायदे-नुकसान साफ़ लिखकर दें")
            else add("सम्मान, गर्मजोशी और भरोसेमंद लहजे में संवाद करें")
            if (sarcasmHits > 0) add("शांत आवाज़ में सीधे पूछें कि किस बात से असुविधा हो रही है")
            if (commitmentScore >= 65) add("अगला ठोस कदम और तारीख़ अभी तय करें")
            if (isEmpty()) add("खुले सवाल पूछें और बात का सारांश दोहराकर पुष्टि करें")
        }.take(4)

        val dontActions = buildList {
            if (anxietyHits >= 1 || hesitationHits >= 1) add("तुरंत फ़ैसला लेने का दबाव या जल्दबाज़ी बिल्कुल न करें")
            if (frustrationHits >= 1) add("बीच में टोकना, बहस करना या दोषारोपण न करें")
            if (sarcasmHits > 0) add("व्यंग्य को अनदेखा करके या चिढ़कर जवाब न दें")
            if (logicalHits > emotionalHits) add("केवल भावनात्मक वादे या बिना हिसाब की बात न कहें")
            else add("रूखा, सख़्त या केवल आदेश वाला लहजा न अपनाएँ")
            if (avoids.isNotEmpty()) add("उनकी साफ़ सीमा या इनकार को नज़रअंदाज़ न करें")
        }.distinct().take(4)

        return PsychologyReport(
            transcript = text,
            language = language,
            engine = AnalysisEngine.ON_DEVICE,
            wordCount = wordCount,
            confidenceNote = confidenceNote,
            mentalityArchetype = archetype,
            mentalitySummary = mentalitySummary,
            currentMindset = currentMindset,
            wantsToDo = finalWants,
            doesNotWantToDo = finalAvoids,
            emotionalSignals = listOf(
                SignalScore("विश्वास", "Confidence", confidenceScore),
                SignalScore("सकारात्मकता", "Positivity", positivityScore),
                SignalScore("उत्साह", "Excitement", excitementScore),
                SignalScore("हिचकिचाहट", "Hesitation", hesitationScore),
                SignalScore("चिंता / तनाव", "Anxiety", anxietyScore),
                SignalScore("नाराज़गी", "Frustration", frustrationScore)
            ),
            communication = CommunicationMetrics(
                primaryTone = primaryTone,
                directness = directnessScore,
                politeness = politenessScore,
                certainty = confidenceScore,
                speakingStyleNote = speakingStyleNote,
                wordsPerMinute = wordsPerMinute
            ),
            thinking = ThinkingProfile(
                logicalVsEmotional = logicalVsEmotional,
                focusOrientation = focusOrientation,
                selfVsOtherFocus = selfVsOtherFocus,
                riskAppetite = riskAppetite,
                summary = thinkingSummary
            ),
            unspokenCues = enhancedUnspoken.take(4),
            suggestedResponses = suggestedResponses,
            followUpQuestions = followUpQuestions,
            speakers = if (parseSpeakers) extractSpeakerInsights(text, language) else emptyList(),
            doActions = doActions,
            dontActions = dontActions,
            commitmentScore = commitmentScore
        )
    }

    private val speakerLineRegex = Regex(
        "^\\s*([\\p{L}\\p{M}0-9_ ]{1,24})\\s*[:：]\\s*(.+)$"
    )

    private fun extractSpeakerInsights(text: String, language: String): List<SpeakerInsight> {
        val grouped = linkedMapOf<String, MutableList<String>>()
        for (line in text.lines()) {
            val match = speakerLineRegex.matchEntire(line) ?: continue
            val label = match.groupValues[1].trim()
            val content = match.groupValues[2].trim()
            if (label.isNotEmpty() && content.isNotEmpty()) {
                grouped.getOrPut(label) { mutableListOf() }.add(content)
            }
        }
        if (grouped.size < 2) return emptyList()

        val totalWords = grouped.values.sumOf { lines ->
            tokenize(lines.joinToString(" ").lowercase()).size
        }.coerceAtLeast(1)

        return grouped.entries.map { (label, lines) ->
            val combined = lines.joinToString(" ")
            val sub = analyze(combined, language = language, wordsPerMinute = null, parseSpeakers = false)
            val sharePct = ((sub.wordCount.toDouble() / totalWords) * 100.0).roundToInt().coerceIn(5, 95)
            val roleGuess = when {
                sub.communication.directness >= 68 && sub.wantsToDo.size >= sub.doesNotWantToDo.size -> "पहल करने वाला / निर्णायक"
                sub.doesNotWantToDo.size > sub.wantsToDo.size -> "सतर्क / सीमा रखने वाला"
                sub.communication.politeness >= 65 -> "संतुलित व विनम्र संवादक"
                else -> "सहभागी वक्ता"
            }
            SpeakerInsight(
                speakerLabel = label,
                roleGuess = roleGuess,
                speakingSharePct = sharePct,
                primaryTone = sub.communication.primaryTone,
                mentalitySummary = "${sub.mentalityArchetype}: ${sub.mentalitySummary}",
                wantsToDo = sub.wantsToDo.take(3),
                doesNotWantToDo = sub.doesNotWantToDo.take(3)
            )
        }
    }

    private fun tokenize(lower: String): List<String> =
        lower
            .replace(Regex("[.,!?;:()\\[\\]\"'“”‘’।\\-/]+"), " ")
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }

    private fun splitClauses(text: String): List<String> {
        val primary = text.split(Regex("[.!?।\\n;]+"))
        val result = mutableListOf<String>()
        val splitConjunction = Regex("\\s+(लेकिन|मगर|परंतु|पर|क्योंकि|lekin|magar|par|but|however|although)\\s+", RegexOption.IGNORE_CASE)
        for (sentence in primary) {
            val parts = sentence.split(splitConjunction)
            for (part in parts) {
                val cleaned = part.trim()
                if (cleaned.isNotEmpty()) {
                    result.add(cleaned)
                }
            }
        }
        return result
    }

    private fun isClauseNegated(cLower: String): Boolean {
        return negationRegex.containsMatchIn(cLower)
    }

    private fun countTokenHits(tokens: List<String>, lexicon: Set<String>): Int {
        return tokens.count { it in lexicon }
    }

    private fun countPhraseMatches(lower: String, tokens: List<String>, lexicon: Set<String>): Int {
        var total = 0
        for (entry in lexicon) {
            if (entry.contains(" ")) {
                if (lower.contains(entry)) total++
            } else {
                // Match whole token or Devanagari/English stem prefix for inflections
                total += tokens.count { token ->
                    token == entry || (entry.length >= 4 && token.startsWith(entry))
                }
            }
        }
        return total
    }

    private fun determinePrimaryTone(
        frustrationHits: Int,
        anxietyHits: Int,
        excitementHits: Int,
        politenessHits: Int,
        hesitationHits: Int,
        certaintyHits: Int,
        directnessScore: Int
    ): String = when {
        frustrationHits >= 2 -> "तल्ख / नाराज़ (Frustrated & Sharp)"
        anxietyHits >= 2 && hesitationHits >= 1 -> "चिंतित व संकोची (Anxious & Hesitant)"
        excitementHits >= 2 && certaintyHits >= 1 -> "उत्साही व आश्वस्त (Enthusiastic & Confident)"
        politenessHits >= 2 && hesitationHits >= 1 -> "विनम्र लेकिन कूटनीतिक (Polite & Diplomatic)"
        certaintyHits >= 2 && directnessScore >= 65 -> "सीधा और स्पष्टवादी (Direct & Assertive)"
        hesitationHits >= 2 -> "अनिश्चित / टालने वाला (Tentative & Hedging)"
        politenessHits >= 2 -> "सौम्य व सम्मानजनक (Polite & Respectful)"
        else -> "सामान्य व संवादात्मक (Neutral Conversational)"
    }

    private fun determineMentality(
        logicalHits: Int,
        emotionalHits: Int,
        anxietyHits: Int,
        frustrationHits: Int,
        excitementHits: Int,
        certaintyHits: Int,
        hesitationHits: Int,
        weCount: Int,
        wantsCount: Int,
        avoidsCount: Int
    ): Pair<String, String> = when {
        frustrationHits >= 2 ->
            "दबावग्रस्त व रक्षात्मक मानसिकता" to
                "बातों से लगता है कि सामने वाला किसी अनुभव या स्थिति से असंतुष्ट या थका हुआ है और अपनी सीमा स्पष्ट करना चाहता है।"
        anxietyHits >= 2 && avoidsCount >= wantsCount ->
            "सतर्क व सुरक्षा-केंद्रित मानसिकता" to
                "यह व्यक्ति संभावित नुकसान या रिस्क को लेकर जागरूक है। जल्दबाज़ी में निर्णय लेने के बजाय पहले भरोसा और गारंटी चाहता है।"
        logicalHits >= 2 && hesitationHits >= 1 ->
            "विश्लेषणात्मक व तौलकर बोलने वाली मानसिकता" to
                "यह व्यक्ति भावनाओं से ज़्यादा तर्क, आंकड़ों और परिणामों पर ध्यान देता है। हर बात के दोनों पहलू जाँचकर आगे बढ़ता है।"
        excitementHits >= 2 && certaintyHits >= 1 ->
            "महत्वाकांक्षी व अवसर-केंद्रित मानसिकता" to
                "बातों में ऊर्जा और स्पष्ट इच्छा दिख रही है। यह व्यक्ति नए मौके पकड़ने और आगे बढ़ने को तैयार लगता है।"
        emotionalHits >= 2 ->
            "संवेदनशील व भावना-प्रधान मानसिकता" to
                "बातचीत में व्यक्तिगत भावनाएँ, रिश्ते और सम्मान मुख्य भूमिका निभा रहे हैं। तर्क के साथ अपनापन भी ज़रूरी है।"
        weCount >= 2 && avoidsCount == 0 ->
            "सहयोगी व टीम-केंद्रित मानसिकता" to
                "यह व्यक्ति 'मैं' के बजाय 'हम' की भाषा इस्तेमाल करता है, जो साझेदारी और मिलजुलकर चलने की इच्छा दिखाता है।"
        hesitationHits >= 2 ->
            "द्विधा में या टालमटोल वाली मानसिकता" to
                "बातों में स्पष्ट 'हाँ' या 'ना' से बचने के संकेत हैं। संभवतः अभी मन पूरी तरह बना नहीं है या किसी झिझक को छुपा रहे हैं।"
        else ->
            "संतुलित व व्यावहारिक मानसिकता" to
                "अभी की बातचीत संतुलित और सामान्य है। किसी बड़े भावनात्मक या आक्रामक पैटर्न के बिना सीधा संवाद हो रहा है।"
    }

    private fun buildCurrentMindset(
        anxietyScore: Int,
        confidenceScore: Int,
        frustrationScore: Int,
        excitementScore: Int,
        wantsCount: Int,
        avoidsCount: Int,
        focusOrientation: String
    ): String {
        val parts = mutableListOf<String>()
        if (wantsCount > 0 && avoidsCount > 0) {
            parts.add("मन में रुचि और हिचकिचाहट दोनों साथ चल रही हैं (आगे बढ़ना चाहता है लेकिन कुछ शर्तें/डर रोक रहे हैं)।")
        } else if (frustrationScore >= 55) {
            parts.add("असंतोष या तनाव हावी है; पहले बात ध्यान से सुना जाना चाहता है।")
        } else if (anxietyScore >= 55) {
            parts.add("अनिश्चितता और सावधानी ज़्यादा है; रिस्क कम होने पर ही भरोसा बनेगा।")
        } else if (excitementScore >= 55 && confidenceScore >= 55) {
            parts.add("मन सकारात्मक और निर्णायक स्थिति में दिख रहा है।")
        } else if (confidenceScore >= 60) {
            parts.add("अपनी बात पर आत्मविश्वास और स्पष्टता है।")
        } else {
            parts.add("अभी जानकारी जुटाने या माहौल तौलने के मूड में लग रहा है।")
        }
        parts.add("ध्यान मुख्यतः ${focusOrientation.substringBefore(" (")} दिशा में है।")
        return parts.joinToString(" ")
    }

    private fun buildSpeakingStyleNote(
        directnessScore: Int,
        politenessScore: Int,
        confidenceScore: Int,
        hesitationHits: Int,
        wpm: Int?
    ): String {
        val style = buildList {
            if (directnessScore >= 68) add("बात सीधे और कम घुमाव के साथ रखी जा रही है")
            else if (directnessScore <= 40) add("बात अप्रत्यक्ष व गोलमोल तरीके से रखी जा रही है")
            else add("सीधेपन और नरमी के बीच संतुलन है")

            if (politenessScore >= 65) add("भाषा में शालीनता और सम्मान का भाव है")
            if (hesitationHits >= 2) add("'शायद / देखते हैं' जैसे अनिश्चित शब्द बार-बार आ रहे हैं")
            if (confidenceScore >= 70) add("दावों और शब्दों में दृढ़ता साफ़ दिखती है")
            if (wpm != null && wpm > 0) {
                val paceLabel = when {
                    wpm >= 165 -> "तेज़ गति ($wpm शब्द/मिनट — उत्साह या दबाव का संकेत)"
                    wpm <= 95 -> "धीमी गति ($wpm शब्द/मिनट — सोच-समझकर या झिझककर बोलना)"
                    else -> "सामान्य गति ($wpm शब्द/मिनट)"
                }
                add("बोलने की रफ़्तार: $paceLabel")
            }
        }
        return style.joinToString("। ") + "।"
    }

    private fun buildUnspokenCues(
        wantsCount: Int,
        avoidsCount: Int,
        hesitationHits: Int,
        certaintyHits: Int,
        anxietyHits: Int,
        frustrationHits: Int,
        selfCount: Int,
        weCount: Int,
        otherCount: Int,
        pastHits: Int
    ): List<String> {
        val cues = mutableListOf<String>()
        if (wantsCount > 0 && avoidsCount > 0) {
            cues.add("विरोधाभास (Mixed Signal): 'हाँ' की इच्छा और 'लेकिन' वाली रुकावट एक साथ है — असली वजह अक्सर उसी 'लेकिन' के बाद छुपी होती है।")
        }
        if (hesitationHits >= 2 && avoidsCount == 0) {
            cues.add("नरम इनकार की संभावना: सीधा 'ना' कहने के बजाय अनिश्चित शब्दों से समय मांगा जा रहा हो सकता है।")
        }
        if (pastHits >= 2 && anxietyHits >= 1) {
            cues.add("पुराने अनुभव का असर: पिछली किसी घटना या नुकसान की वजह से अभी सावधानी बरती जा रही है।")
        }
        if (selfCount >= weCount + 3) {
            cues.add("स्वयं के हित की प्राथमिकता: 'मैं/मुझे' का ज़्यादा इस्तेमाल बताता है कि निर्णय में व्यक्तिगत सुविधा या सुरक्षा महत्वपूर्ण है।")
        }
        if (weCount >= 2 && frustrationHits == 0) {
            cues.add("भरोसा बनाने का संकेत: 'हम/मिलकर' शब्दों से रिश्ते या साझेदारी को महत्व देने का इशारा मिलता है।")
        }
        if (otherCount >= selfCount + 3 && frustrationHits >= 1) {
            cues.add("ज़िम्मेदारी सामने वाले पर: बार-बार 'आप/तुम' कहकर नाराज़गी व्यक्त करना अपेक्षा पूरी न होने का संकेत है।")
        }
        if (certaintyHits >= 2 && anxietyHits == 0) {
            cues.add("निर्णय की तैयारी: निश्चित शब्दों का उपयोग बताता है कि व्यक्ति अपनी प्राथमिकता तय कर चुका है।")
        }
        if (cues.isEmpty()) {
            cues.add("अभी कोई बड़ा छुपा पैटर्न नहीं दिखा; थोड़ी लंबी बातचीत में भावनात्मक और इरादे के संकेत अधिक स्पष्ट होते हैं।")
        }
        return cues.take(4)
    }

    private fun buildSuggestedResponses(
        anxietyScore: Int,
        frustrationScore: Int,
        logicalHits: Int,
        emotionalHits: Int,
        hesitationHits: Int,
        confidenceScore: Int,
        avoidsCount: Int
    ): List<String> {
        val tips = mutableListOf<String>()
        if (frustrationScore >= 50) {
            tips.add("पहले बीच में टोके बिना पूरी बात सुनें और उनकी भावना को स्वीकार करें — इससे रक्षात्मकता कम होगी।")
        }
        if (anxietyScore >= 50 || avoidsCount > 0) {
            tips.add("दबाव डालने से बचें; छोटे व सुरक्षित कदम और साफ़ गारंटी देकर भरोसा बढ़ाएं।")
        }
        if (logicalHits > emotionalHits) {
            tips.add("लंबी भावनात्मक बात के बजाय साफ़ तथ्य, समयसीमा और फ़ायदे-नुकसान का सीधा हिसाब पेश करें।")
        } else if (emotionalHits > logicalHits) {
            tips.add("तथ्यों से पहले सहानुभूति और सम्मान दिखाएं; सामने वाले के लिए रिश्ते और समझ का भाव ज़रूरी है।")
        }
        if (hesitationHits >= 2) {
            tips.add("सीधे 'हाँ/ना' पूछने के बजाय दो साफ़ विकल्प दें ताकि वे बिना झिझक के अपनी असली राय बता सकें।")
        }
        if (confidenceScore >= 70 && tips.size < 3) {
            tips.add("वे स्पष्ट और तेज़ निर्णय पसंद करते हैं, इसलिए अपनी बात संक्षेप में और सीधे पॉइंट पर रखें।")
        }
        if (tips.isEmpty()) {
            tips.add("खुले सवाल पूछें और उनके शब्दों को संक्षेप में दोहराकर पुष्टि करें कि आपने उनकी बात सही समझी।")
        }
        return tips.take(3)
    }

    private fun buildFollowUpQuestions(
        avoidsCount: Int,
        anxietyHits: Int,
        hesitationHits: Int,
        logicalHits: Int
    ): List<String> {
        val qs = mutableListOf<String>()
        if (avoidsCount > 0 || anxietyHits > 0) {
            qs.add("“आपको इसमें सबसे ज़्यादा किस चीज़ को लेकर चिंता या रिस्क लग रहा है?”")
        }
        if (hesitationHits >= 1) {
            qs.add("“आपके हिसाब से आगे बढ़ने के लिए कौन सी एक चीज़ पहले साफ़ होनी चाहिए?”")
        }
        if (logicalHits >= 1) {
            qs.add("“अगर हम इसे छोटे ट्रायल या साफ़ टाइमलाइन के साथ देखें, तो क्या बेहतर रहेगा?”")
        }
        qs.add("“इस बारे में आप असल में सबसे ज़्यादा क्या हासिल करना चाहते हैं?”")
        return qs.distinct().take(3)
    }

    private fun emptyReport(language: String): PsychologyReport = PsychologyReport(
        transcript = "",
        language = language,
        engine = AnalysisEngine.ON_DEVICE,
        wordCount = 0,
        confidenceNote = "कोई शब्द उपलब्ध नहीं",
        mentalityArchetype = "विश्लेषण के लिए प्रतीक्षा",
        mentalitySummary = "कृपया बातचीत रिकॉर्ड करें या टेक्स्ट लिखें ताकि विश्लेषण तैयार किया जा सके।",
        currentMindset = "अज्ञात",
        wantsToDo = emptyList(),
        doesNotWantToDo = emptyList(),
        emotionalSignals = emptyList(),
        communication = CommunicationMetrics(
            primaryTone = "—",
            directness = 0,
            politeness = 0,
            certainty = 0,
            speakingStyleNote = "पर्याप्त डेटा नहीं है।"
        ),
        thinking = ThinkingProfile(
            logicalVsEmotional = "—",
            focusOrientation = "—",
            selfVsOtherFocus = "—",
            riskAppetite = "—",
            summary = "पर्याप्त डेटा नहीं है।"
        ),
        unspokenCues = emptyList(),
        suggestedResponses = emptyList(),
        followUpQuestions = emptyList()
    )
}
