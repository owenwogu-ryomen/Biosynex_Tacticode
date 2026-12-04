package com.example.morse

/**
 * Pure Kotlin International Morse Code engine supporting encoding, decoding,
 * input validation, prefix matching, and vibration timing schedule generation.
 */
object MorseEngine {

    const val DOT = '.'
    const val DASH = '-'
    const val WORD_SEPARATOR = "/"

    val CHAR_TO_MORSE: Map<Char, String> = linkedMapOf(
        'A' to ".-",
        'B' to "-...",
        'C' to "-.-.",
        'D' to "-..",
        'E' to ".",
        'F' to "..-.",
        'G' to "--.",
        'H' to "....",
        'I' to "..",
        'J' to ".---",
        'K' to "-.-",
        'L' to ".-..",
        'M' to "--",
        'N' to "-.",
        'O' to "---",
        'P' to ".--.",
        'Q' to "--.-",
        'R' to ".-.",
        'S' to "...",
        'T' to "-",
        'U' to "..-",
        'V' to "...-",
        'W' to ".--",
        'X' to "-..-",
        'Y' to "-.--",
        'Z' to "--..",
        '0' to "-----",
        '1' to ".----",
        '2' to "..---",
        '3' to "...--",
        '4' to "....-",
        '5' to ".....",
        '6' to "-....",
        '7' to "--...",
        '8' to "---..",
        '9' to "----."
    )

    val MORSE_TO_CHAR: Map<String, Char> = CHAR_TO_MORSE.entries.associate { (ch, code) -> code to ch }

    private val ALL_MORSE_CODES: Set<String> = CHAR_TO_MORSE.values.toSet()

    data class MorseToken(
        val originalChar: Char,
        val code: String,
        val isWordSeparator: Boolean = false
    )

    data class EncodeResult(
        val morseCode: String,
        val tokens: List<MorseToken>,
        val unsupportedChars: List<Char>,
        val isValid: Boolean
    )

    data class DecodeToken(
        val rawCode: String,
        val decodedChar: Char?,
        val isWordSeparator: Boolean = false,
        val isValid: Boolean = true
    )

    data class DecodeResult(
        val decodedText: String,
        val tokens: List<DecodeToken>,
        val invalidTokens: List<String>,
        val hasUnsupportedSymbols: Boolean,
        val isValid: Boolean
    )

    enum class SignalElementType {
        DOT,
        DASH,
        WORD_GAP
    }

    data class SignalElement(
        val index: Int,
        val type: SignalElementType,
        val tokenIndex: Int,
        val characterLabel: String? = null,
        val isTokenValid: Boolean = true
    )

    data class VibrationStep(
        val isVibrating: Boolean,
        val durationMs: Long,
        val symbol: Char? = null,
        val characterLabel: String? = null,
        val signalIndex: Int = -1,
        val completedCount: Int = 0
    )

    /**
     * Converts plain text (letters A-Z, digits 0-9, whitespace) into International Morse Code.
     * Unsupported characters are collected in [EncodeResult.unsupportedChars] and skipped from output.
     */
    fun encode(input: String): EncodeResult {
        if (input.isBlank()) {
            return EncodeResult(
                morseCode = "",
                tokens = emptyList(),
                unsupportedChars = emptyList(),
                isValid = false
            )
        }

        val normalizedWords = input.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val unsupported = LinkedHashSet<Char>()
        val tokens = mutableListOf<MorseToken>()
        val wordStrings = mutableListOf<String>()

        for (word in normalizedWords) {
            val encodedChars = mutableListOf<String>()
            for (rawChar in word) {
                val upper = rawChar.uppercaseChar()
                val code = CHAR_TO_MORSE[upper]
                if (code != null) {
                    encodedChars.add(code)
                    tokens.add(MorseToken(originalChar = upper, code = code))
                } else {
                    unsupported.add(rawChar)
                }
            }
            if (encodedChars.isNotEmpty()) {
                if (wordStrings.isNotEmpty()) {
                    tokens.add(MorseToken(originalChar = ' ', code = WORD_SEPARATOR, isWordSeparator = true))
                }
                wordStrings.add(encodedChars.joinToString(" "))
            }
        }

        val formattedMorse = wordStrings.joinToString(" $WORD_SEPARATOR ")
        return EncodeResult(
            morseCode = formattedMorse,
            tokens = tokens,
            unsupportedChars = unsupported.toList(),
            isValid = formattedMorse.isNotEmpty() && unsupported.isEmpty()
        )
    }

    /**
     * Normalizes visual Morse glyphs (•, —, –) into canonical ASCII (., -) before decoding.
     */
    fun normalizeMorseInput(rawInput: String): String {
        return rawInput
            .replace('•', DOT)
            .replace('·', DOT)
            .replace('—', DASH)
            .replace('–', DASH)
            .replace('−', DASH)
    }

    /**
     * Decodes a Morse sequence (tokens separated by spaces, words separated by '/') into text.
     * Unknown sequences and non-Morse characters are flagged in the returned [DecodeResult].
     */
    fun decode(rawInput: String): DecodeResult {
        val normalized = normalizeMorseInput(rawInput).trim()
        if (normalized.isEmpty()) {
            return DecodeResult(
                decodedText = "",
                tokens = emptyList(),
                invalidTokens = emptyList(),
                hasUnsupportedSymbols = false,
                isValid = false
            )
        }

        val hasUnsupportedSymbols = normalized.any { ch ->
            ch != DOT && ch != DASH && ch != '/' && !ch.isWhitespace()
        }

        val rawParts = normalized.split(Regex("\\s+")).filter { it.isNotEmpty() }
        val tokens = mutableListOf<DecodeToken>()
        val invalidTokens = mutableListOf<String>()
        val textBuilder = StringBuilder()
        var lastWasSpace = true

        for (part in rawParts) {
            if (part == WORD_SEPARATOR) {
                if (!lastWasSpace && textBuilder.isNotEmpty()) {
                    textBuilder.append(' ')
                    tokens.add(DecodeToken(rawCode = WORD_SEPARATOR, decodedChar = ' ', isWordSeparator = true, isValid = true))
                    lastWasSpace = true
                }
            } else if (part.contains('/')) {
                // Handle attached slashes like ".../---" by splitting around '/'
                val subParts = part.split('/')
                subParts.forEachIndexed { idx, sub ->
                    if (sub.isNotEmpty()) {
                        val decoded = MORSE_TO_CHAR[sub]
                        if (decoded != null) {
                            textBuilder.append(decoded)
                            tokens.add(DecodeToken(rawCode = sub, decodedChar = decoded, isValid = true))
                        } else {
                            textBuilder.append('?')
                            invalidTokens.add(sub)
                            tokens.add(DecodeToken(rawCode = sub, decodedChar = null, isValid = false))
                        }
                        lastWasSpace = false
                    }
                    if (idx < subParts.lastIndex && !lastWasSpace && textBuilder.isNotEmpty()) {
                        textBuilder.append(' ')
                        tokens.add(DecodeToken(rawCode = WORD_SEPARATOR, decodedChar = ' ', isWordSeparator = true, isValid = true))
                        lastWasSpace = true
                    }
                }
            } else {
                val decoded = MORSE_TO_CHAR[part]
                if (decoded != null) {
                    textBuilder.append(decoded)
                    tokens.add(DecodeToken(rawCode = part, decodedChar = decoded, isValid = true))
                } else {
                    textBuilder.append('?')
                    invalidTokens.add(part)
                    tokens.add(DecodeToken(rawCode = part, decodedChar = null, isValid = false))
                }
                lastWasSpace = false
            }
        }

        val decodedText = textBuilder.toString().trimEnd()
        val isValid = decodedText.isNotEmpty() && invalidTokens.isEmpty() && !hasUnsupportedSymbols

        return DecodeResult(
            decodedText = decodedText,
            tokens = tokens,
            invalidTokens = invalidTokens,
            hasUnsupportedSymbols = hasUnsupportedSymbols,
            isValid = isValid
        )
    }

    /**
     * Looks up a single Morse symbol sequence (e.g. ".-") and returns the matching character, or null.
     */
    fun lookupCharacter(code: String): Char? {
        return MORSE_TO_CHAR[normalizeMorseInput(code).trim()]
    }

    /**
     * Returns true if [partialCode] is either a complete valid Morse code or a prefix of one.
     * Used for real-time input validation on the touchscreen keyer.
     */
    fun isValidPrefix(partialCode: String): Boolean {
        val normalized = normalizeMorseInput(partialCode).trim()
        if (normalized.isEmpty()) return true
        return ALL_MORSE_CODES.any { it.startsWith(normalized) }
    }

    /**
     * Formats dots and dashes using crisp visual glyphs (• and —) for UI display.
     */
    fun toDisplaySymbols(morseCode: String): String {
        return morseCode
            .replace(DOT, '•')
            .replace(DASH, '—')
    }

    /**
     * Extracts an ordered list of visual signal elements (dots, dashes, word separators)
     * from a Morse string for real-time signal monitoring.
     */
    fun extractSignalElements(morseCode: String): List<SignalElement> {
        val normalized = normalizeMorseInput(morseCode).trim()
        if (normalized.isEmpty()) return emptyList()

        val rawParts = normalized.split(Regex("\\s+")).filter { it.isNotEmpty() }
        val elements = mutableListOf<SignalElement>()
        var elementIndex = 0
        var tokenIndex = 0

        for (part in rawParts) {
            if (part == WORD_SEPARATOR) {
                elements.add(
                    SignalElement(
                        index = elementIndex++,
                        type = SignalElementType.WORD_GAP,
                        tokenIndex = tokenIndex++,
                        characterLabel = WORD_SEPARATOR,
                        isTokenValid = true
                    )
                )
            } else if (part.contains('/')) {
                val subParts = part.split('/')
                subParts.forEachIndexed { subIdx, sub ->
                    if (sub.isNotEmpty()) {
                        val decoded = MORSE_TO_CHAR[sub]
                        val isValid = decoded != null
                        val label = decoded?.toString() ?: "?"
                        val symbols = sub.filter { it == DOT || it == DASH }
                        val currentToken = tokenIndex++
                        symbols.forEach { sym ->
                            elements.add(
                                SignalElement(
                                    index = elementIndex++,
                                    type = if (sym == DOT) SignalElementType.DOT else SignalElementType.DASH,
                                    tokenIndex = currentToken,
                                    characterLabel = label,
                                    isTokenValid = isValid
                                )
                            )
                        }
                    }
                    if (subIdx < subParts.lastIndex) {
                        elements.add(
                            SignalElement(
                                index = elementIndex++,
                                type = SignalElementType.WORD_GAP,
                                tokenIndex = tokenIndex++,
                                characterLabel = WORD_SEPARATOR,
                                isTokenValid = true
                            )
                        )
                    }
                }
            } else {
                val decoded = MORSE_TO_CHAR[part]
                val isValid = decoded != null
                val label = decoded?.toString() ?: "?"
                val symbols = part.filter { it == DOT || it == DASH }
                val currentToken = tokenIndex++
                symbols.forEach { sym ->
                    elements.add(
                        SignalElement(
                            index = elementIndex++,
                            type = if (sym == DOT) SignalElementType.DOT else SignalElementType.DASH,
                            tokenIndex = currentToken,
                            characterLabel = label,
                            isTokenValid = isValid
                        )
                    )
                }
            }
        }

        return elements
    }

    /**
     * Builds an ITU-compliant vibration & pause schedule from a Morse string.
     * - Dot: 1 unit ON
     * - Dash: 3 units ON
     * - Intra-character gap: 1 unit OFF
     * - Inter-character gap: 3 units OFF
     * - Word gap (/): 7 units OFF
     */
    fun buildVibrationSteps(morseCode: String, unitMs: Long): List<VibrationStep> {
        val normalized = normalizeMorseInput(morseCode).trim()
        if (normalized.isEmpty() || unitMs <= 0L) return emptyList()

        val elements = extractSignalElements(normalized)
        if (elements.isEmpty()) return emptyList()

        val steps = mutableListOf<VibrationStep>()

        elements.forEachIndexed { idx, element ->
            val next = elements.getOrNull(idx + 1)
            when (element.type) {
                SignalElementType.WORD_GAP -> {
                    if (steps.isNotEmpty() && !steps.last().isVibrating) {
                        steps.removeAt(steps.lastIndex)
                    }
                    if (steps.isNotEmpty() && next != null) {
                        steps.add(
                            VibrationStep(
                                isVibrating = false,
                                durationMs = unitMs * 7,
                                symbol = '/',
                                characterLabel = WORD_SEPARATOR,
                                signalIndex = element.index,
                                completedCount = element.index + 1
                            )
                        )
                    }
                }
                SignalElementType.DOT, SignalElementType.DASH -> {
                    val symbolChar = if (element.type == SignalElementType.DOT) DOT else DASH
                    val onDuration = if (element.type == SignalElementType.DOT) unitMs else unitMs * 3
                    steps.add(
                        VibrationStep(
                            isVibrating = true,
                            durationMs = onDuration,
                            symbol = symbolChar,
                            characterLabel = element.characterLabel,
                            signalIndex = element.index,
                            completedCount = element.index
                        )
                    )

                    if (next != null) {
                        val gapDuration = if (next.tokenIndex == element.tokenIndex) {
                            unitMs
                        } else {
                            unitMs * 3
                        }
                        steps.add(
                            VibrationStep(
                                isVibrating = false,
                                durationMs = gapDuration,
                                characterLabel = element.characterLabel,
                                signalIndex = -1,
                                completedCount = element.index + 1
                            )
                        )
                    }
                }
            }
        }

        while (steps.isNotEmpty() && !steps.last().isVibrating) {
            steps.removeAt(steps.lastIndex)
        }

        return steps
    }
}
