// Ассистент 2.0 — голосовой ввод по брифу (uploads/assistant-2-design-brief.html), HUD-концепция.
// VoiceFrame2({ variant: a|b, scene, win: phone|desktop, dark, lang: ru|en, still, seq })
// VoiceEntry({ kind: search|panel, state: idle|listen, dark, lang, still }) — точка входа на существующем экране (вопрос 7).

const { CmpIcon, CmpText, CmpButton, CmpOutlinedButton, CmpIconButton, CmpCard, CmpListItem, CmpInfoRow, CmpTextField, CmpTopAppBar, CmpCircularProgressIndicator } = window.PandoraSpecDesignSystem_b8d6e1;
const { useState, useEffect, useContext, createContext } = React;

(function css() {
  if (document.getElementById("va2-css")) return;
  const s = document.createElement("style");
  s.id = "va2-css";
  s.textContent = `
@keyframes v2Spin{to{transform:rotate(360deg)}}
@keyframes v2SpinR{to{transform:rotate(-360deg)}}
@keyframes v2Pulse{0%,100%{transform:scale(1);opacity:.85}50%{transform:scale(1.06);opacity:1}}
@keyframes v2Bar{0%,100%{transform:scaleY(.25)}50%{transform:scaleY(1)}}
@keyframes v2Blink{0%,49%{opacity:1}50%,100%{opacity:0}}
@keyframes v2Breath{0%,100%{opacity:.75}50%{opacity:1}}
@keyframes v2In{from{opacity:0;transform:translateY(10px)}to{opacity:1;transform:none}}
.v2-in{animation:v2In .35s cubic-bezier(.2,0,0,1) both}
.v2-b:focus-visible{outline:2px solid var(--border-focus);outline-offset:3px}
[data-v2-still] [data-v2-anim]{animation:none!important}
@media (prefers-reduced-motion:reduce){[data-v2-anim]{animation:none!important}}`;
  document.head.appendChild(s);
})();

const LangCtx = createContext("ru");
const StillCtx = createContext(false);
const useT = () => { const l = useContext(LangCtx); return (ru, en) => (l === "en" ? en : ru); };
const EASE = "cubic-bezier(.2,0,0,1)";
const TONE = {
  idle: "var(--primary)", connect: "var(--on-surface-variant)", listen: "var(--info-default)", think: "var(--primary)",
  done: "var(--info-default)", confirm: "var(--warning-default)", ok: "var(--success-default)", off: "var(--on-surface-variant)", error: "var(--error-default)",
};
const T = (k) => ({ fontSize: `var(--t-${k}-size)`, lineHeight: `var(--t-${k}-line)`, fontWeight: k.startsWith("paragraph") ? 500 : 700, margin: 0 });
const MONO = (k = "mono2") => ({ fontFamily: "var(--font-mono)", fontSize: `var(--t-${k}-size)`, lineHeight: `var(--t-${k}-line)`, fontWeight: 500, letterSpacing: ".08em" });
const Ic = ({ i, s = 24, c }) => <CmpIcon icon={i} size={s} color={c} />;
const Col = ({ gap = 12, children, style }) => <div style={{ display: "flex", flexDirection: "column", gap, ...style }}>{children}</div>;
const Muted = ({ v = "paragraph2", children, style }) => <CmpText variant={v} style={{ color: "var(--on-surface-variant)", textWrap: "pretty", ...style }}>{children}</CmpText>;
const Label = ({ c = "var(--on-surface-variant)", children }) => <span style={{ ...MONO(), color: c }}>{children}</span>;

// ── HUD-примитивы ───────────────────────────────────────────────────
function Brackets({ c = "var(--primary)", l = 18, w = 3, inset = -5 }) {
  const b = (pos) => <span key={pos.join()} aria-hidden="true" style={{ position: "absolute", width: l, height: l, [pos[0]]: inset, [pos[1]]: inset,
    [`border${pos[0][0].toUpperCase() + pos[0].slice(1)}`]: `${w}px solid ${c}`, [`border${pos[1][0].toUpperCase() + pos[1].slice(1)}`]: `${w}px solid ${c}` }}></span>;
  return <>{[["top", "left"], ["top", "right"], ["bottom", "left"], ["bottom", "right"]].map(b)}</>;
}
function Panel({ children, tone = "idle", pad = 20 }) {
  return (
    <div className="v2-in" style={{ position: "relative" }}>
      <CmpCard border style={{ padding: pad }}>{children}</CmpCard>
      <Brackets c={TONE[tone]} />
    </div>
  );
}
function Scene({ children, tone }) {
  return (
    <div style={{ position: "relative", width: "100%", height: "100%", overflow: "hidden", background: "var(--background)", color: "var(--on-surface)", fontFamily: "var(--font-sans)" }}>
      <div aria-hidden="true" data-v2-anim style={{ position: "absolute", left: "50%", top: "28%", width: "140%", aspectRatio: "1", transform: "translate(-50%, -50%)", borderRadius: "50%", background: `radial-gradient(circle, color-mix(in srgb, ${tone} 14%, transparent) 0%, color-mix(in srgb, ${tone} 5%, transparent) 35%, transparent 65%)`, filter: "blur(20px)", animation: "v2Breath 8s ease-in-out infinite" }}></div>
      <div aria-hidden="true" style={{ position: "absolute", inset: 0, background: "radial-gradient(ellipse 120% 90% at 50% 40%, transparent 55%, color-mix(in srgb, var(--on-surface) 6%, transparent) 100%)" }}></div>
      <div style={{ position: "relative", zIndex: 1, width: "100%", height: "100%", display: "flex", flexDirection: "column" }}>{children}</div>
    </div>
  );
}
// mode: idle | active | busy | connect | dead
function Core({ size = 220, tone, mode }) {
  const c = TONE[tone];
  const busy = mode === "busy", connect = mode === "connect", dead = mode === "dead";
  const r = (k, inset, style) => <div key={k} aria-hidden="true" data-v2-anim style={{ position: "absolute", inset, borderRadius: "50%", ...style }}></div>;
  const mask = "radial-gradient(circle, transparent 62%, #000 63%, #000 70%, transparent 71%)";
  return (
    <div style={{ position: "relative", width: size, height: size, flex: "0 0 auto", opacity: dead ? .5 : 1 }}>
      {r("o", 0, { border: `1.5px dashed color-mix(in srgb, ${c} 55%, transparent)`, animation: `v2Spin ${busy ? 4 : 24}s linear infinite` })}
      {r("t", size * .07, { background: `repeating-conic-gradient(${c} 0 1.2deg, transparent 1.2deg 7.5deg)`, WebkitMask: mask, mask, opacity: .7, animation: `v2SpinR ${busy ? 3 : 40}s linear infinite` })}
      {r("a", size * .14, { border: "3px solid transparent", borderTopColor: c, borderRightColor: busy ? c : "transparent", animation: `v2Spin ${busy ? 1.2 : connect ? 2.4 : 8}s linear infinite` })}
      {r("m", size * .22, { border: `1.5px solid color-mix(in srgb, ${c} 40%, transparent)` })}
      {!connect && r("c", size * .3, { background: `radial-gradient(circle, color-mix(in srgb, ${c} 85%, var(--background)) 0%, color-mix(in srgb, ${c} 35%, transparent) 55%, transparent 72%)`, boxShadow: `0 0 ${size * .25}px color-mix(in srgb, ${c} 45%, transparent)`, animation: `v2Pulse ${mode === "active" ? .9 : busy ? 1.6 : 4}s ease-in-out infinite` })}
      {dead && <div style={{ position: "absolute", inset: 0, display: "grid", placeItems: "center", color: c }}><Ic i="mic_off" s={size * .2} /></div>}
    </div>
  );
}
function Wave({ n = 28, h = 40, c, on = true, w }) {
  return (
    <div aria-hidden="true" style={{ display: "flex", alignItems: "center", gap: 3, height: h, width: w, justifyContent: "center" }}>
      {Array.from({ length: n }, (_, i) => {
        const amp = .35 + .65 * Math.abs(Math.sin(i * 1.7) * Math.cos(i * .45));
        return <span key={i} data-v2-anim style={{ flex: w ? 1 : "0 0 4px", maxWidth: 6, height: on ? h * amp : 4, borderRadius: 2, background: c, opacity: on ? .9 : .35,
          animation: on ? `v2Bar ${.7 + (i % 5) * .13}s ease-in-out ${(i % 7) * -.11}s infinite` : "none" }}></span>;
      })}
    </div>
  );
}
const Caret = () => <span data-v2-anim style={{ display: "inline-block", width: 3, height: "1em", marginLeft: 4, verticalAlign: "-.12em", background: "var(--info-default)", animation: "v2Blink 1s step-end infinite" }}></span>;
const Tag = ({ tone, children, center }) => (
  <div style={{ ...MONO(), color: TONE[tone], display: "flex", alignItems: "center", gap: 8, justifyContent: center ? "center" : "flex-start" }}>
    <span style={{ width: 8, height: 8, borderRadius: "50%", background: TONE[tone], boxShadow: `0 0 10px ${TONE[tone]}` }}></span>{children}
  </div>
);

// Круглая кнопка дока 64 dp с подписью
function RoundBtn({ icon, label, onClick, tone }) {
  const [h, setH] = useState(false);
  return (
    <button className="v2-b" onClick={onClick} aria-label={label} onMouseEnter={() => setH(true)} onMouseLeave={() => setH(false)}
      style={{ display: "flex", flexDirection: "column", alignItems: "center", gap: 6, background: "none", border: "none", padding: 0, cursor: "pointer", color: tone || "var(--on-surface)", fontFamily: "var(--font-sans)", minWidth: 72 }}>
      <span style={{ width: 64, height: 64, borderRadius: "50%", display: "grid", placeItems: "center", border: "1.5px solid var(--border-light)", background: h ? "var(--background-surface-highlight)" : "var(--background-surface-card)", transition: "background .15s" }}><Ic i={icon} s={28} /></span>
      <span style={{ ...T("paragraph3"), color: "var(--on-surface-variant)" }}>{label}</span>
    </button>
  );
}
// kind: idle | listen | busy | connect | off | answer
function MicBtn({ kind, size = 96, tone }) {
  const c = TONE[tone];
  const filled = kind === "listen" || kind === "answer";
  const dis = kind === "off" || kind === "busy";
  const icon = { idle: "mic", listen: "check", answer: "mic", busy: "more_horiz", connect: "mic", off: "mic_off" }[kind];
  return (
    <span style={{ position: "relative", width: size, height: size, borderRadius: "50%", display: "grid", placeItems: "center", flex: "0 0 auto",
      border: `2px ${kind === "connect" ? "dashed" : "solid"} ${dis ? "var(--border-light)" : c}`,
      background: filled ? c : dis ? "transparent" : `color-mix(in srgb, ${c} 14%, var(--background))`,
      color: filled ? "var(--on-primary)" : dis ? "var(--on-surface-variant)" : c,
      boxShadow: dis ? "none" : `0 0 ${filled ? 40 : 18}px color-mix(in srgb, ${c} ${filled ? 55 : 30}%, transparent)`, transition: `all .3s ${EASE}` }}>
      {filled && <span aria-hidden="true" data-v2-anim style={{ position: "absolute", inset: -10, borderRadius: "50%", border: `2px solid ${c}`, opacity: .5, animation: "v2Pulse 1s ease-in-out infinite" }}></span>}
      {kind === "busy" ? <CmpCircularProgressIndicator size={size * .36} strokeWidth={3} /> : <Ic i={icon} s={size * .42} />}
    </span>
  );
}
function Hotkey({ t }) {
  return <span style={{ display: "flex", gap: 6, alignItems: "center", ...T("paragraph3"), color: "var(--on-surface-variant)" }}>
    {["Ctrl", t("Пробел", "Space")].map((k) => <span key={k} style={{ ...MONO(), padding: "2px 8px", border: "1px solid var(--border-light)", borderRadius: 6, color: "var(--on-surface)" }}>{k}</span>)}
    {t("— микрофон", "— microphone")}
  </span>;
}

// ── Доки вариантов ──────────────────────────────────────────────────
function micCaption(t, k) { return { idle: t("Говорить", "Speak"), listen: t("Готово", "Done"), busy: t("Обработка", "Processing"), connect: t("Подключение", "Connecting"), off: t("Недоступно", "Unavailable"), answer: t("Слушаю ответ", "Listening") }[k]; }
function DockA({ d, tone, wide, t }) {
  const side = (k) => k === "kbd" ? <RoundBtn icon="keyboard" label={t("Текст", "Text")} /> : k === "cancel" ? <RoundBtn icon="close" label={t("Отмена", "Cancel")} /> : k === "apps" ? <RoundBtn icon="apps" label={t("Функции", "Functions")} /> : <span style={{ width: 72 }}></span>;
  return (
    <div style={{ display: "flex", flexDirection: "column", alignItems: "center", gap: 10, padding: wide ? "12px 24px 24px" : "8px 16px 16px" }}>
      <div style={{ display: "flex", alignItems: "flex-start", justifyContent: "center", gap: 24, width: "100%" }}>
        {side(d.left)}
        <button className="v2-b" aria-label={micCaption(t, d.mic)} style={{ display: "flex", flexDirection: "column", alignItems: "center", gap: 6, background: "none", border: "none", padding: 0, cursor: "pointer", fontFamily: "var(--font-sans)" }}>
          <MicBtn kind={d.mic} tone={tone} />
          <span style={{ ...T("headline3"), color: d.mic === "off" ? "var(--on-surface-variant)" : TONE[tone] }}>{micCaption(t, d.mic)}</span>
        </button>
        {side(d.right)}
      </div>
      {d.hint && <span key={d.hint} className="v2-in" style={{ ...T("paragraph3"), color: "var(--on-surface-variant)", textAlign: "center" }}>{d.hint}</span>}
      {wide && <Hotkey t={t} />}
    </div>
  );
}
function BarB({ d, tone, wide, t }) {
  const c = TONE[tone];
  const dis = d.mic === "off" || d.mic === "busy";
  const on = d.mic === "listen" || d.mic === "answer";
  return (
    <Col gap={8} style={{ padding: wide ? "12px 24px 24px" : "8px 12px 16px" }}>
      <div style={{ display: "flex", gap: 10, alignItems: "stretch" }}>
        <button className="v2-b" aria-label={micCaption(t, d.mic)}
          style={{ position: "relative", flex: 1, minWidth: 0, height: 104, display: "flex", alignItems: "center", gap: 14, padding: "0 18px", cursor: dis ? "default" : "pointer",
            background: on ? `color-mix(in srgb, ${c} 16%, var(--background))` : "var(--background-surface-card)", border: `1.5px solid ${dis ? "var(--border-light)" : c}`, borderRadius: 4,
            color: dis ? "var(--on-surface-variant)" : c, boxShadow: dis ? "none" : `0 0 24px color-mix(in srgb, ${c} 22%, transparent)`, fontFamily: "var(--font-sans)" }}>
          <Brackets c={dis ? "var(--border-light)" : c} l={12} w={3} inset={-4} />
          <MicBtn kind={d.mic} size={64} tone={tone} />
          <span style={{ flex: 1, minWidth: 0, display: "flex", flexDirection: "column", gap: 6, alignItems: "stretch", textAlign: "left" }}>
            <span style={{ ...T("headline2") }}>{micCaption(t, d.mic)}</span>
            <Wave n={wide ? 40 : 18} h={22} c={c} on={on} w="100%" />
          </span>
        </button>
        {d.left === "cancel"
          ? <button className="v2-b" style={{ width: 96, display: "flex", flexDirection: "column", alignItems: "center", justifyContent: "center", gap: 4, borderRadius: 4, border: "1.5px solid var(--border-light)", background: "var(--background-surface-card)", color: "var(--on-surface)", cursor: "pointer", fontFamily: "var(--font-sans)", ...T("headline3") }}><Ic i="close" s={28} />{t("Отмена", "Cancel")}</button>
          : d.left === "kbd" ? <button className="v2-b" aria-label={t("Текст", "Text")} style={{ width: 72, display: "grid", placeItems: "center", borderRadius: 4, border: "1.5px solid var(--border-light)", background: "var(--background-surface-card)", color: "var(--on-surface)", cursor: "pointer" }}><Ic i="keyboard" s={28} /></button> : null}
      </div>
      {d.hint && <span style={{ ...T("paragraph3"), color: "var(--on-surface-variant)", textAlign: "center" }}>{d.hint}</span>}
      {wide && <div style={{ display: "flex", justifyContent: "center" }}><Hotkey t={t} /></div>}
    </Col>
  );
}

// ── Блоки тела ──────────────────────────────────────────────────────
function Examples({ t, compact }) {
  const ex = [["system_update", t("«Какая прошивка стоит»", "“Which firmware is installed”")], ["schedule", t("«Покажи время автозапуска»", "“Show autostart duration”")], ["sensors", t("«Проверь датчик удара»", "“Check the shock sensor”")], ["search", t("«Где турботаймер»", "“Where is the turbo timer”")]];
  return (
    <Col gap={8}>
      <Label>{t("МОЖНО СКАЗАТЬ · ДЛЯ DX-4GS", "TRY SAYING · FOR DX-4GS")}</Label>
      <CmpCard border style={{ padding: 4 }}>{ex.slice(0, compact ? 3 : 4).map(([i, s]) => <CmpListItem key={s} icon={i} title={s} onClick={() => {}} />)}</CmpCard>
    </Col>
  );
}
function Notice({ tone, icon, title, text, children }) {
  return (
    <Panel tone={tone}>
      <Col gap={14}>
        <div style={{ display: "flex", gap: 14, alignItems: "flex-start" }}>
          <span style={{ color: TONE[tone], display: "flex", paddingTop: 2 }}><Ic i={icon} s={28} /></span>
          <Col gap={4} style={{ minWidth: 0 }}><CmpText variant="headline1" style={{ textWrap: "pretty" }}>{title}</CmpText>{text && <Muted>{text}</Muted>}</Col>
        </div>
        {children && <Col gap={10}>{children}</Col>}
      </Col>
    </Panel>
  );
}
// Текст по мере речи: закреплённое начало + бледный «хвост», который сервер ещё может переписать
function Live({ t, stable, tail, long, center, tone = "listen" }) {
  return (
    <Col gap={10} style={{ alignItems: center ? "center" : "stretch", textAlign: center ? "center" : "left" }}>
      <div style={{ display: "flex", gap: 10, alignItems: "center", ...MONO(), color: "var(--on-surface-variant)", justifyContent: center ? "center" : "flex-start" }}>
        <span data-v2-anim style={{ width: 10, height: 10, borderRadius: "50%", background: TONE[tone], animation: "v2Blink 1s step-end infinite" }}></span>
        {t("ЗАПИСЬ 0:04 · ТЕКСТ ПО МЕРЕ РЕЧИ", "REC 0:04 · LIVE TEXT")}
      </div>
      <div style={{ position: "relative", maxHeight: long ? 6 * 30 : "none", overflow: "hidden", display: "flex", flexDirection: "column", justifyContent: "flex-end",
        WebkitMaskImage: long ? "linear-gradient(transparent 0, #000 48px)" : "none", maskImage: long ? "linear-gradient(transparent 0, #000 48px)" : "none" }}>
        <CmpText variant="headline1" style={{ textWrap: "pretty" }}>
          <span>{stable} </span><span style={{ color: "var(--on-surface-variant)", opacity: .6, fontWeight: 500 }}>{tail}</span><Caret />
        </CmpText>
      </div>
      {long && <Muted v="paragraph3">{t("Старые строки уходят вверх, последние 6 строк всегда видны", "Older lines scroll up; the last 6 lines stay visible")}</Muted>}
    </Col>
  );
}
function Heard({ t, raw, clean, center, edit }) {
  return (
    <Col gap={6} style={{ alignItems: center ? "center" : "stretch", textAlign: center ? "center" : "left" }}>
      <div style={{ display: "flex", alignItems: "center", gap: 8, justifyContent: center ? "center" : "flex-start" }}><Ic i="mic" s={18} c="var(--on-surface-variant)" /><Label>{t("ГОЛОСОВОЙ ЗАПРОС", "VOICE REQUEST")}</Label></div>
      <div style={{ display: "flex", gap: 8, alignItems: "flex-start" }}>
        <CmpText variant="headline1" style={{ flex: 1, textWrap: "pretty" }}>«{clean}»</CmpText>
        {edit && <CmpIconButton icon="edit" contentDescription={t("Исправить текст", "Edit text")} />}
      </div>
      {raw && <Muted v="paragraph3">{t("Дословно: ", "Verbatim: ")}{raw}</Muted>}
    </Col>
  );
}
function Steps({ rows }) {
  return (
    <Col gap={10}>
      {rows.map(([txt, s]) => (
        <div key={txt} style={{ display: "flex", alignItems: "center", gap: 12, ...T("paragraph2"), color: s === "wait" ? "var(--on-surface-variant)" : "var(--on-surface)" }}>
          <span style={{ width: 28, display: "grid", placeItems: "center", flex: "0 0 auto", color: s === "ok" ? "var(--success-default)" : s === "bad" ? "var(--error-default)" : "var(--primary)" }}>
            {s === "ok" ? <Ic i="check_circle" /> : s === "bad" ? <Ic i="cancel" /> : s === "run" ? <CmpCircularProgressIndicator size={20} strokeWidth={2.5} /> : <Ic i="radio_button_unchecked" c="var(--on-surface-variant)" />}
          </span>{txt}
        </div>
      ))}
    </Col>
  );
}
function ContextRow({ t }) {
  return (
    <div style={{ display: "flex", alignItems: "center", gap: 10, justifyContent: "space-between", padding: "4px 0" }}>
      <span style={{ flex: 1, minWidth: 0, display: "flex", alignItems: "center", gap: 8, ...T("paragraph3"), color: "var(--on-surface-variant)" }}><Ic i="forum" s={20} />{t("Помню 2 из 3 последних реплик", "Remembering 2 of last 3 turns")}</span>
      <CmpIconButton icon="restart_alt" contentDescription={t("Начать заново", "Start over")} />
    </div>
  );
}
function Rating({ t }) {
  return (
    <div style={{ display: "flex", alignItems: "center", gap: 4, justifyContent: "flex-end" }}>
      <Muted v="paragraph3" style={{ marginRight: 4 }}>{t("Ответ верный?", "Correct?")}</Muted>
      <CmpIconButton icon="thumb_up" contentDescription={t("Верно", "Correct")} />
      <CmpIconButton icon="thumb_down" contentDescription={t("Неверно", "Wrong")} />
    </div>
  );
}
function Speaking({ t }) {
  return (
    <div style={{ display: "flex", alignItems: "center", gap: 12, justifyContent: "space-between", padding: "8px 12px", border: "1px dashed var(--border-light)", borderRadius: 8 }}>
      <span style={{ display: "flex", alignItems: "center", gap: 10 }}><Wave n={7} h={20} c={TONE.done} /><Label c={TONE.done}>{t("ОЗВУЧИВАЕТСЯ · ПОЗЖЕ", "SPEAKING · LATER")}</Label></span>
      <CmpIconButton icon="stop" contentDescription={t("Остановить", "Stop")} />
    </div>
  );
}
function BeforeAfter({ t, label, a, b }) {
  return (
    <Col gap={8}>
      <Muted v="paragraph3">{label}</Muted>
      <div style={{ display: "grid", gridTemplateColumns: "minmax(0,1fr) auto minmax(0,1fr)", alignItems: "center", gap: 12 }}>
        <Col gap={2}><Label>{t("БЫЛО", "NOW")}</Label><span style={{ ...T("title2"), fontFamily: "var(--font-mono)", color: "var(--on-surface-variant)", textDecoration: "line-through" }}>{a}</span></Col>
        <Ic i="arrow_forward" s={28} c="var(--on-surface-variant)" />
        <Col gap={2}><Label c="var(--warning-default)">{t("СТАНЕТ", "NEW")}</Label><span style={{ ...T("title2"), fontFamily: "var(--font-mono)" }}>{b}</span></Col>
      </div>
    </Col>
  );
}
// mode: auto | tap | yes | no | unclear | timeout
function ConfirmSetting({ t, mode }) {
  const done = mode === "yes" || mode === "no" || mode === "timeout";
  const tone = mode === "yes" ? "ok" : mode === "no" || mode === "timeout" ? "off" : "confirm";
  return (
    <Panel tone={tone}>
      <Col gap={16}>
        <Label c={TONE[tone]}>{t("ИЗМЕНИТЬ НАСТРОЙКУ?", "CHANGE SETTING?")}</Label>
        <BeforeAfter t={t} label={t("Время автозапуска · DX-4GS · VW Polo 2020", "Autostart duration · DX-4GS · VW Polo 2020")} a={t("10 мин", "10 min")} b={t("20 мин", "20 min")} />
        {mode === "auto" && <div style={{ display: "flex", alignItems: "center", gap: 12, padding: "10px 12px", borderRadius: 8, background: "color-mix(in srgb, var(--info-default) 12%, transparent)" }}>
          <Wave n={9} h={22} c={TONE.listen} /><CmpText variant="headline3" style={{ flex: 1, color: TONE.listen }}>{t("Микрофон слушает ответ · 8 с", "Mic is listening · 8 s")}</CmpText></div>}
        {mode === "tap" && <CmpOutlinedButton icon="mic" text={t("Ответить голосом", "Answer by voice")} fullWidth />}
        {mode === "unclear" && <div style={{ display: "flex", gap: 10, alignItems: "center", color: "var(--warning-default)" }}><Ic i="hearing" /><CmpText variant="headline3">{t("Не разобрал ответ. Скажите «да» или «нет»", "Didn’t catch that. Say “yes” or “no”")}</CmpText></div>}
        {mode === "yes" && <Steps rows={[[t("Принято: да", "Accepted: yes"), "ok"], [t("Записываю настройку в блок…", "Writing setting to the unit…"), "run"]]} />}
        {mode === "no" && <Steps rows={[[t("Принято: нет. Ничего не изменено", "Accepted: no. Nothing changed"), "ok"]]} />}
        {mode === "timeout" && <Col gap={10}><Steps rows={[[t("Время ответа вышло. Ничего не изменено", "No answer in time. Nothing changed"), "bad"]]} /><CmpOutlinedButton icon="replay" text={t("Спросить снова", "Ask again")} fullWidth /></Col>}
        {!done && <Col gap={10}>
          <CmpButton type="Accent" size="XL" icon="check" text={t("Да, изменить", "Yes, change")} fullWidth />
          <CmpOutlinedButton text={t("Нет", "No")} fullWidth />
          <Muted v="paragraph3" style={{ textAlign: "center" }}>{t("Скажите «да» или «нет»", "Say “yes” or “no”")}</Muted>
        </Col>}
      </Col>
    </Panel>
  );
}
// Цепочка «просили X → режим программирования → выполняю X»
function Chain({ t, step, fail }) {
  const s = (i) => (i < step ? "ok" : i === step ? (fail ? "bad" : "run") : "wait");
  return (
    <Panel tone={fail ? "error" : step >= 4 ? "ok" : "confirm"} pad={16}>
      <Col gap={12}>
        <Label>{t("ЦЕПОЧКА КОМАНДЫ", "COMMAND CHAIN")}</Label>
        <Steps rows={[
          [t("Вы просили: время автозапуска 20 мин", "You asked: autostart duration 20 min"), s(0)],
          [t("Нужен режим программирования", "Programming mode required"), s(1)],
          [t("Сохранённый код не подошёл", "Saved code didn’t work"), step > 2 ? "ok" : s(2)],
          [t("Ввод кода → вход в режим", "Enter code → enter mode"), s(3)],
          [t("Выполняю: время автозапуска 20 мин", "Running: autostart duration 20 min"), s(4)],
        ]} />
      </Col>
    </Panel>
  );
}
// state: wait | short | wrong | ok
function CodeEntry({ t, digits, hidden, state, keypad }) {
  const tone = state === "wrong" ? "error" : state === "ok" ? "ok" : state === "short" ? "confirm" : "listen";
  return (
    <Panel tone={tone}>
      <Col gap={16}>
        <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", gap: 8 }}>
          <CmpText variant="headline1">{t("Код режима программирования", "Programming mode code")}</CmpText>
          <CmpIconButton icon={hidden ? "visibility" : "visibility_off"} contentDescription={hidden ? t("Показать цифры", "Show digits") : t("Скрыть цифры", "Hide digits")} />
        </div>
        <div style={{ display: "grid", gridTemplateColumns: "repeat(4, minmax(0,1fr))", gap: 10 }}>
          {[0, 1, 2, 3].map((i) => {
            const d = digits[i];
            const active = state === "wait" || state === "short" ? i === digits.length : false;
            return <div key={i} style={{ height: 76, display: "grid", placeItems: "center", borderRadius: "var(--r-inputs-radius)", background: "var(--background-surface-ultra-highlight)",
              border: `var(--w-inputs-width) solid ${state === "wrong" ? "var(--error-default)" : state === "ok" ? "var(--success-default)" : active ? "var(--info-default)" : "var(--border-light)"}`,
              boxShadow: active ? "inset 0 0 0 1px var(--info-default)" : "none", ...T("title1"), fontFamily: "var(--font-mono)" }}>
              {d == null ? (active ? <Caret /> : "") : hidden ? "●" : d}
            </div>;
          })}
        </div>
        {state === "wait" && keypad && <div style={{ display: "flex", alignItems: "center", gap: 10, color: "var(--on-surface-variant)" }}><Ic i="dialpad" /><CmpText variant="headline3">{t("Цифры с клавиатуры ниже или голосом", "Use the keypad below or your voice")}</CmpText></div>}
        {state === "wait" && !keypad && <div style={{ display: "flex", alignItems: "center", gap: 12 }}><Wave n={9} h={22} c={TONE.listen} /><CmpText variant="headline3" style={{ color: TONE.listen }}>{t("Продиктуйте 4 цифры", "Say the 4 digits")}</CmpText></div>}
        {state === "short" && <div style={{ display: "flex", gap: 10, color: "var(--warning-default)" }}><Ic i="info" /><CmpText variant="headline3">{t("Распознано 3 цифры из 4. Продиктуйте последнюю", "Got 3 of 4 digits. Say the last one")}</CmpText></div>}
        {state === "wrong" && <Col gap={10}>
          <div style={{ display: "flex", gap: 10, color: "var(--error-default)" }}><Ic i="error" /><CmpText variant="headline3">{t("Код неверный. Следующая попытка через 0:12", "Wrong code. Next try in 0:12")}</CmpText></div>
          <div style={{ height: 6, borderRadius: 3, background: "var(--border-highlight)", overflow: "hidden" }}><div style={{ width: "20%", height: "100%", background: "var(--error-default)" }}></div></div>
        </Col>}
        {state === "ok" && <div style={{ display: "flex", gap: 10, color: "var(--success-default)" }}><Ic i="check_circle" /><CmpText variant="headline3">{t("Код принят. Режим программирования включён", "Code accepted. Programming mode on")}</CmpText></div>}
        {state !== "ok" && (keypad ? <CmpOutlinedButton icon="mic" text={t("Продиктовать", "Dictate")} fullWidth /> : <CmpOutlinedButton icon="dialpad" text={t("Ввести пальцем", "Type with keypad")} fullWidth disabled={state === "wrong"} />)}
      </Col>
    </Panel>
  );
}
function FuncList({ t }) {
  const f = [["system_update", t("Проверить прошивку", "Check firmware")], ["speed", t("Состояние блока", "Unit status")], ["search", t("Найти настройку", "Find a setting")], ["key", t("Обход и Clone", "Bypass & Clone")], ["description", t("Паспорт монтажа", "Install passport")]];
  return <Col gap={8}><Label>{t("ИЛИ ВЫБЕРИТЕ ФУНКЦИЮ", "OR PICK A FUNCTION")}</Label><CmpCard border style={{ padding: 4 }}>{f.map(([i, s]) => <CmpListItem key={s} icon={i} title={s} onClick={() => {}} />)}</CmpCard></Col>;
}
const Field = ({ t, value }) => <CmpTextField value={value || ""} onChange={() => {}} placeholder={t("Спросите текстом…", "Type a question…")} trailingIcon={<CmpIconButton icon="send" contentDescription={t("Отправить", "Send")} />} />;

// ── Клавиатура и текстовый ввод ─────────────────────────────────────
function Composer({ t, value, hint, wide }) {
  const has = !!value;
  const rb = (icon, label, fill, dis) => <button className="v2-b" aria-label={label} disabled={dis} style={{ width: 56, height: 56, borderRadius: "50%", display: "grid", placeItems: "center", cursor: dis ? "default" : "pointer",
    border: fill ? "none" : "1.5px solid var(--primary)", background: fill ? (dis ? "var(--border-highlight)" : "var(--primary)") : "color-mix(in srgb, var(--primary) 10%, transparent)", color: fill ? "var(--on-primary)" : "var(--primary)" }}><Ic i={icon} s={26} /></button>;
  return (
    <Col gap={8} style={{ padding: wide ? "12px 24px 20px" : "10px 12px", borderTop: "1px solid var(--border-highlight)", background: "var(--background)" }}>
      {hint && <span className="v2-in" style={{ ...T("paragraph3"), color: "var(--on-surface-variant)" }}>{hint}</span>}
      <div style={{ display: "flex", gap: 10, alignItems: "flex-end" }}>
        <div style={{ flex: 1, minWidth: 0, minHeight: 122, padding: "12px 16px", boxSizing: "border-box", borderRadius: "var(--r-inputs-radius)", background: "var(--background-surface-ultra-highlight)", border: "var(--w-inputs-width) solid var(--border-focus)", boxShadow: "inset 0 0 0 1px var(--border-focus)", ...T("headline2"), fontWeight: 500, textWrap: "pretty" }}>
          {has ? <>{value}<Caret /></> : <><Caret /><span style={{ color: "var(--on-surface-variant)" }}>{t("Спросите текстом…", "Type a question…")}</span></>}
        </div>
        <Col gap={10}>{rb("mic", t("Голосом", "By voice"))}{rb("send", t("Отправить", "Send"), true, !has)}</Col>
      </div>
    </Col>
  );
}
function KeyboardMock({ numeric }) {
  const lang = useContext(LangCtx);
  const key = (k, flex = 1, h = 44) => <span key={k + flex} style={{ flex, height: h, minWidth: 0, borderRadius: 6, display: "grid", placeItems: "center", background: "var(--background-surface-card)", color: "var(--on-surface)", fontFamily: "var(--font-sans)", fontSize: numeric ? "var(--t-title2-size)" : 17, fontWeight: 500, boxShadow: "0 1px 0 var(--border-light)" }}>{k}</span>;
  const rows = numeric ? [["1", "2", "3"], ["4", "5", "6"], ["7", "8", "9"], ["", "0", "⌫"]]
    : lang === "en" ? [[..."qwertyuiop"], [..."asdfghjkl"], ["⇧", ..."zxcvbnm", "⌫"]] : [[..."йцукенгшщзх"], [..."фывапролджэ"], ["⇧", ..."ячсмитьбю", "⌫"]];
  return (
    <div aria-hidden="true" style={{ display: "flex", flexDirection: "column", gap: 8, padding: "8px 4px 14px", background: "var(--background-surface-highlight)" }}>
      {rows.map((r, i) => <div key={i} style={{ display: "flex", gap: numeric ? 8 : 5 }}>{r.map((k) => key(k, k === "⇧" || k === "⌫" ? 1.5 : 1, numeric ? 60 : 44))}</div>)}
      {!numeric && <div style={{ display: "flex", gap: 5 }}>{key("123", 1.5)}{key(lang === "en" ? "space" : "пробел", 6)}{key("↵", 1.5)}</div>}
    </div>
  );
}
// ── Стартовое слово ─────────────────────────────────────────────────
function WakePill({ t, hit }) {
  const c = hit ? TONE.listen : "var(--on-surface-variant)";
  return (
    <div className="v2-in" style={{ alignSelf: "center", display: "flex", alignItems: "center", gap: 10, minHeight: 48, padding: "0 18px", boxSizing: "border-box", borderRadius: 24, border: `1.5px ${hit ? "solid" : "dashed"} ${hit ? c : "var(--border-light)"}`, background: hit ? "color-mix(in srgb, var(--info-default) 16%, transparent)" : "transparent", color: c, ...T("headline3") }}>
      {hit ? <span data-v2-anim style={{ width: 12, height: 12, borderRadius: "50%", background: c, boxShadow: `0 0 12px ${c}`, animation: "v2Pulse .6s ease-in-out 3" }}></span> : <span style={{ width: 10, height: 10, borderRadius: "50%", border: "2px solid currentColor" }}></span>}
      {hit ? t("Услышал «Пандора» — говорите", "Heard “Pandora” — speak now") : t("Жду слово «Пандора»", "Waiting for “Pandora”")}
    </div>
  );
}
// ── Несколько вариантов ─────────────────────────────────────────────
function ChoiceList({ t, items, picked, listening, hover, desk, title }) {
  return (
    <Panel tone={picked != null ? "ok" : "confirm"} pad={4}>
      <div style={{ display: "flex", alignItems: "center", gap: 10, padding: "12px 14px 6px" }}>
        {listening && <Wave n={7} h={20} c={TONE.listen} />}
        <CmpText variant="headline3" style={{ color: listening ? TONE.listen : "var(--on-surface-variant)" }}>{title || (listening ? t("Скажите номер или название — или нажмите", "Say the number or name — or tap") : t("Выберите вариант", "Pick an option"))}</CmpText>
      </div>
      {items.map(([title, sub, icon], n) => {
        const pk = picked === n, dim = picked != null && !pk, hv = hover === n;
        return (
          <button key={title} className="v2-b" style={{ width: "100%", display: "flex", alignItems: "center", gap: 14, minHeight: 76, padding: "10px 12px", border: "none", borderTop: "1px solid var(--border-highlight)", cursor: "pointer", textAlign: "left", fontFamily: "var(--font-sans)", color: "var(--on-surface)", opacity: dim ? .45 : 1,
            background: pk ? "color-mix(in srgb, var(--success-default) 14%, transparent)" : hv ? "var(--background-surface-highlight)" : "transparent", transition: "opacity .3s, background .2s" }}>
            <span style={{ width: 44, height: 44, borderRadius: "50%", flex: "0 0 auto", display: "grid", placeItems: "center", border: `1.5px solid ${pk ? "var(--success-default)" : "var(--warning-default)"}`, background: pk ? "var(--success-default)" : "transparent", color: pk ? "var(--on-primary)" : "inherit", ...T("headline2"), fontFamily: "var(--font-mono)" }}>{pk ? <Ic i="check" /> : n + 1}</span>
            <Col gap={2} style={{ flex: 1, minWidth: 0 }}><CmpText variant="headline2" style={{ textWrap: "pretty" }}>{title}</CmpText>{sub && <Muted v="paragraph3">{sub}</Muted>}</Col>
            {desk ? <span style={{ ...MONO(), padding: "2px 8px", border: "1px solid var(--border-light)", borderRadius: 6 }}>{n + 1}</span> : <span style={{ color: "var(--on-surface-variant)", display: "flex" }}><Ic i={icon} /></span>}
          </button>
        );
      })}
      {picked == null && <div style={{ padding: "8px 8px 10px", borderTop: "1px solid var(--border-highlight)" }}><CmpOutlinedButton icon="replay" text={t("Ничего из этого — повторить", "None of these — retry")} fullWidth /></div>}
    </Panel>
  );
}
// ── Сцены ───────────────────────────────────────────────────────────
// core: big | small · coreMode · dock: { mic, left, right, hint }
function getScene(key, t) {
  const RAW = t("ну это поставь время автозапуска двадцать минут", "uh like set the autostart duration to twenty minutes");
  const CLEAN = t("Поставь время автозапуска двадцать минут", "Set the autostart duration to twenty minutes");
  const listenDock = (hint) => ({ mic: "listen", left: "cancel", right: null, hint });
  const idleDock = { mic: "idle", left: "kbd", right: "apps", hint: t("Нажмите и говорите — удерживать не нужно", "Tap and speak — no need to hold") };
  const busyDock = { mic: "busy", left: "cancel", right: null, hint: t("Микрофон выключен, идёт обработка", "Mic is off, processing") };
  const CHOICES = [
    [t("Автозапуск по температуре", "Temperature autostart"), t("Запуск при −15 °C и ниже", "Start at −15 °C and below"), "thermostat"],
    [t("Предпусковой подогреватель", "Engine pre-heater"), t("Включить на 30 мин", "Turn on for 30 min"), "local_fire_department"],
    [t("Подогрев сидений при автозапуске", "Seat heating on autostart"), t("Включать вместе с двигателем", "Turn on with the engine"), "airline_seat_recline_normal"]];
  const err = (icon, title, text, act, tone = "error") => ({ tone, tag: t("ОШИБКА", "ERROR"), core: "small", coreMode: "idle", dock: idleDock,
    body: <Notice tone={tone} icon={icon} title={title} text={text}>{act}</Notice> });
  const S = {
    idle: { tone: "idle", tag: t("ГОТОВ", "READY"), core: "big", coreMode: "idle", title: t("Что нужно сделать?", "What do you need?"), dock: idleDock, body: <Examples t={t} /> },
    unavailable: { tone: "off", tag: t("ГОЛОС НЕДОСТУПЕН", "VOICE UNAVAILABLE"), core: "small", coreMode: "dead", offline: true,
      dock: { mic: "off", left: "kbd", right: "apps", hint: t("Нажмите на микрофон, чтобы узнать причину", "Tap the mic to see why") },
      body: <><Notice tone="off" icon="cloud_off" title={t("Нет интернета — голос недоступен", "No internet — voice unavailable")} text={t("Запрос можно набрать. Поиск и функции работают.", "Type your request. Search and functions still work.")} /><Field t={t} /></> },
    permission: { tone: "idle", tag: t("НУЖЕН МИКРОФОН", "MIC ACCESS"), core: "small", coreMode: "idle", dock: { ...idleDock, hint: null },
      body: <Notice tone="idle" icon="mic" title={t("Разрешите доступ к микрофону", "Allow microphone access")} text={t("Чтобы задавать вопросы голосом. Запись отправляется на сервер Pandora для распознавания и хранится для проверки качества.", "To ask questions by voice. Audio is sent to Pandora servers for recognition and stored for quality checks.")}>
        <CmpButton type="Accent" size="XL" text={t("Продолжить", "Continue")} fullWidth /><CmpOutlinedButton text={t("Не сейчас", "Not now")} fullWidth /></Notice> },
    denied: { tone: "error", tag: t("МИКРОФОН ЗАПРЕЩЁН", "MIC BLOCKED"), core: "small", coreMode: "dead", dock: { mic: "off", left: "kbd", right: "apps", hint: null },
      body: <><Notice tone="error" icon="mic_off" title={t("Доступ к микрофону запрещён", "Microphone access is blocked")} text={t("Включите микрофон для Pandora Spec в настройках телефона. Пока можно набрать запрос.", "Enable the microphone for Pandora Spec in phone settings. You can type meanwhile.")}>
        <CmpButton type="Accent" size="XL" icon="settings" text={t("Открыть настройки", "Open settings")} fullWidth /></Notice><Field t={t} /></> },
    connect: { tone: "connect", tag: t("ПОДКЛЮЧАЮСЬ", "CONNECTING"), core: "big", coreMode: "connect", title: t("Секунду, ещё не говорите", "One moment, don’t speak yet"),
      dock: { mic: "connect", left: "cancel", right: null, hint: t("Показываем, только если дольше 0,3 с", "Shown only if longer than 0.3 s") }, body: null },
    silence: { tone: "listen", tag: t("СЛУШАЮ", "LISTENING"), core: "big", coreMode: "active", title: t("Говорите", "Speak now"), dock: listenDock(t("«Готово» — закончить · «Отмена» — без отправки", "“Done” to finish · “Cancel” to discard")),
      body: <Col gap={10} style={{ alignItems: "center" }}><Wave n={24} h={32} c={TONE.listen} on={false} />
        <Muted style={{ textAlign: "center" }}>{t("Без речи запись остановится через 3 с", "Recording stops after 3 s of silence")}</Muted>
        <div style={{ width: 200, height: 6, borderRadius: 3, background: "var(--border-highlight)", overflow: "hidden" }}><div style={{ width: "40%", height: "100%", background: TONE.listen }}></div></div></Col> },
    hear: { tone: "listen", tag: t("СЛЫШУ РЕЧЬ", "HEARING"), core: "big", coreMode: "active", wave: true, dock: listenDock(t("«Готово» — закончить · «Отмена» — без отправки", "“Done” to finish · “Cancel” to discard")),
      body: <Live t={t} center stable={t("Ну это поставь время автозапуска", "Uh like set the autostart")} tail={t("двадцать минут", "duration to twenty")} /> },
    hearLong: { tone: "listen", tag: t("СЛЫШУ РЕЧЬ", "HEARING"), core: "small", coreMode: "active", wave: true, dock: listenDock(null),
      body: <Live t={t} long stable={t("Значит смотри, на этой машине стоит штатный иммобилайзер и метка, клиент хочет чтобы автозапуск работал по температуре и по расписанию утром в будни, а в выходные не заводилась, и ещё надо проверить как там турботаймер настроен, потому что", "So look, this car has a factory immobilizer and a tag, the client wants autostart to work by temperature and on a weekday morning schedule, but not on weekends, and also check how the turbo timer is set up, because")} tail={t("дизель и зимой", "it’s diesel and in winter")} /> },
    process: { tone: "think", tag: t("ОБРАБАТЫВАЮ", "PROCESSING"), core: "big", coreMode: "busy", dock: busyDock,
      body: <Col gap={18}><Heard t={t} clean={RAW} center /><Steps rows={[[t("Запись закончена · 0:04", "Recording finished · 0:04"), "ok"], [t("Итоговый текст", "Final text"), "run"], [t("Поиск команды", "Finding command"), "wait"]]} /></Col> },
    done: { tone: "done", tag: t("ГОТОВО", "DONE"), core: "small", coreMode: "idle", dock: idleDock,
      body: <><ContextRow t={t} /><Heard t={t} clean={CLEAN} raw={RAW} edit />
        <Panel tone="done" pad={4}><CmpListItem icon="schedule" title={t("Время автозапуска", "Autostart duration")} subtitle={t("Автозапуск › Условия · сейчас 10 мин", "Autostart › Conditions · now 10 min")} trailing={<Ic i="chevron_right" />} onClick={() => {}} /></Panel></> },
    nothing: { tone: "off", tag: t("НЕТ РЕЧИ", "NO SPEECH"), core: "small", coreMode: "idle", dock: idleDock,
      body: <Notice tone="off" icon="hearing_disabled" title={t("Речь не услышана", "No speech detected")} text={t("Говорите ближе к телефону или громче.", "Speak closer to the phone or louder.")}><CmpButton type="Secondary" size="XL" icon="mic" text={t("Повторить", "Try again")} fullWidth /></Notice> },
    cancelled: { tone: "idle", tag: t("ГОТОВ", "READY"), core: "big", coreMode: "idle", title: t("Что нужно сделать?", "What do you need?"), dock: idleDock,
      body: <><div className="v2-in" style={{ alignSelf: "center", display: "flex", gap: 10, alignItems: "center", padding: "10px 16px", borderRadius: 24, background: "var(--background-surface-highlight)", ...T("headline3") }}><Ic i="close" s={20} />{t("Запись отменена, ничего не отправлено", "Recording cancelled, nothing sent")}</div><Examples t={t} compact /></> },
    limit: { tone: "confirm", tag: t("ПРЕДЕЛ ДЛИНЫ", "LENGTH LIMIT"), core: "small", coreMode: "idle", dock: idleDock,
      body: <><Notice tone="confirm" icon="timer" title={t("Запись остановлена: 30 с — максимум", "Recording stopped: 30 s is the maximum")} text={t("Распознанное сохранено. Отправьте или дополните.", "What was recognized is kept. Send it or add more.")} />
        <Heard t={t} clean={t("Значит смотри, на этой машине стоит штатный иммобилайзер и метка, клиент хочет чтобы автозапуск работал по температуре…", "So look, this car has a factory immobilizer and a tag, the client wants autostart to work by temperature…")} edit />
        <div style={{ display: "flex", gap: 10 }}><div style={{ flex: 1 }}><CmpButton type="Accent" icon="send" text={t("Отправить", "Send")} fullWidth /></div><div style={{ flex: 1 }}><CmpOutlinedButton icon="mic" text={t("Дополнить", "Add more")} fullWidth /></div></div></> },
    // Очередь 2
    understood: { tone: "done", tag: t("ПОНЯЛ", "UNDERSTOOD"), core: "small", coreMode: "idle", dock: idleDock,
      body: <><ContextRow t={t} /><Heard t={t} clean={t("Покажи время автозапуска", "Show autostart duration")} raw={t("а покажи-ка время автозапуска", "uh show me the autostart duration")} />
        <Panel tone="done"><Col gap={14}><Label c={TONE.done}>{t("ПОКАЗАТЬ НАСТРОЙКУ", "SHOW SETTING")}</Label>
          <div><CmpInfoRow label={t("Время автозапуска", "Autostart duration")} value={t("10 мин", "10 min")} mono /><CmpInfoRow label={t("Раздел", "Section")} value={t("Автозапуск › Условия", "Autostart › Conditions")} last /></div>
          <CmpText variant="paragraph1">{t("Время автозапуска — 10 минут. Изменить можно в разделе «Условия».", "Autostart duration is 10 minutes. You can change it under Conditions.")}</CmpText>
          <Speaking t={t} /><CmpOutlinedButton icon="open_in_new" text={t("Открыть настройку", "Open setting")} fullWidth /><Rating t={t} /></Col></Panel></> },
    doubtOld: { tone: "confirm", tag: t("УТОЧНИТЕ", "CLARIFY"), core: "small", coreMode: "idle", dock: { ...idleDock, hint: t("Скажите номер или нажмите строку", "Say the number or tap a row") },
      body: <><Heard t={t} clean={t("Включи прогрев", "Turn on warm-up")} />
        <Panel tone="confirm" pad={4}>
          <Muted style={{ padding: "12px 16px 4px" }}>{t("Что именно включить?", "Which one?")}</Muted>
          {[[t("Автозапуск по температуре", "Temperature autostart"), "thermostat"], [t("Предпусковой подогреватель", "Engine pre-heater"), "local_fire_department"], [t("Подогрев сидений", "Seat heating"), "airline_seat_recline_normal"]].map(([s, i], n) => (
            <button key={s} className="v2-b" style={{ width: "100%", display: "flex", alignItems: "center", gap: 14, minHeight: 72, padding: "10px 12px", border: "none", borderTop: n ? "1px solid var(--border-highlight)" : "none", background: "transparent", color: "var(--on-surface)", cursor: "pointer", textAlign: "left", fontFamily: "var(--font-sans)" }}>
              <span style={{ width: 40, height: 40, borderRadius: "50%", flex: "0 0 auto", display: "grid", placeItems: "center", border: "1.5px solid var(--warning-default)", ...T("headline2"), fontFamily: "var(--font-mono)" }}>{n + 1}</span>
              <CmpText variant="headline2" style={{ flex: 1, minWidth: 0, textWrap: "pretty" }}>{s}</CmpText>
              <span style={{ color: "var(--on-surface-variant)", display: "flex" }}><Ic i={i} /></span>
            </button>))}
        </Panel></> },
    notUnderstood: { tone: "off", tag: t("НЕ ПОНЯЛ", "NOT UNDERSTOOD"), core: "small", coreMode: "idle", dock: idleDock,
      body: <><Heard t={t} clean={t("Сделай чтобы машина сама грелась утром", "Make the car warm itself up in the morning")} />
        <Notice tone="off" icon="help" title={t("Команда не найдена", "No matching command")} text={t("Не удалось сопоставить: «сама грелась утром». Попробуйте: «Включи автозапуск по расписанию».", "Couldn’t match “warm itself up in the morning”. Try: “Turn on scheduled autostart”.")}>
          <CmpButton type="Secondary" size="XL" icon="mic" text={t("Повторить", "Try again")} fullWidth /></Notice><FuncList t={t} /></> },
    unavailableAction: { tone: "off", tag: t("НЕДОСТУПНО", "UNAVAILABLE"), core: "small", coreMode: "idle", dock: idleDock,
      body: <><Heard t={t} clean={t("Запусти обход иммобилайзера", "Start immobilizer bypass")} />
        <Notice tone="off" icon="block" title={t("Обход недоступен для DX-4GS", "Bypass is not available for DX-4GS")} text={t("У блока нет модуля обхода. Подключите модуль Pandora BP-03 или выберите другой блок.", "This unit has no bypass module. Connect a Pandora BP-03 module or choose another unit.")} /></> },
    confirmAuto: { tone: "confirm", tag: t("ЖДУ ОТВЕТА", "AWAITING ANSWER"), core: "small", coreMode: "active", dock: { mic: "answer", left: "cancel", right: null, hint: t("Вариант А: микрофон включается сам", "Option A: mic turns on automatically") },
      body: <><Heard t={t} clean={CLEAN} /><ConfirmSetting t={t} mode="auto" /></> },
    confirmTap: { tone: "confirm", tag: t("ЖДУ ОТВЕТА", "AWAITING ANSWER"), core: "small", coreMode: "idle", dock: { mic: "idle", left: "cancel", right: null, hint: t("Вариант Б: микрофон — по нажатию", "Option B: mic on tap") },
      body: <><Heard t={t} clean={CLEAN} /><ConfirmSetting t={t} mode="tap" /></> },
    confirmYes: { tone: "ok", tag: t("ВЫПОЛНЯЮ", "RUNNING"), core: "small", coreMode: "busy", dock: busyDock, body: <><Heard t={t} clean={CLEAN} /><ConfirmSetting t={t} mode="yes" /></> },
    confirmNo: { tone: "off", tag: t("ОТМЕНЕНО", "CANCELLED"), core: "small", coreMode: "idle", dock: idleDock, body: <><Heard t={t} clean={CLEAN} /><ConfirmSetting t={t} mode="no" /></> },
    confirmUnclear: { tone: "confirm", tag: t("ЖДУ ОТВЕТА", "AWAITING ANSWER"), core: "small", coreMode: "active", dock: { mic: "answer", left: "cancel", right: null, hint: null }, body: <><Heard t={t} clean={CLEAN} /><ConfirmSetting t={t} mode="unclear" /></> },
    confirmTimeout: { tone: "off", tag: t("ВРЕМЯ ВЫШЛО", "TIMED OUT"), core: "small", coreMode: "idle", dock: idleDock, body: <><Heard t={t} clean={CLEAN} /><ConfirmSetting t={t} mode="timeout" /></> },
    chain: { tone: "confirm", tag: t("НУЖЕН РЕЖИМ ПРОГРАММИРОВАНИЯ", "PROGRAMMING MODE NEEDED"), core: "small", coreMode: "busy", dock: busyDock, body: <Chain t={t} step={2} /> },
    codeHidden: { tone: "listen", tag: t("ЖДУ КОД", "AWAITING CODE"), core: "small", coreMode: "active", dock: { mic: "answer", left: "cancel", right: null, hint: t("Цифры скрыты — их слышат и видят рядом", "Digits hidden — others can see and hear") },
      body: <><Chain t={t} step={3} /><CodeEntry t={t} digits={["1", "2"]} hidden state="wait" /></> },
    codeShown: { tone: "listen", tag: t("ЖДУ КОД", "AWAITING CODE"), core: "small", coreMode: "active", dock: { mic: "answer", left: "cancel", right: null, hint: null },
      body: <><Chain t={t} step={3} /><CodeEntry t={t} digits={["1", "2"]} state="wait" /></> },
    codeShort: { tone: "confirm", tag: t("КОД НЕПОЛНЫЙ", "CODE INCOMPLETE"), core: "small", coreMode: "active", dock: { mic: "answer", left: "cancel", right: null, hint: null }, body: <CodeEntry t={t} digits={["1", "2", "4"]} hidden state="short" /> },
    codeWrong: { tone: "error", tag: t("КОД НЕВЕРНЫЙ", "WRONG CODE"), core: "small", coreMode: "idle", dock: { mic: "off", left: "cancel", right: null, hint: t("Повтор будет доступен через 12 с", "Retry available in 12 s") }, body: <CodeEntry t={t} digits={["1", "2", "4", "7"]} hidden state="wrong" /> },
    codeOk: { tone: "ok", tag: t("КОД ПРИНЯТ", "CODE ACCEPTED"), core: "small", coreMode: "busy", dock: busyDock, body: <><Chain t={t} step={4} /><CodeEntry t={t} digits={["1", "2", "4", "8"]} hidden state="ok" /></> },
    applied: { tone: "ok", tag: t("ГОТОВО", "DONE"), core: "small", coreMode: "idle", dock: idleDock,
      body: <><Chain t={t} step={5} /><Notice tone="ok" icon="check_circle" title={t("Время автозапуска: 20 мин", "Autostart duration: 20 min")} text={t("Настройка записана в DX-4GS. Режим программирования выключен.", "Setting saved to DX-4GS. Programming mode is off.")} /><Rating t={t} /></> },
    codeBlocked: { tone: "error", tag: t("ВХОД НЕВОЗМОЖЕН", "CAN’T ENTER"), core: "small", coreMode: "idle", dock: idleDock,
      body: <><Chain t={t} step={1} fail /><Notice tone="error" icon="lock" title={t("Блок под охраной", "Unit is armed")} text={t("Снимите с охраны брелоком или в приложении и повторите команду.", "Disarm with the key fob or the app and repeat the command.")}>
        <Col gap={6}>{[[t("Под охраной", "Armed"), "bad"], [t("Зажигание выключено", "Ignition off"), "ok"], [t("Двигатель не работает", "Engine off"), "ok"], [t("Сервисный режим выключен", "Service mode off"), "ok"]].map(([s, k]) => <div key={s} style={{ display: "flex", gap: 10, alignItems: "center", ...T("paragraph2") }}><Ic i={k === "ok" ? "check" : "close"} s={20} c={k === "ok" ? "var(--success-default)" : "var(--error-default)"} />{s}</div>)}</Col>
        <CmpButton type="Secondary" size="XL" icon="replay" text={t("Повторить команду", "Repeat command")} fullWidth /></Notice></> },
    codeNotBt: { tone: "confirm", tag: t("НУЖЕН BLUETOOTH", "BLUETOOTH NEEDED"), core: "small", coreMode: "idle", dock: idleDock,
      body: <Notice tone="confirm" icon="bluetooth" title={t("Код передаётся только по Bluetooth", "The code can only be sent over Bluetooth")} text={t("Сейчас блок подключён по USB. Подключитесь по Bluetooth и повторите команду.", "The unit is connected via USB. Connect via Bluetooth and repeat the command.")}>
        <CmpButton type="Accent" size="XL" icon="bluetooth" text={t("Подключить по Bluetooth", "Connect via Bluetooth")} fullWidth /></Notice> },
    // Голос ⇄ клавиатура
    kbdOpen: { tone: "idle", tag: t("ТЕКСТ", "TEXT"), core: "mini", coreMode: "idle", kbd: { value: "", hint: t("Микрофон справа — вернуться к голосу", "Mic on the right — back to voice") }, body: <Examples t={t} compact /> },
    kbdTyping: { tone: "idle", tag: t("ТЕКСТ", "TEXT"), core: "mini", coreMode: "idle", kbd: { value: t("Где турботаймер", "Where is the turbo timer") }, body: <ContextRow t={t} /> },
    listenToKbd: { tone: "idle", tag: t("ЗАПИСЬ ОСТАНОВЛЕНА", "RECORDING STOPPED"), core: "mini", coreMode: "idle", kbd: { value: t("Поставь время автозапуска двадцать", "Set the autostart duration to twenty"), hint: t("Распознанное перенесено в поле — допишите или отправьте", "Recognized text moved to the field — finish or send") }, body: null },
    editRecognized: { tone: "done", tag: t("ИСПРАВЛЕНИЕ", "EDITING"), core: "mini", coreMode: "idle", kbd: { value: CLEAN, hint: t("Поправьте текст и отправьте заново", "Fix the text and send again") }, body: <Muted v="paragraph3">{t("Дословно: ", "Verbatim: ")}{RAW}</Muted> },
    kbdToVoice: { tone: "listen", tag: t("ДИКТУЮ ДАЛЬШЕ", "DICTATING"), core: "big", coreMode: "active", wave: true, dock: listenDock(t("Набранный текст сохранён, голос дописывает", "Typed text kept, voice continues")),
      body: <Live t={t} center stable={t("Где турботаймер", "Where is the turbo timer")} tail={t("и как его включить", "and how to enable it")} /> },
    codeKeypad: { tone: "confirm", tag: t("ВВОД КОДА", "ENTER CODE"), core: "mini", coreMode: "idle", keypad: true, body: <CodeEntry t={t} digits={["1", "2"]} hidden state="wait" keypad /> },
    // Стартовое слово
    wakeWait: { tone: "idle", tag: t("ГОТОВ", "READY"), core: "big", coreMode: "idle", title: t("Что нужно сделать?", "What do you need?"), wake: "wait", dock: { ...idleDock, hint: t("Скажите «Пандора» или нажмите микрофон", "Say “Pandora” or tap the mic") }, body: null },
    wakeHit: { tone: "listen", tag: t("УСЛЫШАЛ «ПАНДОРА»", "HEARD “PANDORA”"), core: "big", coreMode: "active", title: t("Говорите", "Speak now"), wake: "hit", dock: listenDock(t("Сработало случайно? «Отмена» — без следов в ленте", "False trigger? “Cancel” leaves no trace")), body: null },
    // Несколько вариантов
    choiceVoice: { tone: "confirm", tag: t("НЕСКОЛЬКО ВАРИАНТОВ", "SEVERAL OPTIONS"), core: "mini", coreMode: "active", dock: { mic: "answer", left: "cancel", right: null, hint: t("Микрофон слушает выбор · 8 с", "Mic is listening for your choice · 8 s") },
      body: <><Heard t={t} clean={t("Включи прогрев", "Turn on warm-up")} /><ChoiceList t={t} listening items={CHOICES} /></> },
    choiceTap: { tone: "confirm", tag: t("НЕСКОЛЬКО ВАРИАНТОВ", "SEVERAL OPTIONS"), core: "mini", coreMode: "idle", dock: { mic: "idle", left: "cancel", right: null, hint: t("Нажмите строку или микрофон, чтобы ответить голосом", "Tap a row or the mic to answer by voice") },
      body: <><Heard t={t} clean={t("Включи прогрев", "Turn on warm-up")} /><ChoiceList t={t} items={CHOICES} hover={1} /></> },
    choicePicked: { tone: "ok", tag: t("ВЫБРАНО", "SELECTED"), core: "mini", coreMode: "busy", dock: busyDock,
      body: <><Heard t={t} clean={t("Включи прогрев", "Turn on warm-up")} /><ChoiceList t={t} items={CHOICES} picked={1} title={t("Выбрано голосом: «второй»", "Picked by voice: “second”")} /><Steps rows={[[t("Дальше — подтверждение действия", "Next — confirm the action"), "run"]]} /></> },
    choiceAsr: { tone: "confirm", tag: t("НЕТОЧНО РАСПОЗНАНО", "UNCLEAR SPEECH"), core: "mini", coreMode: "active", dock: { mic: "answer", left: "cancel", right: null, hint: null },
      body: <><Muted>{t("Шумно. Что из этого вы сказали?", "It’s noisy. Which did you say?")}</Muted><ChoiceList t={t} listening items={[
        [t("«Поставь время автозапуска 20 минут»", "“Set autostart duration to 20 minutes”"), t("Изменить настройку: 10 → 20 мин", "Change setting: 10 → 20 min"), "edit"],
        [t("«Поставь время автозапуска 2 минуты»", "“Set autostart duration to 2 minutes”"), t("Изменить настройку: 10 → 2 мин", "Change setting: 10 → 2 min"), "edit"],
        [t("«Покажи время автозапуска»", "“Show autostart duration”"), t("Показать настройку", "Show setting"), "visibility"]]} /></> },
    choiceDesk: { tone: "confirm", tag: t("НЕСКОЛЬКО ВАРИАНТОВ", "SEVERAL OPTIONS"), core: "mini", coreMode: "active", dock: { mic: "answer", left: "cancel", right: null, hint: t("Клавиши 1–3, мышь или голос", "Keys 1–3, mouse or voice") },
      body: <><Heard t={t} clean={t("Включи прогрев", "Turn on warm-up")} /><ChoiceList t={t} listening desk hover={0} items={CHOICES} /></> },
    // Ошибки (раздел 7)
    errOverload: err("hourglass_top", t("Сервер перегружен", "Server is busy"), t("Попробуйте через 12 секунд. Запрос можно набрать.", "Try again in 12 seconds. You can type your request."), <CmpOutlinedButton icon="replay" text={t("Повторить через 0:12", "Retry in 0:12")} fullWidth disabled />, "confirm"),
    errDown: { ...err("cloud_off", t("Голос временно выключен", "Voice is temporarily off"), t("Сервер на обслуживании. Проверим снова через 15 с — кнопка вернётся сама.", "Server under maintenance. We’ll check again in 15 s — the button will come back."), null, "off"), coreMode: "dead", dock: { mic: "off", left: "kbd", right: "apps", hint: t("Проверки: 5 с · 15 с · 60 с", "Checks: 5 s · 15 s · 60 s") } },
    errPartial: { tone: "done", tag: t("ГОТОВО", "DONE"), core: "small", coreMode: "idle", dock: idleDock,
      body: <><div style={{ display: "flex", gap: 8, alignItems: "center", ...T("paragraph3"), color: "var(--warning-default)" }}><Ic i="info" s={18} />{t("Команды временно не распознаются — текст отправлен в поиск", "Commands temporarily unavailable — text sent to search")}</div>
        <Heard t={t} clean={CLEAN} edit /><Panel tone="done" pad={4}><CmpListItem icon="schedule" title={t("Время автозапуска", "Autostart duration")} subtitle={t("Автозапуск › Условия", "Autostart › Conditions")} trailing={<Ic i="chevron_right" />} onClick={() => {}} /></Panel></> },
    errDropped: { ...err("signal_wifi_bad", t("Связь оборвалась", "Connection lost"), t("Распознанное сохранено: «Поставь время автозапуска…»", "Recognized text kept: “Set the autostart…”"), <><CmpButton type="Secondary" size="XL" icon="mic" text={t("Повторить", "Try again")} fullWidth /><CmpOutlinedButton icon="edit" text={t("Отправить как есть", "Send as is")} fullWidth /></>) },
    errTimeout: err("timer_off", t("Сервер не ответил вовремя", "Server didn’t respond in time"), t("Распознанное сохранено. Повторите или отправьте текстом.", "Recognized text kept. Retry or send as text."), <CmpButton type="Secondary" size="XL" icon="replay" text={t("Повторить", "Try again")} fullWidth />),
    errUnrecognized: err("hearing", t("Не разобрал, повторите", "Didn’t catch that, please repeat"), t("Речь была, но слова не распознаны. Помогает говорить ближе к телефону.", "There was speech but no words recognized. Speaking closer helps."), <CmpButton type="Secondary" size="XL" icon="mic" text={t("Повторить", "Try again")} fullWidth />, "confirm"),
    errMicBusy: err("phone_in_talk", t("Микрофон занят", "Microphone is busy"), t("Идёт звонок или микрофон использует другое приложение. Закончите его и нажмите на микрофон.", "A call or another app is using the mic. Finish it and tap the mic."), null, "confirm"),
    errAuth: err("account_circle", t("Вход в приложение истёк", "Session expired"), t("Войдите снова, чтобы пользоваться голосом.", "Sign in again to use voice."), <CmpButton type="Accent" size="XL" icon="login" text={t("Войти", "Sign in")} fullWidth />),
    errBlockLost: err("link_off", t("Блок отключился", "Unit disconnected"), t("Команда не выполнена: связь с DX-4GS потеряна.", "Command not run: connection to DX-4GS lost."), <CmpButton type="Accent" size="XL" icon="bluetooth_searching" text={t("Подключить", "Connect")} fullWidth />),
    errMinimized: { tone: "idle", tag: t("ГОТОВ", "READY"), core: "small", coreMode: "idle", dock: idleDock,
      body: <><Notice tone="off" icon="pause_circle" title={t("Запись остановлена", "Recording stopped")} text={t("Приложение было свёрнуто. Распознанный текст — в строке.", "The app was minimized. Recognized text is in the field.")} /><Field t={t} value={t("Поставь время автозапуска", "Set the autostart")} /></> },
  };
  S.doubt = S.choiceVoice;
  return S[key] || S.idle;
}

// ── Окно ────────────────────────────────────────────────────────────
function TopBar({ t, offline, wide }) {
  return (
    <CmpTopAppBar title={t("Ассистент", "Assistant")} style={{ background: "transparent", padding: wide ? "0 16px" : undefined }}
      subtitle={<span style={{ fontFamily: "var(--font-mono)" }}>DX-4GS · BLE · <span style={{ color: offline ? "var(--error-default)" : "var(--success-default)" }}>{offline ? t("офлайн", "offline") : t("онлайн", "online")}</span></span>}
      navigationIcon={<CmpIconButton icon="ArrowBack" contentDescription={t("Назад", "Back")} />}
      actions={<CmpIconButton icon="history" contentDescription={t("Лента ответов", "Answer feed")} />} />
  );
}
function VisorHud({ offline }) {
  const cells = [["LINK", "BLE"], ["U, V", "12.6"], ["FW", "3.57"], ["CAN", "12.05"]];
  return (
    <div style={{ display: "grid", gridTemplateColumns: "repeat(4, minmax(0,1fr))", gap: 1, background: "var(--border-highlight)", border: "1px solid var(--border-highlight)" }}>
      {cells.map(([k, v]) => <div key={k} style={{ background: "var(--background)", padding: "8px 10px", display: "flex", flexDirection: "column", gap: 2 }}>
        <span style={{ ...MONO(), color: "var(--on-surface-variant)" }}>{k}</span><span style={{ ...MONO("mono1"), color: offline && k === "LINK" ? "var(--error-default)" : "var(--on-surface)" }}>{v}</span></div>)}
    </div>
  );
}
const WIN = { phone: [412, 915], desktop: [1280, 800] };
function Screen({ variant, sceneKey, win }) {
  const t = useT();
  const sc = getScene(sceneKey, t);
  const wide = win === "desktop";
  const big = sc.core === "big";
  const mini = sc.core === "mini";
  const coreSize = wide ? (big ? 260 : 220) : mini ? 56 : big ? 200 : 96;
  const headCol = wide || (big && !mini);
  const kb = sc.kbd || sc.keypad;
  const bottom = (dock) => kb ? <>{sc.kbd && <Composer t={t} value={sc.kbd.value} hint={sc.kbd.hint} wide={wide} />}{!wide && <KeyboardMock numeric={sc.keypad} />}</> : <>{sc.wake && <div style={{ display: "flex", justifyContent: "center", padding: "4px 16px 0" }}><WakePill t={t} hit={sc.wake === "hit"} /></div>}{dock}</>;
  const head = (
    <div style={{ display: "flex", flexDirection: headCol ? "column" : "row", alignItems: "center", gap: headCol ? 18 : 16, paddingTop: big && !wide ? 16 : 4 }}>
      <Core size={coreSize} tone={sc.tone} mode={sc.coreMode} />
      <Col gap={8} style={{ alignItems: headCol ? "center" : "flex-start", textAlign: headCol ? "center" : "left", minWidth: 0 }}>
        <Tag tone={sc.tone} center={headCol}>{sc.tag}</Tag>
        {sc.title && <CmpText variant="title2" style={{ textWrap: "balance" }}>{sc.title}</CmpText>}
        {sc.wave && <Wave n={24} h={36} c={TONE[sc.tone]} />}
      </Col>
    </div>
  );
  const body = sc.body && <Col gap={18}>{sc.body}</Col>;
  const scroll = { overflow: "auto", scrollbarWidth: "none" };
  if (variant === "a") {
    if (!wide) return <><TopBar t={t} offline={sc.offline} /><div style={{ flex: 1, ...scroll, padding: "0 20px 8px", display: "flex", flexDirection: "column", gap: 20 }}>{head}{body}</div>{bottom(<DockA d={sc.dock} tone={sc.tone} t={t} />)}</>;
    return <><TopBar t={t} offline={sc.offline} wide />
      <div style={{ flex: 1, minHeight: 0, display: "grid", gridTemplateColumns: "minmax(0,1fr) minmax(0,1fr)", gap: 32, padding: "0 32px" }}>
        <div style={{ display: "flex", flexDirection: "column", justifyContent: "center", alignItems: "center", gap: 20, borderRight: "1px solid var(--border-highlight)", paddingRight: 32 }}>{head}{kb ? null : bottom(<DockA d={sc.dock} tone={sc.tone} wide t={t} />)}</div>
        <div style={{ ...scroll, padding: "12px 0 32px", display: "flex", flexDirection: "column", gap: 20 }}>{body || <Examples t={t} />}</div>
      </div>{kb && bottom(null)}</>;
  }
  const bHead = <Col gap={10}><Tag tone={sc.tone}>{sc.tag}</Tag>{sc.title && <CmpText variant="title1" style={{ textWrap: "balance" }}>{sc.title}</CmpText>}{sc.wave && <Wave n={30} h={28} c={TONE[sc.tone]} w="100%" />}</Col>;
  return <><TopBar t={t} offline={sc.offline} wide={wide} />
    <div style={{ flex: 1, ...scroll, padding: wide ? "0 48px" : "0 16px" }}>
      <Col gap={18} style={{ maxWidth: 720, margin: "0 auto", paddingBottom: 12 }}>{!(kb && !wide) && <VisorHud offline={sc.offline} />}{bHead}{body}</Col>
    </div>
    <div style={{ maxWidth: wide ? 768 : "none", width: "100%", margin: "0 auto", boxSizing: "border-box" }}>{bottom(<BarB d={sc.dock} tone={sc.tone} wide={wide} t={t} />)}</div></>;
}
function Device({ win, dark, still, lang, tone, children }) {
  const [W, H] = WIN[win] || WIN.phone;
  const screen = (
    <LangCtx.Provider value={lang || "ru"}><StillCtx.Provider value={!!still}>
      <div data-theme={dark ? "dark" : undefined} data-v2-still={still ? "" : undefined} lang={lang} style={{ width: W, height: H, flex: "0 0 auto" }}><Scene tone={tone}>{children}</Scene></div>
    </StillCtx.Provider></LangCtx.Provider>
  );
  if (win === "desktop") return (
    <div style={{ borderRadius: 10, overflow: "hidden", border: "1px solid rgba(0,0,0,.3)", boxShadow: "0 20px 50px rgba(0,0,0,.25)", width: W }}>
      <div style={{ height: 36, background: dark ? "#1b2232" : "#dcdfe4", display: "flex", alignItems: "center", gap: 8, padding: "0 14px" }}>
        {["#ff5f57", "#febc2e", "#28c840"].map((c) => <span key={c} style={{ width: 12, height: 12, borderRadius: "50%", background: c }}></span>)}
        <span style={{ flex: 1, textAlign: "center", fontFamily: "var(--font-sans)", ...T("additional0"), color: dark ? "#c9d1e0" : "#444" }}>Pandora Spec</span>
      </div>{screen}
    </div>
  );
  return <div style={{ border: `12px solid ${dark ? "#05080f" : "#1a1d22"}`, borderRadius: 44, overflow: "hidden", boxShadow: "0 20px 50px rgba(0,0,0,.25)", width: W, flex: "0 0 auto" }}>{screen}</div>;
}
function VoiceFrame2({ variant = "a", scene = "idle", win = "phone", dark = false, lang = "ru", still = false, seq }) {
  const list = seq ? String(seq).split(",") : null;
  const [i, setI] = useState(0);
  useEffect(() => { if (!list) return; const id = setInterval(() => setI((x) => (x + 1) % list.length), 2600); return () => clearInterval(id); }, [seq]);
  const key = list ? list[i] : scene;
  const tone = TONE[getScene(key, (r) => r).tone];
  return <Device win={win} dark={dark} still={still} lang={lang} tone={tone}><Screen variant={variant} sceneKey={key} win={win} /></Device>;
}

// ── Точка входа на существующем экране ассистента (вопрос 7) ────────
function Feed({ t }) {
  return (
    <Col gap={12} style={{ padding: "8px 16px" }}>
      <div style={{ alignSelf: "flex-end", display: "flex", gap: 8, alignItems: "center", padding: "10px 14px", borderRadius: 16, background: "var(--background-surface-highlight)", ...T("paragraph1") }}><Ic i="keyboard" s={18} c="var(--on-surface-variant)" />{t("Где турботаймер", "Where is the turbo timer")}</div>
      <CmpCard border style={{ padding: 4 }}><CmpListItem icon="timer" title={t("Турботаймер", "Turbo timer")} subtitle={t("Автозапуск › Турботаймер · 2 мин", "Autostart › Turbo timer · 2 min")} trailing={<Ic i="chevron_right" />} onClick={() => {}} /></CmpCard>
      <div style={{ alignSelf: "flex-end", display: "flex", gap: 8, alignItems: "center", padding: "10px 14px", borderRadius: 16, background: "color-mix(in srgb, var(--info-default) 14%, transparent)", ...T("paragraph1") }}><Ic i="mic" s={18} c="var(--info-default)" />{t("Какая прошивка стоит", "Which firmware is installed")}</div>
      <CmpCard border style={{ padding: 16 }}><CmpText variant="paragraph1">{t("Прошивка 3.57 — актуальная. CAN 12.05.", "Firmware 3.57 is up to date. CAN 12.05.")}</CmpText></CmpCard>
    </Col>
  );
}
function Expand({ t }) { return <CmpIconButton icon="open_in_full" contentDescription={t("Развернуть в режим у машины", "Expand to hands-busy mode")} />; }
function EntryBody({ kind, state }) {
  const t = useT();
  const listen = state === "listen";
  const c = TONE.listen;
  const bar = kind === "search" ? (
    <Col gap={8} style={{ padding: "8px 16px 16px", borderTop: "1px solid var(--border-highlight)", background: "var(--background)" }}>
      {listen && <div className="v2-in" style={{ display: "flex", alignItems: "center", gap: 10 }}>
        <Wave n={14} h={24} c={c} /><Label c={c}>{t("СЛУШАЮ", "LISTENING")}</Label><span style={{ flex: 1 }}></span>
        <CmpOutlinedButton icon="close" text={t("Отмена", "Cancel")} /><Expand t={t} /></div>}
      <div style={{ display: "flex", gap: 10, alignItems: "center" }}>
        <div style={{ flex: 1, minWidth: 0, display: "flex", alignItems: "center", minHeight: "var(--h-input)", padding: "8px var(--space-20)", boxSizing: "border-box", borderRadius: "var(--r-inputs-radius)", background: "var(--background-surface-ultra-highlight)", border: `var(--w-inputs-width) solid ${listen ? c : "var(--border-light)"}`, ...T("paragraph1") }}>
          {listen ? <span><span>{t("Поставь время автозапуска", "Set the autostart")} </span><span style={{ color: "var(--on-surface-variant)", opacity: .6 }}>{t("двадцать", "duration")}</span><Caret /></span> : <span style={{ color: "var(--on-surface-variant)" }}>{t("Спросите или найдите настройку", "Ask or find a setting")}</span>}
        </div>
        <MicBtn kind={listen ? "listen" : "idle"} size={64} tone={listen ? "listen" : "idle"} />
      </div>
    </Col>
  ) : (
    <div style={{ borderTop: `1.5px solid ${listen ? c : "var(--border-highlight)"}`, borderRadius: "24px 24px 0 0", background: "var(--background-surface-card)", padding: "16px 16px 20px", boxShadow: "0 -8px 24px rgba(0,0,0,.08)" }}>
      {listen ? (
        <Col gap={14} style={{ alignItems: "stretch" }}>
          <div style={{ display: "flex", alignItems: "center", gap: 10 }}><Tag tone="listen">{t("СЛУШАЮ", "LISTENING")}</Tag><span style={{ flex: 1 }}></span><Expand t={t} /></div>
          <CmpText variant="headline1">{t("Поставь время автозапуска", "Set the autostart")} <span style={{ color: "var(--on-surface-variant)", opacity: .6, fontWeight: 500 }}>{t("двадцать", "duration")}</span><Caret /></CmpText>
          <Wave n={30} h={28} c={c} w="100%" />
          <div style={{ display: "flex", alignItems: "flex-start", justifyContent: "center", gap: 32 }}>
            <RoundBtn icon="close" label={t("Отмена", "Cancel")} />
            <Col gap={6} style={{ alignItems: "center" }}><MicBtn kind="listen" size={88} tone="listen" /><span style={{ ...T("headline3"), color: c }}>{t("Готово", "Done")}</span></Col>
            <span style={{ width: 72 }}></span>
          </div>
        </Col>
      ) : (
        <div style={{ display: "flex", alignItems: "center", gap: 12 }}>
          <CmpIconButton icon="keyboard" contentDescription={t("Набрать текстом", "Type")} variant="Glass" />
          <button className="v2-b" style={{ flex: 1, display: "flex", alignItems: "center", gap: 12, minHeight: 72, padding: "0 8px 0 8px", borderRadius: 36, border: `1.5px solid ${TONE.idle}`, background: "color-mix(in srgb, var(--primary) 10%, transparent)", color: "var(--on-surface)", cursor: "pointer", fontFamily: "var(--font-sans)", ...T("headline2") }}>
            <MicBtn kind="idle" size={56} tone="idle" />{t("Спросить голосом", "Ask by voice")}
          </button>
          <Expand t={t} />
        </div>
      )}
    </div>
  );
  return (
    <div style={{ display: "flex", flexDirection: "column", height: "100%", background: "var(--background)" }}>
      <CmpTopAppBar title={t("Ассистент", "Assistant")} navigationIcon={<CmpIconButton icon="ArrowBack" contentDescription={t("Назад", "Back")} />} />
      <div style={{ flex: 1, overflow: "hidden", display: "flex", flexDirection: "column", justifyContent: "flex-end" }}><Feed t={t} /></div>
      {bar}
    </div>
  );
}
function VoiceEntry({ kind = "search", state = "idle", dark = false, lang = "ru", still = false }) {
  return <Device win="phone" dark={dark} still={still} lang={lang} tone="transparent"><EntryBody kind={kind} state={state} /></Device>;
}

// Стартовое слово на других экранах расширенного монтажа
function WakeBody({ state }) {
  const t = useT();
  const tiles = [["description", t("Паспорт монтажа", "Install passport")], ["system_update", t("Прошивка", "Firmware")], ["key", t("Обход и Clone", "Bypass & Clone")], ["speed", t("Состояние", "Status")], ["tune", t("Настройки", "Settings")], ["assistant", t("Ассистент", "Assistant")]];
  const hit = state === "hit";
  return (
    <div style={{ position: "relative", display: "flex", flexDirection: "column", height: "100%", background: "var(--background)" }}>
      <CmpTopAppBar title={t("Расширенный монтаж", "Advanced install")} navigationIcon={<CmpIconButton icon="ArrowBack" contentDescription={t("Назад", "Back")} />} />
      {state === "wait" && <div style={{ display: "flex", justifyContent: "center", padding: "0 16px 8px" }}><WakePill t={t} /></div>}
      <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 12, padding: 16 }}>
        {tiles.map(([i, s]) => <CmpCard key={s} border style={{ padding: 16, minHeight: 112, display: "flex", flexDirection: "column", justifyContent: "space-between", gap: 12 }}><Ic i={i} s={32} c="var(--primary)" /><CmpText variant="headline2">{s}</CmpText></CmpCard>)}
      </div>
      {state === "notif" && <div style={{ position: "absolute", inset: 0, background: "rgba(0,0,0,.45)", display: "flex", flexDirection: "column", padding: 12 }}>
        <div className="v2-in" style={{ background: "var(--background-surface-card)", borderRadius: 20, padding: 16, display: "flex", flexDirection: "column", gap: 10, boxShadow: "0 8px 24px rgba(0,0,0,.3)" }}>
          <div style={{ display: "flex", alignItems: "center", gap: 10, ...T("paragraph3"), color: "var(--on-surface-variant)" }}><span style={{ width: 24, height: 24, borderRadius: 6, background: "var(--primary)", display: "grid", placeItems: "center", color: "var(--on-primary)" }}><Ic i="mic" s={16} /></span>Pandora Spec · {t("сейчас", "now")}</div>
          <CmpText variant="headline2">{t("Pandora слушает", "Pandora is listening")}</CmpText>
          <Muted>{t("Ждёт слово «Пандора». Звук уходит на сервер только после него.", "Waiting for “Pandora”. Audio goes to the server only after it.")}</Muted>
          <div style={{ display: "flex", gap: 8 }}><CmpOutlinedButton text={t("Выключить", "Turn off")} /><CmpOutlinedButton text={t("Открыть", "Open")} /></div>
        </div>
      </div>}
      {hit && <div className="v2-in" style={{ position: "absolute", left: 0, right: 0, bottom: 0, borderTop: `1.5px solid ${TONE.listen}`, borderRadius: "24px 24px 0 0", background: "var(--background-surface-card)", padding: "18px 16px 20px", boxShadow: "0 -12px 32px rgba(0,0,0,.25)", display: "flex", flexDirection: "column", gap: 14 }}>
        <div style={{ display: "flex", alignItems: "center", gap: 14 }}>
          <Core size={72} tone="listen" mode="active" />
          <Col gap={4} style={{ flex: 1 }}><Tag tone="listen">{t("УСЛЫШАЛ «ПАНДОРА»", "HEARD “PANDORA”")}</Tag><CmpText variant="title2">{t("Говорите", "Speak now")}</CmpText></Col>
          <CmpIconButton icon="open_in_full" contentDescription={t("Открыть ассистента", "Open assistant")} />
        </div>
        <Wave n={30} h={28} c={TONE.listen} w="100%" />
        <div style={{ display: "flex", alignItems: "flex-start", justifyContent: "center", gap: 32 }}>
          <RoundBtn icon="close" label={t("Отмена", "Cancel")} />
          <Col gap={6} style={{ alignItems: "center" }}><MicBtn kind="listen" size={88} tone="listen" /><span style={{ ...T("headline3"), color: TONE.listen }}>{t("Готово", "Done")}</span></Col>
          <span style={{ width: 72 }}></span>
        </div>
      </div>}
    </div>
  );
}
function VoiceWake({ state = "wait", dark = false, lang = "ru", still = false }) {
  return <Device win="phone" dark={dark} still={still} lang={lang} tone={state === "hit" ? TONE.listen : "transparent"}><WakeBody state={state} /></Device>;
}

Object.assign(window, { VoiceFrame2, VoiceEntry, VoiceWake });
