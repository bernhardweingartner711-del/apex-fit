package com.apexfit.app.domain

import java.util.Locale

/** Frame indices refer to the unmodified files in the pinned source, not a guessed sequence. */
data class ExercisePhoto(
    val id: String,
    val start: Int,
    val cover: Int,
    val cues: List<String>,
    val aliases: List<String>
)

data class SearchPhoto(val id: String, val name: String, val equipment: String, val muscles: List<String>)

private val separators = Regex("[^a-z0-9]+")
private fun key(name: String): String = name.lowercase(Locale.ROOT)
    .replace("ä", "ae").replace("ö", "oe").replace("ü", "ue").replace("ß", "ss")
    .replace(separators, " ").trim()

class ExercisePhotos(lines: List<String>) {
    val revision = lines.first().removePrefix("# ").trim().also { require(it.matches(Regex("[0-9a-f]{40}"))) }
    val entries = lines.filterNot { it.isBlank() || it.startsWith("#") }.map { line ->
        val cols = line.split('\t')
        require(cols.size == 6)
        ExercisePhoto(cols[0], cols[1].toInt(), cols[2].toInt(), cols.slice(3..4), cols[5].split('|'))
    }
    private val byId = entries.associateBy { it.id }
    private val aliases = buildMap<String, ExercisePhoto> {
        for (photo in this@ExercisePhotos.entries) {
            require(photo.start in 0..1 && photo.cover in 0..1 && photo.cues.none(String::isBlank))
            for (name in photo.aliases + photo.id) {
                val k = key(name)
                val previous = put(k, photo)
                require(k.isNotBlank() && (previous == null || previous == photo)) { "Ambiguous photo: $name" }
            }
        }
    }

    // Only full aliases can be picked automatically. Search scores never decide an assignment.
    fun find(name: String): ExercisePhoto? = aliases[key(name)]
    fun byId(id: String): ExercisePhoto? = byId[id]

    fun search(rows: List<SearchPhoto>, query: String, group: String, preferred: String?): List<SearchPhoto> {
        val muscles = when (group) {
            "Obere Brust", "Brust" -> setOf("chest")
            "Latissimus" -> setOf("lats")
            "Oberer Rücken" -> setOf("middle back", "traps", "lats")
            "Hintere Schulter", "Seitliche Schulter", "Vordere Schulter" -> setOf("shoulders")
            "Quads" -> setOf("quadriceps")
            "Hamstrings" -> setOf("hamstrings")
            "Glutes / Unterer Rücken" -> setOf("glutes", "lower back")
            "Adduktoren" -> setOf("adductors")
            "Abduktoren" -> setOf("abductors")
            "Waden" -> setOf("calves")
            "Bizeps" -> setOf("biceps")
            "Trizeps" -> setOf("triceps")
            "Unterarm & Griffkraft" -> setOf("forearms")
            "Bauch" -> setOf("abdominals")
            else -> emptySet()
        }
        val q = key(query)
        val tokens = q.split(' ')
        return rows.mapNotNull { item ->
            val same = item.muscles.any { it in muscles }
            val photo = byId[item.id]
            val words = key(listOf(item.name, item.equipment, photo?.aliases?.joinToString(" ").orEmpty()).joinToString(" "))
            if (q.isEmpty()) {
                if (muscles.isNotEmpty() && !same && item.id != preferred) return@mapNotNull null
            } else if (!tokens.all { it in words }) return@mapNotNull null
            val score = (if (item.id == preferred) 8 else 0) +
                (if (photo != null) 4 else 0) + (if (same) 2 else 0) +
                (if (q.isNotEmpty() && words.startsWith(q)) 1 else 0)
            item to score
        }.sortedByDescending { it.second }.map { it.first }
    }

    companion object {
        fun searchRows(lines: List<String>) = lines.filter { it.isNotBlank() }.map {
            val (id, name, equipment, muscles) = it.split('\t')
            SearchPhoto(id, name, equipment, muscles.split(','))
        }
    }
}
