package com.wanderwildwood.mimidoku.library

/**
 * One book's marks and notes as a plain Markdown file, for a notes app such as Obsidian.
 *
 * It is written to be read by a person: the book, its author, then each chapter that has a mark in
 * it, with the time beside what was written there. It is not a backup ([PlacesBackup] is), and
 * nothing here reads it back.
 */
object NotesMarkdown {

    /** [startMs] is where the chapter begins in its file: 0 unless one file holds several. */
    data class Chapter(val title: String, val fileUri: String, val startMs: Long)

    data class Mark(val fileUri: String, val positionMs: Long, val automatic: Boolean, val label: String, val note: String)

    /** A mark the sleep timer made is only worth keeping once the reader has said something at it. */
    fun wanted(automatic: Boolean, label: String, note: String): Boolean =
        !automatic || label.isNotBlank() || note.isNotBlank()

    /** [chapters] in reading order. A mark whose file is not among them goes last, under no heading. */
    fun write(title: String, author: String?, chapters: List<Chapter>, marks: List<Mark>): String {
        val chapterOf = { m: Mark ->
            chapters.indexOfLast { it.fileUri == m.fileUri && it.startMs <= m.positionMs }
                .takeIf { it >= 0 }
                ?: chapters.indexOfFirst { it.fileUri == m.fileUri }.takeIf { it >= 0 }
                ?: chapters.size
        }
        val byChapter = marks.filter { wanted(it.automatic, it.label, it.note) }
            .groupBy(chapterOf).toSortedMap()
        return buildString {
            append("# ").append(oneLine(title)).append('\n')
            author?.let(::oneLine)?.takeIf { it.isNotEmpty() }?.let { append('*').append(it).append("*\n") }
            for ((index, inChapter) in byChapter) {
                append('\n')
                // A book of one chapter has nothing to tell apart, and its file's name is no heading.
                val name = chapters.getOrNull(index)?.title?.let(::oneLine).orEmpty()
                if (chapters.size > 1 && name.isNotEmpty()) append("## ").append(name).append("\n\n")
                for (m in inChapter.sortedBy { it.positionMs }) {
                    append("- **").append(clock(m.positionMs)).append("**")
                    val label = oneLine(m.label)
                    if (label.isNotEmpty()) append(' ').append(label)
                    val lines = m.note.trim().lines().map { it.trimEnd() }
                    if (lines.first().isNotEmpty()) {
                        if (label.isEmpty()) append(' ').append(lines.first()) else append("\n  ").append(lines.first())
                        // Two spaces in keeps every further line inside its own mark.
                        for (line in lines.drop(1)) append(if (line.isEmpty()) "\n" else "\n  $line")
                    }
                    append('\n')
                }
            }
        }
    }

    /** The name offered for the file: the book's, without what a file or an Obsidian link cannot hold. */
    fun fileName(title: String): String {
        val clean = title.replace(Regex("[\\\\/:*?\"<>|#^\\[\\]\\p{Cntrl}]"), " ")
            .replace(Regex("\\s+"), " ").trim().trim('.').take(80).trim()
        return clean.ifEmpty { "Notes" } + ".md"
    }

    /** Always hours, so a list of times lines up and sorts. */
    private fun clock(ms: Long): String {
        val s = ms.coerceAtLeast(0) / 1000
        return listOf(s / 3600, s % 3600 / 60, s % 60).joinToString(":") { it.toString().padStart(2, '0') }
    }

    private fun oneLine(text: String) = text.replace(Regex("\\s+"), " ").trim()
}
