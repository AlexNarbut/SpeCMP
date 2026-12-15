// Точка входа кадра: каждая Promo*.jsx регистрирует window.PromoRender(params).
(function () {
  const q = new URLSearchParams(location.search);
  const params = { f: q.get("f") || "home", s: q.get("s") || "", v: q.get("v") || "base", dark: q.get("t") === "d" };
  const el = window.PromoRender ? window.PromoRender(params) : null;
  ReactDOM.createRoot(document.getElementById("root")).render(
    <div data-theme={params.dark ? "dark" : undefined} style={{ height: "100%", background: "var(--background)", color: "var(--on-background)" }}>{el}</div>
  );
  // find=<текст> — прокрутить экран к элементу с этим текстом (плитка ниже первого экрана).
  const find = q.get("find");
  const scrollToFind = () => {
    if (find) {
      const hit = Array.from(document.querySelectorAll("#root *")).find((n) => n.children.length === 0 && n.textContent.trim() === find);
      let box = hit && hit.parentElement;
      while (box && !(box.scrollHeight > box.clientHeight && /auto|scroll/.test(getComputedStyle(box).overflowY))) box = box.parentElement;
      if (box) {
        const r = hit.getBoundingClientRect(), b = box.getBoundingClientRect();
        box.scrollTop += r.top - b.top - box.clientHeight / 2;
      }
    }
  };
  // Повтор — под нагрузкой доски (все кадры сразу) шрифты и раскладка дозревают позже.
  setTimeout(() => { scrollToFind(); document.body.setAttribute("data-ready", "1"); }, 1200);
  setTimeout(scrollToFind, 3000);
})();
