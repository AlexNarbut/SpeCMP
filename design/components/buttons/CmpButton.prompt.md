CmpButton — единственная кнопка кита (как `CmpButton` в `core/ui`). Скруглённый прямоугольник `--r-buttons-radius`, без тени; подпись КАПСОМ, IBM Plex Sans 700, стиль по размеру. Нажатие — scale .96 + рябь 10%; disabled — ступень `--background-surface-ultra-highlight`, текст disabled.

**`type` обязателен** (значения по умолчанию нет; без него — `console.warn` и отрисовка как Primary). Выбор по роли кнопки на экране:

| type | Вид | Когда |
|---|---|---|
| `Accent` | синяя заливка `brand-primary` | главное действие экрана/флоу; подтверждение диалога; «Повторить» в диалоге ошибки |
| `Primary` | заливка чернилами (цвет текста темы) | служебные кнопки — не главное действие |
| `Secondary` | ступень чернил + рамка 1px | второстепенные действия; «Повторить» на экране/в состоянии ошибки |
| `Tertiary` | без фона | малозаметные действия («Подробнее», «Отмена» рядом с главной) |
| `Danger` | красная заливка | разрушительные действия (удалить, сбросить, стереть) |

На экране — одна Accent-кнопка. Разрушительное с риском потери данных — `CmpHoldToConfirmButton`.

Размеры `size` (высота из токенов `--h-button-*`): `S` 48 · `M` 52 · `L` 52 (по умолчанию) · `XL` 56. Подпись: S/M — headline3, L — headline2, XL — headline1.

Прочие пропсы: `icon` — иконка 24 слева от подписи; `fullWidth` — на всю ширину; `loading` — подпись скрыта (ширина сохраняется), вместо неё спиннер, нажатие заблокировано; `disabled`.

```jsx
<CmpButton type="Accent" text="Начать обучение" icon="play_arrow" fullWidth onClick={start} />
<CmpButton type="Secondary" text="Повторить" icon="refresh" onClick={retry} />
<CmpButton type="Primary" text="Открыть настройки" icon="settings" onClick={openSettings} />
<CmpButton type="Tertiary" text="Подробнее" onClick={open} />
<CmpButton type="Danger" text="Удалить" onClick={del} />
<CmpButton type="Accent" text="Сохранить" loading />
```

`CmpOutlinedButton` и `CmpTextButton` — устаревшие обёртки (`Secondary` и `Tertiary`), в новых макетах — `CmpButton` с явным `type`.
