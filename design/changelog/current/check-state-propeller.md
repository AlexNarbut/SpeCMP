# 2026-12-16 — Проверка состояния: пропеллер запущенного двигателя вращается плавно

**Экраны:** check-state и все экраны с силуэтом автомобиля
**Файлы:** features/check-state/CheckState.jsx, features/check-state/vehicle/engine_running.svg, features/check-state/README.md, features/check-state/CheckStatePropeller.html, res/nav.js

## Что изменилось
- Вместо двух чередующихся кадров (по 500 мс) — непрерывное вращение одной картинки, оборот 1,2 с. `autostart_rotate_1/2.svg` заменены на `engine_running.svg`.
- Страница `CheckStatePropeller.html`: «было / стало», крупный план, выбор скорости.

## Зачем
Два кадра в секунду выглядели как подвисание.
