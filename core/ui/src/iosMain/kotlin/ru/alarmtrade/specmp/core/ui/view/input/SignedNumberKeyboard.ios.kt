package ru.alarmtrade.specmp.core.ui.view.input

import androidx.compose.ui.text.input.KeyboardType

// NumbersAndPunctuation из Compose не выставить; ASCIICapable даёт минус на слое «123».
actual fun signedNumberKeyboard(): KeyboardType = KeyboardType.Ascii
