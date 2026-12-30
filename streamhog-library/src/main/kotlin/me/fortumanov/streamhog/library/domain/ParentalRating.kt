package me.fortumanov.streamhog.library.domain

/** The [age] is also saved with the movie or TV show, so changing it needs a migration for the existing ones. */
enum class ParentalRating(val label: String, val age: Int) {
    G("G", 0),
    TV_Y("TV-Y", 0),
    TV_G("TV-G", 0),
    TV_Y7("TV-Y7", 7),
    TV_Y7_FV("TV-Y7-FV", 7),
    PG("PG", 10),
    TV_PG("TV-PG", 10),
    PG_13("PG-13", 13),
    TV_14("TV-14", 14),
    R("R", 17),
    TV_MA("TV-MA", 17),
    NC_17("NC-17", 18),
    X("X", 18);

    companion object {

        fun fromLabel(label: String?): ParentalRating? =
            entries.firstOrNull { it.label.equals(label?.trim(), ignoreCase = true) }
    }
}
