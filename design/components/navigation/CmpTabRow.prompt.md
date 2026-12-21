Tab row — switch views inside one screen. Fixed (equal width) or scrollable. Selected label and indicator are primary.

```jsx
<CmpTabRow tabs={[{title:"Схема"},{title:"Точки"},{title:"Журнал"}]}
  selectedTabIndex={tab} onTabSelected={setTab} />
```

Scrollable: the selected tab smoothly scrolls to the center (first/last — to the edge, no animation on first show); content fades by var(--space-24) on the sides that hide more tabs (var(--motion-fast)); nothing fades or scrolls when all tabs fit.

Adaptive (`minTabWidth`, e.g. 88 (token `--tab-min-width` = 88 → `CmpSize.tabMinWidth` is pending)): segments are never narrower than the minimum (or their label). If the sum fits the
track, free width is shared equally (each segment grows by the same amount); if not, the row scrolls, the selected
segment slides to the center with `behavior: smooth` and the hidden side fades. Use it when the number of tabs changes
with the mode (e.g. «Проверка состояния»: 2–4 tabs) — one component covers 412 and 1280 without a breakpoint.

```jsx
<CmpTabRow minTabWidth={88} tabs={[{title:"Пульт"},{title:"Подробно"},{title:"CAN команды"},{title:"Выходы"}]}
  selectedTabIndex={tab} onTabSelected={setTab} />
```
