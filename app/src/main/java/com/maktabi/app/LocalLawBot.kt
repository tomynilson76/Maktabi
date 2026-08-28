package com.maktabi.app

import android.content.Context
import org.jsoup.Jsoup
import java.text.Normalizer

class LocalLawBot(private val context: Context) {
    data class Article(val text: String, val source: String, val score: Double)
    private data class Chunk(val text: String, val source: String, val tokens: List<String>, val counts: Map<String, Int>)
    private val chunks = mutableListOf<Chunk>()
    private val tokenIndex = mutableMapOf<String, MutableList<Int>>()
    @Volatile private var indexed = false
    private val waitingCallbacks = mutableListOf<() -> Unit>()

    fun indexAsync(onComplete: () -> Unit = {}) {
        synchronized(this) {
            if (indexed) { onComplete(); return }
            waitingCallbacks.add(onComplete)
            if (waitingCallbacks.size > 1) return
        }
        Thread {
            val result = mutableListOf<Chunk>()
            fun visit(folder: String) {
                context.assets.list(folder).orEmpty().forEach { name ->
                    val path = if (folder.isBlank()) name else "$folder/$name"
                    if (name.endsWith(".html", true)) runCatching {
                        val text = Jsoup.parse(context.assets.open(path), "UTF-8", "").text()
                        splitArticles(text).forEach { article ->
                            val tokens = tokenize(article)
                            if (tokens.isNotEmpty()) result.add(Chunk(article, path, tokens, tokens.groupingBy { it }.eachCount()))
                        }
                    }
                    else if (context.assets.list(path)?.isNotEmpty() == true) visit(path)
                }
            }
            visit("bot")
            val callbacks = synchronized(this) {
                chunks.clear(); chunks.addAll(result)
                tokenIndex.clear()
                result.forEachIndexed { index, chunk -> chunk.tokens.toSet().forEach { token -> tokenIndex.getOrPut(token) { mutableListOf() }.add(index) } }
                indexed = true
                waitingCallbacks.toList().also { waitingCallbacks.clear() }
            }
            callbacks.forEach { it() }
        }.start()
    }

    fun suggest(type: String, title: String, maxResults: Int = 8): List<Article> {
        val query = tokenize(title)
        if (query.isEmpty()) return emptyList()
        val category = categoryFor(type)
        val candidateIndexes = synchronized(this) {
            query.mapNotNull { tokenIndex[it] }.flatten().toSet()
        }
        return candidateIndexes.mapNotNull { index ->
            val chunk = synchronized(this) { chunks.getOrNull(index) } ?: return@mapNotNull null
            if (category != null && !chunk.source.startsWith("bot/$category/")) return@mapNotNull null
            val positions = query.map { token -> chunk.tokens.withIndex().filter { it.value == token }.map { it.index } }
            if (positions.any { it.isEmpty() }) return@mapNotNull null
            val nearestSpan = positions.map { it.first() }.max() - positions.map { it.first() }.min()
            val exactPhrase = normalize(title).replace(Regex("\\s+"), " ").let { phrase -> normalize(chunk.text).contains(phrase) }
            if (!exactPhrase && nearestSpan > 18) return@mapNotNull null
            Article(chunk.text, chunk.source, if (exactPhrase) 100.0 else 50.0 - nearestSpan)
        }.sortedByDescending { it.score }.distinctBy { it.text }.take(maxResults)
    }

    fun suggestAsync(type: String, title: String, onComplete: (List<Article>) -> Unit) {
        Thread { onComplete(suggest(type, title)) }.start()
    }

    fun suggestArticleNumber(type: String, articleNumber: String): List<Article> {
        val number = Regex("\\d+").find(articleNumber)?.value ?: return emptyList()
        val category = categoryFor(type)
        val pool = synchronized(this) { chunks.filter { category == null || it.source.startsWith("bot/$category/") } }
        return pool.filter { Regex("^(?:المادة|article)\\s+(?:رقم\\s+)?$number(?:\\D|$)", RegexOption.IGNORE_CASE).containsMatchIn(it.text.trim()) }
            .map { Article(it.text, it.source, 1.0) }
    }

    fun sourceText(path: String): String = context.assets.open(path).bufferedReader(Charsets.UTF_8).use { Jsoup.parse(it.readText()).text() }

    private fun categoryFor(type: String): String? {
        val value = normalize(type)
        return when {
            value.contains("جنح") || value.contains("جنايات") || value.contains("احداث") || value.contains("مخالفات") || value.contains("تحقيق") || value.contains("مثول") || value.contains("استدعاء") -> "penal"
            value.contains("عقاري") -> "Foncier"
            value.contains("اسرة") || value.contains("احوال شخصية") -> "family"
            value.contains("تجاري") -> "commercial"
            value.contains("اجتماعي") -> "social"
            value.contains("اداري") -> "administrative"
            value.contains("مدني") -> "civil"
            else -> null
        }
    }

    private fun splitArticles(text: String): List<String> {
        val pieces = text.split(Regex("(?=المادة\\s+\\d+|Article\\s+\\d+)"), limit = 0).map { it.trim() }.filter { it.isNotBlank() }
        return if (pieces.isNotEmpty()) pieces else listOf(text)
    }

    private fun tokenize(text: String): List<String> = Regex("[a-z0-9\\u0600-\\u06FF]+")
        .findAll(normalize(text)).map { simplifyToken(it.value) }.filter { it.length > 1 }.toList().distinct()

    private fun simplifyToken(token: String): String = token
        .removePrefix("ال")
        .removePrefix("وال")
        .removePrefix("بال")
        .removePrefix("لل")

    private fun normalize(text: String): String = Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
        .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        .replace(Regex("[\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]"), "")
        .replace(Regex("[آأإ]"), "ا").replace("ى", "ي").replace("ة", "ه")

    private fun similarity(a: String, b: String): Double {
        if (a == b) return 1.0
        val distance = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 0..a.length) distance[i][0] = i
        for (j in 0..b.length) distance[0][j] = j
        for (i in 1..a.length) for (j in 1..b.length) distance[i][j] = if (a[i - 1] == b[j - 1]) distance[i - 1][j - 1] else 1 + minOf(distance[i - 1][j], distance[i][j - 1], distance[i - 1][j - 1])
        return (1.0 - distance[a.length][b.length].toDouble() / maxOf(a.length, b.length).coerceAtLeast(1)).takeIf { it >= 0.65 } ?: 0.0
    }
}