package com.example.data.ai

import com.example.data.local.WordEntity
import com.example.data.repository.VocabularyStats
import com.example.domain.SpacedRepetitionEngine
import kotlinx.coroutines.delay
import java.util.UUID

/**
 * Placeholder implementation used when Firebase AI Logic is not enabled.
 * Uses only real user words and statistics (never fabricates history) and clearly labels
 * AI-generated sections as placeholder sample responses requiring Firebase AI Logic.
 */
class PlaceholderAiRepository : AiRepository {
    override val requiresFirebaseSetup: Boolean = true

    override suspend fun chat(
        message: String,
        history: List<AiChatMessage>,
        words: List<WordEntity>,
        stats: VocabularyStats
    ): AiChatMessage {
        delay(350)
        val trimmed = message.trim()
        val lower = trimmed.lowercase()

        val matchedWord = words.firstOrNull {
            lower.contains(it.englishNormalized)
        }

        val reply = when {
            matchedWord != null -> buildString {
                appendLine("[Örnek Yer Tutucu Yanıt — WordNote AI]")
                appendLine("\"${matchedWord.english}\" kelimesi listenizde \"${matchedWord.turkish}\" anlamıyla kayıtlıdır (Kategori: ${matchedWord.category}).")
                if (matchedWord.exampleSentence.isNotBlank()) {
                    appendLine("Kayıtlı örnek cümle: \"${matchedWord.exampleSentence}\"")
                } else {
                    appendLine("Örnek cümle: \"Try using '${matchedWord.english}' in a short daily sentence.\"")
                }
                appendLine("İpucu: Bu kelimeyi kalıcı öğrenmek için günlük 2 farklı bağlamda sesli tekrar edin.")
            }
            lower.contains("karşılaştır") || lower.contains("fark") -> buildString {
                appendLine("[Örnek Yer Tutucu Yanıt — WordNote AI]")
                appendLine("Kelime karşılaştırma örneği (Affect vs Effect):")
                appendLine("• Affect (fiil): Bir şeyi etkilemek. Örn: 'Rain can affect our plans.'")
                appendLine("• Effect (isim): Etki, sonuç. Örn: 'The effect of practice is clear.'")
                appendLine("Özel karşılaştırma için 'Karşılaştır' sekmesini kullanabilirsiniz.")
            }
            lower.contains("zor") || lower.contains("test") || lower.contains("alıştırma") -> {
                val difficult = words.filter { it.isDifficult }.take(5)
                buildString {
                    appendLine("[Örnek Yer Tutucu Yanıt — WordNote AI]")
                    if (difficult.isNotEmpty()) {
                        appendLine("Listenizdeki zor kelimeler: ${difficult.joinToString(", ") { "${it.english} (${it.turkish})" }}.")
                        appendLine("Hemen 'Test' sekmesinden 'Sadece Zorlar' modunu başlatarak bu kelimeleri pekiştirebilirsiniz.")
                    } else {
                        appendLine("Şu anda listenizde zor olarak işaretlenmiş kelime bulunmuyor (Toplam kelime: ${stats.totalWords}).")
                    }
                }
            }
            else -> buildString {
                appendLine("[Örnek Yer Tutucu Yanıt — WordNote AI]")
                appendLine("Sorunuz: \"$trimmed\"")
                appendLine("Şu anda listenizde ${stats.totalWords} kelime (${stats.learnedWords} öğrenildi, ${stats.wordsRequiringRevision} tekrar gerekiyor) bulunuyor.")
                appendLine("Canlı Gemini yapay zeka yanıtları için Firebase AI Logic bağlantısını etkinleştirebilirsiniz; bu arada Kelime Açıkla, Karşılaştır, Öğretmen ve Alıştırma sekmelerinden örnek şablonları inceleyebilirsiniz.")
            }
        }

        return AiChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = false,
            text = reply.trim(),
            isPlaceholder = true
        )
    }

    override suspend fun explainWord(
        englishWord: String,
        existingTurkishMeaning: String?
    ): AiWordExplanation {
        delay(350)
        val clean = englishWord.trim().ifEmpty { "Word" }
        val trMeaning = existingTurkishMeaning?.takeIf { it.isNotBlank() }
            ?: "[Örnek] $clean kelimesinin Türkçe karşılığı"

        return AiWordExplanation(
            word = clean,
            turkishMeaning = trMeaning,
            englishDefinition = "[Örnek] Clear, concise English definition for '$clean' (Firebase AI Logic etkinleştirildiğinde canlı Gemini tanımı gösterilir).",
            pronunciation = "/${clean.lowercase()}/ (vurgulu heceyi net okuyun)",
            partOfSpeech = "İsim / Fiil / Sıfat (bağlama göre)",
            examples = listOf(
                "Learning \"$clean\" in context makes speaking much easier." to
                    "\"$clean\" kelimesini bağlam içinde öğrenmek konuşmayı çok kolaylaştırır.",
                "She used \"$clean\" naturally during her presentation." to
                    "Sunumu sırasında \"$clean\" kelimesini doğal bir şekilde kullandı."
            ),
            synonyms = listOf("related term", "similar word"),
            antonyms = listOf("opposite term"),
            commonMistakes = "[Örnek İpucu] \"$clean\" kelimesini cümle içinde doğru edat ve zaman ekiyle kullanmaya dikkat edin.",
            isPlaceholder = true
        )
    }

    override suspend fun compareWords(wordA: String, wordB: String): AiComparisonResult {
        delay(300)
        val a = wordA.trim().ifEmpty { "Affect" }
        val b = wordB.trim().ifEmpty { "Effect" }
        return AiComparisonResult(
            wordA = a,
            wordB = b,
            summaryTurkish = "[Örnek Karşılaştırma] '$a' ve '$b' sık karıştırılan iki İngilizce kelimedir. Canlı Gemini analizi için Firebase AI Logic gereklidir.",
            keyDifferences = listOf(
                "Sözcük Türü: '$a' ve '$b' cümlede farklı görevler (fiil/isim veya özne odağı) üstlenebilir.",
                "Kullanım Bağlamı: Günlük konuşma ve resmi yazı dilindeki tercihleri değişebilir.",
                "Eşdizimlilik (Collocation): Birlikte kullanıldıkları edatlar ve fiiller farklıdır."
            ),
            exampleA = "Example with '$a': Please pay attention to how '$a' is used in this sentence.",
            exampleB = "Example with '$b': Notice the nuance when '$b' replaces the first word.",
            isPlaceholder = true
        )
    }

    override suspend fun analyzePerformance(
        words: List<WordEntity>,
        stats: VocabularyStats
    ): AiTeacherReport {
        delay(300)
        val frequentMistakes = words
            .filter { it.incorrectCount > 0 }
            .sortedByDescending { it.incorrectCount }
            .take(5)
            .map { "${it.english} (${it.incorrectCount} yanlış)" }

        val difficult = words
            .filter { it.isDifficult }
            .take(5)
            .map { "${it.english} — ${it.turkish}" }

        val revisionNeeded = words
            .filter { SpacedRepetitionEngine.requiresRevision(it) }
            .take(5)
            .map { it.english }

        val strong = words
            .filter { it.correctCount >= 2 && it.incorrectCount == 0 || it.isLearned }
            .take(5)
            .map { it.english }

        val recs = mutableListOf<String>()
        if (stats.totalWords == 0) {
            recs.add("Henüz kelimeniz yok. 'Kelimeler' sekmesinden yeni kelimeler veya başlangıç paketi ekleyerek başlayın.")
        } else {
            if (stats.wordsRequiringRevision > 0) {
                recs.add("Öncelikli olarak tekrar zamanı gelen ${stats.wordsRequiringRevision} kelime için 'Akıllı Tekrar' testini çözün.")
            }
            if (difficult.isNotEmpty()) {
                recs.add("Zor kelimeleriniz için yapışkan notları çevirerek örnek cümleleri sesli okuyun.")
            }
            if (stats.totalQuizAttempts == 0) {
                recs.add("Gerçek başarı yüzdesi oluşturmak için ilk 5 soruluk testinizi tamamlayın.")
            } else {
                recs.add("Mevcut genel başarınız %${stats.overallSuccessPercentage}. Yanlış yapılan kelimeler otomatik olarak tekrar listesine alındı.")
            }
        }

        return AiTeacherReport(
            summaryTurkish = "[Örnek Öğretmen Özeti — Gerçek Verilerinize Dayalı] Toplam ${stats.totalWords} kelimenin ${stats.learnedWords} tanesi öğrenildi, ${stats.wordsRequiringRevision} kelime tekrar bekliyor. Test başarısı: %${stats.overallSuccessPercentage}.",
            frequentMistakeWords = frequentMistakes,
            difficultWords = difficult,
            revisionNeededWords = revisionNeeded,
            strongWords = strong,
            recommendations = recs,
            isPlaceholder = true
        )
    }

    override suspend fun generateExercise(
        type: AiExerciseType,
        words: List<WordEntity>,
        useUserVocabulary: Boolean
    ): AiExerciseQuestion {
        delay(300)
        val target = if (useUserVocabulary && words.isNotEmpty()) {
            words.random()
        } else null

        if (useUserVocabulary && target == null) {
            return AiExerciseQuestion(
                type = type,
                prompt = "Özel kelime modu seçildi ancak henüz kayıtlı kelimeniz yok. Önce kelime ekleyin.",
                options = emptyList(),
                correctAnswer = "",
                explanationTurkish = "Kendi kelimelerinizden alıştırma oluşturmak için en az 1 kelime eklemelisiniz.",
                isPlaceholder = true
            )
        }

        val wordEng = target?.english ?: "Resilient"
        val wordTr = target?.turkish ?: "Dayanıklı, çabuk toparlanan"

        return when (type) {
            AiExerciseType.MULTIPLE_CHOICE -> {
                val distractors = if (useUserVocabulary && words.size >= 4) {
                    words.filter { it.id != target?.id }
                        .map { it.turkish }
                        .distinct()
                        .shuffled()
                        .take(3)
                } else {
                    listOf("Geçici, kısa süreli", "Kararsız, belirsiz", "Gereksiz, fazla")
                }
                val options = (distractors + wordTr).distinct().shuffled()
                AiExerciseQuestion(
                    type = type,
                    prompt = "[Örnek Soru] \"$wordEng\" kelimesinin Türkçe anlamı hangisidir?",
                    options = options,
                    correctAnswer = wordTr,
                    explanationTurkish = "\"$wordEng\" kelimesi \"$wordTr\" anlamına gelir.",
                    isPlaceholder = true
                )
            }
            AiExerciseType.FILL_IN_BLANK -> {
                val sentence = if (target != null && target.exampleSentence.contains(wordEng, ignoreCase = true)) {
                    target.exampleSentence.replace(wordEng, "_____", ignoreCase = true)
                } else {
                    "Daily practice helps you stay _____ and confident when learning English."
                }
                val answer = if (target != null && target.exampleSentence.contains(wordEng, ignoreCase = true)) {
                    wordEng
                } else {
                    "resilient"
                }
                AiExerciseQuestion(
                    type = type,
                    prompt = "[Örnek Boşluk Doldurma] Cümledeki boşluğu doldurun:\n\"$sentence\"",
                    options = listOf(answer, "hesitant", "careless", "fragile").distinct().shuffled(),
                    correctAnswer = answer,
                    explanationTurkish = "Doğru kelime \"$answer\" ($wordTr) olmalıdır.",
                    isPlaceholder = true
                )
            }
            AiExerciseType.SENTENCE_COMPLETION -> AiExerciseQuestion(
                type = type,
                prompt = "[Örnek Cümle Tamamlama] \"$wordEng\" ($wordTr) kelimesini kullanarak cümleyi tamamlayın:\n\"Because she practiced every day, she became more _____ ...\"",
                options = listOf(
                    "...and achieved her goals.",
                    "...and forgot all meanings.",
                    "...without reading anything."
                ),
                correctAnswer = "...and achieved her goals.",
                explanationTurkish = "Olumlu öğrenme bağlamıyla uyumlu devam cümlesi ilk seçenektir.",
                isPlaceholder = true
            )
            AiExerciseType.TRANSLATION -> AiExerciseQuestion(
                type = type,
                prompt = "[Örnek Çeviri] Bu cümlenin doğru Türkçe çevirisini seçin:\n\"I try to use '$wordEng' in a new sentence every morning.\"",
                options = listOf(
                    "Her sabah yeni bir cümlede '$wordEng' kelimesini kullanmaya çalışıyorum.",
                    "Her akşam eski kelimeleri tamamen siliyorum.",
                    "Sadece hafta sonları İngilizce dinliyorum."
                ),
                correctAnswer = "Her sabah yeni bir cümlede '$wordEng' kelimesini kullanmaya çalışıyorum.",
                explanationTurkish = "'try to use' = kullanmaya çalışmak, 'every morning' = her sabah.",
                isPlaceholder = true
            )
            AiExerciseType.CONTEXT -> AiExerciseQuestion(
                type = type,
                prompt = "[Örnek Bağlam Sorusu] \"$wordEng\" ($wordTr) hangi durumda en doğal şekilde kullanılır?",
                options = listOf(
                    "Anlamını (${wordTr}) vurgulayan bir cümlede",
                    "Sadece sayı sayarken",
                    "Hiçbir bağlam olmadan rastgele"
                ),
                correctAnswer = "Anlamını (${wordTr}) vurgulayan bir cümlede",
                explanationTurkish = "Kelimeleri anlam ve bağlamına uygun cümlelerde kullanmak kalıcılığı artırır.",
                isPlaceholder = true
            )
        }
    }

    override suspend fun generateDailyPlan(
        words: List<WordEntity>,
        stats: VocabularyStats,
        dailyGoal: Int
    ): AiDailyPlan {
        delay(300)
        val prioritized = SpacedRepetitionEngine.sortByRevisionPriority(words).take(dailyGoal.coerceAtMost(10))
        val remainingToday = (dailyGoal - stats.todayReviewedCount).coerceAtLeast(0)

        val steps = if (words.isEmpty()) {
            listOf(
                "1. Kelimeler sekmesinden ilk 5-10 kelimenizi ekleyin.",
                "2. Yapışkan Notlar ekranında her kartı çevirerek anlamlarını sesli tekrar edin.",
                "3. En az 4 kelime ekledikten sonra 5 soruluk mini test çözün."
            )
        } else {
            listOf(
                "1. Bugünkü hedefiniz: $dailyGoal kelime (Bugün tamamlanan: ${stats.todayReviewedCount}, kalan: $remainingToday).",
                "2. Tekrar bekleyen ${stats.wordsRequiringRevision} kelimeyi Yapışkan Notlar'da gözden geçirin.",
                "3. 'Akıllı Tekrar' modunda ${minOf(10, words.size)} soruluk bir test tamamlayın."
            )
        }

        return AiDailyPlan(
            title = "[Örnek Günlük Çalışma Planı]",
            estimatedMinutes = if (words.isEmpty()) 5 else (remainingToday.coerceAtLeast(3) * 1.2).toInt().coerceIn(5, 20),
            steps = steps,
            targetWords = prioritized.map { "${it.english} — ${it.turkish}" },
            isPlaceholder = true
        )
    }
}
