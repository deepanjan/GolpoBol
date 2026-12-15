package com.bookreader.app.domain.emotion

import com.bookreader.app.domain.model.EmotionHint
import com.bookreader.app.domain.model.EmotionProfile
import com.bookreader.app.domain.model.EmotionType
import com.bookreader.app.domain.model.ProsodyParams
import com.bookreader.app.domain.model.Sentence
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EmotionAnalyzer @Inject constructor() {
    
    // Emotion keyword dictionaries
    private val emotionKeywords = mapOf(
        EmotionType.JOY to setOf(
            "happy", "joy", "delighted", "cheerful", "glad", "pleased", "excited", "thrilled",
            "laugh", "smile", "grin", "celebrate", "wonderful", "amazing", "fantastic", "great",
            "love", "beloved", "dear", "sweet", "bright", "sunny", "laughing", "merry"
        ),
        EmotionType.SADNESS to setOf(
            "sad", "sorrow", "grief", "melancholy", "mournful", "heartbroken", "devastated",
            "cry", "weep", "sob", "tears", "lonely", "alone", "empty", "hollow", "lost",
            "goodbye", "farewell", "death", "died", "grave", "funeral", "miss", "longing"
        ),
        EmotionType.ANGER to setOf(
            "angry", "furious", "rage", "wrath", "outraged", "livid", "seething", "irate",
            "shout", "yell", "scream", "roar", "bellow", "hate", "despise", "loathe",
            "violent", "aggressive", "hostile", "bitter", "resentful", "vindictive"
        ),
        EmotionType.FEAR to setOf(
            "afraid", "scared", "frightened", "terrified", "petrified", "horrified", "panic",
            "fear", "dread", "anxiety", "nervous", "trembling", "shaking", "shiver",
            "nightmare", "monster", "ghost", "shadow", "dark", "unknown", "danger"
        ),
        EmotionType.TENDERNESS to setOf(
            "gentle", "soft", "tender", "loving", "affectionate", "caring", "warm", "kind",
            "whisper", "murmur", "caress", "embrace", "hug", "kiss", "sweet", "dear",
            "beloved", "darling", "precious", "cherish", "adore", "nurture", "protect"
        ),
        EmotionType.TENSION to setOf(
            "tense", "tight", "stiff", "rigid", "strained", "stress", "pressure", "urgent",
            "hurry", "rush", "quick", "fast", "immediate", "sudden", "abrupt", "sharp",
            "alert", "watchful", "vigilant", "suspicious", "wary", "cautious"
        ),
        EmotionType.MYSTERY to setOf(
            "mysterious", "enigmatic", "puzzling", "strange", "unknown", "secret", "hidden",
            "concealed", "veiled", "obscure", "cryptic", "arcane", "ancient", "forgotten",
            "legend", "myth", "whisper", "shadow", "darkness", "silence", "echo"
        ),
        EmotionType.EXCITEMENT to setOf(
            "excited", "thrilled", "exhilarated", "electrified", "energized", "pumped",
            "adventure", "journey", "quest", "discover", "explore", "new", "fresh",
            "amazing", "incredible", "unbelievable", "astonishing", "remarkable"
        ),
        EmotionType.MELANCHOLY to setOf(
            "melancholy", "wistful", "nostalgic", "pensive", "reflective", "contemplative",
            "autumn", "twilight", "dusk", "fading", "waning", "memory", "past", "yesterday",
            "regret", "longing", "yearning", "bittersweet", "solemn", "quiet", "still"
        ),
    )
    
    // Dialogue tag patterns for character voice detection
    private val dialogueTags = mapOf(
        "whispered" to EmotionType.TENDERNESS,
        "murmured" to EmotionType.TENDERNESS,
        "shouted" to EmotionType.ANGER,
        "yelled" to EmotionType.ANGER,
        "screamed" to EmotionType.FEAR,
        "cried" to EmotionType.SADNESS,
        "sobbed" to EmotionType.SADNESS,
        "laughed" to EmotionType.JOY,
        "chuckled" to EmotionType.JOY,
        "gasped" to EmotionType.SURPRISE,
        "exclaimed" to EmotionType.EXCITEMENT,
        "muttered" to EmotionType.ANGER,
        "hissed" to EmotionType.ANGER,
        "breathed" to EmotionType.TENDERNESS,
        "said softly" to EmotionType.TENDERNESS,
        "said loudly" to EmotionType.ANGER,
    )
    
    suspend fun analyze(sentence: Sentence, context: List<Sentence> = emptyList()): EmotionProfile = withContext(Dispatchers.Default) {
        val text = sentence.text.lowercase()
        val emotionScores = mutableMapOf<EmotionType, Float>()
        
        // 1. Keyword-based scoring
        for ((emotion, keywords) in emotionKeywords) {
            var score = 0f
            for (keyword in keywords) {
                if (text.contains(keyword)) {
                    score += 1f
                }
            }
            if (score > 0) {
                emotionScores[emotion] = score / keywords.size
            }
        }
        
        // 2. Dialogue tag detection
        val dialogueEmotion = detectDialogueEmotion(text)
        dialogueEmotion?.let { emotionScores[it] = (emotionScores[it] ?: 0f) + 0.5f }
        
        // 3. Punctuation-based scoring
        val punctuationEmotion = analyzePunctuation(sentence.text)
        punctuationEmotion?.let { emotionScores[it] = (emotionScores[it] ?: 0f) + 0.3f }
        
        // 4. Sentence structure analysis
        val structureEmotion = analyzeStructure(sentence.text)
        structureEmotion?.let { emotionScores[it] = (emotionScores[it] ?: 0f) + 0.2f }
        
        // 5. Context from surrounding sentences
        val contextEmotion = analyzeContext(context)
        contextEmotion?.let { emotionScores[it] = (emotionScores[it] ?: 0f) + 0.1f }
        
        // Determine primary emotion
        val primaryEmotion = emotionScores.maxByOrNull { it.value }?.key ?: EmotionType.NEUTRAL
        val intensity = (emotionScores[primaryEmotion] ?: 0f).coerceIn(0f, 1f)
        
        // Get secondary emotion
        val secondaryEmotion = emotionScores
            .filterKeys { it != primaryEmotion }
            .maxByOrNull { it.value }?.key
        
        // Generate prosody parameters
        val prosody = ProsodyParams.forEmotion(primaryEmotion, intensity)
        
        EmotionProfile(
            primary = primaryEmotion,
            intensity = intensity,
            secondary = secondaryEmotion,
            prosody = prosody,
            characterVoiceId = detectCharacterVoice(sentence.text),
        )
    }
    
    private fun detectDialogueEmotion(text: String): EmotionType? {
        for ((tag, emotion) in dialogueTags) {
            if (text.contains(tag)) return emotion
        }
        return null
    }
    
    private fun analyzePunctuation(text: String): EmotionType? {
        val exclamationCount = text.count { it == '!' }
        val questionCount = text.count { it == '?' }
        val ellipsisCount = text.count { it == '…' } + text.count { it == '.' && text.indexOf("...") >= 0 }
        
        return when {
            exclamationCount > 1 -> EmotionType.EXCITEMENT
            exclamationCount == 1 -> EmotionType.JOY
            questionCount > 0 -> EmotionType.SURPRISE
            ellipsisCount > 0 -> EmotionType.MELANCHOLY
            else -> null
        }
    }
    
    private fun analyzeStructure(text: String): EmotionType? {
        val words = text.split("\\s+".toRegex())
        val avgWordLength = words.map { it.length }.average()
        val sentenceLength = words.size
        
        return when {
            sentenceLength < 5 && avgWordLength < 5 -> EmotionType.TENSION // Short, punchy
            sentenceLength > 30 -> EmotionType.MELANCHOLY // Long, flowing
            text.count { it == ',' } > 3 -> EmotionType.TENSION // Many clauses
            else -> null
        }
    }
    
    private fun analyzeContext(context: List<Sentence>): EmotionType? {
        if (context.isEmpty()) return null
        
        // Look at previous 2 sentences for emotional continuity
        val recentEmotions = context.takeLast(2).mapNotNull { it.emotionHint?.type }
        if (recentEmotions.size >= 2 && recentEmotions[0] == recentEmotions[1]) {
            return recentEmotions[0] // Emotional continuity
        }
        return null
    }
    
    private fun detectCharacterVoice(text: String): String? {
        // Simple character detection - look for "CharacterName said" patterns
        val dialoguePattern = """^([A-Z][a-z]+)\s+(said|whispered|shouted|asked|replied|murmured|cried|laughed)""".toRegex()
        val match = dialoguePattern.find(text)
        return match?.groupValues?.get(1)?.lowercase()?.let { "character_$it" }
    }
    
    // Batch analysis for performance
    suspend fun analyzeBatch(sentences: List<Sentence>): List<EmotionProfile> = withContext(Dispatchers.Default) {
        sentences.mapIndexed { index, sentence ->
            val context = sentences.take(index).takeLast(3)
            analyze(sentence, context)
        }
    }
}