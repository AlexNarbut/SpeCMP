// Голосовой ассистент «в духе Джарвиса» — две концепции HUD.
// A «Ядро»: центральное кольцо-реактор, речь под ним, ответ карточкой.
// B «Визор»: рамка визора, журнал реплик, широкая голосовая полоса внизу.
// VoiceFrame({ variant, state, win, dark, live }) — одно окно; live — кликабельный сценарий.

const { CmpIcon, CmpText, CmpButton, CmpOutlinedButton, CmpTextButton, CmpIconButton, CmpCard, CmpListItem, CmpInfoRow, CmpChip, CmpTextField, CmpContentError, CmpTopAppBar, CmpCircularProgressIndicator, CmpDivider } = window.PandoraSpecDesignSystem_b8d6e1;
const { useState, useEffect, useRef } = React;

(function css() {
  if (document.getElementById("va-css")) return;
  const s = document.createElement("style");
  s.id = "va-css";
  s.textContent = `
@keyframes vaSpin{to{transform:rotate(360deg)}}
@keyframes vaSpinR{to{transform:rotate(-360deg)}}
@keyframes vaPulse{0%,100%{transform:scale(1);opacity:.85}50%{transform:scale(1.06);opacity:1}}
@keyframes vaBar{0%,100%{transform:scaleY(.25)}50%{transform:scaleY(1)}}
@keyframes vaBlink{0%,49%{opacity:1}50%,100%{opacity:0}}
@keyframes vaBreath{0%,100%{opacity:.75}50%{opacity:1}}
@keyframes vaTap{from{transform:scale(.4);opacity:.9}to{transform:scale(1.35);opacity:0}}
@keyframes vaIn{from{opacity:0;transform:translateY(10px)}to{opacity:1;transform:none}}
.va-in{animation:vaIn .35s cubic-bezier(.2,0,0,1) both}
.va-b:focus-visible{outline:2px solid var(--border-focus);outline-offset:3px}
@media (prefers-reduced-motion:reduce){[data-va-anim]{animation:none!important}}`;
  document.head.appendChild(s);
})();

// ── Данные ──────────────────────────────────────────────────────────
const DEV = { name: "DX-4GS", id: "107131", link: "BLE", car: "VW Polo 2020", fw: "3.57", can: "12.05" };
const FUNCS = [
  { k: "fw", icon: "system_update", label: "Проверить прошивку", say: "какая прошивка стоит" },
  { k: "state", icon: "speed", label: "Состояние блока", say: "что с датчиками" },
  { k: "find", icon: "search", label: "Найти настройку", say: "где турботаймер" },
  { k: "load", icon: "file_download", label: "Загрузить настройки", say: "загрузи конфигурацию" },
  { k: "bypass", icon: "key", label: "Обход и Clone", say: "запусти обход" },
  { k: "passport", icon: "description", label: "Паспорт монтажа", say: "оформи паспорт" },
  { k: "product", icon: "inventory_2", label: "Информация о товаре", say: "проверь комплект" },
  { k: "support", icon: "support_agent", label: "Чат поддержки", say: "позови поддержку" },
];
const Q = {
  answer: "Какая прошивка стоит на блоке",
  confirm: "Обнови прошивку до последней",
  fallback: "Сделай чтобы машина сама грелась утром",
  listen: "Включи автозапуск по температуре минус пятнадцать",
};
// Сырая речь (с паразитами) — то, что идёт в поступательную транскрипцию.
const RAW = {
  answer: "Ну это какая прошивка там стоит на блоке",
  confirm: "Эээ обнови короче прошивку до последней",
  fallback: "Сделай типа чтобы машина сама грелась утром",
  listen: "Ну это включи короче автозапуск типа по температуре эээ минус пятнадцать",
};
const FILLERS = new Set(["ну", "это", "короче", "типа", "эээ", "там", "вот", "значит", "как бы"]);
const isFiller = (w) => FILLERS.has(w.toLowerCase().replace(/[.,!?…]/g, ""));
const cleanOf = (raw) => { const w = raw.split(" ").filter((x) => !isFiller(x)).join(" "); return w.charAt(0).toUpperCase() + w.slice(1); };
const pl = (n) => n % 10 === 1 && n % 100 !== 11 ? "СЛОВО" : [2, 3, 4].includes(n % 10) && ![12, 13, 14].includes(n % 100) ? "СЛОВА" : "СЛОВ";
const fillersIn = (raw) => raw.split(" ").filter(isFiller).length;
const TONE = {
  idle: "var(--primary)", listen: "var(--info-default)", think: "var(--primary)", answer: "var(--info-default)",
  confirm: "var(--warning-default)", fallback: "var(--on-surface-variant)", offline: "var(--error-default)", nomic: "var(--error-default)",
};
const LABEL = {
  idle: "ГОТОВ", listen: "СЛУШАЮ", think: "РАСПОЗНАЮ", answer: "ОТВЕЧАЮ", confirm: "ЖДУ ПОДТВЕРЖДЕНИЯ",
  fallback: "КОМАНДА НЕ НАЙДЕНА", offline: "НЕТ СЕТИ", nomic: "НЕТ МИКРОФОНА",
};

// ── Типографика (только шкала токенов) ──────────────────────────────
const T = (k, w) => ({ fontSize: `var(--t-${k}-size)`, lineHeight: `var(--t-${k}-line)`, fontWeight: w ?? (k.startsWith("paragraph") ? 500 : 700), margin: 0 });
const MONO = (k = "mono2") => ({ fontFamily: "var(--font-mono)", fontSize: `var(--t-${k}-size)`, lineHeight: `var(--t-${k}-line)`, fontWeight: 500, letterSpacing: ".08em" });

// ── Мелкие примитивы ────────────────────────────────────────────────
function Btn({ children, onClick, kind = "ghost", tone = "var(--primary)", h = 56, style, label }) {
  const [hv, setHv] = useState(false), [pr, setPr] = useState(false);
  const fill = kind === "fill";
  return (
    <button className="va-b" aria-label={label} onClick={onClick}
      onMouseEnter={() => setHv(true)} onMouseLeave={() => { setHv(false); setPr(false); }} onMouseDown={() => setPr(true)} onMouseUp={() => setPr(false)}
      style={{ position: "relative", minHeight: h, minWidth: 48, padding: "0 20px", display: "flex", alignItems: "center", justifyContent: "center", gap: 10, cursor: "pointer",
        fontFamily: "var(--font-sans)", ...T("headline3"), color: fill ? "var(--on-primary)" : "var(--on-surface)", background: fill ? tone : "transparent",
        border: fill ? "none" : `1.5px solid ${kind === "outline" ? tone : "var(--border-light)"}`, borderRadius: 12, overflow: "hidden",
        transform: pr ? "scale(.98)" : "none", transition: "transform .12s, box-shadow .2s", boxShadow: hv && fill ? `0 0 24px color-mix(in srgb, ${tone} 45%, transparent)` : "none", ...style }}>
      <span aria-hidden="true" style={{ position: "absolute", inset: 0, background: "currentColor", opacity: pr ? .12 : hv ? .08 : 0, transition: "opacity .15s" }}></span>
      {children}
    </button>
  );
}
const Ic = ({ i, s = 24, c }) => <CmpIcon icon={i} size={s} color={c} />;

// Скобки по углам — главный HUD-приём
function Brackets({ c = "var(--primary)", l = 14, w = 2, inset = 0 }) {
  const b = (pos) => <span key={pos.join()} aria-hidden="true" style={{ position: "absolute", width: l, height: l, [pos[0]]: inset, [pos[1]]: inset,
    [`border${pos[0][0].toUpperCase() + pos[0].slice(1)}`]: `${w}px solid ${c}`, [`border${pos[1][0].toUpperCase() + pos[1].slice(1)}`]: `${w}px solid ${c}` }}></span>;
  return <>{[["top", "left"], ["top", "right"], ["bottom", "left"], ["bottom", "right"]].map(b)}</>;
}

// Фон сцены: сетка + сканлайны + бегущая полоса
function Scene({ children, tone }) {
  return (
    <div style={{ position: "relative", width: "100%", height: "100%", overflow: "hidden", background: "var(--background)", color: "var(--on-surface)", fontFamily: "var(--font-sans)" }}>
      <div aria-hidden="true" data-va-anim style={{ position: "absolute", left: "50%", top: "28%", width: "140%", aspectRatio: "1", transform: "translate(-50%, -50%)", borderRadius: "50%", background: `radial-gradient(circle, color-mix(in srgb, ${tone} 14%, transparent) 0%, color-mix(in srgb, ${tone} 5%, transparent) 35%, transparent 65%)`, filter: "blur(20px)", transition: "background .6s", animation: "vaBreath 8s ease-in-out infinite" }}></div>
      <div aria-hidden="true" style={{ position: "absolute", inset: 0, background: "radial-gradient(ellipse 120% 90% at 50% 40%, transparent 55%, color-mix(in srgb, var(--on-surface) 6%, transparent) 100%)" }}></div>
      <div style={{ position: "relative", zIndex: 1, width: "100%", height: "100%", display: "flex", flexDirection: "column" }}>{children}</div>
    </div>
  );
}

// Кольцо-реактор
function Core({ size = 200, st }) {
  const c = TONE[st];
  const active = st === "listen" || st === "answer";
  const busy = st === "think";
  const dead = st === "offline" || st === "nomic";
  const ring = (k, inset, style) => <div key={k} aria-hidden="true" data-va-anim style={{ position: "absolute", inset, borderRadius: "50%", ...style }}></div>;
  return (
    <div style={{ position: "relative", width: size, height: size, flex: "0 0 auto", opacity: dead ? .55 : 1 }}>
      {ring("o", 0, { border: `1.5px dashed color-mix(in srgb, ${c} 55%, transparent)`, animation: `vaSpin ${busy ? 4 : 24}s linear infinite` })}
      {ring("t", size * .07, { background: `repeating-conic-gradient(${c} 0 1.2deg, transparent 1.2deg 7.5deg)`, WebkitMask: "radial-gradient(circle, transparent 62%, #000 63%, #000 70%, transparent 71%)", mask: "radial-gradient(circle, transparent 62%, #000 63%, #000 70%, transparent 71%)", opacity: .7, animation: `vaSpinR ${busy ? 3 : 40}s linear infinite` })}
      {ring("a", size * .14, { border: `3px solid transparent`, borderTopColor: c, borderRightColor: busy ? c : "transparent", animation: `vaSpin ${busy ? 1.2 : 8}s linear infinite` })}
      {ring("m", size * .22, { border: `1.5px solid color-mix(in srgb, ${c} 40%, transparent)` })}
      {ring("c", size * .3, { background: `radial-gradient(circle, color-mix(in srgb, ${c} 85%, var(--background)) 0%, color-mix(in srgb, ${c} 35%, transparent) 55%, transparent 72%)`, boxShadow: `0 0 ${size * .25}px color-mix(in srgb, ${c} 45%, transparent)`, animation: active ? "vaPulse .9s ease-in-out infinite" : busy ? "vaPulse 1.6s ease-in-out infinite" : "vaPulse 4s ease-in-out infinite" })}
      {dead && <div style={{ position: "absolute", inset: 0, display: "grid", placeItems: "center", color: c }}><Ic i={st === "nomic" ? "mic_off" : "cloud_off"} s={size * .2} /></div>}
    </div>
  );
}

// Волна голоса
function Wave({ n = 28, h = 48, c, on = true, w }) {
  return (
    <div aria-hidden="true" style={{ display: "flex", alignItems: "center", gap: 3, height: h, width: w, justifyContent: "center" }}>
      {Array.from({ length: n }, (_, i) => {
        const amp = .35 + .65 * Math.abs(Math.sin(i * 1.7) * Math.cos(i * .45));
        return <span key={i} data-va-anim style={{ flex: w ? 1 : "0 0 4px", maxWidth: 6, height: h * amp, borderRadius: 2, background: c, opacity: on ? .9 : .3, transformOrigin: "center",
          animation: on ? `vaBar ${.7 + (i % 5) * .13}s ease-in-out ${(i % 7) * -.11}s infinite` : "none", transform: on ? undefined : "scaleY(.15)" }}></span>;
      })}
    </div>
  );
}
const Caret = () => <span data-va-anim style={{ display: "inline-block", width: 3, height: "1em", marginLeft: 4, verticalAlign: "-.12em", background: "var(--info-default)", animation: "vaBlink 1s step-end infinite" }}></span>;

// Статус-строка (телеметрия)
function Telemetry({ st, wide, onBack }) {
  const off = st === "offline";
  return (
    <CmpTopAppBar title="Ассистент" style={{ background: "transparent", padding: wide ? "0 16px" : undefined }}
      subtitle={<span style={{ fontFamily: "var(--font-mono)" }}>{DEV.name} · {DEV.link} · <span style={{ color: off ? "var(--error-default)" : "var(--success-default)" }}>{off ? "офлайн" : "онлайн"}</span></span>}
      navigationIcon={<CmpIconButton icon="ArrowBack" contentDescription="Назад" onClick={onBack} />}
      actions={<CmpIconButton icon="volume_up" contentDescription="Озвучка ответов" selected />} />
  );
}

// ── Блоки контента (общие для обоих вариантов) ──────────────────────
function StateTag({ st, center }) {
  return <div style={{ ...MONO(), color: TONE[st], display: "flex", alignItems: "center", gap: 8, justifyContent: center ? "center" : "flex-start" }}>
    <span style={{ width: 8, height: 8, borderRadius: "50%", background: TONE[st], boxShadow: `0 0 10px ${TONE[st]}` }}></span>{LABEL[st]}
  </div>;
}
function Panel({ children, tone = "var(--primary)", style, pad = 20 }) {
  return (
    <div className="va-in" style={{ position: "relative", ...style }}>
      <CmpCard border style={{ padding: pad }}>{children}</CmpCard>
      <Brackets c={tone} l={18} w={3} inset={-5} />
    </div>
  );
}
function Heard({ text, live, center }) {
  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 6, alignItems: center ? "center" : "flex-start", textAlign: center ? "center" : "left" }}>
      <span style={{ ...MONO(), color: "var(--on-surface-variant)" }}>ВЫ СКАЗАЛИ</span>
      <CmpText variant="headline1" style={{ textWrap: "pretty" }}>«{text}{live ? <Caret /> : "»"}</CmpText>
    </div>
  );
}
// Поступательная транскрипция: слова-паразиты зачёркиваются сразу и выпадают из итога.
function Transcript({ raw, center, live, secs = 6 }) {
  const words = raw.split(" ");
  const n = words.filter(isFiller).length;
  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 12, alignItems: center ? "center" : "stretch", textAlign: center ? "center" : "left", width: "100%" }}>
      <div style={{ display: "flex", alignItems: "center", gap: 10, justifyContent: center ? "center" : "flex-start", ...MONO(), color: "var(--on-surface-variant)" }}>
        <span data-va-anim style={{ width: 10, height: 10, borderRadius: "50%", background: "var(--error-default)", animation: "vaBlink 1s step-end infinite" }}></span>
        <span>ЗАПИСЬ 0:{String(secs).padStart(2, "0")}</span>
        <span>· ТРАНСКРИПЦИЯ</span>
      </div>
      <CmpText variant="headline1" style={{ textWrap: "pretty" }}>
        {words.map((w, i) => isFiller(w)
          ? <span key={i} style={{ color: "var(--on-surface-variant)", opacity: .55, textDecoration: "line-through", textDecorationColor: "var(--error-default)", textDecorationThickness: 2, fontWeight: 500 }}>{w} </span>
          : <span key={i}>{w} </span>)}
        {live && <Caret />}
      </CmpText>
      {n > 0 && (
        <div style={{ display: "flex", gap: 8, alignItems: "center", justifyContent: center ? "center" : "flex-start", flexWrap: "wrap" }}>
          <span style={{ ...MONO(), color: "var(--on-surface-variant)" }}>УБИРАЮ ЛИШНЕЕ · −{n}</span>
        </div>
      )}
    </div>
  );
}
// Итог чистки: что ушло в распознавание команды.
function Cleaned({ raw, center }) {
  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 8, alignItems: center ? "center" : "flex-start", textAlign: center ? "center" : "left" }}>
      <span style={{ ...MONO(), color: "var(--on-surface-variant)" }}>РАСПОЗНАНО · ОЧИЩЕНО −{fillersIn(raw)} {pl(fillersIn(raw))}</span>
      <CmpText variant="headline1" style={{ textWrap: "pretty" }}>«{cleanOf(raw)}»</CmpText>
      <CmpText variant="paragraph3" color="var(--on-surface-variant)" style={{ textDecoration: "line-through", opacity: .7 }}>{raw}</CmpText>
    </div>
  );
}
function ThinkLog({ n = 5, text }) {
  const rows = text ? [["ТЕКСТ ПОЛУЧЕН", "ok"], ["ПОИСК КОМАНДЫ", "run"], ["СВЕРКА С БЛОКОМ " + DEV.name, "wait"]] : [["ЗАПИСЬ · 0:06", "ok"], ["РЕЧЬ → ТЕКСТ", "ok"], [`ЧИСТКА · −${n} ${pl(n)}`, "ok"], ["ПОИСК КОМАНДЫ", "run"], ["СВЕРКА С БЛОКОМ " + DEV.name, "wait"]];
  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 10 }}>
      {rows.map(([t, s]) => (
        <div key={t} style={{ display: "flex", alignItems: "center", gap: 12, ...MONO("mono1"), color: s === "wait" ? "var(--on-surface-variant)" : "var(--on-surface)" }}>
          <span style={{ width: 24, display: "grid", placeItems: "center", color: s === "ok" ? "var(--success-default)" : "var(--primary)" }}>
            {s === "ok" ? <Ic i="check" s={20} /> : s === "run" ? <CmpCircularProgressIndicator size={18} strokeWidth={2.5} /> : "·"}
          </span>{t}
        </div>
      ))}
    </div>
  );
}
function AnswerCard({ wide }) {
  const rows = [["Блок", "DX-4GS · ID 107131"], ["Основная прошивка", "3.57"], ["CAN", "12.05 · VW Polo 2020"]];
  return (
    <Panel tone="var(--info-default)">
      <div style={{ display: "flex", flexDirection: "column", gap: 16 }}>
        <div style={{ display: "flex", alignItems: "center", gap: 12 }}>
          <Wave n={9} h={24} c="var(--info-default)" />
          <span style={{ ...MONO(), color: "var(--info-default)" }}>ОЗВУЧИВАЮ · 0:04</span>
        </div>
        <CmpText variant="paragraph1" style={{ textWrap: "pretty" }}>Стоит прошивка 3.57 — она актуальная. CAN 12.05 для VW Polo 2020 тоже последняя, обновлять не нужно.</CmpText>
        <div>{rows.map(([k, v], i) => <CmpInfoRow key={k} label={k} value={v} mono last={i === rows.length - 1} />)}</div>
        <div style={{ display: "flex", flexDirection: wide ? "row" : "column", gap: 10 }}>
          <CmpButton type="Secondary" icon="replay" text="Повторить" fullWidth />
          <CmpOutlinedButton icon="stop" text="Стоп" fullWidth />
        </div>
      </div>
    </Panel>
  );
}
function Next({ items = ["Проверить состояние", "Найти настройку"] }) {
  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 8 }}>
      <span style={{ ...MONO(), color: "var(--on-surface-variant)" }}>ДАЛЬШЕ МОЖНО СКАЗАТЬ</span>
      <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>{items.map((t) => <CmpChip key={t} icon="mic" label={`«${t}»`} />)}</div>
    </div>
  );
}
function ConfirmCard({ onYes, onNo }) {
  return (
    <Panel tone="var(--warning-default)">
      <div style={{ display: "flex", flexDirection: "column", gap: 16 }}>
        <span style={{ ...MONO(), color: "var(--warning-default)" }}>КОМАНДА РАСПОЗНАНА</span>
        <CmpText variant="title2">Записать прошивку 3.58?</CmpText>
        <div>
          <CmpInfoRow label="Блок" value="DX-4GS · 3.57 → 3.58" mono />
          <CmpInfoRow label="Время" value="≈ 4 мин" />
          <CmpInfoRow label="Важно" value="Не отключайте питание" accent last />
        </div>
        <div style={{ display: "flex", flexDirection: "column", gap: 10 }}>
          <CmpButton type="Primary" size="XL" icon="system_update" text="Записать" fullWidth onClick={onYes} />
          <CmpOutlinedButton text="Отмена" fullWidth onClick={onNo} />
        </div>
        <div style={{ display: "flex", alignItems: "center", gap: 10, ...T("paragraph3"), color: "var(--on-surface-variant)" }}>
          <Wave n={5} h={16} c="var(--warning-default)" />Скажите «Да» или «Отмена» — слушаю 10 с
        </div>
      </div>
    </Panel>
  );
}
function FuncList({ cols = 1, compact, title = "ЧТО Я УМЕЮ", hint = true }) {
  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 10 }}>
      {title && <span style={{ ...MONO(), color: "var(--on-surface-variant)" }}>{title}</span>}
      <CmpCard border style={{ padding: 4 }}>
        <div style={{ display: "grid", gridTemplateColumns: `repeat(${cols}, minmax(0,1fr))`, columnGap: 8 }}>
          {FUNCS.map((f, i) => (
            <CmpListItem key={f.k} icon={f.icon} title={f.label} subtitle={hint && !compact ? `«${f.say}»` : undefined}
              trailing={<span style={{ ...MONO(), color: "var(--on-surface-variant)" }}>{String(i + 1).padStart(2, "0")}</span>} onClick={() => {}} />
          ))}
        </div>
      </CmpCard>
    </div>
  );
}
function FallbackHead() {
  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 14 }}>
      <Heard text={Q.fallback} />
      <CmpText variant="paragraph1" style={{ color: "var(--on-surface-variant)" }}>Не нашёл такой команды. Возможно, вы имели в виду:</CmpText>
      <Panel pad={4} tone="var(--primary)">
        {[["thermostat", "Автозапуск по температуре", "Автозапуск › Условия запуска"], ["schedule", "Расписание прогрева", "Автозапуск › Расписание"]].map(([i, t, p]) => (
          <CmpListItem key={t} icon={i} title={t} subtitle={p} trailing={<Ic i="chevron_right" />} onClick={() => {}} />
        ))}
      </Panel>
    </div>
  );
}
function ErrorHead({ st }) {
  const nomic = st === "nomic";
  return (
    <Panel tone="var(--error-default)" pad={8}>
      <CmpContentError tone={nomic ? "error" : "offline"} icon={nomic ? "mic_off" : "cloud_off"}
        title={nomic ? "Нет доступа к микрофону" : "Нет сети — голос недоступен"}
        text={nomic ? "Разрешите микрофон в настройках телефона. Пока можно ввести вопрос текстом или выбрать функцию." : "Распознавание речи работает через интернет. Функции ниже доступны без голоса."}
        action={<CmpOutlinedButton icon={nomic ? "settings" : "refresh"} text={nomic ? "Разрешить" : "Проверить снова"} />} />
    </Panel>
  );
}
function TextInput() {
  return <CmpTextField placeholder="Спросите текстом…" trailingIcon={<CmpIconButton icon="send" contentDescription="Отправить" />} />;
}

const EASE = "cubic-bezier(.2,0,0,1)";
// Отпечаток нажатия для авто-демо
const Tap = ({ on }) => on ? <span aria-hidden="true" style={{ position: "absolute", left: "50%", top: "50%", width: 72, height: 72, margin: "-36px 0 0 -36px", borderRadius: "50%", background: "color-mix(in srgb, var(--on-surface) 22%, transparent)", border: "2px solid var(--on-surface)", animation: "vaTap .6s ease-out both", pointerEvents: "none", zIndex: 10 }}></span> : null;
// Ядро с плавным масштабом между режимами
function ScaleCore({ size, st }) {
  const base = 280;
  return (
    <div style={{ width: size, height: size, flex: "0 0 auto", transition: `width .5s ${EASE}, height .5s ${EASE}` }}>
      <div style={{ width: base, height: base, transform: `scale(${size / base})`, transformOrigin: "0 0", transition: `transform .5s ${EASE}` }}><Core size={base} st={st} /></div>
    </div>
  );
}
function Field({ io }) {
  return (
    <CmpTextField value={io.typed} onChange={io.setTyped} placeholder="Спросите текстом…" singleLine rootStyle={{ width: "100%" }}
      trailingIcon={<span style={{ position: "relative", display: "flex" }}><CmpIconButton icon="send" contentDescription="Отправить" onClick={io.onSend} /><Tap on={io.tap === "send"} /></span>} />
  );
}
// Телефон, текстовый режим: крупное поле на 3+ строки (стили поля из CmpTextField) + ряд действий
function Composer({ io, st, onMic }) {
  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 10, width: "100%", padding: "4px 0" }}>
      <div style={{ display: "flex", minHeight: io.kbd ? 104 : 160, transition: `min-height .45s ${EASE}`, padding: "16px var(--space-20)", background: "var(--background-surface-ultra-highlight)", border: "var(--w-inputs-width) solid var(--border-focus)", boxShadow: "inset 0 0 0 1px var(--border-focus)", borderRadius: "var(--r-inputs-radius)", boxSizing: "border-box" }}>
        <textarea value={io.typed} onChange={(e) => io.setTyped(e.target.value)} placeholder="Спросите текстом…" rows={4} aria-label="Вопрос ассистенту"
          style={{ flex: 1, resize: "none", border: "none", outline: "none", background: "transparent", padding: 0, color: "var(--on-surface)", fontFamily: "var(--font-sans)", fontSize: "var(--t-headline2-size)", lineHeight: "var(--t-headline2-line)", fontWeight: 500 }}></textarea>
      </div>
      <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
        <div style={{ position: "relative", flex: "0 0 auto" }}><MicBtn st={st} size={56} onClick={onMic} /><Tap on={io.tap === "mic"} /></div>
        <div style={{ position: "relative", flex: 1 }}><CmpButton type="Primary" icon="send" text="Отправить" fullWidth onClick={io.onSend} /><Tap on={io.tap === "send"} /></div>
      </div>
    </div>
  );
}
// Плавное схлопывание по высоте
const Collapse = ({ open, children, delay }) => (
  <div style={{ display: "grid", gridTemplateRows: open ? "1fr" : "0fr", opacity: open ? 1 : 0, transition: `grid-template-rows .45s ${EASE}, opacity .25s ${open && delay ? ".15s" : "0s"}` }}>
    <div style={{ minHeight: 0, overflow: "clip", overflowClipMargin: 24 }}>{children}</div>
  </div>
);
// Системная клавиатура телефона (макет) — выезжает снизу в текстовом режиме
function SysKeyboard({ open }) {
  const key = (k, flex = 1, dark) => <span key={k + flex} style={{ flex, minWidth: 0, height: 46, borderRadius: 6, display: "grid", placeItems: "center", background: dark ? "var(--background-surface-highlight)" : "var(--background-surface-card)", color: "var(--on-surface)", fontFamily: "var(--font-sans)", fontSize: 19, fontWeight: 500, boxShadow: "0 1px 0 var(--border-light)" }}>{k}</span>;
  const rows = [[..."йцукенгшщзх"], [..."фывапролджэ"]];
  return (
    <Collapse open={open}>
      <div aria-hidden="true" style={{ display: "flex", flexDirection: "column", gap: 9, padding: "8px 4px 10px", background: "color-mix(in srgb, var(--on-surface) 9%, var(--background))", borderTop: "1px solid var(--border-highlight)" }}>
        <div style={{ display: "flex", gap: 6, padding: "0 4px 2px" }}>{["прошивка", "проверь", "где"].map((w, i) => <span key={w} style={{ flex: 1, textAlign: "center", ...T("paragraph2"), color: i === 0 ? "var(--on-surface)" : "var(--on-surface-variant)", borderLeft: i ? "1px solid var(--border-light)" : "none" }}>{w}</span>)}</div>
        {rows.map((r, i) => <div key={i} style={{ display: "flex", gap: 4 }}>{r.map((k) => key(k))}</div>)}
        <div style={{ display: "flex", gap: 4 }}>{key("⇧", 1.4, true)}{[..."ячсмитьбю"].map((k) => key(k))}{key("⌫", 1.4, true)}</div>
        <div style={{ display: "flex", gap: 4 }}>{key("?123", 1.6, true)}{key(",", 1, true)}{key("🌐", 1, true)}{key("Русский", 4.4)}{key(".", 1, true)}{key("↵", 1.6, true)}</div>
        <div style={{ display: "flex", justifyContent: "center", paddingTop: 4 }}><span style={{ width: 120, height: 4, borderRadius: 2, background: "var(--on-surface)", opacity: .5 }}></span></div>
      </div>
    </Collapse>
  );
}
// ── Кнопка микрофона ────────────────────────────────────────────────
function MicBtn({ st, size = 88, onClick }) {
  const c = TONE[st];
  const listening = st === "listen";
  const dis = st === "offline" || st === "nomic";
  return (
    <button className="va-b" aria-label={listening ? "Остановить запись" : "Говорить"} onClick={onClick} disabled={dis}
      style={{ position: "relative", width: size, height: size, borderRadius: "50%", border: `2px solid ${dis ? "var(--border-light)" : c}`, cursor: dis ? "default" : "pointer",
        background: listening ? c : dis ? "transparent" : `color-mix(in srgb, ${c} 14%, var(--background))`, color: listening ? "var(--on-primary)" : dis ? "var(--on-surface-variant)" : c,
        boxShadow: dis ? "none" : `0 0 ${listening ? 40 : 18}px color-mix(in srgb, ${c} ${listening ? 60 : 30}%, transparent)`, display: "grid", placeItems: "center", flex: "0 0 auto", transition: `width .45s ${EASE}, height .45s ${EASE}, background .2s, box-shadow .2s` }}>
      {listening && <span aria-hidden="true" data-va-anim style={{ position: "absolute", inset: -10, borderRadius: "50%", border: `2px solid ${c}`, opacity: .5, animation: "vaPulse 1s ease-in-out infinite" }}></span>}
      <Ic i={listening ? "stop" : dis ? "mic_off" : "mic"} s={size * .42} />
    </button>
  );
}
function Dock({ st, onMic, wide, io }) {
  const text = io.mode === "text";
  const tall = text && !wide;
  const hint = text ? "Микрофон — вернуться к голосу" : ({ listen: "Нажмите, когда закончите", think: "Секунду…", confirm: "Можно ответить голосом", offline: "Голос недоступен", nomic: "Голос недоступен" }[st] || "Нажмите и говорите");
  const side = (on) => ({ position: "relative", flex: "0 0 auto", width: on ? 56 : 0, opacity: on ? 1 : 0, overflow: "clip", overflowClipMargin: 20, display: "grid", placeItems: "center", transition: `width .45s ${EASE}, opacity .25s` });
  return (
    <div style={{ display: "flex", flexDirection: "column", alignItems: "stretch", padding: wide ? "16px 24px 24px" : "8px 16px 16px", width: "100%", boxSizing: "border-box" }}>
      {!wide && <Collapse open={tall} delay><Composer io={io} st={st} onMic={onMic} /></Collapse>}
      <Collapse open={!tall}>
      <div style={{ display: "flex", flexDirection: "column", alignItems: "center", gap: 10, paddingTop: 4 }}>
      <div style={{ display: "flex", alignItems: "center", justifyContent: "center", gap: text ? 8 : 28, width: "100%", transition: `gap .45s ${EASE}` }}>
        <div style={side(!text)}><CmpIconButton icon="keyboard" contentDescription="Ввести текстом" variant="Glass" onClick={io.onKbd} /><Tap on={io.tap === "kbd"} /></div>
        <div style={{ position: "relative", flexGrow: text ? 1 : 0, flexBasis: 0, minWidth: 0, maxWidth: text ? 1000 : 0, opacity: text ? 1 : 0, overflow: "clip", overflowClipMargin: 20, transition: `flex-grow .45s ${EASE}, max-width .45s ${EASE}, opacity .3s ${text ? ".15s" : "0s"}` }}><Field io={io} /></div>
        <div style={{ position: "relative", flex: "0 0 auto" }}><MicBtn st={st} size={text ? 56 : 88} onClick={onMic} /><Tap on={io.tap === "mic"} /></div>
        <div style={side(!text)}><CmpIconButton icon="apps" contentDescription="Все функции" variant="Glass" /></div>
      </div>
      <span key={hint} className="va-in" style={{ ...T("paragraph3"), color: "var(--on-surface-variant)" }}>{hint}</span>
      </div>
      </Collapse>
    </div>
  );
}

// ── Вариант A «Ядро» ────────────────────────────────────────────────
function CoreBody({ st, live, wide, raw = RAW.listen, io }) {
  const text = io.mode === "text";
  const big = st === "idle" || st === "listen" || st === "think";
  const coreSize = text ? (wide ? 160 : 0) : wide ? 280 : big ? 220 : 120;
  const heard = { listen: live || Q.listen, think: Q.listen, answer: io.sent, confirm: Q.confirm }[st];
  const head = (
    <div style={{ display: "flex", flexDirection: big || wide ? "column" : "row", alignItems: "center", gap: coreSize === 0 ? 0 : big || wide ? 20 : 16, paddingTop: coreSize === 0 ? 8 : big && !wide ? 24 : 4, transition: `gap .45s ${EASE}, padding .45s ${EASE}` }}>
      <ScaleCore size={coreSize} st={st} />
      <div style={{ display: "flex", flexDirection: "column", gap: 8, alignItems: big || wide ? "center" : "flex-start", textAlign: big || wide ? "center" : "left", minWidth: 0 }}>
        <StateTag st={st} center={big || wide} />
        {st === "idle" && <CmpText variant="title2" style={{ textWrap: "balance" }}>Что нужно сделать?</CmpText>}
        {st === "listen" && <Wave n={24} h={40} c={TONE.listen} />}
        {!big && !wide && <span style={{ ...T("paragraph3"), color: "var(--on-surface-variant)" }}>{DEV.car}</span>}
      </div>
    </div>
  );
  const body = (
    <>
      {st === "idle" && <>
        <CmpText variant="paragraph1" style={{ color: "var(--on-surface-variant)", textAlign: "center" }}>{text ? "Напишите вопрос или выберите функцию" : "Например: «какая прошивка стоит» или «где турботаймер»"}</CmpText>
        {wide ? null : <FuncList compact title="ИЛИ ВЫБЕРИТЕ" />}
      </>}
      {st === "listen" && <Transcript raw={live != null ? live : RAW.listen} live center={!wide} secs={live ? Math.max(1, Math.round(live.split(" ").length * .5)) : 6} />}
      {st === "think" && (text ? <><Heard text={io.sent} center={!wide} /><ThinkLog text /></> : <><Cleaned raw={raw} center={!wide} /><ThinkLog n={fillersIn(raw)} /></>)}
      {st === "answer" && <><Heard text={heard} /><AnswerCard wide={wide} /><Next /></>}
      {st === "confirm" && <><Heard text={heard} /><ConfirmCard /></>}
      {st === "fallback" && <><FallbackHead />{!wide && <FuncList title="ИЛИ ВЫБЕРИТЕ ФУНКЦИЮ" />}</>}
      {(st === "offline" || st === "nomic") && <><ErrorHead st={st} />{st === "nomic" && <TextInput />}{!wide && <FuncList compact title="ФУНКЦИИ" />}</>}
    </>
  );
  if (!wide) return <>{head}<div style={{ display: "flex", flexDirection: "column", gap: 20, padding: "8px 0 8px" }}>{body}</div></>;
  return { head, body };
}

// ── Вариант B «Визор» ───────────────────────────────────────────────
function VisorHud({ st }) {
  const cells = [["LINK", DEV.link], ["U, В", "12.6"], ["FW", DEV.fw], ["CAN", DEV.can]];
  return (
    <div style={{ display: "grid", gridTemplateColumns: "repeat(4, minmax(0,1fr))", gap: 1, background: "var(--border-highlight)", border: "1px solid var(--border-highlight)" }}>
      {cells.map(([k, v]) => (
        <div key={k} style={{ background: "var(--background)", padding: "8px 10px", display: "flex", flexDirection: "column", gap: 2 }}>
          <span style={{ ...MONO(), color: "var(--on-surface-variant)" }}>{k}</span>
          <span style={{ ...MONO("mono1"), color: st === "offline" && k === "LINK" ? "var(--error-default)" : "var(--on-surface)" }}>{v}</span>
        </div>
      ))}
    </div>
  );
}
function UserLine({ text, live }) {
  return (
    <div className="va-in" style={{ display: "flex", flexDirection: "column", alignItems: "flex-end", gap: 4 }}>
      <span style={{ ...MONO(), color: "var(--on-surface-variant)" }}>ВЫ · 14:32</span>
      <CmpText variant="headline1" style={{ textAlign: "right", maxWidth: "90%", textWrap: "pretty" }}>«{text}{live ? <Caret /> : "»"}</CmpText>
    </div>
  );
}
function VisorBody({ st, live, wide, raw = RAW.listen, io }) {
  const text = io.mode === "text";
  const heard = { listen: live || Q.listen, think: Q.listen, answer: io.sent, confirm: Q.confirm, fallback: Q.fallback }[st];
  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 20 }}>
      {st === "idle" && <>
        <div style={{ display: "flex", flexDirection: "column", gap: 8, padding: "12px 0" }}>
          <StateTag st={st} />
          <CmpText variant={text && !wide ? "title2" : "title1"} style={{ textWrap: "balance" }}>Блок {DEV.name} на связи. Что делаем?</CmpText>
          <CmpText variant="paragraph2" style={{ color: "var(--on-surface-variant)" }}>{text ? "Напишите вопрос или выберите функцию" : "Скажите своими словами или назовите номер функции"}</CmpText>
        </div>
        {!wide && <FuncList compact={text} />}
      </>}
      {heard && st !== "fallback" && st !== "listen" && st !== "think" && <UserLine text={heard} />}
      {st === "listen" && <Panel tone="var(--info-default)"><Transcript raw={live != null ? live : RAW.listen} live secs={live ? Math.max(1, Math.round(live.split(" ").length * .5)) : 6} /></Panel>}
      {st === "think" && (text ? <><UserLine text={io.sent} /><Panel><div style={{ display: "flex", flexDirection: "column", gap: 16 }}><StateTag st={st} /><ThinkLog text /></div></Panel></> : <Panel><div style={{ display: "flex", flexDirection: "column", gap: 16 }}><Cleaned raw={raw} /><StateTag st={st} /><ThinkLog n={fillersIn(raw)} /></div></Panel>)}
      {st === "answer" && <><AnswerCard wide={wide} /><Next /></>}
      {st === "confirm" && <ConfirmCard />}
      {st === "fallback" && <><UserLine text={heard} /><StateTag st={st} /><FallbackHeadB />{!wide && <FuncList title="ВСЕ ФУНКЦИИ" />}</>}
      {(st === "offline" || st === "nomic") && <><ErrorHead st={st} />{st === "nomic" && <TextInput />}{!wide && <FuncList compact title="ФУНКЦИИ" />}</>}
    </div>
  );
}
function FallbackHeadB() {
  return (
    <Panel pad={4}>
      <CmpText variant="paragraph2" color="var(--on-surface-variant)" style={{ padding: "12px 16px 4px" }}>Похоже на настройку автозапуска:</CmpText>
      {[["thermostat", "Автозапуск по температуре"], ["schedule", "Расписание прогрева"]].map(([i, t]) => (
        <CmpListItem key={t} icon={i} title={t} trailing={<Ic i="chevron_right" />} onClick={() => {}} />
      ))}
    </Panel>
  );
}
// Голосовая полоса визора: вся ширина — зона нажатия
function VoiceBar({ st, onMic, wide, io }) {
  const text = io.mode === "text";
  const c = TONE[st];
  const dis = st === "offline" || st === "nomic";
  const on = st === "listen" || st === "answer";
  const label = { idle: "НАЖМИТЕ И ГОВОРИТЕ", listen: "СЛУШАЮ · НАЖМИТЕ, ЧТОБЫ ЗАКОНЧИТЬ", think: "РАСПОЗНАЮ…", answer: "ОЗВУЧИВАЮ · НАЖМИТЕ, ЧТОБЫ ПЕРЕБИТЬ", confirm: "СКАЖИТЕ «ДА» ИЛИ «ОТМЕНА»", fallback: "СПРОСИТЕ ИНАЧЕ", offline: "ГОЛОС НЕДОСТУПЕН", nomic: "ГОЛОС НЕДОСТУПЕН" }[st];
  const tr = `.45s ${EASE}`;
  const tall = text && !wide;
  return (
    <div style={{ padding: wide ? "12px 24px 24px" : "8px 12px 16px" }}>
    {!wide && <Collapse open={tall} delay><Composer io={io} st={st} onMic={onMic} /></Collapse>}
    <Collapse open={!tall}>
    <div style={{ display: "flex", alignItems: "center", gap: 8, minHeight: 96, padding: 4 }}>
      <div style={{ position: "relative", flexGrow: text ? 1 : 0, flexBasis: 0, minWidth: 0, maxWidth: text ? 2000 : 0, opacity: text ? 1 : 0, overflow: "clip", overflowClipMargin: 20, transition: `flex-grow ${tr}, max-width ${tr}, opacity .3s ${text ? ".15s" : "0s"}` }}><Field io={io} /></div>
      <button className="va-b" onClick={onMic} disabled={dis} aria-label="Говорить"
        style={{ position: "relative", flexGrow: text ? 0 : 1, flexShrink: 0, flexBasis: text ? 64 : 0, height: text ? 64 : 96, display: "flex", alignItems: "center", justifyContent: text ? "center" : "flex-start", gap: text ? 0 : 14, padding: text ? 0 : "0 20px", cursor: dis ? "default" : "pointer",
          background: st === "listen" ? `color-mix(in srgb, ${c} 18%, var(--background))` : "color-mix(in srgb, var(--background-surface-card) 80%, transparent)",
          border: `1.5px solid ${dis ? "var(--border-light)" : c}`, borderRadius: text ? 32 : 4, color: dis ? "var(--on-surface-variant)" : c, boxShadow: dis ? "none" : `0 0 24px color-mix(in srgb, ${c} 25%, transparent)`,
          transition: `flex-grow ${tr}, flex-basis ${tr}, height ${tr}, border-radius ${tr}, padding ${tr}, gap ${tr}` }}>
        <span aria-hidden="true" style={{ position: "absolute", inset: 0, opacity: text ? 0 : 1, transition: "opacity .25s" }}><Brackets c={dis ? "var(--border-light)" : c} l={12} w={3} inset={-4} /></span>
        <span style={{ width: 56, height: 56, borderRadius: "50%", display: "grid", placeItems: "center", background: dis ? "transparent" : c, color: dis ? "inherit" : "var(--on-primary)", flex: "0 0 auto" }}>
          <Ic i={dis ? "mic_off" : st === "listen" ? "stop" : "mic"} s={30} />
        </span>
        <span style={{ flex: text ? "0 1 0" : "1 1 0", minWidth: 0, maxWidth: text ? 0 : 2000, opacity: text ? 0 : 1, overflow: "hidden", display: "flex", flexDirection: "column", gap: 6, alignItems: "stretch", transition: `opacity .2s, max-width ${tr}` }}>
          <Wave n={wide ? 48 : 22} h={28} c={c} on={on} w="100%" />
          <span style={{ ...MONO(), textAlign: "left", whiteSpace: "nowrap", overflow: "hidden", textOverflow: "ellipsis" }}>{label}</span>
        </span>
        <Tap on={io.tap === "mic"} />
      </button>
      <div style={{ position: "relative", flex: "0 0 auto", width: text ? 0 : 56, opacity: text ? 0 : 1, overflow: "clip", overflowClipMargin: 20, display: "grid", placeItems: "center", transition: `width ${tr}, opacity .25s` }}>
        <CmpIconButton icon="keyboard" contentDescription="Ввести текстом" variant="Glass" onClick={io.onKbd} /><Tap on={io.tap === "kbd"} />
      </div>
    </div>
    </Collapse>
    </div>
  );
}

// ── Окно ────────────────────────────────────────────────────────────
const WIN = { phone: [412, 915], tabletP: [800, 1280], tabletL: [1280, 800], desktop: [1280, 800] };

function useLive(enabled, init, auto, initMode = "voice") {
  const [st, setSt] = useState(init);
  const [txt, setTxt] = useState("");
  const [q, setQ] = useState(RAW.listen);
  const [n, setN] = useState(0);
  const [mode, setMode] = useState(initMode);
  const [typed, setTyped] = useState("");
  const [sent, setSent] = useState(Q.answer);
  const [tap, setTap] = useState(null);
  const timers = useRef([]);
  const clear = () => { timers.current.forEach(clearTimeout); timers.current = []; };
  const at = (ms, fn) => timers.current.push(setTimeout(fn, ms));
  const press = (k, t) => { at(t, () => setTap(k)); at(t + 600, () => setTap(null)); };
  const listen = (seq, base = 0) => {
    const raw = RAW[seq], w = raw.split(" ");
    at(base, () => { setMode("voice"); setQ(raw); setTxt(""); setSt("listen"); });
    w.forEach((_, i) => at(base + 600 + i * 260, () => setTxt(w.slice(0, i + 1).join(" "))));
    const end = base + 600 + w.length * 260 + 500;
    at(end, () => setSt("think"));
    at(end + 1600, () => setSt(seq));
    return end + 1600;
  };
  const send = (t, base = 0) => {
    at(base, () => { setSent(t || Q.answer); setTyped(""); setSt("think"); });
    at(base + 1500, () => setSt("answer"));
    return base + 1500;
  };
  const loop = () => {
    clear(); setSt("idle"); setMode("voice"); setTyped("");
    press("kbd", 1400); at(1500, () => setMode("text"));
    const s = Q.answer;
    [...s].forEach((_, i) => at(2400 + i * 55, () => setTyped(s.slice(0, i + 1))));
    const tSend = 2400 + s.length * 55 + 500;
    press("send", tSend);
    const tAns = send(s, tSend + 250);
    const tMic = tAns + 3200;
    press("mic", tMic);
    const tEnd = listen("confirm", tMic + 250);
    at(tEnd + 3500, loop);
  };
  useEffect(() => { if (auto) loop(); return clear; }, []);
  const run = () => {
    if (!enabled) return;
    if (st === "listen" || st === "think") { clear(); setSt("idle"); return; }
    clear(); setN(n + 1);
    listen(["answer", "confirm", "fallback"][n % 3]);
  };
  const toText = () => { if (!enabled) return; clear(); setMode("text"); setSt("idle"); };
  const submit = () => { if (!enabled) return; clear(); send(typed.trim()); };
  return { st, txt, q, mode, typed, setTyped, sent, tap, run, toText, submit, reset: () => { clear(); setSt("idle"); setMode("voice"); } };
}

function VoiceFrame({ variant = "a", state = "idle", win = "phone", dark = false, live = false, autoplay = false, mode = "voice", typed = "" }) {
  const [W, H] = WIN[win] || WIN.phone;
  const L = useLive(live, state, autoplay, mode || "voice");
  const drive = live || autoplay;
  const st = drive ? L.st : state;
  const txt = drive && st === "listen" ? L.txt : null;
  const raw = drive ? L.q : RAW.listen;
  const io = { mode: drive ? L.mode : (mode || "voice"), typed: drive ? L.typed : (typed || ""), setTyped: live ? L.setTyped : () => {}, sent: drive ? L.sent : Q.answer, tap: L.tap, onKbd: live ? L.toText : undefined, onSend: live ? L.submit : undefined };
  const wide = win !== "phone";
  io.kbd = !wide && io.mode === "text";
  const split = win === "tabletL" || win === "desktop";
  const onMic = live ? L.run : undefined;
  const onBack = live ? L.reset : undefined;
  let inner;
  if (variant === "a") {
    if (!wide) inner = <>
      <Telemetry st={st} onBack={onBack} />
      <div style={{ flex: 1, overflow: "auto", padding: "0 20px", display: "flex", flexDirection: "column", scrollbarWidth: "none" }}><CoreBody st={st} live={txt} raw={raw} io={io} /></div>
      <Dock st={st} onMic={onMic} io={io} />
      <SysKeyboard open={io.kbd} />
    </>;
    else {
      const { head, body } = CoreBody({ st, live: txt, wide: true, raw, io });
      inner = <>
        <Telemetry st={st} wide onBack={onBack} />
        {split ? (
          <div style={{ flex: 1, minHeight: 0, display: "grid", gridTemplateColumns: "minmax(0,1fr) minmax(0,1fr)", gap: 32, padding: "0 32px" }}>
            <div style={{ display: "flex", flexDirection: "column", justifyContent: "center", alignItems: "center", gap: 24, borderRight: "1px solid var(--border-highlight)", paddingRight: 32 }}>
              {head}<Dock st={st} onMic={onMic} wide io={io} />
            </div>
            <div style={{ overflow: "auto", display: "flex", flexDirection: "column", gap: 20, padding: "8px 0 32px", scrollbarWidth: "none" }}>
              {st === "idle" || st === "fallback" || st === "offline" || st === "nomic" ? <>{st !== "idle" && body}<FuncList cols={st === "idle" ? 2 : 1} title={st === "idle" ? "ЧТО Я УМЕЮ" : "ИЛИ ВЫБЕРИТЕ ФУНКЦИЮ"} compact={st !== "idle"} /></> : body}
            </div>
          </div>
        ) : (
          <>
            <div style={{ flex: 1, overflow: "auto", padding: "0 64px", display: "flex", flexDirection: "column", gap: 24, alignItems: "center", scrollbarWidth: "none" }}>
              <div style={{ paddingTop: 24 }}>{head}</div>
              <div style={{ width: "100%", maxWidth: 640, display: "flex", flexDirection: "column", gap: 20 }}>
                {body}{(st === "idle" || st === "fallback" || st === "offline" || st === "nomic") && <FuncList cols={2} title={st === "idle" ? "ИЛИ ВЫБЕРИТЕ" : "ВСЕ ФУНКЦИИ"} />}
              </div>
            </div>
            <Dock st={st} onMic={onMic} wide io={io} />
          </>
        )}
      </>;
    }
  } else {
    const main = <div style={{ display: "flex", flexDirection: "column", gap: 16 }}><Collapse open={!(io.mode === "text" && !wide)}><VisorHud st={st} /></Collapse><VisorBody st={st} live={txt} wide={split} raw={raw} io={io} /></div>;
    inner = <>
      <Telemetry st={st} wide={wide} onBack={onBack} />
      {split ? (
        <div style={{ flex: 1, minHeight: 0, display: "grid", gridTemplateColumns: "minmax(0,1.3fr) minmax(0,1fr)", gap: 24, padding: "0 24px" }}>
          <div style={{ overflow: "auto", paddingBottom: 16, scrollbarWidth: "none" }}>{main}</div>
          <div style={{ position: "relative", overflow: "auto", padding: 20, border: "1px solid var(--border-highlight)", marginBottom: 8, scrollbarWidth: "none" }}>
            <Brackets c="var(--primary)" inset={-1} /><FuncList title={st === "fallback" ? "ВСЕ ФУНКЦИИ" : "ЧТО Я УМЕЮ · СКАЖИТЕ НОМЕР"} />
          </div>
        </div>
      ) : (
        <div style={{ flex: 1, overflow: "auto", padding: wide ? "0 48px" : "0 16px", scrollbarWidth: "none" }}>
          <div style={{ maxWidth: 680, margin: "0 auto", display: "flex", flexDirection: "column", gap: 16 }}>{main}{wide && (st === "idle" || st === "fallback") && <FuncList cols={2} title="ВСЕ ФУНКЦИИ" hint={false} />}</div>
        </div>
      )}
      <VoiceBar st={st} onMic={onMic} wide={wide} io={io} />
      {!wide && <SysKeyboard open={io.kbd} />}
    </>;
  }
  const screen = <div data-theme={dark ? "dark" : undefined} style={{ width: W, height: H, flex: "0 0 auto" }}><Scene tone={TONE[st]}>{inner}</Scene></div>;
  if (win === "desktop") return (
    <div style={{ borderRadius: 10, overflow: "hidden", border: "1px solid rgba(0,0,0,.3)", boxShadow: "0 20px 50px rgba(0,0,0,.25)", width: W }}>
      <div style={{ height: 36, background: dark ? "#1b2232" : "#dcdfe4", display: "flex", alignItems: "center", gap: 8, padding: "0 14px" }}>
        {["#ff5f57", "#febc2e", "#28c840"].map((c) => <span key={c} style={{ width: 12, height: 12, borderRadius: "50%", background: c }}></span>)}
        <span style={{ flex: 1, textAlign: "center", fontFamily: "var(--font-sans)", ...T("additional0"), color: dark ? "#c9d1e0" : "#444" }}>Pandora Spec</span>
      </div>
      {screen}
    </div>
  );
  return <div style={{ border: `12px solid ${dark ? "#05080f" : "#1a1d22"}`, borderRadius: win === "phone" ? 44 : 32, overflow: "hidden", boxShadow: "0 20px 50px rgba(0,0,0,.25)", width: W, flex: "0 0 auto" }}>{screen}</div>;
}

Object.assign(window, { VoiceFrame });
