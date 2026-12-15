package ru.alarmtrade.specmp.core.ui.view.input

import androidx.compose.ui.text.input.KeyboardType

/**
 * Клавиатура для целого числа со знаком: у Compose нет типа «цифры и минус» на обеих платформах
 * (Number на Android без минуса, PhonePad на iOS без минуса).
 */
expect fun signedNumberKeyboard(): KeyboardType
