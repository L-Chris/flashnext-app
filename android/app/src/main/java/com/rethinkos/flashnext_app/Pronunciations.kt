package com.rethinkos.flashnext_app

import java.text.Normalizer

private val posLabels = mapOf("noun" to "n.", "verb" to "v.", "adj" to "adj.", "adv" to "adv.", "prep" to "prep.", "pron" to "pron.", "intj" to "int.", "conj" to "conj.", "det" to "det.", "num" to "数词", "name" to "专名", "particle" to "小品词", "phrase" to "短语", "postp" to "后置词", "prep_phrase" to "介词短语")
private val positions = mapOf("n" to "noun", "pl" to "noun", "v" to "verb", "vt" to "verb", "vi" to "verb", "a" to "adj", "adj" to "adj", "adv" to "adv", "prep" to "prep", "pron" to "pron", "conj" to "conj", "det" to "det", "int" to "intj", "num" to "num")
private val etymology = Regex("^词源 .*? · ")
private val genericUsage = Regex("^(?:(?:标准|常用|默认)?英音)?(?:名词|动词|形容词|副词|介词|代词|感叹词|连词|限定词|数词|专名)读法$")
private val reviewNote = Regex("^(?:已核对|保留原英音|(?:组合词|派生名词|派生形容词|短语|(?:名词|动词|形容词|副词)(?:常用|默认)?)英音)")
private val wordForm = Regex("过去式|过去分词|现在分词|原形|现在时|的复数|的单数")
private fun canonicalPos(pos: String) = positions[pos.trimEnd('.')] ?: pos
private data class Definition(val raw: String, val positions: Set<String>, val meaning: String)
private fun definitions(text: String) = normalizeDictionary(text).lines().map { raw ->
    val match = Regex("^((?:[a-z]+\\.\\s*)+)(.+)$").matchEntire(raw.trim())
    Definition(raw, match?.groupValues?.get(1)?.let { prefix -> Regex("[a-z]+").findAll(prefix).map { canonicalPos(it.value) }.toSet() }.orEmpty(), match?.groupValues?.get(2).orEmpty())
}

data class PronunciationUsage(val pos: String, val usage: String) {
    val label get() = listOf(posLabels[pos] ?: pos, usage).filter { it.isNotEmpty() }.joinToString(" ")
}
data class PronunciationGroup(val accent: String, val ipas: List<String>, val usages: List<PronunciationUsage>, val posHints: List<String> = emptyList()) {
    val accentLabel get() = when(accent.uppercase()) { "UK" -> "英"; "US" -> "美"; else -> accent }
    val labels get() = usages.map { it.label }
}
data class Pronunciations(val groups: List<PronunciationGroup>, val showLabels: Boolean)
fun presentPronunciations(items: List<Pronunciation>, fallback: String, meanings: String = ""): Pronunciations {
    val sounds = linkedMapOf<Pair<String,String>, MutableSet<PronunciationUsage>>()
    items.filter { it.status == "accepted" && it.ipa.isNotBlank() }.forEach {
        val original = it.usage.replace(etymology, "").trim()
        val usage = if(genericUsage.matches(original) || reviewNote.containsMatchIn(original)) "" else original
        val labels = sounds.getOrPut(it.accent to phonetic(it.ipa)) { linkedSetOf() }
        if(original.isNotEmpty() || it.source != "kaikki") labels.add(PronunciationUsage(canonicalPos(it.pos),usage))
    }
    val groups = linkedMapOf<Pair<String,List<PronunciationUsage>>, MutableList<String>>()
    sounds.entries.sortedBy { if(it.key.second == phonetic(fallback)) 0 else 1 }.forEach { (sound, labels) ->
        groups.getOrPut(sound.first to labels.sortedWith(compareBy({it.pos},{it.usage}))) { mutableListOf() }.add(sound.second)
    }
    val distinguish = groups.keys.map { it.second }.distinct().size > 1
    val dictionary = definitions(meanings).filter { it.meaning.isNotBlank() }.flatMap { line -> line.positions.map { it to line.meaning } }.groupBy({it.first},{it.second})
    val rows = groups.map { (key, ipas) ->
        val notes = mutableListOf<PronunciationUsage>(); val hints = mutableListOf<String>()
        if(sounds.size > 1) key.second.forEach { label ->
            if(label.usage.isNotEmpty()) {
                if(distinguish || wordForm.containsMatchIn(label.usage)) notes.add(label)
            } else if(distinguish) {
                // Generic POS hints may use this card's own definitions, never a guessed translation of a source gloss.
                val meaning = dictionary[label.pos].orEmpty().distinct().joinToString("；")
                if(meaning.isNotBlank()) notes.add(label.copy(usage=meaning)) else hints.add(posLabels[label.pos] ?: label.pos)
            }
        }
        PronunciationGroup(key.first,ipas,notes.distinct(),hints.distinct())
    }
    return Pronunciations(rows,rows.any { it.labels.isNotEmpty() })
}

// Remove only complete definition lines already present in the visible notes.
// Partial matches, domain notes and custom content keep their original wording.
fun remainingMeanings(meanings: String, presentation: Pronunciations): String {
    fun terms(s: String) = Normalizer.normalize(s,Normalizer.Form.NFKC).split(Regex("[,，、;；]")).map { it.replace(Regex("\\s+"), "") }.filter { it.isNotEmpty() }
    val covered = presentation.groups.flatMap { it.usages }.groupBy { it.pos }.mapValues { (_, notes) ->
        notes.flatMap { terms(it.usage.replace(Regex("^.*[：:]"), "")) }.filter { it.contains(Regex("[\\p{IsHan}]")) }.toSet()
    }
    return definitions(meanings).filterNot { line ->
        val glosses = terms(line.meaning)
        line.positions.isNotEmpty() && glosses.isNotEmpty() && line.positions.all { pos -> glosses.all { covered[pos]?.contains(it) == true } }
    }.joinToString("\n") { it.raw }
}
fun notesCoverMeanings(meanings: String, items: List<Pronunciation>): Boolean = meanings.isNotBlank() &&
    remainingMeanings(meanings,presentPronunciations(items,"",meanings)).isBlank()
