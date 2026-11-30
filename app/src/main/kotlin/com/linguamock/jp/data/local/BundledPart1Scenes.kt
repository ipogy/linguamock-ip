package com.linguamock.jp.data.local

import com.linguamock.jp.domain.gateway.Part1PhotoAsset
import com.linguamock.jp.domain.gateway.Part1PhotoClient
import com.linguamock.jp.domain.model.Part1PhotoPolicy

/**
 * Provides bundled Part 1 photographs along with factual English visual descriptions
 * so both vision-capable and text-only LLMs can author accurate TOEIC Part 1 statements.
 */
object BundledPart1Scenes {
    private val descriptionsByFilename: Map<String, String> = mapOf(
        "photo_01_lab.jpg" to
            "An engineer wearing a blue long-sleeve button-down shirt, safety glasses, and a white " +
            "ID badge clipped to his chest pocket stands at a laboratory workbench. He holds a black " +
            "tablet in his left hand while reaching with his right hand toward the control dial on " +
            "a white digital oscilloscope. A black multimeter, a yellow multimeter, test lead cables, " +
            "plastic parts drawers, and shelves holding electronic test equipment and binders are " +
            "visible behind him.",
        "photo_02_meeting.jpg" to
            "A woman in a beige blazer and a man in a light blue button-down shirt sit across from " +
            "each other at a wooden table in a sunlit office. The woman points with her right index " +
            "finger at printed sheets displaying blue bar charts on the table, where an open silver " +
            "laptop showing bar graphs, a closed spiral notebook with a pen resting on it, and two " +
            "disposable paper coffee cups are placed. Coworkers sit at desks near large windows in " +
            "the background.",
        "photo_03_delivery.jpg" to
            "A male delivery worker wearing a bright yellow-green reflective safety vest over a dark " +
            "navy shirt and dark pants walks along a concrete sidewalk outside a red-brick warehouse " +
            "loading bay labeled LOADING BAY 3. He uses both hands to push a red two-wheeled hand " +
            "truck stacked with three large sealed brown cardboard boxes. Two white cargo delivery " +
            "vans are parked near the brick building.",
        "photo_04_cafe.jpg" to
            "Inside a sunlit cafe, a female barista in a dark apron and striped short-sleeve shirt " +
            "stands behind a wooden counter holding a white cloth as she wipes an espresso machine. " +
            "A female customer carrying a brown canvas tote bag stands in front of the counter " +
            "holding a wallet and looking upward at a three-panel chalkboard MENU for COFFEE, TEA, " +
            "and PASTRY. A glass pastry case, stacked plates, coffee grinders, potted plants, and " +
            "seated patrons at wooden tables are visible.",
        "photo_05_expo.jpg" to
            "Inside a spacious sunlit exhibition hall with tall windows and glass pillars, a man in " +
            "a dark jacket and khaki pants and a woman in a beige jacket stand between two rows of " +
            "blue upholstered folding chairs facing a wooden lectern with a microphone on a low black " +
            "stage while adjusting chair alignment. On the right beside a glass pillar stands a " +
            "metal rolling cart holding a box labeled EVENT MATERIALS and stacks of brochures.",
        "photo_06_library.jpg" to
            "Inside a sunlit library with oak bookcases and tall arched windows, a woman wearing " +
            "glasses and an olive-green cardigan reaches up with her right hand to take a blue " +
            "hardcover book from a shelf while holding two notebooks under her left arm. In the " +
            "foreground is a wooden table with a brass desk lamp, closed notebooks, and armchairs.",
        "photo_07_garden.jpg" to
            "Outdoors on a red-brick park walkway lined with green trees and curved stone planters, " +
            "a gardener wearing a straw hat, tan overalls, and soiled gloves kneels planting orange " +
            "marigolds with a hand trowel. Beside her stands a green metal wheelbarrow holding a bag " +
            "of potting soil, a burlap sack, and a galvanized watering can.",
        "photo_08_airport.jpg" to
            "Inside a bright airport concourse with floor-to-ceiling windows overlooking a parked " +
            "airplane on the tarmac, a man in a navy blazer holds the extended handle of a silver " +
            "rolling carry-on suitcase with one hand while checking a smartphone with the other. " +
            "Seated beside him on a perforated metal bench, a woman opens a folded travel brochure " +
            "with a green backpack at her feet beneath an overhead Gates 20-35 and Restrooms sign.",
        "photo_09_kitchen.jpg" to
            "Inside a stainless-steel commercial kitchen with white tiled walls, a smiling chef in a " +
            "white jacket, cap, and dark apron stands at a prep table slicing orange carrots on a " +
            "white cutting board beside three bowls of carrots. Copper pots hang from an overhead " +
            "ceiling rack, white bowls line wall shelves, and cooks work at stoves behind."
    )

    fun loadBundledAsset(cacheManager: AudioCacheManager, slotIndex: Int): Part1PhotoAsset {
        val bundledNames = cacheManager.listBundledPart1AssetNames()
        val chosen = bundledNames[slotIndex % bundledNames.size]
        val bytes = cacheManager.loadBundledPart1AssetBytes(chosen)
        return Part1PhotoAsset(
            localPathOrAssetUri = "asset://${AudioCacheManager.BUNDLED_PART1_DIR}/$chosen",
            bytes = bytes,
            mimeType = "image/jpeg",
            isAiGenerated = false,
            sceneDescriptionEn = descriptionsByFilename[chosen].orEmpty()
        )
    }
}

/**
 * [Part1PhotoClient] implementation that always serves bundled assets with pre-indexed
 * factual English scene descriptions (used when AI image generation is disabled or unavailable).
 */
class BundledPart1PhotoClient(private val cacheManager: AudioCacheManager) : Part1PhotoClient {
    override suspend fun preparePhoto(
        sessionId: String,
        slotIndex: Int,
        scenePrompt: String,
        policy: Part1PhotoPolicy,
        imageModelId: String
    ): Part1PhotoAsset = BundledPart1Scenes.loadBundledAsset(cacheManager, slotIndex)
}
