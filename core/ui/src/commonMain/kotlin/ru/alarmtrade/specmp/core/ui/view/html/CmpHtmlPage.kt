package ru.alarmtrade.specmp.core.ui.view.html

/** Страница для [CmpHtmlOverlay]: заголовок панели, HTML с сервера и адрес для относительных ссылок. */
data class CmpHtmlPage(val title: String, val html: String, val baseUrl: String)
