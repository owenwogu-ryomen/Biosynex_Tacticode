package com.example

import com.example.morse.MorseEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MorseEngineTest {

    @Test
    fun encode_standardTextAndNumbers_returnsValidMorse() {
        val result = MorseEngine.encode("SOS 2026")
        assertTrue(result.isValid)
        assertTrue(result.unsupportedChars.isEmpty())
        assertEquals("... --- ... / ..--- ----- ..--- -....", result.morseCode)
    }

    @Test
    fun encode_withUnsupportedChars_flagsUnsupportedAndEncodesValid() {
        val result = MorseEngine.encode("HI! @")
        assertFalse(result.isValid)
        assertEquals(listOf('!', '@'), result.unsupportedChars)
        assertEquals(".... ..", result.morseCode)
    }

    @Test
    fun encode_blankInput_returnsInvalidEmptyResult() {
        val result = MorseEngine.encode("   ")
        assertFalse(result.isValid)
        assertEquals("", result.morseCode)
    }

    @Test
    fun decode_validMorseAndVisualGlyphs_returnsDecodedText() {
        val asciiResult = MorseEngine.decode(".... . .-.. .-.. --- / .-- --- .-. .-.. -..")
        assertTrue(asciiResult.isValid)
        assertEquals("HELLO WORLD", asciiResult.decodedText)
        assertTrue(asciiResult.invalidTokens.isEmpty())

        val glyphResult = MorseEngine.decode("••• ——— •••")
        assertTrue(glyphResult.isValid)
        assertEquals("SOS", glyphResult.decodedText)
    }

    @Test
    fun decode_invalidSequenceAndUnsupportedCharacters_flagsValidationErrors() {
        val invalidSeqResult = MorseEngine.decode("... ...... ---")
        assertFalse(invalidSeqResult.isValid)
        assertEquals("S?O", invalidSeqResult.decodedText)
        assertEquals(listOf("......"), invalidSeqResult.invalidTokens)

        val unsupportedSymResult = MorseEngine.decode("... ABC ---")
        assertFalse(unsupportedSymResult.isValid)
        assertTrue(unsupportedSymResult.hasUnsupportedSymbols)
    }

    @Test
    fun prefixAndLookup_behavesCorrectly() {
        assertEquals('A', MorseEngine.lookupCharacter(".-"))
        assertNull(MorseEngine.lookupCharacter("......"))
        assertTrue(MorseEngine.isValidPrefix(".-"))
        assertTrue(MorseEngine.isValidPrefix("..-."))
        assertFalse(MorseEngine.isValidPrefix("......"))
    }

    @Test
    fun buildVibrationSteps_producesItuTimings() {
        // 'A' = ".-" -> 1u ON, 1u OFF, 3u ON
        val stepsA = MorseEngine.buildVibrationSteps(".-", unitMs = 100L)
        assertEquals(3, stepsA.size)
        assertEquals(true to 100L, stepsA[0].isVibrating to stepsA[0].durationMs)
        assertEquals(false to 100L, stepsA[1].isVibrating to stepsA[1].durationMs)
        assertEquals(true to 300L, stepsA[2].isVibrating to stepsA[2].durationMs)

        // "E / T" -> "." (100 ON), word gap (700 OFF), "-" (300 ON)
        val stepsWord = MorseEngine.buildVibrationSteps(". / -", unitMs = 100L)
        assertEquals(3, stepsWord.size)
        assertEquals(false to 700L, stepsWord[1].isVibrating to stepsWord[1].durationMs)
        assertEquals(0, stepsWord[0].signalIndex)
        assertEquals(1, stepsWord[1].signalIndex)
        assertEquals(2, stepsWord[2].signalIndex)
        assertEquals(2, stepsWord[2].completedCount)
    }

    @Test
    fun extractSignalElements_mapsDotsDashesWordGapsAndValidity() {
        val elements = MorseEngine.extractSignalElements(".- / ......")
        assertEquals(9, elements.size)
        assertEquals(MorseEngine.SignalElementType.DOT, elements[0].type)
        assertEquals("A", elements[0].characterLabel)
        assertTrue(elements[0].isTokenValid)

        assertEquals(MorseEngine.SignalElementType.DASH, elements[1].type)
        assertEquals(0, elements[1].tokenIndex)

        assertEquals(MorseEngine.SignalElementType.WORD_GAP, elements[2].type)
        assertEquals(1, elements[2].tokenIndex)

        assertEquals("?", elements[3].characterLabel)
        assertFalse(elements[3].isTokenValid)
        assertEquals(2, elements[3].tokenIndex)
    }
}
