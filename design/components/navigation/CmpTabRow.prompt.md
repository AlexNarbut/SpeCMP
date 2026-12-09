Tab row — switch views inside one screen. Fixed (equal width) or scrollable. Selected label and indicator are primary.

```jsx
<CmpTabRow tabs={[{title:"Схема"},{title:"Точки"},{title:"Журнал"}]}
  selectedTabIndex={tab} onTabSelected={setTab} />
```

Scrollable: the selected tab smoothly scrolls to the center (first/last — to the edge, no animation on first show); content fades by var(--space-24) on the sides that hide more tabs (var(--motion-fast)); nothing fades or scrolls when all tabs fit.
