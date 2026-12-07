package eu.kanade.tachiyomi.extension.all.nhentainet

import eu.kanade.tachiyomi.source.model.Filter

class SortFilter : Filter.Select<String>(
    "Sort",
    arrayOf("Popular", "Popular today", "Popular week", "Popular month", "Latest"),
) {
    val query get() = SORTS[state]

    companion object {
        const val POPULAR = "popular"
        const val DATE = "date"

        private val SORTS = arrayOf(
            POPULAR,
            "popular-today",
            "popular-week",
            "popular-month",
            DATE,
        )
    }
}

class LanguageFilter : Filter.Select<String>("Language", arrayOf("All") + LANGUAGES) {
    val query: String? get() = LANGUAGES.getOrNull(state - 1)?.let {
        if (' ' in it) "language:\"$it\"" else "language:$it"
    }

    private companion object {
        // Every language tag the API currently exposes.
        val LANGUAGES = arrayOf(
            "arabic",
            "chinese",
            "czech",
            "english",
            "greek",
            "hebrew",
            "japanese",
            "khmer",
            "romanian",
            "textless",
            "textless narrative",
            "translated",
            "turkish",
            "ukrainian",
        )
    }
}

class CategoryFilter : Filter.Select<String>(
    "Category",
    arrayOf("All", "Doujinshi", "Manga", "Misc"),
) {
    val query: String? get() = CATEGORIES.getOrNull(state - 1)?.let { "category:$it" }

    private companion object {
        val CATEGORIES = arrayOf("doujinshi", "manga", "misc")
    }
}
