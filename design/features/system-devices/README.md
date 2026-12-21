# Устройства системы: версия ПО меток и брелоков (system-devices)

**Бриф:** design/briefs/tag-firmware-version.md · **Концепты:** design/briefs/tag-firmware-version/concepts.md
**Утверждено владельцем:** ещё нет (выбран концепт A «Строка ПО» — выбор автора, ждёт владельца)

Дополнение к экрану `design/features/peripheral-devices/` (строка A, сводка, шит «Подробнее», диалоги режима
прошивки — без изменений). Здесь — только новое: версия ПО метки и брелока в строке и в «Подробнее», проверка
свежей версии на сервере, версии в подтверждении «Обновить». Код экрана —
`feature/device/peripherals/.../ui/presentation/system/` (`SystemDevicesParts.kt`, `SystemDevicesScreen.kt`).

## Файлы
- **SystemDevices.dc.html** + **SystemDevices.jsx** — прототип; переключатели: состояние, шит, окно, тема, шрифт.
  Query: `state`, `sheet`, `window`, `theme`, `font=large`, `bare=1`. Открывать через http-сервер от корня
  репозитория (jsx по `file://` не грузится): `python3 -m http.server 8791 --directory <репозиторий>` →
  `http://127.0.0.1:8791/design/features/system-devices/SystemDevices.dc.html`.
- **SystemDevicesStates.dc.html** — холст: список (4 состояния) и шит (8 состояний), Compact в масштабе 0,5.
- Иконки типов — `../peripheral-devices/icons/` (легаси, как в коде `DeviceIcon`).

## Вход
Плитка «Устройства системы» расширенного монтажа (`psGo('peripheral-devices')`; новый макет — `psGo('system-devices')`).
Только Bluetooth.

## Экран
Сверху вниз, без изменений: шапка `CmpTopAppBar` → `BlockHeader` → `Summary` → группы `GroupHeader` + `DeviceRow`.
Новое:

| Где | Что | Компонент / стиль |
|---|---|---|
| `DeviceRow`, строка показателей (`CmpFlowRow`) после батареи | «ПО 2.14» — только если блок сообщил версию и устройство на связи | `CmpText` `Headline3`, чернила основные (как значения сигнала и батареи) |
| там же, следом | отметка «Новая 2.20» — только если на сервере версия новее установленной | `CmpRow`: `CmpIcon(ArrowCircleUp, tint = infoDefault, CmpSize.iconM)` + `CmpText` `Headline3` чернилами; зазор `space4`. Не `CmpTag` — см. «Решения вне кита» |
| «Подробнее», первая строка полей (до «Тип») | «Версия ПО»: подпись `Paragraph3` вторичными; значение `Headline2` (или «Блок не сообщает» `Paragraph2` вторичными); «до потери связи» `Paragraph3` рядом для устройства без связи | как `CmpInfoRow(compact = true)` + строка статуса под значением |
| «Подробнее», строка статуса | иконка 24 + текст `Paragraph2`, высота ≥ 48; у ошибки справа `CmpButton` Secondary S «Повторить» с `CmpIcons.Refresh` | `CmpRow`, `CmpCircularProgressIndicator` 20 при проверке |
| «Подробнее», «Обновить» | Accent — если на сервере есть новее или установленная неизвестна, а на сервере версия есть; Secondary — актуальная, проверка идёт или не удалась, прошивок нет; выключена без связи (как сейчас) | `CmpButton` `fullWidth` |
| Шит Compact | шапка «Подробнее» и кнопки закреплены, прокручиваются только поля (как `DetailsSheetBody` сейчас) | — |
| Диалог «Обновить X?» | блок «Сейчас 2.14 → Будет 2.20» на `--background-surface-highlight`, радиус `cardSmall`: подписи `Additional0` вторичными, версии `Mono0`; стрелка `ArrowForward` вторичными; без известной установленной — «—» | в существующем диалоге `FirmwareStep.Confirm` над текстом |

Окна (как в коде, `WideFrom` 760): Compact — шит; ландшафт 915, Medium 800, Expanded — список (до 640) + панель
деталей 380 / 460 справа, выбранная строка с рамкой `--border-focus`. Новые элементы в панели те же, что в шите.

## Состояния
| Состояние | query | Что показываем | Источник в VM | Переход |
|---|---|---|---|---|
| актуальная | `?state=normal` (`&sheet=tag`) | «ПО 2.20»; в шите «Актуальная» ✓, «Обновить» Secondary | `firmware[model] = Latest(v)`, `installed == v` | — |
| есть новее | `?state=update-available` | «ПО 2.14» + «Новая 2.20»; в шите «Доступно обновление: 2.20», «Обновить» Accent | `Latest(v)`, `v.relationTo(installed) == Newer` | «Обновить» → диалог |
| проверка | `?state=checking&sheet=tag` | в строке только «ПО 2.14»; в шите спиннер «Поиск обновлений…» | `firmware[model] = Loading` | итог |
| сервер недоступен | `?state=check-failed&sheet=tag` | в строке только «ПО 2.14»; в шите «Нет связи с сервером» + «Повторить» | `Failed` | «Повторить» → `Loading` |
| прошивок на сервере нет | — (текст в таблице) | в шите «На сервере прошивок нет», «Обновить» Accent нет → Secondary | `NotFound` | — |
| метка без связи | `?state=offline-tag&sheet=tag` | строка как сейчас (тон ошибки, без показателей); в шите «2.14 · до потери связи» и статус сервера; «Обновить» выключена | `link == OFFLINE`, версия из последнего ответа в сессии | — |
| версия неизвестна | `?state=unknown-version&sheet=tag` | в строке версии нет; в шите «Блок не сообщает» + «На сервере: 2.20»; «Обновить» Accent | `installed == null` | «Обновить» |
| брелок | `?state=update-available&sheet=fob` | то же, тип «Брелок», без «Поморгать» и батареи | | |
| подтверждение | `?state=updating` | диалог с «Сейчас → Будет» | `FirmwareStep.Confirm` | дальше — существующие `Waiting`, `Closing` |
| окна, тема, шрифт | `&window=landscape|medium|expanded`, `&theme=dark`, `&font=large` | | | |

## Desktop
Панель деталей 460 при ширине ≥ 1100; клавиатура — Tab по строкам, Enter выбирает; кнопка «Повторить» в фокусе
после ошибки не перехватывает фокус.

## Решения
- 2026-12-21, автор (ждёт владельца): концепт A — версия строкой показателей, отметка «Новая X», статус в «Подробнее».
- Допущение: обновление не считается «Требуют внимания» и не красит строку.
- Допущение: «Обновить» при актуальной версии — Secondary, не скрываем (перепрошивка бывает нужна).

## Кандидаты в кит
- «Значение + отметка статуса» (иконка тона + текст чернилами) — уже второй экран после проверки прошивки; при
  третьем — вариант `CmpTag` с текстом чернилами (см. ниже).

## Решения вне кита
- Отметка «Новая X» — не `CmpTag(tone = Info)`: у тега текст и иконка цветом тона на `--info-highlight`, в светлой
  теме это 2.98 : 1 (ниже 3 даже для UI) и противоречит `DESIGN.md` («текст чернилами»). Предложение в кит — тон тега
  с текстом чернилами; до решения — сборка по месту из `CmpIcon` + `CmpText`.

## Нужна иконка
н/п — все глифы есть в `CmpIcons`: `ArrowCircleUp`, `CheckCircle`, `CloudOff`, `CloudDone`, `Refresh`,
`SystemUpdate`, `ArrowForward`.

## Motion и вибрация
| Элемент | Триггер | Частота | Длительность | Reduced | Вибрация |
|---|---|---|---|---|---|
| отметка «Новая X» в строке | пришёл ответ сервера | раз за экран | проявление `--motion-fast` 150 мс | сразу | нет |
| строка статуса в шите | смена `Loading → итог` | редко | `--motion-fast` | сразу | нет |
| спиннер «Поиск обновлений…» | реальный запрос | пока идёт | системный | статичная иконка `Sync` | нет |

## Доступность
| Элемент | Подпись (ru) | Роль | Порядок | Примечание |
|---|---|---|---|---|
| строка устройства | «Метка 1, в зоне, ПО 2.14, доступна 2.20» | кнопка | как сейчас | версия и «доступна» входят в описание строки |
| статус версии в шите | текст строки | live region (polite) | после значения | смена «Поиск…» → итог озвучивается |
| «Повторить» | «Повторить проверку версии» | кнопка | после статуса | |
| диалог | «Сейчас 2.14, будет 2.20» | группа | до текста | |

Смысл не только цветом: «Новая 2.20» — текстом, иконка лишь дублирует. Крупный текст: строка показателей
переносится, отметка уходит на следующую строку целиком (без обрезки).
Контраст (`contrast.py`): чернила на карточке/странице — 15.7–17.6; `--info-default` (иконка) на карточке — light
3.61 / dark 7.13, на странице — 3.33 / 7.97 (UI ≥ 3, ок); на `--warning-highlight` (строка с предупреждением) —
light 2.96 (P2: смысл держит текст); `--success-default` на карточке — 3.43 / 7.82.

## Тексты
| Ключ | ru | en (смысл) |
|---|---|---|
| `peripherals_system_format_version` | ПО %1$s | FW %1$s |
| `peripherals_system_format_update` | Новая %1$s | New %1$s |
| `peripherals_system_a11y_firmware` | ПО %1$s, доступна %2$s | firmware %1$s, %2$s available |
| `peripherals_details_label_firmware` | Версия ПО | Firmware version |
| `peripherals_details_value_firmware_unknown` | Блок не сообщает | Not reported by the unit |
| `peripherals_details_value_firmware_stale` | до потери связи | before the link was lost |
| `peripherals_details_format_firmware_update` | Доступно обновление: %1$s | Update available: %1$s |
| `peripherals_details_value_firmware_actual` | Актуальная | Up to date |
| `peripherals_details_loading_firmware_check` | Поиск обновлений… | Checking for updates… |
| `peripherals_details_error_firmware_server` | Нет связи с сервером | No connection to the server |
| `peripherals_details_value_firmware_not_found` | На сервере прошивок нет | No firmware on the server |
| `peripherals_details_format_firmware_server` | На сервере: %1$s | On the server: %1$s |
| `peripherals_details_a11y_firmware_retry` | Повторить проверку версии | Retry version check |
| `peripherals_firmware_label_current` | Сейчас | Current |
| `peripherals_firmware_label_target` | Будет | New |

Кнопка «Повторить» — существующий `peripherals_system_btn_retry`. Значение «—» в диалоге — литерал не нужен:
`peripherals_firmware_value_unknown` «—».

## Открытые вопросы
См. «Открытые вопросы» брифа: откуда версия метки (в протоколе её нет), есть ли метки и брелоки в каталоге прошивок
сервера, «Обновить» при актуальной версии.
