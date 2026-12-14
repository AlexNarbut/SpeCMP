RatingBar — оценка 1–5 целыми звёздами (Material Icons `star` / `star_border`). Заливка — токен `--rating-default` (свой «рейтинговый» токен, ≥ 3:1 к фону в обеих темах), нажатие — фон `--rating-highlight`.

Состояния: пусто · выбрано N · наведение (desktop, подсветка до курсора) · нажатие · заблокировано (opacity .5) · ошибка (контур и подпись `--error`).
Клавиатура: Tab — фокус на группу, ←/→ ↑/↓ — изменить, Home/End — 1/5.

```jsx
<CmpRatingBar
  value={rating}
  onValueChange={setRating}
  labels={["Очень плохо", "Плохо", "Нормально", "Хорошо", "Отлично"]}
  placeholder="Оцените приложение"
  error={submitted && !rating ? "Поставьте оценку" : ""}
/>
<CmpRatingBar size="compact" value={4} disabled />
```

Страница компонента: `components/forms/CmpRatingBar.card.dc.html`.
