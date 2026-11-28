package com.example.data.local

enum class StickyNoteColor(val displayName: String, val index: Int) {
    YELLOW("Pastel Sarı", 0),
    LAVENDER("Yumuşak Lavanta", 1),
    PINK("Pastel Pembe", 2),
    BLUE("Açık Mavi", 3),
    MINT("Nane Yeşili", 4);

    companion object {
        fun fromIndex(index: Int): StickyNoteColor =
            entries.firstOrNull { it.index == index } ?: YELLOW
    }
}

typealias WordEntity = Word
