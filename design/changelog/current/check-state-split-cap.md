# 2026-12-15 — Проверка состояния: плитка команд не шире N (предложение)

**Экраны:** check-state-split-portrait, check-state-split-landscape (новые холсты)
**Файлы:** features/check-state/CheckStateSplitPortrait.html, features/check-state/CheckStateSplitLandscape.html, features/check-state/CheckStateSplitCap.jsx, features/check-state/CheckState.jsx, features/check-state/README.md, res/nav.js

## Что изменилось
- Две панели: правая — не шире двух плиток по `tileMax` (140/160/180), остаток ширины — левой панели, машина до 320 dp. На сгибе раскладного панели равные.
- Три колонки: колонка команд — не шире `cmdMax` (220/260/300), освободившееся — левой колонке. Чек-лист быстрого монтажа прежней ширины.
- Без `tileMax` и `cmdMax` экран прежний.

## Заметки
- На рассмотрении, в приложении не реализовано.
