# design-system/ — Pandora Spec

Токены и образцы дизайн-системы макетов. Как ими пользоваться — `../DESIGN.md`; конвенции макетов — `../CLAUDE.md`;
обзор папки `design/` — `../README.md`.

- `styles.css` — манифест `@import` токенов (точка входа; корневой `../styles.css` — shim к нему).
- `tokens/` — CSS-переменные, источник истины для кода (`scripts/ds-tokens/generate.py` → `CmpTheme`):
  - `colors.css` — семантические цвета, светлая (`:root`) и тёмная (`[data-theme="dark"]`); M3-алиасы — легаси;
  - `typography.css` — шкала 17 стилей `--t-*` (`CmpTextStyle`), IBM Plex Sans и Roboto Mono;
  - `spacing.css` — отступы, радиусы `--r-*`, рамки `--w-*`, высоты `--h-*`, глубина, motion;
  - `fonts.css` — веб-шрифты макетов.
- `guidelines/*.html` — карточки-образцы токенов.
- `SKILL.md` — обёртка для агентов.

Компоненты — `../components/`, экраны — `../features/`, общие ресурсы — `../res/`.
