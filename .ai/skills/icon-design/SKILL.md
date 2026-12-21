---
name: icon-design
description: Новая иконка SpeCMP в стиле приложения по текстовому описанию («иконка паспорта монтажа», «Bluetooth выключен», список из нескольких) или переработка Material-иконки (`CmpIcons.X`) в наш контурный стиль — 2–3 варианта по правилам `style.md`, HTML-превью на мини-макетах (тулбар, строка списка, командная кнопка, чип, плитка, плашка; светлая и тёмная тема) и экспорт выбранного варианта в `CmpCustomIcons.kt`; иконки плиток главного экрана и разделов расширенного монтажа — двухтоном в vector drawable (`to_drawable.py`). Не для иллюстраций, логотипов, картинок сторов и двухтон-иллюстраций устройств (`CmpDeviceIllustration`).
---

# Иконки в стиле SpeCMP

Варианты придумываешь ты — по `style.md`; всё механическое (превью, лист PNG, проверка экспорта, Kotlin) делают
скрипты. Владелец выбирает вариант по HTML, ты переносишь его в код.

Файлы скилла: `.agents/skills/icon-design/` — `style.md` (правила стиля и чек-лист — **прочитай до рисования**),
`templates/icons.example.json` (формат), `templates/preview.html` (страница), `scripts/preview.py` (превью),
`scripts/to_kotlin.py` (экспорт контура), `scripts/to_drawable.py` (экспорт двухтона в drawable),
`scripts/illus2vd.py` (SVG-иллюстрации макета → два слоя drawable ink/accent, нужен `fonttools`), `scripts/test_*.py` (тесты скриптов). Прогон —
`.ai/output/icon-design/<ГГГГ-ММ-ДД>-<slug>/` (не в git): `icons.json`, `index.html`, `sheet.svg`, `sheet.png`.
`slug` — коротко латиницей по описанию (`passport`, `bluetooth-off`, `material-batch-1`).

## Какой стиль

| Где стоит иконка | Стиль | Куда в коде |
|---|---|---|
| Кнопки, тулбар, строки списков, чипы, плашки, поля, мелкие плитки статусов — всё через `CmpIcons` | контур 1.5 (`style.md` → «Сетка и линия») | `outlineIcon` в `CmpCustomIcons*.kt`, `to_kotlin.py` |
| Плитки меню главного экрана (`feature/main`) и разделов расширенного монтажа (`feature/advanced-mount`) | двухтон (`style.md` → «Двухтон») | vector drawable в `composeResources/drawable` модуля, `to_drawable.py` |

Новая плитка меню/раздела — сразу двухтон, в семье с соседними плитками (тот же предмет, бейдж в углу); в
`icons.json` у неё `"style": "duotone"`, `name` — имя drawable.

## 1. Разбор задачи

- Список иконок: для каждой — имя `CmpIcons` (PascalCase; для новой придумай по смыслу, как соседи в
  `core/ui/.../view/icon/CmpIcons.kt`), смысл одной фразой, подпись на экране (`label`, если иконка стоит рядом с
  текстом).
- Замена существующей `CmpIcons.X`: найди использования
  `grep -rn "CmpIcons\.X\b" --include=*.kt feature core composeApp flasherApp` → `usages`; открой 1–3 из них —
  где стоит (тулбар, строка, плитка), какого размера, с какой подписью. Текущую Material-иконку положи в `current`:
  пути `d` 24-сетки (из исходника `material-icons-extended` или Material Symbols) — тогда в превью она стоит первой
  колонкой для сравнения.
- Новая иконка: где появится (экран, компонент) — спроси, если не сказано; от этого зависят размер и допустимость
  двухтона.
- Описание неоднозначно (какой смысл важнее, нужна ли пара Off/On) — спроси владельца с вариантами, не решай сам.
- Иконка из семейства (`*Off`, `Cloud*`, `Bluetooth*`…) — посмотри, есть ли уже свои иконки семейства в
  `CmpCustomIcons.kt`, и строй вариант N так же (`style.md` → «Пары и семейства»).

## 2. Варианты

Прочитай `style.md` и 3–4 эталона близкого смысла. На иконку — 2–3 варианта, разных **идеей или построением**;
один — узнаваемый стандарт, остальные — наши интерпретации под смысл в приложении. Двухтон — только для плиток
меню и разделов, у них все варианты двухтоном.

Запиши `.ai/output/icon-design/<прогон>/icons.json` по `templates/icons.example.json`:

```json
[{"name": "Passport", "label": "Паспорт монтажа", "meaning": "где и зачем",
  "usages": ["feature/…/Screen.kt"], "material": "Filled.Description",
  "current": [{"d": "M…", "opacity": 1}],
  "variants": [{"title": "Лист с печатью", "note": "чем отличается, одна строка", "svg": "<path d=\"…\"/>"}]}]
```

`svg` — только внутренние элементы (`path`, `line`, `polyline`, `polygon`, `circle`, `ellipse`, `rect`, `g`), без
`<svg>`; обёртка — `viewBox 0 0 24 24`, контур 1.5, round. `current` — список `{d, opacity}` (залитые пути
Material) или строка SVG; `usages`, `label`, `material`, `current` — необязательны. Много иконок (пакет Material)
— можно раздать субагентам по 8–12 иконок: каждому — `style.md`, формат и свои иконки; сводишь сам.

## 3. Превью и самопроверка

```bash
python3 -I .agents/skills/icon-design/scripts/preview.py .ai/output/icon-design/<прогон> --png
```

Скрипт проверяет формат (ошибки — исправь и перезапусти), пишет `index.html` и `sheet.png` (лист: 16/24/48 на
светлом и тёмном фоне, в круге, в подложке, в строке списка; нужен `rsvg-convert`, без него — только HTML).
Открой `sheet.png` (Read) и пройди чек-лист `style.md` → «Самопроверка»; при сомнениях в вёрстке — снимок
страницы: `"/Applications/Google Chrome.app/Contents/MacOS/Google Chrome" --headless --hide-scrollbars
--screenshot=<прогон>/page.png --window-size=1400,2200 "file://<абсолютный путь>/index.html#dark"` (`#light` /
`#dark` — тема). Кривые, обрезанные, слипшиеся, неузнаваемые варианты — перерисуй и перезапусти превью.

В шапке каждого варианта: «экспорт в outlineIcon ✓» или «не экспортируется» с причиной (маска, крупная заливка,
opacity, другая толщина), «обрезается» / «заходит в поля», команда экспорта с кнопкой «копировать». Финальные
варианты должны экспортироваться; не экспортируется только осознанный двухтон.

## 4. Сдача владельцу

Путь к `index.html` (страница без внешних зависимостей: светлая/тёмная тема, поиск, колонка «Сейчас» с
Material-иконкой, варианты на 16/24/48 и в мини-макетах приложения). Коротко по каждой иконке: какие варианты и чем
отличаются; свой фаворит с причиной. Если доступна публикация страниц (инструмент Artifact) — предложи
опубликовать `index.html`. Ждёшь выбор: «Passport — 2, Bluetooth — 1». Замечания («тоньше», «без двери») —
правишь `icons.json`, перезапускаешь превью, показываешь снова.

## 5. Экспорт в код

```bash
python3 -I .agents/skills/icon-design/scripts/to_kotlin.py \
    --icons .ai/output/icon-design/<прогон>/icons.json --name Passport --variant 2 [--as ИмяВКоде]
```

Номер варианта — как в превью (с 1). Скрипт печатает в stdout фрагмент для `CmpCustomIcons.kt`
(`internal val PassportIcon: ImageVector by lazy { outlineIcon("Passport", "…") }` — абсолютные команды, `transform`
применён, `circle`/`rect`/`line` переведены в path, залитые точки — в штрих 1.5 того же размера) и строки для
`CmpIcons.kt` / `CmpIconsResolver.kt` (если `CmpIcons.X` уже есть — какую ветку резолвера заменить). Файлы
приложения скрипт не правит: вставь сам — фрагмент в тематический `CmpCustomIcons*.kt` (`docs/ui-kit.md` →
«Иконки»), элемент enum рядом со своими иконками, ветку резолвера; направленной иконке (стрелка, отправка, выход) —
`autoMirror = true`. Material-иконок в проекте нет (detekt `MaterialIcons`). Отказ (код 2) — маска, крупная заливка, opacity,
наклон/непропорциональный scale у дуг: перерисуй вариант по подсказке, перезапусти превью и экспорт.

После вставки — как для любой правки кода (`docs/build.md`, `docs/code-quality.md`): сборка
`:androidApp:assembleDebug :desktopApp:compileKotlin`, `spotlessCheck`, `detektCheck`, `uiAudit`; иконку в общем
списке своих иконок — в `docs/ui-kit.md` → «Иконки», если она меняет правила (новое семейство, замена Material по
всему приложению).

### Двухтон плитки → drawable

```bash
python3 -I .agents/skills/icon-design/scripts/to_drawable.py --icons .ai/output/icon-design/<прогон>/icons.json \
    --name mount_section_settings --variant 2 --verify \
    --out feature/advanced-mount/src/commonMain/composeResources/drawable/mount_section_settings.xml
```

Пишет Android vector XML (24dp, viewport 24; подложка — `fillAlpha="0.3"`, деталь — полный тон, `evenodd` →
`fillType="evenOdd"`; `circle`/`rect`/`ellipse`/`polygon` → `pathData`). `--verify` рендерит исходный SVG и XML
(`rsvg-convert`) и падает, если они расходятся. Замена иконки плитки — тот же путь и имя файла, код не меняется; одна
иконка на двух экранах — два файла с одинаковым содержимым. Отказ (код 2) — `stroke`, маска, `transform`, свой цвет:
перерисуй по подсказке. После — сборка и галереи состояний экранов (как для любой правки UI).

## Правка скилла

Источник — `.ai/skills/icon-design/` → `.ai/generate.sh`. Правка скриптов — с тестом на новый случай:
`python3 -I -B -m unittest discover -s .ai/skills/icon-design/scripts -p 'test_*.py'` (только stdlib).
