package `in`.testpress.course.festive

/** The player the festive overlay sits on. Matches the ``player`` values accepted by the server. */
enum class FestivePlayer(val queryValue: String) {
    /** The app's ExoPlayer; the overlay moves above its controls while they show. */
    NATIVE("native"),

    /** Third-party players such as YouTube, whose controls the app cannot see. */
    EMBEDDED("iframe")
}
