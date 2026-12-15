Modal dialog — confirm or choose. 28dp corners, scrim behind. Title + body + full-width buttons stacked (confirm on top); optional centered icon. Confirm — `CmpButton type="Accent"` (destructive — `Danger`), dismiss — `Secondary`/`Tertiary`. Wrap the screen in `position:relative` so the scrim fills it.

```jsx
<CmpDialog open={ask} onDismissRequest={close}
  icon="Delete" title="Удалить объект?" text="Это действие необратимо."
  dismissButton={<CmpButton type="Tertiary" text="Отмена" fullWidth onClick={close} />}
  confirmButton={<CmpButton type="Danger" text="Удалить" fullWidth onClick={del} />} />
```
