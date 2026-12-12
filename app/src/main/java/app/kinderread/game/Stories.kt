package app.kinderread.game

/**
 * A story the child plays chapter by chapter. Each chapter is one mission, in the order
 * trace the letters, read the words, then build the words, so every story practises one
 * set of sounds from writing to reading to spelling.
 */
data class Story(
    val id: String,
    val title: String,
    val emoji: String,
    /** Read aloud when the story opens. */
    val intro: String,
    /** Read aloud at the balloon party when the last chapter is done. */
    val ending: String,
    val chapters: List<Mission>,
)

/** Where the child is in one story, worked out from the stars they already have. */
data class StoryProgress(val story: Story, val stars: Map<String, Int>) {
    fun isDone(mission: Mission): Boolean = (stars[mission.id] ?: 0) > 0
    val doneCount: Int get() = story.chapters.count(::isDone)
    val complete: Boolean get() = doneCount == story.chapters.size

    /** The first chapter not played yet, or null once the story is complete. */
    val nextChapter: Mission? get() = story.chapters.firstOrNull { !isDone(it) }

    /** A chapter can be played once every chapter before it is done. Done chapters can be replayed. */
    fun isUnlocked(mission: Mission): Boolean {
        val index = story.chapters.indexOf(mission)
        return index >= 0 && story.chapters.take(index).all(::isDone)
    }
}

object Stories {

    private fun chapters(vararg ids: String): List<Mission> =
        ids.map { id -> requireNotNull(Missions.byId(id)) { "No mission $id" } }

    val all: List<Story> = listOf(
        Story(
            id = "busy-day", title = "Busy rescue day", emoji = "🚒",
            intro = "It's a busy day for the Rescue Crew! Bolt and Tank need your help. Let's go!",
            ending = "Hooray! The fire is out, the kitten is safe, and the sheep can cross the bridge. Pop the balloons!",
            chapters = chapters("power-hose", "kitten-tree", "broken-bridge"),
        ),
        Story(
            id = "farm-trouble", title = "Trouble on the farm", emoji = "🚜",
            intro = "Uh oh, there's trouble on the farm! Pepper and Pip need your help.",
            ending = "You did it! The tractor runs, the piglets are home, and the seal is safe. Pop the balloons!",
            chapters = chapters("power-tractor", "piglets-loose", "leaky-boat"),
        ),
        Story(
            id = "rock-slide", title = "Rocks on the road", emoji = "🚧",
            intro = "Rocks fell on the road to the woods! Tank and Pepper need your help.",
            ending = "Super job! The road is clear, the fox is free, and the cow is back home. Pop the balloons!",
            chapters = chapters("power-claw", "fox-log", "fallen-fence"),
        ),
        Story(
            id = "stormy-night", title = "The stormy night", emoji = "⛈️",
            intro = "A big storm is coming tonight! Ziggy and Bolt need your help.",
            ending = "The storm is over! The puppy is found, the hen is safe, and the owl is down. Pop the balloons!",
            chapters = chapters("power-light", "hen-storm", "broken-ladder"),
        ),
        Story(
            id = "sea-and-sky", title = "Sea and sky", emoji = "🌊",
            intro = "Animals need help at sea and in the sky! Pip and Ziggy are ready. Are you?",
            ending = "You saved them all! You are a super rescue reader! Pop the balloons!",
            chapters = chapters("power-motor", "duck-net", "landing-pad"),
        ),
    )

    fun byId(id: String): Story? = all.firstOrNull { it.id == id }

    /** The story a mission belongs to. Every mission is in exactly one story. */
    fun storyOf(mission: Mission): Story? = all.firstOrNull { mission in it.chapters }

    /** The first story is always open; each next story opens when the one before it is complete. */
    fun isUnlocked(story: Story, stars: Map<String, Int>): Boolean {
        val index = all.indexOf(story)
        return index >= 0 && all.take(index).all { StoryProgress(it, stars).complete }
    }

    /** The chapter after [mission] in its story, or null if it was the last one. */
    fun chapterAfter(mission: Mission): Mission? {
        val chapters = storyOf(mission)?.chapters ?: return null
        return chapters.getOrNull(chapters.indexOf(mission) + 1)
    }

    /**
     * Whether finishing [mission] earns the story's balloon party: when its story is completed
     * for the first time (chapters may have been played in any order before story mode), and
     * whenever the story's last chapter is played again.
     */
    fun earnsParty(mission: Mission, starsBefore: Map<String, Int>, starsAfter: Map<String, Int>): Boolean {
        val story = storyOf(mission) ?: return false
        if (!StoryProgress(story, starsAfter).complete) return false
        return !StoryProgress(story, starsBefore).complete || mission == story.chapters.last()
    }

    /** The story after [story], or null if it was the last one. */
    fun storyAfter(story: Story): Story? = all.getOrNull(all.indexOf(story) + 1)
}
