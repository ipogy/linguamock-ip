package com.linguamock.jp.data.remote.gemini

import com.linguamock.jp.domain.engine.Part7SetSpec
import com.linguamock.jp.domain.engine.TopicDiversityEngine
import com.linguamock.jp.domain.model.DifficultyTier
import com.linguamock.jp.domain.model.EnglishAccent
import com.linguamock.jp.domain.model.ExamQuestion

/** Tailored, entropy-seeded prompt templates for each TOEIC Part and optional Solver verification. */
object GeminiPromptFactory {
    private const val CLICHE_GUARD =
        "NEVER reuse generic textbook clichés such as 'Alvarez', 'Henderson', 'Sarah Jenkins', " +
            "'quarterly budget review', 'annual conference budget', 'Ms. Garcia will review', or " +
            "'Where is the conference room'. Invent fresh person names, industries, and specific facts."

    val systemInstruction: String = """
        You are an expert psychometric test writer specializing in TOEIC Listening & Reading IP Online (CAT) assessments.
        Rules:
        1. Output strict JSON matching the requested schema only.
        2. Every question must have exactly ONE unambiguously correct answer.
        3. Distractors must look plausible to learners yet remain clearly incorrect upon careful verification.
        4. All Japanese translations and explanations must be natural, accurate, and concise for Japanese learners.
        5. Never include choice prefixes like "(A)" inside textEn fields.
        6. Prioritize novelty and situational variety across sets. $CLICHE_GUARD
        7. NEVER mention choice letters like "(A)", "(B)", "(C)", "(D)" or "選択肢A" inside explanationJa,
           distractorNotesJa, noteJa, or distractorReasonJa, because option order is shuffled after generation;
           always quote the option's actual English words instead.
    """.trimIndent()

    fun part1SceneIdeasPrompt(count: Int, avoidTopics: List<String> = emptyList()): String {
        val seed = TopicDiversityEngine.freshSeedTag()
        return """
            Invent $count completely distinct, realistic, candid TOEIC Part 1 photograph scene descriptions [Variation #$seed].
            Requirements for maximum variety:
            - Cover completely different settings across the $count scenes (mix indoor retail/hospitality, outdoor street/transit/park, office/workshop/facility, and single-person vs multi-person or unoccupied object scenes).
            - Each description must be 22-38 English words specifying concrete visible elements ONLY: posture/hand actions, clothing, 2-3 prominent physical objects, and background setting.
            - Do NOT include readable signage text, brand names, watermarks, or abstract emotions.
            - Avoid repeating these recent scenes/topics: ${formatAvoidList(avoidTopics)}.
            - $CLICHE_GUARD
        """.trimIndent()
    }

    fun part1PhotoPrompt(
        accent: EnglishAccent,
        tier: DifficultyTier,
        sceneDescriptionEn: String = "",
        focusAngle: String = TopicDiversityEngine.pickPart1FocusAngle(0),
        avoidTopics: List<String> = emptyList(),
        isAiGenerated: Boolean = false
    ): String {
        val seed = TopicDiversityEngine.freshSeedTag()
        val sceneBlock = when {
            sceneDescriptionEn.isNotBlank() && isAiGenerated ->
                "Intended photographic scene blueprint " +
                    "(if image is attached, verify visually and describe ONLY undeniable visible actions/objects):\n" +
                    "$sceneDescriptionEn\n"
            sceneDescriptionEn.isNotBlank() ->
                "Scene reference (use ONLY visibly confirmed details described below):\n$sceneDescriptionEn\n"
            else -> "Examine the attached photograph carefully.\n"
        }
        return """
            Create 1 TOEIC Part 1 photo description question based strictly on the scene [Variation #$seed].
            $sceneBlock
            Visual observation angle: $focusAngle
            Target difficulty: ${tier.titleEn} (${tier.cefrRange}).
            Assigned narrator accent: ${accent.code}.
            Avoid repeating these recent statements/topics: ${formatAvoidList(avoidTopics)}.
            Strict constraints:
            - The 1 correct statement must describe ONLY actions or visible states that are 100% undeniably visible.
            - The 3 distractors must clearly contradict the scene (wrong action, absent object, wrong location, or sound-alike verb).
            - Keep each spoken statement natural and concise (6-13 words).
        """.trimIndent()
    }

    fun part2BatchPrompt(
        count: Int,
        tier: DifficultyTier,
        accents: List<EnglishAccent>,
        avoidTopics: List<String>
    ): String {
        val seed = TopicDiversityEngine.freshSeedTag()
        val domains = TopicDiversityEngine.pickDomains(count, avoidTopics)
        val interactions = TopicDiversityEngine.pickPart2Interactions(count)
        return """
            Generate $count distinct TOEIC Part 2 question-response items (3 choices: A, B, C) [Variation #$seed].
            Target difficulty: ${tier.titleEn} (${tier.cefrRange}).
            Assign a DIFFERENT micro-scenario to each item: ${domains.joinToString(" | ")}.
            Required question-type mix across items: ${interactions.joinToString(" | ")}.
            Accent rotation preference: ${accents.joinToString { it.code }}.
            Avoid repeating recent items: ${formatAvoidList(avoidTopics)}.
            promptEn must be the spoken question only. Never prefix it with speaker labels or role tags such as "Man:", "Woman:", "M:" or "W:" (the text is read aloud verbatim).
            Do not include option labels in textEn. $CLICHE_GUARD
        """.trimIndent()
    }

    fun part3SetPrompt(
        tier: DifficultyTier,
        domain: String,
        speakerAAccent: EnglishAccent,
        speakerBAccent: EnglishAccent,
        includeGraphic: Boolean,
        avoidTopics: List<String>
    ): String {
        val seed = TopicDiversityEngine.freshSeedTag()
        return """
            Generate 1 TOEIC Part 3 conversation set (2 speakers, 6-12 turns, 3 questions with 4 choices each) [Variation #$seed].
            Target difficulty: ${tier.titleEn} (${tier.cefrRange}).
            Specific scenario to depict: $domain.
            Speakers: SPEAKER_A (${speakerAAccent.code}) and SPEAKER_B (${speakerBAccent.code}), clearly distinct roles and genders.
            hasGraphic must be $includeGraphic.
            ${if (includeGraphic) {
            "Include a compact graphic table (3-5 rows) and make 1 question GRAPHIC_SYNTHESIS requiring cross-referencing spoken clues with the table."
        } else {
            "Set graphic to null."
        }}
            If using INTENTION_QUOTE, quote the speaker's exact words verbatim.
            Never put speaker labels, role names or speaker IDs inside turns[].textEn (the text is read aloud verbatim).
            Avoid repeating these recent topics: ${formatAvoidList(avoidTopics)}.
        """.trimIndent()
    }

    fun part4SetPrompt(
        tier: DifficultyTier,
        domain: String,
        accent: EnglishAccent,
        includeGraphic: Boolean,
        avoidTopics: List<String>
    ): String {
        val seed = TopicDiversityEngine.freshSeedTag()
        return """
            Generate 1 TOEIC Part 4 short talk/announcement monologue set (1 speaker, 3-7 segments, 3 questions with 4 choices each) [Variation #$seed].
            Target difficulty: ${tier.titleEn} (${tier.cefrRange}).
            Specific talk scenario: $domain. Speaker accent: ${accent.code}.
            hasGraphic must be $includeGraphic.
            ${if (includeGraphic) {
            "Include a compact graphic table (3-5 rows) and make 1 question GRAPHIC_SYNTHESIS."
        } else {
            "Set graphic to null."
        }}
            Avoid repeating these recent topics: ${formatAvoidList(avoidTopics)}.
            Never put speaker labels or role names inside segments[].textEn (the text is read aloud verbatim).
        """.trimIndent()
    }

    fun part5BatchPrompt(
        count: Int,
        tier: DifficultyTier,
        grammarCategories: List<String>,
        domains: List<String>,
        avoidTopics: List<String> = emptyList()
    ): String {
        val seed = TopicDiversityEngine.freshSeedTag()
        return """
            Generate $count diverse TOEIC Part 5 incomplete sentence items [Variation #$seed].
            Target difficulty: ${tier.titleEn} (${tier.cefrRange}).
            Grammar focuses across items (1 per item): ${grammarCategories.joinToString()}.
            Distinct industry scenario per item: ${domains.joinToString(" | ")}.
            Avoid repeating these recent items/words: ${formatAvoidList(avoidTopics)}.
            Constraints:
            - Make every sentence depict a completely different industry, subject person name, and verb.
            - sentenceWithBlankEn must contain the exact blank token '-------' ONCE.
            - For PART_OF_SPEECH items, provide 4 word forms from the same root.
            - Explain why each of the other 3 options fails in distractorNotesJa.
            - $CLICHE_GUARD
        """.trimIndent()
    }

    fun part6SetPrompt(tier: DifficultyTier, domain: String, avoidTopics: List<String>): String {
        val seed = TopicDiversityEngine.freshSeedTag()
        return """
            Generate 1 TOEIC Part 6 text-completion passage with exactly 4 blanks ([1], [2], [3], [4]) and 4 questions [Variation #$seed].
            Target difficulty: ${tier.titleEn} (${tier.cefrRange}).
            Specific passage scenario: $domain.
            Constraints:
            - passageWithMarkersEn must contain [1], [2], [3], [4] in ascending order, each appearing ONCE.
            - Make exactly 1 question SENTENCE_INSERTION (full sentence options) unambiguously resolved by discourse markers/pronouns.
            - Avoid repeating these recent topics: ${formatAvoidList(avoidTopics)}.
        """.trimIndent()
    }

    fun part7SetPrompt(
        spec: Part7SetSpec,
        tier: DifficultyTier,
        domain: String,
        avoidTopics: List<String>,
        preferredDocFormat: String = TopicDiversityEngine.pickPart7Format(0)
    ): String {
        val seed = TopicDiversityEngine.freshSeedTag()
        return """
            Generate 1 TOEIC Part 7 reading comprehension set [Variation #$seed].
            passageSetType: ${spec.passageSetType} (${spec.passageCount} document(s), ${spec.questionCount} questions).
            Target difficulty: ${tier.titleEn} (${tier.cefrRange}).
            Specific scenario: $domain.
            Primary document format (docType): use $preferredDocFormat (for multi-passage sets, pair complementary types such as EMAIL + INVOICE_OR_FORM or WEBPAGE + CHAT_THREAD).
            Constraints:
            - ${if (spec.passageCount >= 2) {
            "Include at least 1 CROSS_DOCUMENT question that requires combining facts across documents."
        } else {
            "Include paraphrased DETAIL, PURPOSE, or INFERENCE questions."
        }}
            - Correct choices must paraphrase rather than copy exact phrases verbatim.
            - Provide exact evidenceQuoteEn substring from document[evidenceDocIndex].
            - Only add [1] [2] [3] [4] markers to bodyTextEn if a SENTENCE_INSERTION question is included.
            - Avoid repeating these recent topics: ${formatAvoidList(avoidTopics)}.
        """.trimIndent()
    }

    fun solverValidationPrompt(question: ExamQuestion): String {
        val passageContext = if (question.passages.isNotEmpty()) {
            question.passages.joinToString("\n\n") { "${it.docLabel}\n${it.bodyTextEn}" }
        } else if (question.listeningTurns.isNotEmpty()) {
            question.listeningTurns.joinToString("\n") { "${it.speakerId}: ${it.textEn}" }
        } else {
            ""
        }
        val choicesText = question.options.mapIndexed { idx, opt ->
            "[$idx] (${opt.label}) ${opt.textEn}"
        }.joinToString("\n")

        return """
            Solve this TOEIC question independently without hints. Verify whether exactly ONE option is unambiguously correct.
            Context:
            $passageContext

            Question: ${question.promptEn}
            Options:
            $choicesText
        """.trimIndent()
    }

    private fun formatAvoidList(avoidTopics: List<String>): String =
        avoidTopics.take(MAX_AVOID_ITEMS).ifEmpty { listOf("None") }.joinToString(" | ")

    private const val MAX_AVOID_ITEMS = 12
}
