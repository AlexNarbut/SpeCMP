# Калькулятор — фича

Экран **«Калькулятор»** Pandora Spec — инженерный калькулятор монтажника с таймером установки.
Порт `feature/calculator/.../CalculatorScreen.kt` из кодовой базы SpeCMP (единственный feature-экран).

## Файлы
- `Calculator.jsx` — компонент `CalculatorScreen` (экспортируется в `window.CalculatorScreen`):
  верхняя панель, таймер (Старт/Стоп/Сброс), дисплей справа, клавиатура 4×N. Реальная логика
  калькулятора и таймера; деление на ноль поднимает снэкбар «Деление на ноль невозможно».
- `Calculator.html` — mobile-демо: экран во фрейме Android (`components/app-kit/PhoneFrame.jsx`)
  с переключателем светлой/тёмной темы.
- `CalculatorDesktop.html` — desktop-демо: тот же экран в опорном окне **800 × 600** (титул-бар + окно).

## Как собрано
Только из компонентов дизайн-системы через `window.PandoraSpecDesignSystem_b8d6e1`:
`CmpTopAppBar`, `CmpIconButton`, `CmpSurface` (кликабельные клавиши), `CmpText`, `CmpSnackbar`.
Цвета — через роли, поэтому экран корректен в обеих темах.

## Экран (сверху вниз)
1. **CmpTopAppBar** — «Калькулятор», слева «Назад» (`CmpIconButton ArrowBack`) на mobile; на desktop скрыта
   (`showBack=false`).
2. **Таймер** — моноширинное `mm:ss` / `hh:mm:ss` (36sp, Light). Под ним «Старт» (`primaryContainer`) или «Стоп»
   (`secondaryContainer`) + «Сброс» (`surfaceVariant`); высота 40 dp, радиус 12.
3. **Дисплей** — справа: строка операции (16sp, `onBackground` 50 %) и результат (64sp, Light; 40sp при длине > 9),
   моноширинный, в одну строку с обрезкой.
4. **Клавиатура** — сетка 4 столбца, зазор 8, клавиши `CmpSurface` (clickable), высота 72, радиус 16, текст 24sp:
   `C` `⌫` — `surfaceVariant`; `÷ × − +` — `secondaryContainer`; цифры и `.` — `surface`; `=` — `primaryContainer`;
   `0` — на 2 колонки.

## Поведение
- Деление на ноль → снэкбар «Деление на ноль невозможно», состояние сбрасывается.
- Таймер тикает раз в секунду; «Сброс» останавливает и обнуляет.
- Клавиши 72 dp по высоте — касание ≥ 48 dp с запасом.
- Desktop: экран по центру в колонке ~460 px внутри окна 800×600, без горизонтальной прокрутки; hover и focus
  активны.

## Источник
`feature/calculator` + `desktopApp` — AlexNarbut/SpeCMP @ develop.
