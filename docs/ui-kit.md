# UI Kit — Дизайн-система

## Концепция

`core/ui` содержит **всю дизайн-систему**: обёртки над Material3 и другими UI-библиотеками.
Feature-модули и `composeApp` **НИКОГДА не используют** компоненты Material3 напрямую — только через `Cmp*`-функции из `core/ui`
(detekt `ForbiddenImport` на `androidx.compose.material3.*` вне `core/ui`). Визуальные компоненты других библиотек
(`foundation.Image`, `Dialog`, Coil) — тоже через `Cmp*`; layout-примитивы, модификаторы и формы `foundation`
(`Box`/`Column`/`Row`, `padding`, `RoundedCornerShape`, `BorderStroke`, `Lazy*`) фичи используют напрямую.

Обходы (сырые цвета, свои размеры текста, Material/Coil/`Image`/`Dialog` мимо `Cmp*`) ловит UI-аудит — `./gradlew uiAudit` и хук
агентов; текущие находки — в baseline, новые роняют проверку ([`code-quality.md`](code-quality.md), «UI-аудит»).

**Зачем:** замена компонента (например, миграция с Material3) требует изменения одного файла в `core/ui`, а не поиска по всему проекту.

---

## ЗАПРЕЩЕНО в feature-модулях

```kotlin
// ❌ ЗАПРЕЩЕНО — прямое использование material3 в features/composeApp
import androidx.compose.material3.Button
import androidx.compose.material3.Text
Button(...) { }
Text(text = "Hello")
```

```kotlin
// ✅ ПРАВИЛЬНО — всегда через Cmp* из core/ui
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
CmpButton(text = "Hello", onClick = { }, type = CmpButtonType.Accent)
CmpText(text = "Hello", style = CmpTextStyle.Paragraph2)
```

### Нет нужного `Cmp*` — расширяем `core/ui`, а не обходим

Правило распространяется на **любую** стороннюю UI-библиотеку (Coil, `androidx.compose.ui.window.Dialog`,
`foundation.Image` и т.п.), а не только на Material3. Если `Cmp*` не покрывает сценарий
(полноэкранный диалог, картинка по url, box без контента, типографическая роль):

1. Проверь карту компонентов ниже — возможно, обёртка уже есть (`CmpImage` вместо `foundation.Image`).
2. Нет — добавь обёртку/параметр в `core/ui` (см. «Добавление нового компонента») и обнови карту.
3. Молчаливый обход в фиче запрещён. Осознанные исключения перечислены в «Исключения из „только Cmp*“».

Инфраструктура сторонних UI-библиотек (`ImageLoader`, кэши, сетевой стек) создаётся один раз в
`core/ui`/`composeApp` и провайдится над деревом — фича не строит свой `ImageLoader`.

---

## Каркас экрана и навигация

Корневой composable экрана оборачивается в `CmpScaffold` (`scaffold/CmpScaffold.kt`); `paddingValues` из него применяются к контенту **первыми**. Верхнюю панель собирать **только** через `CmpTopAppBar` (`navigation/CmpTopAppBar.kt`) в слоте `topBar` — не делать руками `Row` с кнопкой и заголовком. Кнопка «назад» — `CmpIconButton(icon = CmpIcons.ArrowBack, ...)` в слоте `navigationIcon`.

```kotlin
CmpScaffold(
    topBar = {
        CmpTopAppBar(
            title = { CmpText(text = stringResource(Strings.string.login_login_title_screen)) },
            navigationIcon = {
                CmpIconButton(
                    onClick = onBack,
                    icon = CmpIcons.ArrowBack,
                    contentDescription = stringResource(Strings.string.login_common_a11y_back),
                )
            },
        )
    },
    snackbarHost = { CmpSnackbarHost(hostState = snackbarHostState) },
) { paddingValues ->
    Column(Modifier.fillMaxSize().padding(paddingValues)) { /* контент */ }
}
```

Для брендовых или визуально сложных экранов можно передавать plain `Color`:
`CmpScaffold(containerColor = Color.Transparent, contentColor = colors.onBackground)` и
`CmpTopAppBar(containerColor = Color.Transparent, contentColor = colors.onBackground)`.
Feature-код не должен импортировать `TopAppBarDefaults` или другие Material3-типы ради цветов.

WindowInsets (status bar) обрабатывает `CmpScaffold` через `topBar`-слот — `CmpTopAppBar` свои insets обнуляет, чтобы не было двойного отступа. Не добавлять `.statusBarsPadding()` / ручной `.background(...)` на корневом контейнере — фон и insets даёт Scaffold.

---

## Иконки

Иконки — **ТОЛЬКО** `CmpIcons` (`icon/CmpIcons.kt`) со своими векторами в нашем контурном стиле. Material-иконок в
проекте нет: зависимости `material-icons-core`/`-extended` не подключены (сборка падает при попытке их разрешить —
корневой `build.gradle.kts`), пакет `androidx.compose.material.icons` запрещён во всём коде, включая тесты (detekt
`MaterialIcons`).

```kotlin
// ✅ ПРАВИЛЬНО
CmpIcon(icon = CmpIcons.ArrowBack, contentDescription = "Назад")

// ❌ ЗАПРЕЩЕНО — Material-иконки (detekt MaterialIcons)
import androidx.compose.material.icons.filled.ArrowBack
Icon(Icons.Filled.ArrowBack, ...)
```

Порядок действий при отсутствии нужной иконки:
1. Нарисовать её скиллом `icon-design`: 2–3 варианта по `.ai/skills/icon-design/style.md`, превью на мини-макетах
   (`.ai/output/icon-design/`, не в git), владелец выбирает, `to_kotlin.py` даёт фрагмент `outlineIcon(...)`. Если в
   дизайне передали свою иконку/изображение — берётся она: SVG приводится к стилю кита (сетка 24, контур 1.5) и
   экспортируется тем же `to_kotlin.py`.
2. Фрагмент `internal val XIcon` — в тематический файл `icon/CmpCustomIcons*.kt`: `Navigation` (стрелки, шевроны,
   меню, поиск, обновление), `Actions` (команды, правка, сохранение, ссылки, фильтр), `Status` (информация,
   предупреждения, замки, видимость, время), `Devices` (связь, облако, железо, транспорт), `Media` (фото, видео,
   документы, карта, тема, общение), `Events` (типы событий «Истории событий» и экранов управления); иконки состояния
   авто и устройства — `CmpCustomIcons.kt`. Векторы — viewport 24, контур линией 1.5, скругления, чёрный штрих (цвет
   даёт `tint`).
3. Элемент в `CmpIcons` и ветка `CmpIcons.X -> XIcon` в `CmpIcons.imageVector()` (`icon/CmpIconsResolver.kt`).
4. Направленная иконка (стрелка/шеврон «вперёд-назад», отправка, выход, список, чат, «открыть», громкость и т. п.)
   — `outlineIcon(..., autoMirror = true)`: в RTL зеркалится.
5. Брендовые/многоцветные картинки — через compose resources и `CmpIcon(painter = ...)`.
   Иконки плиток меню главного экрана и разделов расширенного монтажа — единый двухтон (подложка 0.3 + деталь)
   в `composeResources/drawable` своих модулей: скилл `icon-design` (`style.md` → «Двухтон», `to_drawable.py`).
6. Крупная двухтон-иллюстрация устройства — `CmpDeviceIllustration(art = CmpDeviceArt.AlarmUnit | Immobilizer)`
   (`icon/CmpDeviceIllustration.kt`): те же силуэты, четыре слоя `ImageVector` с чёрной заливкой/штрихом, перекрашенные
   `tint` из темы — заливка `brandPrimaryHighlight`, средний тон `brandPrimaryDisabled`, контур `brandPrimaryDefault`,
   детали `foregroundOnDarkSecondaryDefault`; линия 0.75 единицы сетки 24 (2 dp в 64). Размер задаёт вызывающий: 64 в
   компактной карточке выбора типа, 112 в широкой (`TypeChoice`, без круглой подложки). Макет —
   `design/features/vehicle-select/icons/*_art.svg`.

Свои контурные иконки состояния авто: `Trunk`, `Door`, `Hood`, `Ignition`, `BrakePedal`, `Handbrake`, `Gear`,
`ParkingLights`, `Shock`, `ExtraSensor`, `Motion`, `Tilt`, `Armed`, `Engine`, `Battery`, `Thermometer`, `Gauge` — в
зонах проверки состояния и карточках ассистента монтажа. Устройства: `AlarmUnit` (базовый блок сигнализации, силуэт
`ic_peripheral_base_block` старого Android) и `Immobilizer` (иммобилайзер / Микробот, корпус BT-100 `ic_relay`) —
везде, где речь о блоке как предмете (чип типа, USB-устройство в поиске, «Оборудование» паспорта, поле «из блока»,
модуль/система блока на проверке прошивки по `FirmwareModuleKind`, заявка, «ID устройства», плитка блока не по BLE) и
у периферии «Иммобилайзер»; `Memory` остаётся для прошивки, CAN-кода и модели. Иконки с похожим смыслом в других местах
(`DirectionsCar`, `Memory`, `Speed`, `Key`…) не подменяются.

Иконки «Истории событий» и экранов управления (`CmpCustomIconsEvents.kt`, блок от `ArmLock` до `EngineTemp` в `CmpIcons`):
постановка/снятие `ArmLock`/`DisarmLock` (они же — двери в «Диагностике CAN»), `Siren`, семья двигателя `Autostart` +
`EngineStop`/`EngineProlong`/`EngineBlocked`/`EngineStartFailed`, щиты `ShieldOn`/`ShieldOff`/`ShieldAlert`,
`HeaterFlame`/`HeaterOff`, `PowerOff`, `HeaterVoltage`, предупредительные зоны `ShockWarning`/`ExtraSensorWarning`,
показатели `FuelLevel`/`CabinTemp`/`EngineTemp` и прочие типы событий. Галерея — `kit-event-icons` (`KitGalleryTest`).

**Архитектура:**
- `CmpIcons` — enum без данных, только имена.
- `CmpIcons.imageVector()` — `@Composable` расширение, резолвит enum → свой `ImageVector` из `icon/CmpCustomIcons*.kt`.
- `CmpIcon(icon: CmpIcons)` — вызывает `imageVector()` автоматически.

### CmpIconButton — только иконки

`CmpIconButton` принимает **только иконку** — `icon: CmpIcons` (предпочтительно) или `icon: ImageVector`. Произвольный `@Composable`-контент сознательно **не поддерживается**: содержимым иконочной кнопки должна быть иконка, а не любой UI.

```kotlin
// ✅ ПРАВИЛЬНО
CmpIconButton(onClick = onBack, icon = CmpIcons.ArrowBack, contentDescription = "Назад")

// ❌ больше не компилируется — произвольный content убран
CmpIconButton(onClick = onBack) { CmpText(text = "←") }
```

## Иллюстрации состояний

Картинки плашек «пусто», «ошибка», «не найдено» — не иконки: небольшие сцены из залитых форм, общие для всего
приложения. Источник — словарь `SCENES` в [`scripts/state-art/state_art.py`](../scripts/state-art/state_art.py)
(stdlib Python); вывод руками не правится.

```bash
scripts/state-art/state_art.py check           # правила стиля + контраст главного предмета к странице/карточке по темам
scripts/state-art/state_art.py build           # правила + перегенерировать design/res/illustrations/state/
scripts/state-art/state_art.py build --check   # то же без записи: падает при нарушении или расхождении (pre-commit state-art)
```

- **Вывод.** `design/res/illustrations/state/state-art.js` — глобальный компонент макетов
  `<SpecStateArt name="…" width height still />` (`window.SPEC_STATE_ART_NAMES` — список сцен), цвета — CSS-переменные
  `--art-*` через `color-mix(in oklab, …)` над `var()` токенов, поэтому сцена следует теме и пользовательскому бренду;
  `svg/<name>.svg` и `svg/<name>-dark.svg` — посчитанные hex светлой и тёмной темы (имя сцены в kebab-case).
  Токены с альфой для hex композятся над `--background-page-primary` темы. Kotlin —
  `core/ui/.../view/state/CmpStateArtScenes.kt`: `enum CmpStateScene` (имена сцен в PascalCase), пути элементов,
  роли и их формулы над полями `CmpTheme.colors` (имя поля = токен в camelCase), параметры движения. Hex в Kotlin нет:
  цвет роли считается во время выполнения (`lerp` Compose — интерполяция в Oklab, как `color-mix(in oklab)`; токен с
  альфой композится над `backgroundPagePrimary`), поэтому сцена следует пользовательской теме; светлая/тёмная формула —
  по `LocalThemeIsDark`. Совпадение с hex SVG по умолчанию проверяет `CmpStateArtColorTest`. Android-drawable не
  генерируются.
- **Роли.** Только они задают цвет, формулы — над семантическими токенами (`--brand-*`, `--foreground-*`,
  `--background-*`, `--border-*`; примитивы `--p-*` запрещены). Нейтраль — чернила над страницей, акцент — от бренда.
  `INK` = `--foreground-on-dark-primary-default`, `PAGE` = `--background-page-primary`, `BRAND` = `--brand-primary-default`:

  | Роль | Светлая | Тёмная | Для чего |
  |---|---|---|---|
  | `floor` | INK 10% / PAGE | INK 12% / PAGE | полоса пола под сценой |
  | `body` | INK 32% / PAGE | INK 32% / PAGE | основные предметы |
  | `bodyShade` | INK 52% / PAGE | INK 52% / PAGE | тени, детали, линии на предметах |
  | `paper` | `--background-surface-card` | INK 6% / PAGE | светлая вставка (лист, экран, проём) |
  | `accent` | BRAND 40% / PAGE | BRAND 85% / INK | заливка смыслового предмета |
  | `accentLine` | BRAND | BRAND 60% / INK | линии и детали смыслового предмета |

- **Правила (`check`).** Поле 112×84, safe-area 2…110 × 2…83 (с учётом половины толщины линии); сцена стоит на полосе
  пола (`FLOOR`, y 76); формы залитые, скругление r ≥ 1; линии только 1.5 и 2, концы круглые; ≤ 20 элементов; роль —
  из набора; у сцены `title`, `kind` (`empty` / `error` / `notFound`) и `meaning` — метафора словами. Акцент — один
  смысловой предмет сцены, остальное нейтрально (скрипт не проверяет, отчёт `check` печатает число акцент-элементов). Примитивы — `rect`, `circle`, `ellipse`, `shape`, `line`,
  `rrect_rot`, `poly_rot`, `segs_rot` (поворот без `transform`), `stitch` (пунктир отрезками); `rr_d`, `circle_d` —
  контуры для составного `shape` (несколько отверстий или деталей одной ролью — один элемент).
- **Движение.** Одноразовое при появлении: `anim="sway"` (качнуться), `settle` (осесть), `rise` (подняться),
  длительность и кривая — `--motion-standard` (`CmpMotion.STANDARD_MS` / `standardEasing`); центр поворота — точка bbox
  элемента, подъём — на `--space-4` единиц поля. Параметры — словарь `ANIMS` генератора (CSS и Kotlin). Кадр покоя —
  сам рисунок: движение снимается при `prefers-reduced-motion`, `[data-motion="reduce"]` и пропе `still`, в Compose —
  при `still = true` и `cmpReduceMotion()`.

### Плашка состояния и смена состояний (Compose)

Доска — `design/components/progress/StatePlaque.card.html`. Один каркас на ошибку, «не найдено», «пусто» и загрузку:
картинка → заголовок `Headline1` → пояснение `Paragraph2` вторичными чернилами → одно действие.

| Что | API | Когда |
|---|---|---|
| Сцена | `CmpStateArt(scene, modifier, still = false)` | сама по себе — редко; размер задаёт вызывающий, пропорции 4:3 |
| Плашка вместо содержимого | `CmpStatePlaque(scene, onAction, modifier, actionModifier, title, text, actionText, visual, actionLoading, still)` | ошибка загрузки (`ErrorRemote`), сбой раздела (`ErrorLocal`), «не найдено», «пусто» на месте списка или экрана |
| Строка в блоке | `CmpStatePlaqueRow(scene, icon, onAction, modifier, actionModifier, …)` | ошибка внутри карточки/секции, где плашка велика |
| Место под плашку | `CmpStateArea(modifier, contentPadding = 16, minHeight) { … }` | плашка на всю область экрана/панели: по центру высоты, пока помещается, иначе прокрутка; внутри чужой прокрутки (элемент `LazyColumn`) — без своей прокрутки, по центру `minHeight` |
| Загрузка в каркасе | `CmpStatePlaqueLoading(modifier, text)` | загрузка блока без известной формы контента |
| Смена состояний | `CmpStateContent(state: CmpStateKind, error = { retrying -> }, modifier, refreshing, loading, empty) { content }` | экран/блок с Loading · Content · Error · Empty |
| Смена состояний по `LCEState` | `CmpStateContent(state: LCEState<T, E>, error = { e, retrying -> }, modifier, isEmpty = { false }, showUpdating = true, loading, empty = { data -> }) { data -> }` | экран на `LCEState`: `None`/`Loading` — загрузка, `Error` — ошибка фичи, `Content` — данные или «пусто» по `isEmpty` (обычно `{ it.isEmpty() }`), `isUpdating` — линия сверху (`showUpdating = false` — без линии, если обновление показывает сам экран, например pull-to-refresh); `updateError` экран показывает сам |

- **Ширина.** Плашка, строка и загрузка не шире `CmpSize.stateMaxWidth` (`--state-max-width`, 420) и стоят по
  центру доступной ширины; тот же предел у `CmpStateBox`.
- **Высота.** Плашка на месте списка или экрана — внутри `CmpStateArea`: по центру доступной высоты, при крупном
  шрифте или в низком окне — прокрутка; соседние блоки (карточка под плашкой) — в том же `CmpStateArea` с шагом 16.
  Если плашка прокручивается вместе с шапкой экрана (поиск и фильтры — элементы того же `LazyColumn`), область
  получает неограниченную высоту и `minHeight` = видимая высота списка: своей прокрутки нет, вложенных прокруток
  тоже, после прокрутки шапки плашка по центру экрана.
- **Тег действия.** `testTag` кнопки — через `actionModifier` (Maestro жмёт кнопку, а не карточку); `modifier` —
  размеры и отступы плашки.
- **Тон.** Ошибки (`ErrorRemote`, `ErrorLocal`) и «не найдено» — нейтральная карточка (`backgroundSurfaceCard`, рамка
  `borderHighlight`, `CmpRadius.cardLarge`), кнопка `Secondary`; **красного у ошибки загрузки нет**. «Пусто» —
  `brandPrimaryHighlight` без рамки, кнопка `Accent`. Ошибка — `liveRegion = Polite`.
- **Картинка.** `visual`: `CmpStateVisual.Art` (сцена 168 × 126, по умолчанию), `Icon(CmpIcons)` (знак `iconM` в
  круге `iconXl` на `backgroundSurfaceHighlight`) или `None`. Крупный текст (системный масштаб × масштаб темы ≥ 1,5) —
  сцена скрывается, отступы 24/16/16; у строки — столбец без знака, кнопка во всю ширину. Низкое место
  (альбомная ориентация, низкое окно) — сцена тоже скрывается, если плашка с ней выше доступной высоты: внутри
  `CmpStateArea` это высота области без `contentPadding` (соседние блоки не вычитаются), у плашки без области —
  ограничения родителя. Решение — по измерению (тексты + сцена 126 + шаг 12), без порога в dp; заголовок, пояснение и
  кнопка видны без прокрутки, не помещаются и без сцены — прокрутка `CmpStateArea`. Знак (`Icon`) не скрывается.
- **Строка.** Знак, заголовок `Headline3` + пояснение `Paragraph3`, кнопка `Secondary S`; если тексту остаётся
  меньше 200 dp, кнопка переносится под текст вправо.
- **Тексты по умолчанию** — от `scene` (`common_state_*`): «Не получилось загрузить» / «Проверьте связь и попробуйте
  ещё раз» / «Повторить»; «Не удалось открыть раздел» / «Данные на месте — попробуйте ещё раз»; «Ничего не найдено» /
  «Измените запрос или сбросьте фильтры» / «Сбросить фильтры»; «Здесь пока пусто» / «Добавьте первую запись — она
  появится в этом списке» / «Добавить»; загрузка — «Загружаем…». Текст причины (`AppError.message()`) передаётся в
  `text`. `onAction = null` — без кнопки.
- **`CmpStateContent`.** Загрузка видна только после `CmpMotion.STATE_DELAY_MS` (450) — быстрый ответ без вспышки;
  показанная держится не меньше `STATE_HOLD_MS` (600). Смена вида — кроссфейд `STATE_SWAP_MS` (240) по типу
  состояния, высота не анимируется; обновление данных внутри `Content` перехода не даёт. `refreshing` и повторная
  загрузка при показанном контенте (`Content` → `Loading`) — контент стоит, сверху `CmpLinearProgressIndicator`,
  плашки загрузки нет. Повтор из ошибки (`Error` → `Loading`) — плашка стоит, в `error`
  приходит `retrying = true` (передайте в `actionLoading`), дальше сразу `Content` или снова `Error`. «Уменьшить
  движение» — фейд `CmpMotion.FAST_MS`. Тайминги — токены `--motion-state-*` (`spacing.css`).
- **`CmpStateBox`** — прежний блок (иконка в круге без карточки); `CmpStateTone.Error` выглядит как `Neutral` (без
  красного), но остаётся `liveRegion`. Новые экраны — на `CmpStatePlaque`.

---

## Подключение к модулю

```kotlin
// build.gradle.kts
commonMain.dependencies {
    implementation(project(":core:ui"))
    // НЕ добавлять material3/foundation/compose напрямую —
    // они доступны транзитивно через :core:ui (объявлены там как api)
}
```

---

## Карта компонентов

Все компоненты находятся в: `core/ui/src/commonMain/kotlin/ru/alarmtrade/specmp/core/ui/view/`

| Потребность | Файл |
|-------------|------|
| Scaffold (каркас экрана; блюр и градиент под прозрачным топбаром — контент рисуй под топбаром через `contentPadding`; `topBarBlur` OnScroll / Always (обратные списки) / Off) | `scaffold/CmpScaffold.kt` |
| Появление/скрытие блока, сдвигающего соседей (ошибка в строке, уведомление панели): высота + прозрачность 320 мс, `from` — край раскрытия | `effect/CmpAnimatedVisibility.kt` |
| Системное «Уменьшить движение» (`cmpReduceMotion()`: Android — анимации отключены, iOS — Reduce Motion, desktop — нет): свои анимации экранов при нём не играют | `effect/CmpReduceMotion.kt` |
| Живой градиентный фон, стекло, нажатие, рамка | `effect/` (`cmpBackdrop`, `cmpGlassSurface`, `cmpPressable`, `cmpBorder`) |
| Кнопка: `type` обязателен в каждом вызове (без значения по умолчанию) — Accent (синяя, главное действие экрана/флоу и подтверждение диалога) / Primary (чернила, служебные акцентные кнопки, не главное действие) / Secondary (ступень + рамка) / Tertiary (без фона) / Danger; выбор: главное действие и подтверждение диалога — Accent, «Повторить» на экране/в состоянии ошибки — Secondary (в диалоге ошибки — Accent), служебные — Primary, второстепенные — Secondary/Tertiary; `size` S48 / M52 / L52 (по умолчанию) / XL56, `loading`, `icon`, `fullWidth`, `maxLines` (длинные подписи), `uppercase = false` (длинные Tertiary-подписи); `TertiaryDanger` — красный текст без фона; подпись капсом в стиле размера; в тесноте: боковые отступы сужаются до 12dp → подпись уменьшается (autoSize) → иконка скрывается (`maxLines = 1`) → многоточие; `compactPadding = true` — боковые отступы всегда 8dp, высота та же, при `maxLines > 1` подпись не уменьшается, а переносится по словам в размере стиля (узкие колонки, например «Все команды» в колонке 96 Пульта) | `button/CmpButton.kt` |
| Кнопка-иконка в стиле `CmpButton` (`CmpButton(icon, contentDescription, onClick, type, …)`): квадрат со стороной высоты `size` (S48 / M52 / L52 / XL56, не меньше `touchMin`), тот же `type` (обязателен), форма, заливка темы и состояния `enabled`/`loading`; `contentDescription` обязателен — он же подсказка `CmpTooltip`. Панель действий: главная кнопка с подписью тянется (`Modifier.weight(1f)`, `fullWidth`), вторичные — кнопки-иконки (`Secondary`); на широком экране (от `CmpBreakpoints.Medium`) подписи у всех, главная — первой в ряду контента или последней справа в нижней панели | `button/CmpButton.kt` |
| Подсказка-название над элементом: на телефоне — долгое нажатие (короткое доходит до элемента), на desktop — наведение; заливка чернилами и радиус как у снекбара, текст `Paragraph3`. Material `TooltipBox` фичи напрямую не используют | `tooltip/CmpTooltip.kt` (`CmpTooltip`) |
| Опасное действие удержанием (сброс, стирание, прошивка) | `button/CmpHoldToConfirmButton.kt` |
| Кнопка команды на блок: значок, подпись, строка состояния (`CmpCommandStatus` Idle / Sending — повтор заблокирован / Done / Failed), тон значка `CmpCommandTone` (`Muted` — сейчас недоступно, но нажимается: значок и подпись вторичным цветом), раскладка `CmpCommandLayout` Row 56dp (диагностика) / Tile 104 / Square 72 («Проверка состояния»; подпись с `\n` — две строки и значок меньше), прогресс удержания; жест — `onClick` или свой через `modifier` (`onClick = null`); смена цвета 250 мс | `button/CmpCommandButton.kt` |
| Кнопка с иконкой (`CmpIcons` / `ImageVector` / `Painter`): `variant` Standard 48 / Glass 56 (стекло, топбар), `selected` | `button/CmpIconButton.kt` |
| Кнопка шага −/+ с автоповтором при удержании | `button/CmpStepButton.kt` |
| FAB | `button/CmpFloatingActionButton.kt` |
| Текстовое поле (многострочное — `singleLine = false`, `minLines`/`maxLines`; `selectInitialText` — начальный текст выделен) | `input/CmpTextField.kt` |
| Поле поиска (лупа, «очистить») | `input/CmpSearchField.kt` |
| Телефон с маской страны (Европа, СНГ; значение — цифры с кодом, логика — `PhoneNumbers` в `core/common`) | `input/CmpPhoneField.kt` |
| Пароль с «глазом» (`isPasswordVisible` + `onPasswordVisibilityChange`, подписи кнопки — `showDescription`/`hideDescription` от вызывающего, иконка слева — по желанию) | `input/CmpPasswordField.kt` |
| Код по ячейкам 56×72, цифра Title1 (CAN-код; `secure` — PIN точками); тап по ячейке выбирает её — цифра заменяет символ, выделение уходит вправо; вставка из буфера заменяет код целиком | `input/CmpCodeField.kt` |
| Скрытие клавиатуры: тап вне поля, прокрутка, зона «не снимать фокус» | `input/KeyboardDismiss.kt` |
| Выпадающий список (поле) | `input/CmpDropdown.kt` |
| Выпадающее меню у кнопки/чипа (`CmpDropdownMenuItem.supportingText` — вторая строка, напр. причина недоступности) | `menu/CmpDropdownMenu.kt` |
| Switch | `input/CmpSwitch.kt` |
| Checkbox | `input/CmpCheckbox.kt` |
| Radio button | `input/CmpRadioButton.kt` |
| Сегменты (выбор из 2–3 коротких вариантов) | `input/CmpSegmentedButton.kt` |
| Slider | `input/CmpSlider.kt` |
| Оценка звёздами 1–5 (целые; `labels` — подписи под звёздами, `placeholder` до выбора, `error` заменяет подпись и красит контур; `Large` 48/56 dp и `Compact` 28/48 dp; наведение на desktop подсвечивает до курсора; стрелки/Home/End; радиогруппа для доступности; цвет — токены `rating`, `cmpDomainColors().rating`/`ratingHighlight`) | `input/CmpRatingBar.kt` |
| Круговой прогресс | `progress/CmpCircularProgressIndicator.kt` |
| Линейный прогресс | `progress/CmpLinearProgressIndicator.kt` |
| Скелетон загрузки (пульсирующий блок) | `progress/CmpSkeleton.kt` |
| Стрелочный тахометр (обороты): шкала 240° 0–6000, зона холостого хода и красная зона, стрелка с перелётом 450 мс (новое значение прерывает поворот, «Уменьшить движение» — без анимации), `null` — загрузка со скелетоном числа, выше max — упор, `marker` — штрих записанного значения; число — `Accent3`; ширина до 340 / 400 dp, в низком окне 260 (`CmpTachometerDefaults`), пропорции 320:262; геометрия — `CmpTachometerGeometry` (тест `CmpTachometerGeometryTest`), галерея — `CmpTachometerGalleryTest` | `progress/CmpTachometer.kt` |
| Плашка-предупреждение (тон Info/Success/Warning/Error, иконка, заголовок, текст, действие, крестик закрытия `onDismiss`) | `banner/CmpBanner.kt` (`CmpBanner`) |
| Закреплённая нижняя панель действий (ступень 5%, линия сверху, отступ системной навигации) | `banner/CmpBanner.kt` (`CmpActionBar`) |
| Плашка состояния вместо содержимого: сцена (или знак) → заголовок → пояснение → одно действие; ошибка нейтральная, «пусто» — тон бренда; строка в блоке, загрузка в каркасе (раздел «Плашка состояния и смена состояний») | `state/CmpStatePlaque.kt` (`CmpStatePlaque`, `CmpStatePlaqueRow`, `CmpStatePlaqueLoading`), место по центру с прокруткой — `state/CmpStateArea.kt` |
| Сцена состояния (ошибка связи, сбой, не найдено, пусто), цвета из темы, одноразовое движение | `state/CmpStateArt.kt` + сгенерированный `state/CmpStateArtScenes.kt` |
| Смена Loading · Content · Error · Empty: задержка и удержание загрузки, кроссфейд, обновление линией, повтор из ошибки | `state/CmpStateContent.kt` |
| Блок состояния вместо содержимого без карточки (иконка в круге; `CmpStateTone.Error` — нейтральный, с `liveRegion`) | `state/CmpStateBox.kt` |
| Чип (фильтр, недавнее, тип; только текст, без иконки; выбранный, с «✕», `dropdown` — стрелка выбора; отступы по умолчанию — «Малые» из «Оформления») | `chip/CmpChip.kt` |
| Card (`backgroundSurfaceCard` + рамка, без тени) | `surface/CmpCard.kt` |
| Строка списка: иконка в круге со статусом, заголовок/подзаголовок, шеврон; `flat` — пункт меню без фона; `leading` — фото/логотип вместо иконки, `below` — кнопка под текстом; `status` — точка 12 в правом нижнем углу иконки/`leading`, `badge` (+ `badgeContentDescription`) — нейтральный значок `CmpSize.iconXs` в кружке `iconS` с кольцом цвета страницы в правом верхнем углу (выступ 6dp; транспорт на плитке устройства) | `surface/CmpListItem.kt` (`CmpListItem`) |
| Заголовок группы в списке строк (Additional0 капсом, 60%, сверху 4 к промежутку списка; счётчик — в тексте фичи) | `surface/CmpListSectionHeader.kt` (`CmpListSectionHeader`) |
| «Подпись над значением» (ID, серийник, версия; `mono`, `accent`, действие справа) | `surface/CmpListItem.kt` (`CmpInfoRow`) |
| Плитка показателя: подпись (с иконкой `CmpIcons` 16 dp — `icon`) над крупным значением и единицей (`unit`); напряжение, температуры, топливо | `surface/CmpMetricTile.kt` (`CmpMetricTile`) |
| Тег статуса (`CmpSize.tag` 32, тона Neutral/Outline/Brand/Success/Warning/Error/Info, `maxLines` для узких мест); `plain` — без подложки, рамки и боковых отступов: точка 8 в тоне + текст чернилами (статус в тесной строке рядом с MAC, шапка шита) | `surface/CmpListItem.kt` (`CmpTag`) |
| Выбираемая карточка | `surface/CmpSelectableCard.kt` |
| Surface | `surface/CmpSurface.kt` |
| Bottom sheet; закрыть с анимацией из кода (например, чтобы открыть следующий лист) — `visible = false`, после скрытия придёт `onHide` | `sheet/CmpBottomSheet.kt` |
| Лист, адаптивный к окну: на телефоне — bottom sheet, от Medium (по ширине всего окна, не панели) — по центру, до 560 dp, радиус `sheet` | `sheet/CmpAdaptiveSheet.kt` |
| Top bar (прозрачный; `CmpTopAppBar(title: String, subtitle, large)` — заголовок Headline2/Headline1) | `navigation/CmpTopAppBar.kt` |
| Нижняя навигация | `navigation/CmpNavigationBar.kt` |
| Вкладки-сегменты (`inset`, `scrollable`; `CmpTabItem.badge` — счётчик после подписи). `scrollable`: выбранный сегмент доезжает к центру трека (у краёв — к краю; `CmpMotion.STANDARD_MS`, при первом показе и Reduce Motion — без анимации), со стороны скрытых сегментов контент затухает на `CmpSpacing.space24` (появление — `CmpMotion.FAST_MS`); всё влезает — без прокрутки и затухания. `minTabWidth` (обычно `CmpSize.tabMinWidth`, 88) — адаптивный ряд, всегда с прокруткой: сегмент не уже минимума или своей подписи, сумма помещается — растянуты поровну, нет — прокрутка, как у `scrollable` | `navigation/CmpTab.kt`, `navigation/CmpTabScroll.kt` |
| Хлебные крошки (путь, свёртка начала в «…») | `navigation/CmpBreadcrumbs.kt` |
| Иконка | `icon/CmpIcon.kt` |
| Двухтон-иллюстрация устройства (блок, иммобилайзер) для карточек выбора | `icon/CmpDeviceIllustration.kt` (`CmpDeviceIllustration`), `icon/CmpDeviceArt.kt` (`CmpDeviceArt`) |
| Каталог иконок (enum) | `icon/CmpIcons.kt` |
| Резолвер иконок (@Composable) | `icon/CmpIconsResolver.kt` |
| Изображение (painter) | `image/CmpImage.kt` |
| Загрузка изображения по url (Coil) | `image/CmpAsyncImage.kt` |
| Загрузка с кастомным placeholder'ом (Coil) | `image/CmpAsyncImage.kt` |
| Картинка по url с заглушкой на время загрузки и при ошибке (`error` — своя заглушка ошибки, по умолчанию та же) | `image/CmpAsyncImage.kt` (`CmpAsyncImageWithPlaceholder`) |
| Фото автомобиля из каталога: рамка (ступень `backgroundSurfaceHighlight` + `borderHighlight`, радиус `cardSmall`), Fit по центру, загрузка — скелетон, нет url / ошибка — силуэт `DirectionsCar` (24 в рамке ниже 48 dp, иначе 32); размер задаёт вызывающий, пропорция `CMP_CAR_PHOTO_RATIO` 4:3 — 48×36 строки вне каталога, 80×60 сводка выбора и итог быстрого монтажа, 120×90 / 160×120 / 200×150 шапки карточки. Галерея — `kit-car-photo` | `image/CmpCarPhoto.kt` (`CmpCarPhoto`) |
| Картинка по url с зумом (щипок, двойной тап; состояние снаружи — `CmpZoomState`, `toggle()`) | `image/CmpZoomableImage.kt` |
| Полноэкранная галерея фото (свайп, зум, «2 / 7», подпись, ←/→ и Esc; на desktop — кнопка «Масштаб») | `image/CmpImageGallery.kt` (`CmpImageGallery`, `CmpGalleryImage`) |
| Плитка файла-вложения 120 dp (картинка — превью 4:3, PDF и прочее — значок; подпись в две строки). Подпись файла с сервера — `fileLabel(описание, имя, url)` из `core/common` | `image/CmpAttachmentTile.kt` (`CmpAttachmentTile`, `CmpAttachmentKind`) |
| Диалог | `dialog/CmpDialog.kt` |
| Полноэкранный диалог | `dialog/CmpFullScreenDialog.kt` |
| Snackbar (внизу; `showSnackbar(tone = Success/Error/Info)`) | `dialog/CmpSnackbar.kt` |
| Badge (синий по умолчанию); угловой счётчик с кольцом `CmpCountBadge`; плитка-подложка под иконку `CmpIconTile` (тон Neutral/Brand/Warning/Error/Success/Info, галерея — `kit-icon-tile`) | `badge/CmpBadge.kt` |
| Счётчик-«таблетка» и точка-маркер «есть изменения» | `badge/CmpCountPill.kt` (`CmpCountPill`, `CmpDot`) |
| Разделитель | `divider/CmpDivider.kt` |
| Текст | `text/CmpText.kt` |
| Текст из простого HTML (абзацы, жирный, курсив, списки, ссылки; `style` — по умолчанию `Paragraph1`). Покажет ли он HTML без потерь — `isCmpSimpleHtml(html)` (только его теги, `span`/`font` без цвета, без `<!…>`); длина текста без тегов — `cmpHtmlPlainText`; не влез ли в `maxLines` — `onOverflowChange` («Ещё» только у длинного текста) | `text/CmpHtmlText.kt` |
| HTML с сервера целиком (картинки, таблицы, iframe) экраном поверх текущего со сдвигом экранов приложения (`CmpPushOverlay`): `CmpHtmlOverlay(page, onDismiss, document = { CmpHtmlPage(title, html, baseUrl) }) { экран под ним }`. Android — `WebView`, iOS — `WKWebView`, desktop — системный браузер (временный файл), экран сразу закрывается. Относительные адреса — от `baseUrl` (`ServerBaseUrl` из `core/common`), цвета — из темы (CSS), ссылки — во внешний браузер, JS включён без мостов, файлы и хранилище выключены. Правило показа: `isCmpSimpleHtml` → `CmpHtmlText`, иначе строка «Подробное описание» → `CmpHtmlOverlay` | `html/CmpHtmlScreen.kt` (`CmpHtmlOverlay`, `CmpHtmlScreen`) |
| Текст со стилями внутри строки (`AnnotatedString`: подсветка поиска, моноширинный код) | `text/CmpText.kt` (перегрузка) |
| Box | `layout/CmpBox.kt` |
| Column | `layout/CmpColumn.kt` |
| Row | `layout/CmpRow.kt` |
| Строка с переносом (FlowRow) | `layout/CmpFlowRow.kt` |
| Spacer | `layout/CmpSpacer.kt` |
| Размер области экрана и класс окна (Compact / Medium / Expanded / Large, низкое окно) | `layout/CmpWindowSize.kt` (`CmpAdaptiveBox`, `cmpWindowSize`, `CmpBreakpoints`) |
| Перетаскиваемая граница панелей (ширина левой панели; сохранение — `PaneWidthStore` через VM) | `layout/PaneWidthState.kt` (`CmpResizeHandle`, `rememberPaneWidthState`) |
| Обновление жестом «потянуть вниз» | `scroll/CmpPullToRefresh.kt` (`CmpPullToRefreshBox`) |
| Постоянная полоса прокрутки `LazyColumn` (iOS своей не рисует) | `scroll/CmpScrollbar.kt` (`Modifier.cmpVerticalScrollbar`) |

Галерея новых компонентов (PNG, светлая/тёмная тема, без окна): `./gradlew :core:ui:jvmTest --tests '*KitGallery*'` →
`core/ui/build/kit-gallery/`. Добавляя компонент, дополняй `KitGalleryTest` и смотри результат глазами.

## Размеры окон и адаптивность

Раскладку экрана выбирают **только** через `core/ui` `view/layout/CmpWindowSize.kt` — своих `private val MediumFrom = 600.dp`
фичи не заводят. Меряется область экрана (`BoxWithConstraints`), а не всё окно: экран в панели мастера получает свой класс.

| Класс | Граница | Опорные окна | Обычная раскладка |
|---|---|---|---|
| `CmpWidthClass.Compact` | ширина < 600 | телефон 412×915, раскладной сложен 344×882 | одна колонка, вкладки |
| `CmpWidthClass.Medium` | 600–839 | раскладной разложен 690×829, планшет-портрет 800×1280 | две панели / форма диалогом |
| `CmpWidthClass.Expanded` | 840–1099 | телефон-ландшафт 915×412, окно desktop 800–1099 | master-detail в две колонки |
| `CmpWidthClass.Large` | ≥ 1100 | планшет-ландшафт 1280×800, desktop | три колонки |
| `isLowHeight` | высота < 480 при ширине ≥ 600 | телефон-ландшафт 915×412 | статус в шапку, главное без прокрутки; вкладки — по экрану |

```kotlin
CmpAdaptiveBox(modifier = Modifier.fillMaxSize()) { window ->
    when {
        window.isLowHeight -> LowLayout()
        window.atLeast(CmpWidthClass.Large) -> ThreeColumns()
        window.atLeast(CmpWidthClass.Medium) -> TwoPanes()
        else -> Tabs()
    }
}
// внутри своего BoxWithConstraints — `cmpWindowSize`; сами границы — `CmpBreakpoints.Medium / Expanded / Large / LowHeight`
```

- Классы — источник `design/CLAUDE.md` → «Размеры экранов»; новые границы появляются здесь и в макете вместе.
- Ширины колонок и панелей внутри класса (380–480 и т. п.) — решение экрана, их константы остаются в фиче.
- Раскладные: граница двух панелей — половина ширины (сгиб посередине); `FoldingFeature` пока не используется.
- Опорные окна рендерит галерея состояний (`StateGallery`, `feature/device/state` jvmTest) — образец для визуальной проверки.

## Ошибки запроса и форм

- **Текст ошибки** — ошибка фичи (sealed, с подтипом `Common(AppError)`) в `LCEState.Error` / поле state;
  экран разбирает её исчерпывающим `when`: `Common` → `AppError.message()` (общий текст `core/ui`: «Нет подключения
  к интернету», «Bluetooth выключен», «Связь с блоком прервана»…), свои подтипы → фразы экрана. Своих строк
  для общих ошибок фичи не заводят (подробнее — `docs/patterns.md`, «Ошибки фичи»).
- **Ошибка отправки формы не сдвигает форму.** Баннер не вставляется в поток формы над полями или под кнопкой:
  форма обычно центрирована, и появление баннера двигает поля и кнопку под пальцем. Показывай его поверх контента
  внизу экрана (с отступом от клавиатуры и навигационной панели, анимацией появления) или в заранее
  зарезервированном месте фиксированной высоты. Образец — `AuthBody(error = …)` в `feature/login`.
- **Поля подсвечиваются (`isError`) только когда виноват ввод** (сервер отклонил логин/пароль, не заполнено поле).
  При общей ошибке (`Common(AppError)` — нет связи и т.п.) поля не красятся.
- Блоки состояния вместо содержимого (ошибка загрузки списка, карточки) — `CmpStatePlaque` (`CmpStateBox` в старых
  экранах) с текстом причины и кнопкой «Повторить»; ошибка загрузки нейтральная, без красного. Они заменяют
  содержимое целиком, поэтому прыжка формы нет.

## Поля ввода и клавиатура

На iOS нет системного «Назад», который прячет клавиатуру, поэтому скрытие собрано в `core/ui`
(`input/KeyboardDismiss.kt`) и работает одинаково на всех платформах:

- **Тап вне поля** — `Modifier.clearFocusOnTapOutside()` стоит в корнях `App()`/`FlasherApp()` и внутри `CmpDialog`,
  `CmpFullScreenDialog`, `CmpBottomSheet` (у диалога своё окно). Нажатия он не потребляет: кнопки и строки списков
  срабатывают, фокус снимается на отпускании до их `onClick` (клик, сам запросивший фокус, его сохранит); жест со
  сдвигом дальше touch slop (прокрутка) фокус не снимает. Тап внутри `CmpTextField`/`CmpCodeField` фокус не трогает:
  они помечены `Modifier.keepFocusOnTap()`. Тем же модификатором помечай зоны, где клавиатура должна остаться
  (строка поля чата с кнопкой «Отправить»). Фичам свой `clearFocus()` по тапу писать не нужно.
- **Прокрутка** — `Modifier.hideKeyboardOnScroll()` на `LazyColumn`/scroll-контейнере рядом с полем (результаты
  поиска, отфильтрованный список, история чата, форма в `verticalScroll`): прокрутка пальцем/колесом снимает фокус и
  прячет клавиатуру; программная прокрутка, fling и `bringIntoView` (фокус на поле у края — он тоже скроллит как
  `UserInput`) — нет. Новый экран «поле + список» — ставь модификатор на список.
- **Return** — `CmpSearchField` показывает «Поиск» (`ImeAction.Search`), однострочный `CmpTextField` без своего
  `imeAction` — «Готово» (`ImeAction.Done`); если экран не передал `keyboardActions`, Done/Go/Search снимают фокус
  и прячут клавиатуру. Свои `keyboardOptions`/`keyboardActions` (вход, PIN, отправка в чате) не переопределяются;
  многострочное поле без `imeAction` оставляет перевод строки.

## Исключения из «только Cmp*»

Lazy-контейнеры (`LazyColumn`, `LazyRow`, `items {}`) и `Canvas` — сознательное
исключение (U-5): осмысленная обёртка неизбежно протечёт наружу `LazyListScope`/
`DrawScope`, поэтому фичи используют их напрямую. Coil в фичах запрещён — только
`CmpAsyncImage`/`CmpSubcomposeAsyncImage` (общий `ImageLoader` провайдится из
`composeApp`).

## Типографика

**Закон: текст — только стилями шкалы.** Размер, межстрочный, вес и шрифт (IBM Plex Sans 400/500/700 и Roboto Mono 500/700
из `core/ui/src/commonMain/composeResources/font/`, лицензии OFL — `core/ui/licenses/`) зашиты в 17 стилей
`CmpTextStyle`; своих размеров у текста нет.
Не хватает стиля — он добавляется в шкалу (`design/design-system/tokens/typography.css` → генератор токенов), а не
рисуется исключением на экране.

| Группа | Стили | Размер / межстрочный, вес | Где |
|---|---|---|---|
| Accent | `Accent1` · `Accent2` · `Accent3` | 88 · 56 · 40, Bold | крупные цифры, Highlight |
| Title | `Title1` · `Title2` | 32/34 · 28/30, Bold | заголовок экрана, Modal, ContentError, OTP |
| Headline | `Headline1` · `Headline2` · `Headline3` | 24/26 · 19/22 · 16/18, Bold | кнопки, табы, значения, топбар, чипы, жирный акцент |
| Paragraph | `Paragraph1` · `Paragraph2` · `Paragraph3` | 19/25 · 16/21 · 14/18, Medium | основной и вторичный текст |
| Additional | `Additional0` · `Additional1` · `Additional2` | 14/17 · 12/15 · 10/12, Bold | лейблы, подписи, бейджи |
| Mono | `Mono0` · `Mono1` · `Mono2` | 24/26 Bold · 16/22 · 14/18 Medium, Roboto Mono | технические имена (выходы CH1, VKEY); машинный текст: строки лога; время строки, мелкие коды |

- `CmpText(text, style = CmpTextStyle.Paragraph2, …, uppercase = false)` — `style` обязателен, параметров `fontSize`,
  `fontWeight`, `lineHeight` нет. Жирность меняется сменой стиля (`Paragraph2` → `Headline3`), а не весом.
- `autoSize = true` — короткая подпись встаёт в одну строку: размер уменьшается шагами 0,5sp от размера стиля
  (с учётом масштаба текста темы) до 70% от него, но не мельче 11sp. Не влезает и на минимуме: при `maxLines = 1` —
  минимум с многоточием, иначе обычный перенос в размере стиля. Для заголовков плиток, значений, тегов, табов,
  заголовка/подзаголовка карточки в тесных контейнерах; абзацы и длинные описания не трогать. Уже включено в
  `CmpTag`, `CmpChip`, сегменты `CmpTabRow`, `CmpButton`, заголовок `CmpListItem`, подпись и значение `CmpInfoRow`,
  заголовок `CmpTopAppBar(title: String)`. Реализация — `view/text/CmpTextAutoSize.kt`, тест — `CmpTextAutoSizeTest`.
- `cmpTextLinesHeight(style, lines)` — высота N строк стиля в `Dp` (межстрочный × N с масштабом текста темы и шрифта
  системы): место под подпись в блоке фиксированной высоты, чтобы 2 строки не обрезались, а 1 строка центрировалась
  в той же высоте (плитки команд «Проверки состояния»). Своих `dp` под высоту текста не подбирать.
- Внутри `AnnotatedString` допустимы `SpanStyle(fontWeight/color/background/fontFamily = Monospace)` — выделение
  фрагмента; размер в спане запрещён.
- Компоненты `core/ui` сами выбирают стиль своего текста (кнопка, поле, таб); фича стиль им не передаёт.
- Проверки (без исключений и baseline): detekt `specmp:RawTextSize` — `.sp`/`.em`/`.toSp()`, `fontSize =`,
  `lineHeight =`, `TextStyle(...)`, `TextUnit` (кроме `letterSpacing`) везде вне `core/ui`; UI-аудит —
  строгие правила `raw_sp`, `bare_text_style`, `text_size_arg`, `text_unit` ([`code-quality.md`](code-quality.md),
  «UI-аудит»). `TextStyle` строится только в `core/ui/theme/CmpTheme.kt` (`CmpTypography`, внутренний).
- Роли Material3 (`MaterialTheme.typography`) внутри `core/ui` — алиасы на шкалу (таблица в `typography.css`).

---

## Правила сигнатур компонентов

Допустимые типы параметров в `Cmp*`-функциях:
- ✅ `androidx.compose.ui.*` — всегда разрешено (`Modifier`, `Color`, `Dp`, `Shape`, `Alignment`, ...)
- ✅ `androidx.compose.foundation.*` — разрешено (`BorderStroke`, `KeyboardOptions`, `RowScope`, ...)
- ✅ Собственные enum/data class, объявленные в том же файле
- ❌ НЕ использовать типы `androidx.compose.material3.*` в сигнатурах (`ButtonColors`, `CardColors`, ...)

Для Material3-специфичных параметров — создать локальный enum и выполнить маппинг внутри обёртки:

```kotlin
// ❌ Плохо — material3-тип утекает в сигнатуру
fun CmpTextField(colors: TextFieldColors)

// ✅ Хорошо — собственный enum, маппинг внутри
enum class CmpTextFieldStyle { Filled, Outlined }
fun CmpTextField(style: CmpTextFieldStyle = CmpTextFieldStyle.Outlined) {
    when (style) {
        CmpTextFieldStyle.Outlined -> OutlinedTextField(...)
        CmpTextFieldStyle.Filled   -> TextField(...)
    }
}
```

---

## Добавление нового компонента

1. Выбрать нужную папку в `core/ui/.../view/` (или создать новую по категории)
2. Создать `Cmp<ComponentName>.kt`
3. Объявить `@Composable fun Cmp<ComponentName>(...)` только с типами параметров из `compose.ui` / `compose.foundation`
4. Для Material3-специфичных параметров — создать локальный enum/class и выполнить маппинг внутри
5. В реализации — свободно использовать любые material3-composable
6. Обновить таблицу компонентов выше

---

## Эффекты: нажатие, рамки, фон, блюр

Примитивы `core/ui/view/effect/` (блюр — haze 2.1, его типы наружу не отдаются):

| Что | API | Правило |
|---|---|---|
| Нажатие | `Modifier.cmpPressable(onClick, enabled, shape, role)` | сжатие до `CmpMotion.PRESS_SCALE` пружиной + ripple чернил + фокус-кольцо `borderFocus` 3dp; все интерактивные `Cmp*` нажимаются так |
| Рамка | `Modifier.cmpBorder(width, color \| brush, shape)` | толщина 0 (`CmpBorderWidth.buttons`) — рамки нет |
| Фон экрана | `Modifier.cmpBackdrop(CmpBackdrop.Home \| Auth)` | цвет страницы + синее свечение бренда сверху справа и тёплое снизу слева; градиентные фоны экранов делаются только им |
| Фон страницы по теме | `Modifier.cmpPageBackground()` | фон текущей темы (`CmpThemeProvider`): свечение (`cmpBackdrop(Home)`), заливка или градиент; для своих рамок вроде предпросмотра «Оформления» — сам экран фон получает от `CmpScaffold` |
| Блюр под топбаром | встроен в `CmpScaffold` | топбар прозрачный; когда контент уезжает под него (контент рисуется под топбаром через `contentPadding` списка), за 80dp прокрутки нарастает лёгкий прогрессивный блюр с тинтом страницы |
| Стекло | `Modifier.cmpGlassSurface(state, shape)` | блюр `CmpBlur.glass` + градиент 0 → 5% чернил + градиентная рамка 1dp; источник — `rememberCmpBlurState()` + `Modifier.cmpBlurSource(state)` |
| «Уменьшить движение» | `cmpReduceMotion()` | системная настройка (Android — масштаб анимаций 0, iOS — Reduce Motion, desktop — всегда `false`): бесконечные анимации (вращение, пульс, уровень звука) рисуются статично, состояние передают подпись, иконка и тип обводки |
| Полоса блюра у края | `Modifier.cmpEdgeBlur(state, CmpBlurEdge.Top \| Bottom) { alpha }` | для своих панелей вне `CmpScaffold`; `alpha` читается без рекомпозиции |
| Затухание у краёв прокрутки | `Modifier.cmpScrollEdgeFade(scrollState, fade)` (`navigation/CmpTabScroll.kt`) | горизонтальный ряд с `horizontalScroll`: контент гаснет на ширину `fade` у края, за которым есть ещё прокрутка (появление — `CmpMotion.FAST_MS`, Reduce Motion — сразу); ставится до `horizontalScroll`. Ширина — токеном отступа: у `CmpTabRow` `space24`, у рядов «до краёв экрана» — `space8` |

## Система тем

Источник истины — CSS-токены макетов `design/design-system/tokens/{colors,typography,spacing}.css`. Kotlin-токены
генерируются в `core/ui/.../theme/tokens/` (`CmpColors.kt`, `CmpTypeTokens.kt`, `CmpDimenTokens.kt`) скриптом
`scripts/ds-tokens/generate.py`; руками не правятся, расхождение ловит pre-commit хук `ds-tokens`
(`generate.py --check`), тесты — `quality/script-tests/test_ds_tokens.py`. Поменяли токен в дизайне — запустите
`scripts/ds-tokens/generate.py` и закоммитьте результат вместе с CSS.

Именование: CSS-переменная в camelCase.

| CSS | Kotlin |
|---|---|
| `--background-surface-highlight`, `--border-light`, `--brand-primary-default`, `--warning-highlight`, `--bus-can` | `CmpTheme.colors.backgroundSurfaceHighlight`, `.borderLight`, `.brandPrimaryDefault`, `.warningHighlight`, `.busCan` |
| `--space-16`, `--screen-padding-h` (+ `@media ≥600`) | `CmpSpacing.space16`, `CmpSpacing.screenPaddingH` / `screenPaddingHMedium` |
| `--r-buttons-radius`, `--r-card-medium-radius` | `CmpRadius.buttons`, `CmpRadius.cardMedium` (9999 — пилюля) |
| `--w-inputs-width`, `--w-focus-width` | `CmpBorderWidth.inputs`, `CmpBorderWidth.focus` (0 — рамку не рисовать) |
| `--icon-m`, `--icon-xs` (12, значок бейджа), `--h-button-l`, `--h-input`, `--touch-min`, `--tab-min-width`, `--state-max-width` | `CmpSize.iconM`, `CmpSize.iconXs`, `CmpSize.buttonL`, `CmpSize.input`, `CmpSize.touchMin`, `CmpSize.tabMinWidth`, `CmpSize.stateMaxWidth` |
| `--blur-glass`, `--press-scale`, `--motion-standard` | `CmpBlur.glass`, `CmpMotion.PRESS_SCALE`, `CmpMotion.STANDARD_MS` / `standardEasing` |
| `--motion-state-delay` (только `<N>ms`, без кривой) | `CmpMotion.STATE_DELAY_MS` |
| `--t-paragraph2-size/-line` | только через `CmpText(style = CmpTextStyle.Paragraph2)` |
| `--t-mono1-size/-line`, `--font-mono` | только через `CmpText(style = CmpTextStyle.Mono1)`; стили `mono*` — Medium и шрифт `--font-mono` (Roboto Mono) |

Палитра — сине-белая: поверхности строятся ступенями прозрачности «чернил» над страницей (`backgroundSurface*`,
`border*`); имена `foregroundOnDark*` из kit означают «на странице» (чернила в обеих темах), `foregroundOnLight*` —
«на заливке чернилами». Роли Material3 (`MaterialTheme.colorScheme`, только внутри `core/ui`) — алиасы на семантику
(`primaryContainer` → `brand-primary-highlight`, `surfaceVariant`/`secondaryContainer` → `background-surface-highlight`,
`errorContainer` → `error-highlight`, `tertiaryContainer` → `warning-highlight`); фичи и `core/*` берут цвета только
из `CmpTheme.colors` (`cmpThemeColors()` удалён).

Доменные цвета — `cmpDomainColors()` (`theme/CmpDomainColors.kt`): `success`, `warning`/`warningContainer` и шины
(`busCan`, `busCanFd`, `busLin`, `busBean`, `busImmobilizer`, `busUnknown`) и звёзды оценки `rating`/`ratingHighlight`
(`--rating-default`/`--rating-highlight`, в пользовательских темах не перекрашиваются) берутся из тех же токенов; слой
камеры — свои значения.

Сырые цвета в фичах (`Color(0x…)`, `Color.White`/`Black`/…, `Color(r, g, b)`) запрещены (UI-аудит `hex_color`,
`raw_color`); нет подходящей роли — токен в `colors.css` и перегенерация. `Color.Transparent`/`Unspecified` допустимы.

```kotlin
// Прочитать текущую тему
val isDark by LocalThemeIsDark.current

// Переключить тему
var isDark by LocalThemeIsDark.current
isDark = !isDark
```

Выбор темы запоминается между запусками: `AppTheme(onThemeChange, themeStore = DefaultAppThemeStore)` в корне
приложения (`App`, `FlasherApp`) берёт сохранённый выбор (`theme/AppThemeStore.kt`, платформенный `Settings` процесса
`platformSettings` из `core/common/di`, ключ `app_theme_dark`), а пока пользователь не переключал тему — системную. Переключение через `LocalThemeIsDark`
сохраняется само. Галереи и тесты вызывают `AppTheme` без хранилища — тема как в системе, сохранённый выбор на
снимки не влияет.

Пользовательская тема (экран «Оформление») — `AppTheme(…, customThemeStore = DefaultCustomThemeStore)` в корне `App`
(`theme/CustomThemeStore.kt`, тот же `platformSettings`, ключ `app_theme_custom`, значение — JSON файла темы
`ThemeFileCodec`); `FlasherApp`, галереи и тесты — без хранилища, тема по умолчанию. Модель — `theme/custom/`
(`ThemeSpec`: светлая и тёмная независимо, палитра из 12 ролей, форма, размеры, кнопки, фон; `ThemePreset` — готовые
темы, `Pandora` = CSS-токены), формат файла — `theme/custom/data/` (DTO + маппер). `CmpThemeProvider(spec, isDark)`
выводит из режима темы цвета (`ThemeColorDerivation`: неизменённая роль отдаёт CSS-токен как есть, изменённая
перекрашивает свои токены с их прозрачностью), радиусы, стиль кнопок/чипов, масштаб текста и фон страницы, и
раздаёт их через internal-локали; им же оборачивается предпросмотр (`feature/appearance`). Внутри `CmpThemeProvider`
`LocalThemeIsDark` — его `isDark` (только чтение: `cmpDomainColors()` и др. видят режим предпросмотра); `AppTheme` отдаёт
содержимому своё записываемое состояние (переключатель в меню). Поэтому:

- `CmpTheme.colors` — из `LocalCmpColors`, `MaterialTheme.colorScheme` — выведенная схема;
- `CmpRadius.*` — `@Composable`-геттеры из `LocalCmpRadii` (`CmpRadii`, значения по умолчанию — CSS из
  `spacing.css`): читаются **только в composition**. Вне её (Modifier-фабрики, `val` верхнего уровня, `remember`-
  лямбды без композиции) — передайте радиус параметром или сделайте геттер `@Composable @ReadOnlyComposable`;
  Modifier-фабрики `@Composable` не делать;
- масштаб текста темы (`TextScale`: 80/100/115/130/150%) умножается на системный, но итог не больше 150%
  (`effectiveTextScale`): при системном ≥150% тема не увеличивает текст, а 80% уменьшает его при любом системном.
  `CmpSpacing`/`CmpSize`/`CmpBorderWidth` от темы не зависят.
