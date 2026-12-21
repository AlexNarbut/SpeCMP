# Диагностика (Расширенный монтаж)

Пять разделов: Управление климатом, Диагностика CAN, Диагностика выходов, Предпусковой подогреватель, Калибровка топлива. Только Bluetooth и не Микробот: телефон и планшет; на Desktop (USB) плиток нет.

- `Diagnostics.dc.html` — прототип всех экранов. Пропсы: `screen` (climate | can | outputs | heater | fuel), `scenario`, `frame` (compact | medium | expanded), `theme`, `confirm` (none | hold | dialog), `tempCtl` (stepper | slider | field), `unlimited` (keep | drop), `fuelLog` (keep | drop), `bare`.
- `Diagnostics.dc.html?embed=1&screen=can|outputs&frame=…&theme=…` — встроенная панель без шапки и демо-панели (вкладки «CAN команды» и «Выходы» в `features/check-state`, `CheckStateFinal.dc.html`); остальные пропсы — как обычно.
- `DiagnosticsStates.dc.html` — холст: C1–C7, N1–N5, O1–O6, H1–H7, F1–F6, варианты для владельца, планшет, 5 плиток, компоненты.
- `icons/` — иконки Pandora из «Проверки состояния»; `legacy/` — иконки и иллюстрации старого приложения, переведённые из Android XML в SVG.
- Результат команды — на кнопке (климат, CAN, выходы) или в нижней панели (подогреватель, топливо); не тостом.
- «Обучение холостому ходу» убрано (решение владельца, 2026-12-15): запись холостого хода — команда «Записать холостой ход» в «Проверке состояния» (`features/check-state`).
- Источник требований: `uploads/diagnostics-design-brief-86dee352.md`.
