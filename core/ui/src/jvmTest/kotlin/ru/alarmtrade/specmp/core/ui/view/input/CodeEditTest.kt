package ru.alarmtrade.specmp.core.ui.view.input

import kotlin.test.Test
import kotlin.test.assertEquals

class CodeEditTest {

    private fun edit(text: String, cell: Int, input: String) = editCode(text, cell, input, length = 4)

    @Test
    fun defaultCellIsFirstEmptyOrLast() {
        assertEquals(0, defaultCodeCell("", 4))
        assertEquals(2, defaultCodeCell("12", 4))
        assertEquals(3, defaultCodeCell("1234", 4))
    }

    @Test
    fun digitAppendsAtTheEnd() {
        assertEquals(CodeEdit("1", 1), edit("", 0, "1"))
        assertEquals(CodeEdit("123", 3), edit("12", 2, "123"))
        assertEquals(CodeEdit("1234", 3), edit("123", 3, "1234"))
    }

    @Test
    fun digitReplacesSelectedCellAndMovesRight() {
        assertEquals(CodeEdit("1934", 2), edit("1234", 1, "12349"))
        assertEquals(CodeEdit("9234", 1), edit("1234", 0, "12349"))
        assertEquals(CodeEdit("92", 1), edit("12", 0, "129"))
        assertEquals(CodeEdit("19", 2), edit("12", 1, "129"))
    }

    @Test
    fun singleDigitOnFullCodeReplacesLastCell() {
        assertEquals(CodeEdit("1239", 3), edit("1234", 3, "12349"))
    }

    @Test
    fun severalAddedCharsArePasteReplacingWholeCode() {
        assertEquals(CodeEdit("5678", 3), edit("1234", 3, "12345678"))
        assertEquals(CodeEdit("5678", 3), edit("1234", 1, "12345678"))
        assertEquals(CodeEdit("56", 2), edit("12", 2, "1256"))
        assertEquals(CodeEdit("56", 2), edit("12", 0, "1256"))
        assertEquals(CodeEdit("9876", 3), edit("", 0, "987654"))
        assertEquals(CodeEdit("5", 1), edit("1234", 1, "1234a5"))
    }

    @Test
    fun pasteWithoutDigitsKeepsCodeAndCell() {
        assertEquals(CodeEdit("1234", 1), edit("1234", 1, "1234ab"))
        assertEquals(CodeEdit("", 0), edit("", 0, "ab"))
    }

    @Test
    fun inputBeforeRecompositionIsComparedWithShownText() {
        assertEquals(CodeEdit("1984", 3), editCode("1934", 2, "123498", length = 4, shown = "12349"))
        assertEquals(CodeEdit("1234", 3), editCode("123", 3, "1234", length = 4, shown = "123"))
        assertEquals(CodeEdit("12", 2), editCode("123", 3, "12", length = 4, shown = "123"))
        assertEquals(CodeEdit("56", 2), editCode("1934", 2, "1234956", length = 4, shown = "12349"))
    }

    @Test
    fun backspaceAtTheEndRemovesLastDigit() {
        assertEquals(CodeEdit("1", 1), edit("12", 2, "1"))
        assertEquals(CodeEdit("", 0), edit("1", 1, ""))
    }

    @Test
    fun backspaceOnLastDigitLeavesEmptyCellSelected() {
        assertEquals(CodeEdit("123", 3), edit("1234", 3, "123"))
        assertEquals(CodeEdit("12", 2), edit("123", 3, "12"))
        assertEquals(CodeEdit("1", 1), edit("12", 1, "1"))
    }

    @Test
    fun backspaceInTheMiddleShiftsRightDigitsAndMovesLeft() {
        assertEquals(CodeEdit("134", 0), edit("1234", 1, "123"))
        assertEquals(CodeEdit("124", 1), edit("1234", 2, "123"))
        assertEquals(CodeEdit("234", 0), edit("1234", 0, "123"))
    }

    @Test
    fun repeatedBackspaceErasesStepByStep() {
        assertEquals(CodeEdit("4", 0), edit("1234", 2, "1"))
        assertEquals(CodeEdit("", 0), edit("1234", 2, ""))
    }

    @Test
    fun backspaceOnEmptyDoesNothing() {
        assertEquals(CodeEdit("", 0), edit("", 0, ""))
    }

    @Test
    fun nonDigitsAreDropped() {
        assertEquals(CodeEdit("12", 2), edit("12", 2, "12a"))
        assertEquals(CodeEdit("1234", 1), edit("1234", 1, "1234x"))
    }

    @Test
    fun replacedTextIsTakenWhole() {
        assertEquals(CodeEdit("5678", 3), edit("1234", 1, "56789"))
        assertEquals(CodeEdit("56", 2), edit("12", 0, "5a6"))
        assertEquals(CodeEdit("9012", 3), edit("12", 2, "90 12 34"))
    }

    @Test
    fun sameTextKeepsCell() {
        assertEquals(CodeEdit("1234", 1), edit("1234", 1, "1234"))
    }

    @Test
    fun cellOutOfRangeIsClamped() {
        assertEquals(CodeEdit("123", 3), edit("12", 9, "123"))
        assertEquals(CodeEdit("923", 1), edit("123", -1, "1239"))
    }
}
