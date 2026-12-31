package com.gallerymind.ai.ai.groupmind

import com.gallerymind.ai.data.entity.ScreenshotAnalysisEntity
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.ln
import kotlin.math.sqrt

data class DocumentCluster(
    val suggestedName: String,
    val keywords: List<String>,
    val mediaIds: List<Long>,
    val averageSimilarity: Float,
)

data class RevisedNoticeCandidate(
    val originalAnalysis: ScreenshotAnalysisEntity,
    val revisedAnalysis: ScreenshotAnalysisEntity,
    val similarityScore: Float,
)

/**
 * GroupMind AI — Documented Information Retrieval Algorithm:
 * Uses TF-IDF (Term Frequency - Inverse Document Frequency) weighting with Cosine Similarity
 * to cluster related screenshots and detect revised notices for the same assignment/event.
 */
@Singleton
class GroupMindEngine @Inject constructor() {

    private val stopWords = setOf(
        "the", "and", "for", "that", "this", "with", "from", "your", "have", "will",
        "are", "was", "were", "been", "being", "has", "had", "not", "but", "you",
        "all", "can", "before", "after", "on", "or", "at", "by", "to", "in", "of",
        "is", "it", "be", "as", "an", "a", "pm", "am", "jan", "january", "feb",
        "february", "mar", "march", "apr", "april", "may", "jun", "june", "jul",
        "july", "aug", "august", "sep", "september", "oct", "october", "nov",
        "november", "dec", "december", "today", "tomorrow", "date", "time", "due",
        "submit", "submission", "please", "kindly", "note", "dear", "students",
        "updated", "revised", "extended", "new", "original", "notice", "portal"
    )

    private val knownTopicLabels: Map<String, List<String>> = mapOf(
        "Computer Vision" to listOf("computer", "vision", "opencv", "edge", "detection", "image", "cnn"),
        "Software Testing" to listOf("software", "testing", "selenium", "junit", "qa", "regression"),
        "Operating Systems" to listOf("operating", "system", "os", "process", "deadlock", "scheduling", "semaphore"),
        "Project Reviews" to listOf("project", "review", "sprint", "slides", "prototype", "capstone"),
        "College Announcements" to listOf("college", "campus", "circular", "announcement", "holiday", "principal"),
        "Examination Timetables" to listOf("exam", "examination", "timetable", "hall", "seat", "semester"),
        "Meetings & Seminars" to listOf("meeting", "seminar", "workshop", "conference", "talk", "auditorium"),
    )

    fun extractKeywords(text: String, maxTerms: Int = 8): List<String> {
        val tokens = tokenize(text)
        return tokens.groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key }
            .take(maxTerms)
    }

    fun tokenize(text: String): List<String> =
        text.lowercase(Locale.ENGLISH)
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 2 && it !in stopWords && !it.all { ch -> ch.isDigit() } }

    fun computeTfIdfVectors(documents: List<String>): List<Map<String, Double>> {
        if (documents.isEmpty()) return emptyList()
        val tokenized = documents.map { tokenize(it) }
        val docCount = documents.size.toDouble()
        val df = mutableMapOf<String, Int>()
        tokenized.forEach { tokens ->
            tokens.toSet().forEach { term ->
                df[term] = (df[term] ?: 0) + 1
            }
        }
        return tokenized.map { tokens ->
            if (tokens.isEmpty()) return@map emptyMap()
            val tf = tokens.groupingBy { it }.eachCount()
            val total = tokens.size.toDouble()
            tf.mapValues { (term, count) ->
                val idf = ln((docCount + 1.0) / ((df[term] ?: 0) + 1.0)) + 1.0
                (count / total) * idf
            }
        }
    }

    fun cosineSimilarity(vecA: Map<String, Double>, vecB: Map<String, Double>): Double {
        if (vecA.isEmpty() || vecB.isEmpty()) return 0.0
        var dot = 0.0
        for ((term, weightA) in vecA) {
            val weightB = vecB[term]
            if (weightB != null) dot += weightA * weightB
        }
        val normA = sqrt(vecA.values.sumOf { it * it })
        val normB = sqrt(vecB.values.sumOf { it * it })
        if (normA == 0.0 || normB == 0.0) return 0.0
        return (dot / (normA * normB)).coerceIn(0.0, 1.0)
    }

    fun textSimilarity(textA: String, textB: String): Double {
        val vectors = computeTfIdfVectors(listOf(textA, textB))
        return cosineSimilarity(vectors[0], vectors[1])
    }

    fun clusterAnalyses(
        analyses: List<ScreenshotAnalysisEntity>,
        similarityThreshold: Double = 0.22
    ): List<DocumentCluster> {
        val nonBlank = analyses.filter { it.normalizedText.isNotBlank() || it.imageLabels.isNotBlank() }
        if (nonBlank.isEmpty()) return emptyList()

        val corpus = nonBlank.map { "${it.suggestedTitle} ${it.normalizedText} ${it.imageLabels}" }
        val vectors = computeTfIdfVectors(corpus)

        // First assign to known subject topics if strong keyword hit exists; otherwise agglomerative cluster
        val assigned = BooleanArray(nonBlank.size)
        val clusters = mutableListOf<DocumentCluster>()

        knownTopicLabels.forEach { (topicName, topicTokens) ->
            val topicSet = topicTokens.toSet()
            val members = mutableListOf<Int>()
            nonBlank.forEachIndexed { idx, item ->
                if (!assigned[idx]) {
                    val tokens = tokenize("${item.suggestedTitle} ${item.normalizedText}").toSet()
                    val overlap = tokens.intersect(topicSet)
                    val strongMatch = overlap.size >= 2 || (topicName.lowercase(Locale.ENGLISH) in "${item.suggestedTitle} ${item.normalizedText}".lowercase(Locale.ENGLISH))
                    if (strongMatch) {
                        members.add(idx)
                        assigned[idx] = true
                    }
                }
            }
            if (members.isNotEmpty()) {
                val mediaIds = members.map { nonBlank[it].mediaId }
                val avgSim = averagePairwiseSimilarity(members.map { vectors[it] })
                val topTerms = topTermsForCluster(members.map { vectors[it] })
                clusters.add(
                    DocumentCluster(
                        suggestedName = topicName,
                        keywords = topTerms,
                        mediaIds = mediaIds,
                        averageSimilarity = avgSim.toFloat()
                    )
                )
            }
        }

        // Greedy TF-IDF cosine clustering for remaining documents
        for (i in nonBlank.indices) {
            if (assigned[i]) continue
            assigned[i] = true
            val members = mutableListOf(i)
            for (j in i + 1 until nonBlank.size) {
                if (assigned[j]) continue
                val sim = cosineSimilarity(vectors[i], vectors[j])
                if (sim >= similarityThreshold) {
                    assigned[j] = true
                    members.add(j)
                }
            }
            val memberVectors = members.map { vectors[it] }
            val topTerms = topTermsForCluster(memberVectors)
            val fallbackName = nonBlank[i].detectedCategory.ifBlank { "General Notes" }
            val groupName = if (members.size >= 2 && topTerms.isNotEmpty()) {
                topTerms.take(2).joinToString(" ") { it.replaceFirstChar { ch -> ch.titlecase(Locale.ENGLISH) } }
            } else {
                fallbackName
            }
            clusters.add(
                DocumentCluster(
                    suggestedName = groupName,
                    keywords = topTerms,
                    mediaIds = members.map { nonBlank[it].mediaId },
                    averageSimilarity = averagePairwiseSimilarity(memberVectors).toFloat()
                )
            )
        }

        // Merge clusters that resolved to identical names
        return clusters.groupBy { it.suggestedName }.map { (name, list) ->
            DocumentCluster(
                suggestedName = name,
                keywords = list.flatMap { it.keywords }.distinct().take(8),
                mediaIds = list.flatMap { it.mediaIds }.distinct(),
                averageSimilarity = list.map { it.averageSimilarity }.average().toFloat()
            )
        }.sortedByDescending { it.mediaIds.size }
    }

    /**
     * Detect revised notices: two screenshots with high TF-IDF similarity referring to the
     * same assignment/event but carrying different extracted deadline dates.
     */
    fun detectRevisedNotices(
        analyses: List<ScreenshotAnalysisEntity>,
        similarityThreshold: Double = 0.40
    ): List<RevisedNoticeCandidate> {
        val withDeadlines = analyses
            .filter { it.detectedDeadlineMillis != null && it.normalizedText.isNotBlank() }
            .sortedBy { it.analysedAt }
        if (withDeadlines.size < 2) return emptyList()

        val corpus = withDeadlines.map { "${it.suggestedTitle} ${it.normalizedText}" }
        val vectors = computeTfIdfVectors(corpus)
        val candidates = mutableListOf<RevisedNoticeCandidate>()

        for (i in withDeadlines.indices) {
            for (j in i + 1 until withDeadlines.size) {
                val orig = withDeadlines[i]
                val rev = withDeadlines[j]
                val d1 = orig.detectedDeadlineMillis ?: continue
                val d2 = rev.detectedDeadlineMillis ?: continue
                // Compare day-level difference (> 12 hours apart)
                if (kotlin.math.abs(d1 - d2) < 12L * 60 * 60 * 1000) continue

                val sim = cosineSimilarity(vectors[i], vectors[j])
                val titleTokensA = tokenize(orig.suggestedTitle).toSet()
                val titleTokensB = tokenize(rev.suggestedTitle).toSet()
                val titleOverlap = if (titleTokensA.isEmpty() || titleTokensB.isEmpty()) 0.0
                else titleTokensA.intersect(titleTokensB).size.toDouble() / minOf(titleTokensA.size, titleTokensB.size)

                val effectiveScore = maxOf(sim, titleOverlap * 0.8)
                val looksRevised = listOf("revised", "updated", "extended", "postponed", "new deadline", "rescheduled")
                    .any { it in rev.normalizedText.lowercase(Locale.ENGLISH) }

                if (effectiveScore >= similarityThreshold || (looksRevised && titleOverlap >= 0.5)) {
                    candidates.add(
                        RevisedNoticeCandidate(
                            originalAnalysis = orig,
                            revisedAnalysis = rev,
                            similarityScore = effectiveScore.toFloat().coerceIn(0f, 1f)
                        )
                    )
                }
            }
        }
        return candidates.sortedByDescending { it.similarityScore }
    }

    private fun averagePairwiseSimilarity(vectors: List<Map<String, Double>>): Double {
        if (vectors.size < 2) return 1.0
        var sum = 0.0
        var count = 0
        for (i in vectors.indices) {
            for (j in i + 1 until vectors.size) {
                sum += cosineSimilarity(vectors[i], vectors[j])
                count++
            }
        }
        return if (count == 0) 1.0 else sum / count
    }

    private fun topTermsForCluster(vectors: List<Map<String, Double>>): List<String> {
        val scores = mutableMapOf<String, Double>()
        vectors.forEach { vec ->
            vec.forEach { (term, weight) ->
                scores[term] = (scores[term] ?: 0.0) + weight
            }
        }
        return scores.entries
            .sortedByDescending { it.value }
            .map { it.key }
            .take(8)
    }
}
