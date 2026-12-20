---
name: pandora-spec-design
description: Use this skill to generate well-branded interfaces and assets for Pandora Spec (SpeCMP) — the Compose Multiplatform car-alarm installation app for Android, iOS and Desktop — either for production or throwaway prototypes/mocks. Contains the visual language (design/DESIGN.md), semantic color tokens, the 17-style type scale, CmpIcons rules, and the Cmp* UI-kit components for prototyping.
user-invocable: true
---

Дизайн-система **Pandora Spec** для макетов. Сначала прочитай `../DESIGN.md` (визуальный язык: принципы, роли
токенов, типовые экраны, «не делаем») и `../CLAUDE.md` (структура папок, окна, состояния по query). Экраны и кит
проектируются скиллом `ui-design`, иконки — `icon-design`.

**Где что**
- `styles.css` — подключи, чтобы получить все токены и шрифты (корневой `../styles.css` реэкспортирует его).
- `tokens/` — цвета (светлая `:root`, тёмная `[data-theme="dark"]`), шкала текста `--t-*`, отступы, радиусы, высоты,
  глубина, motion. Значения правятся только здесь и уходят в код генератором `scripts/ds-tokens/generate.py`.
- `../components/<group>/` — React-двойники `Cmp*`: загрузи `../_ds_bundle.js` и бери из
  `window.PandoraSpecDesignSystem_b8d6e1`. У каждого компонента — `.prompt.md`.
- `../features/<x>/` — макеты экранов и README фич с решениями владельца.

**Как работать**
- Только токены: роль цвета, стиль шкалы, радиус по роли — без сырых значений (`scripts/design-lint/token_lint.py`).
- Цели касания ≥ 48, обе темы, классы окон из `../CLAUDE.md` → «Размеры экранов».
- Иконки — только `CmpIcons`; глифа нет — пометка «нужна иконка» в README фичи и скилл `icon-design`. Material-глиф
  в макете — плейсхолдер, не образец. Без эмодзи.
