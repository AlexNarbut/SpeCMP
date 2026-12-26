/* Плашка состояния — один каркас на ошибку, пусто, не найдено и загрузку: слот картинки → факт → одна фраза-путь →
   одно действие. Ошибка нейтральная (без красного), пусто — мягкий тон бренда. Картинка — сцена SpecStateArt
   (design/res/illustrations/state/state-art.js), при крупном тексте и в низком месте (short — плашка с картинкой выше
   доступной высоты, альбомная ориентация) слот уходит. */

const STP_CSS = `
.stp { box-sizing: border-box; width: 100%; max-width: var(--state-max-width); margin-inline: auto; display: flex; flex-direction: column; align-items: center; text-align: center;
  gap: var(--space-12); padding: var(--space-32) var(--space-24) var(--space-24);
  border-radius: var(--r-card-large-radius); border: 1px solid var(--border-highlight);
  background: var(--background-surface-card); color: var(--foreground-on-dark-primary-default); }
.stp.is-empty { background: var(--brand-primary-highlight); border-color: transparent; }
.stp .stp-art { flex: none; width: 168px; height: 126px; display: inline-flex; align-items: center; justify-content: center; }
.stp .stp-art > svg { width: 100%; height: 100%; }
.stp .stp-t, .stp .stp-b { margin: 0; text-wrap: balance; }
.stp .stp-b { max-width: 34ch; text-wrap: pretty; }
.stp .stp-act { align-self: stretch; display: flex; flex-direction: column; margin-top: var(--space-8); }
.stp.is-loading { padding: var(--space-24); gap: var(--space-8); }
.stp.is-loading .stp-art { height: 84px; }
.stp.is-compact { flex-direction: row; text-align: left; gap: var(--space-12);
  padding: var(--space-12) var(--space-12) var(--space-12) var(--space-16); border-radius: var(--r-card-medium-radius); }
.stp.is-compact .stp-sign { flex: none; width: var(--icon-xl); height: var(--icon-xl); border-radius: var(--r-icon-radius);
  background: var(--background-surface-highlight); display: inline-flex; align-items: center; justify-content: center; }
.stp.is-compact { flex-wrap: wrap; }
.stp.is-compact .stp-grow { flex: 1 1 200px; min-width: 0; display: flex; flex-direction: column; gap: var(--space-4); }
.stp.is-compact .stp-act { align-self: center; margin: 0 0 0 auto; }
[data-font="xxl"] .stp:not(.is-loading) .stp-art { display: none; }
.stp.is-short:not(.is-loading) .stp-art { display: none; }
[data-font="xxl"] .stp:not(.is-compact) { padding: var(--space-24) var(--space-16) var(--space-16); }
[data-font="xxl"] .stp.is-compact { flex-direction: column; align-items: stretch; padding: var(--space-16); }
[data-font="xxl"] .stp.is-compact .stp-sign { display: none; }
[data-font="xxl"] .stp.is-compact .stp-act { align-self: stretch; }
`;

if (typeof document !== "undefined" && !document.getElementById("stp-css")) {
  const st = document.createElement("style");
  st.id = "stp-css";
  st.textContent = STP_CSS;
  document.head.appendChild(st);
}

const STP_DS = window.PandoraSpecDesignSystem_b8d6e1;
const STP_INK2 = "var(--foreground-on-dark-secondary-default)";

// kind: error | empty | notFound | loading. art — имя сцены SpecStateArt; icon — знак компактной строки (CmpIcons).
// action: { text, type: Secondary | Accent }. short — места по высоте не хватает для картинки: без неё.
function StatePlaque({ kind = "error", art, icon, title, message, action, compact, still, short }) {
  const { CmpText, CmpButton, CmpIcon, CmpCircularProgressIndicator } = STP_DS;
  const cls = ["stp", kind === "empty" ? "is-empty" : "", kind === "loading" ? "is-loading" : "", compact ? "is-compact" : "", short ? "is-short" : ""].join(" ");
  const role = kind === "error" ? "alert" : "status";
  if (compact) {
    return (
      <div className={cls} role={role}>
        {icon ? <span className="stp-sign" aria-hidden="true"><CmpIcon icon={icon} size={24} color={STP_INK2} /></span> : null}
        <span className="stp-grow">
          <CmpText variant="headline3" as="span">{title}</CmpText>
          {message ? <CmpText variant="paragraph3" as="span" color={STP_INK2}>{message}</CmpText> : null}
        </span>
        {action ? <span className="stp-act"><CmpButton type="Secondary" size="S" text={action.text} /></span> : null}
      </div>
    );
  }
  if (kind === "loading") {
    return (
      <div className={cls} role={role} aria-busy="true">
        <span className="stp-art"><CmpCircularProgressIndicator size={48} strokeWidth={4} /></span>
        <CmpText variant="paragraph2" as="p" color={STP_INK2} className="stp-b">{message}</CmpText>
      </div>
    );
  }
  return (
    <div className={cls} role={role}>
      {art ? <span className="stp-art"><SpecStateArt name={art} still={still} /></span> : null}
      <CmpText variant="headline1" as="p" className="stp-t">{title}</CmpText>
      {message ? <CmpText variant="paragraph2" as="p" color={STP_INK2} className="stp-b">{message}</CmpText> : null}
      {action ? <span className="stp-act"><CmpButton type={action.type || "Secondary"} text={action.text} fullWidth /></span> : null}
    </div>
  );
}

Object.assign(window, { StatePlaque });
