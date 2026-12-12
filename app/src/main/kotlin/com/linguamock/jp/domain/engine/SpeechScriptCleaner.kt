package com.linguamock.jp.domain.engine

/**
 * TTS に渡す直前に、行頭の話者ラベルだけを取り除く。
 *
 * 生成モデルが「Man: …」「Woman: …」のような朗読用でないラベルを混ぜた場合でも、
 * 音声として読み上げられないようにするための最後の防波堤。
 * 画面表示用のテキストは変更しない。
 */
object SpeechScriptCleaner {
    private val SPEAKER_LABEL = Regex(
        """^\s*(?:MAN|WOMAN|M|W|NARRATOR|SPEAKER\s*\d*|SPEAKER_[A-Za-z0-9]+|QUESTION|ANSWER|S\d+)\s*[:：]\s*""",
        RegexOption.IGNORE_CASE
    )

    fun clean(text: String): String = text
        .lines()
        .map { SPEAKER_LABEL.replace(it, "") }
        .filter { it.isNotBlank() }
        .joinToString("\n")
        .trim()

    fun containsSpeakerLabel(text: String): Boolean = text.lines().any { SPEAKER_LABEL.containsMatchIn(it) }
}
