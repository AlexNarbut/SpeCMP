# Диагностика (Расширенный монтаж)

Шесть разделов: Управление климатом, Диагностика CAN, Диагностика выходов, Предпусковой подогреватель, Обучение холостому ходу, Калибровка топлива. Только Bluetooth и не Микробот: телефон и планшет; на Desktop (USB) плиток нет.

- `Diagnostics.dc.html` — прототип всех экранов. Пропсы: `screen` (climate | can | outputs | heater | idle | fuel), `scenario`, `frame` (compact | medium | expanded), `theme`, `confirm` (none | hold | dialog), `tempCtl` (stepper | slider | field), `unlimited` (keep | drop), `fuelLog` (keep | drop), `bare`.
- `DiagnosticsStates.dc.html` — холст: C1–C7, N1–N5, O1–O6, H1–H7, I1–I6, F1–F6, варианты для владельца, планшет, 6 плиток, компоненты.
- `icons/` — иконки Pandora из «Проверки состояния»; `legacy/` — иконки и иллюстрации старого приложения, переведённые из Android XML в SVG.
- Результат команды — на кнопке (климат, CAN, выходы) или в нижней панели (подогреватель, холостой ход, топливо); не тостом.
- Обороты на «Холостом ходе» — компонент `components/progress/CmpTachometer` (спека в `.prompt.md`); в DC повторена его геометрия.
- Источник требований: `uploads/diagnostics-design-brief-86dee352.md`.
