package app.plainwright.focus.model

/** Lengths under a name, to go back to with one tap. */
data class Kept(val name: String, val lengths: Lengths) {
    companion object {
        const val MOST = 12

        fun format(list: List<Kept>): String = list.joinToString("\n") { (name, l) -> "${l.focus} ${l.short} ${l.long} ${l.rounds} $name" }

        /** Never throws: a line that doesn't make sense is left out. */
        fun parse(text: String?): List<Kept> = text.orEmpty().lines().mapNotNull { line ->
            val parts = line.split(' ', limit = 5)
            val numbers = parts.take(4).mapNotNull(String::toIntOrNull)
            if (numbers.size < 4 || parts.getOrNull(4).isNullOrBlank()) null
            else Kept(parts[4], Lengths(numbers[0], numbers[1], numbers[2], numbers[3]).checked())
        }
    }
}
