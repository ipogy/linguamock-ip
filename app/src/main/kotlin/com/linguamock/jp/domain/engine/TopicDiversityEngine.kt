package com.linguamock.jp.domain.engine

import com.linguamock.jp.domain.model.EnglishAccent
import kotlin.random.Random

/** Provides rich workplace micro-scenarios, grammar focuses, Part 7 formats, and cliché guards. */
object TopicDiversityEngine {
    const val BUNDLED_PHOTO_POOL_SIZE = 9

    private val concreteScenarios = listOf(
        "Optometry clinic eyewear lens order pickup and frame adjustment",
        "City botanical conservatory greenhouse humidity sensor upgrade",
        "Artisanal bakery wholesale sourdough oven thermostat repair",
        "Municipal ferry terminal Pier 4 stormy weather schedule detour",
        "Architecture studio large-format blueprint plotter ink shortage",
        "Corporate fitness center locker room RFID wristband rollout",
        "Hotel rooftop banquet AV projector cabling before keynote speech",
        "Commercial EV delivery fleet charging card billing dispute",
        "University bookstore semester textbook buyback extended counter hours",
        "Regional symphony orchestra donor gala seating chart revision",
        "Organic farm CSA weekly produce crate route reorganization",
        "Dental laboratory ceramic crown impression courier delay",
        "Print lifestyle magazine autumn ad layout submission extension",
        "Public aquarium habitat filtration pump scheduled night swap",
        "Coworking lounge soundproof phone booth booking timer update",
        "Sporting goods e-commerce size-exchange prepaid return portal",
        "Commercial HVAC roof unit inspection notice for Floors 6 to 9",
        "Historic community theater balcony velvet seat upholstery restoration",
        "B2B accounting SaaS hardware security token expiration alert",
        "Suburban commuter rail NFC pass tap-in gate software patch",
        "Trade expo exhibitor booth power drop and overhead banner rigging",
        "Cold-chain pharmacy vaccine fridge continuous temperature audit",
        "Interior design showroom reclaimed oak flooring sample approval",
        "Downtown bike-share station solar dock battery swap crew",
        "Law office notarized real-estate deed courier cutoff at 4:00 PM",
        "Event catering kitchen allergen-free buffet signage verification",
        "Podcast recording studio condenser mic stand shipment backorder",
        "Landscape nursery drought-tolerant maple tree transplanting quote",
        "Travel expense receipt OCR scanner mobile app pilot launch",
        "Museum shop hardcover exhibition catalog third reprint arrival",
        "Precision packaging plant conveyor belt sensor recalibration",
        "Office plaza underground parking garage transponder renewal"
    )

    private val part1ScenePrompts = listOf(
        "A technician wearing safety glasses adjusting electronic testing equipment on a modern lab workbench.",
        "Two office colleagues seated at a bright wooden conference table reviewing printed charts and a laptop.",
        "A delivery worker in a high-visibility vest pushing a hand truck stacked with boxes on a loading dock.",
        "A cafe barista wiping an espresso counter while a customer looks at a framed menu board.",
        "Event staff arranging rows of blue folding chairs facing a wooden podium inside an exhibition hall.",
        "A woman reaching upward to take a hardcover book from an oak bookshelf in a sunlit public library.",
        "A gardener in a wide-brimmed hat kneeling beside a park flower bed near a green wheelbarrow.",
        "Two travelers waiting in a sunlit airport concourse beside wheeled luggage and curved benches.",
        "A restaurant chef in white uniform slicing carrots on a stainless steel prep table under hanging pans.",
        "A pharmacist wearing a white lab coat checking prescription bottles along brightly lit shelves.",
        "A commuter standing on an outdoor train platform holding a briefcase while looking at a timetable.",
        "Two hotel receptionists in dark blazers greeting a guest with a wheeled suitcase at the lobby desk.",
        "A shop assistant hanging folded shirts onto display racks inside a bright clothing boutique.",
        "A construction engineer wearing a yellow hard hat examining folded architectural plans outdoors.",
        "A museum visitor holding an audio guide while examining a framed landscape painting on a gallery wall.",
        "A postal clerk weighing a cardboard parcel on a digital scale behind a glass service counter.",
        "Two cyclists pausing beside a waterfront boardwalk railing next to parked bicycles and harbor boats."
    )

    private val part1FocusAngles = listOf(
        "Focus on exact hand gestures and direct tool/object contact; craft distractors using wrong verbs.",
        "Focus on spatial arrangement and furniture/object placement in the room or outdoor setting.",
        "Focus on attire, accessories, or items being carried vs left resting on a surface.",
        "Include at least one passive state distractor ('are stacked', 'has been locked') for unoccupied objects."
    )

    private val part2InteractionAngles = listOf(
        "Negative question (e.g., Didn't / Haven't / Isn't) requiring a realistic indirect explanation",
        "Tag question with surprising or polite caveat response",
        "Suggestion or polite offer (Why don't we / Would you mind) with practical counter-option",
        "Embedded WH-question (Could you tell me when/where/who...) with deflecting reply ('Actually...')",
        "Choice 'A or B' question answered by choosing neither ('Actually, ...' / 'Either is fine')",
        "Statement-response prompt (declarative workplace observation + natural conversational reaction)"
    )

    private val part5GrammarCategories = listOf(
        "PART_OF_SPEECH",
        "VERB_TENSE_VOICE",
        "PREPOSITION",
        "CONJUNCTION",
        "VOCABULARY_MEANING",
        "RELATIVE_CLAUSE",
        "COLLOCATION",
        "PRONOUN",
        "COMPARISON"
    )

    private val part7DocumentFormats = listOf(
        "CHAT_THREAD",
        "INVOICE_OR_FORM",
        "NOTICE",
        "ARTICLE",
        "WEBPAGE",
        "EMAIL",
        "SCHEDULE_OR_MEMO"
    )

    fun pickDomains(count: Int, avoidTopics: List<String>, random: Random = Random.Default): List<String> {
        val avoidLower = avoidTopics.map { it.lowercase() }
        val fresh = concreteScenarios.filterNot { scenario ->
            val words = scenario.lowercase().split(' ', '-', '&').filter { it.length >= MIN_MATCH_WORD_LEN }
            avoidLower.any { prev -> words.count { w -> prev.contains(w) } >= 2 }
        }
        val pool = (if (fresh.size >= count) fresh else concreteScenarios).shuffled(random)
        return List(count) { idx -> pool[idx % pool.size] }
    }

    fun pickPart1PhotoSlots(count: Int, poolSize: Int, random: Random = Random.Default): List<Int> =
        (0 until poolSize.coerceAtLeast(1)).shuffled(random).take(count.coerceAtLeast(1))

    fun pickPart1FocusAngle(slot: Int, random: Random = Random.Default): String =
        part1FocusAngles[(slot + random.nextInt(part1FocusAngles.size)) % part1FocusAngles.size]

    fun pickPart1Scene(index: Int, random: Random = Random.Default): String =
        part1ScenePrompts[(index + random.nextInt(part1ScenePrompts.size)) % part1ScenePrompts.size]

    fun pickPart2Interactions(count: Int, random: Random = Random.Default): List<String> {
        val shuffled = part2InteractionAngles.shuffled(random)
        return List(count) { idx -> shuffled[idx % shuffled.size] }
    }

    fun pickPart5Categories(count: Int, random: Random = Random.Default): List<String> {
        val shuffled = part5GrammarCategories.shuffled(random)
        return List(count) { idx -> shuffled[idx % shuffled.size] }
    }

    fun pickPart7Format(index: Int, random: Random = Random.Default): String =
        part7DocumentFormats[(index + random.nextInt(part7DocumentFormats.size)) % part7DocumentFormats.size]

    fun balancedAccents(count: Int, random: Random = Random.Default): List<EnglishAccent> {
        val base = EnglishAccent.entries.shuffled(random)
        return List(count) { idx -> base[idx % base.size] }
    }

    fun freshSeedTag(random: Random = Random.Default): Int = random.nextInt(MIN_SEED, MAX_SEED)

    private const val MIN_MATCH_WORD_LEN = 5
    private const val MIN_SEED = 100_000
    private const val MAX_SEED = 999_999
}
