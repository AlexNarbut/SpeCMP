# 2026-12-15 — Главная кнопка — Accent, тип CmpButton обязателен

**Экраны:** advanced-mount, app-update, assistant, auth, bypass-clone, check-state, device-select, fast-mount, firmware, hands-free, mount-passport, peripheral-devices, product-info, tech-requests, tech-requests-promo, vehicle-select, voice-assistant; кит кнопок
**Файлы:** components/buttons/CmpButton.jsx, components/buttons/CmpButton.d.ts, components/buttons/CmpButton.prompt.md, components/buttons/buttons.card.html, components/feedback/CmpDialog.prompt.md, components/feedback/CmpContentError.prompt.md, design-system/kit-components.card.html, features/**/*.jsx (все вызовы CmpButton)

## Что изменилось
- `CmpButton`: у `type` нет значения по умолчанию. Если `type` не передан, один раз выводится `console.warn` с подписью кнопки, а сама кнопка рисуется как Primary. В `.d.ts` проп `type` обязателен.
- Правило выбора типа (как в `docs/ui-kit.md`): главное действие экрана или флоу и подтверждение диалога — Accent; «Повторить» на экране или в состоянии ошибки — Secondary (в диалоге ошибки — Accent); служебные кнопки — Primary (чернила); второстепенные — Secondary или Tertiary; разрушительные — Danger.
- `CmpButton.prompt.md` переписан по реальному компоненту: радиус `--r-buttons-radius`, высоты из `--h-button-*`, роли типов, `loading`, `icon`, `fullWidth`.
- `buttons.card.html` показывает все типы, главная кнопка — Accent. В примерах `CmpDialog`, `CmpContentError` и в `kit-components.card.html` тип теперь указан явно.
- Во всех макетах у каждого `CmpButton` (и алиасов `PlButton`, `PtButton`, `RdButton`, `PrButton`, `SBtn`, `KBtn`, `VBtn`, `PE_DS.CmpButton`) тип указан явно. Явные `Primary` у главных кнопок (паспорт монтажа, голосовой ассистент) заменены на Accent, «Повторить» в состояниях ошибки — на Secondary.

## Зачем
Синхронизация макетов с кодом (коммит e44c1741): в `core/ui` тип `CmpButton` обязателен, главное действие — Accent.

## Заметки
- Новое поведение по умолчанию заработает после пересборки `_ds_bundle.js` платформой. Явные `type` в макетах действуют сразу.
- В ките нет `TertiaryDanger` (в коде есть).
