// «Устройства системы»: версия ПО всех приживлённых устройств (бриф design/briefs/tag-firmware-version.md).
// Экран повторяет утверждённый peripheral-devices (строка A, сводка, шит «Подробнее»). Новое: тап по строке — запрос
// «информация об устройстве по адресу» (0x07), шит открывается только после ответа; в шите — компактный блок «Версия ПО»
// со сравнением с сервером (каталог — по модели из ответа) и сетка полей ответа по типу; «Обновить» — 0x1A → поиск
// устройств. SdProtoDemo — прототип (query: state, sheet, window, theme, font, bare), SdStatesDemo — холст состояний.

const SD_DS = window.PandoraSpecDesignSystem_b8d6e1 || {};
const SdButton = SD_DS.CmpButton;
const SdIcon = SD_DS.CmpIcon;
const SdSpinner = SD_DS.CmpCircularProgressIndicator;
const SdSnackbar = SD_DS.CmpSnackbar;

const SD_WINDOWS = {
  compact: { w: 412, h: 915, label: "Телефон 412×915" },
  landscape: { w: 915, h: 412, label: "Ландшафт 915×412" },
  medium: { w: 800, h: 1280, label: "Планшет 800×1280" },
  expanded: { w: 1280, h: 800, label: "Desktop 1280×800" },
};
const SD_WIDE_FROM = 760;
const SD_STATES = {
  "info-loading": "Запрос у блока",
  "info-failed": "Блок не ответил",
  normal: "Актуальная",
  "update-available": "Есть новее",
  checking: "Проверка",
  "check-failed": "Сервер недоступен",
  "offline-tag": "Метка без связи",
  "unknown-version": "Версия неизвестна",
  updating: "Обновить → диалог",
  entering: "Перевод в режим прошивки",
  closing: "Успех → закрываем сессию",
  "boot-failed": "Не перешла в режим",
  search: "Итог: поиск устройств",
};
// Шаги «Обновить» после подтверждения — существующие FirmwareStep.Waiting / Closing / Failed.
const SD_BOOT = { entering: "waiting", closing: "closing", "boot-failed": "failed" };
const SD_SHEETS = { none: "Список", tag: "Метка", fob: "Брелок", relay: "Реле", siren: "Сирена", pir: "PIR", door: "Датчик двери" };
const SD_SHEET_KEY = { tag: "t1", fob: "f1", relay: "r1", siren: "s1", pir: "p1", door: "d1" };
const SD_ICONS = { tag: "token", fob: "keychain_watch", relay: "relay", siren: "rhm_siren", pir: "pir_sensor", door: "dms" };
const SD_LARGE = { "--t-paragraph1-size": "28px", "--t-paragraph1-line": "36px", "--t-paragraph2-size": "24px", "--t-paragraph2-line": "31px", "--t-paragraph3-size": "21px", "--t-paragraph3-line": "27px", "--t-mono0-size": "36px", "--t-mono0-line": "40px", "--t-mono2-size": "21px", "--t-mono2-line": "27px", "--t-headline1-size": "36px", "--t-headline1-line": "40px", "--t-headline2-size": "28px", "--t-headline2-line": "32px", "--t-headline3-size": "24px", "--t-headline3-line": "28px", "--t-additional0-size": "21px", "--t-additional0-line": "25px", "--t-additional1-size": "18px", "--t-additional1-line": "22px" };

const sdQ = (k) => new URLSearchParams(location.search).get(k);
const sdT = (name) => ({ fontFamily: name.startsWith("mono") ? "var(--font-mono)" : "var(--font-sans)", fontSize: `var(--t-${name}-size)`, lineHeight: `var(--t-${name}-line)`, fontWeight: /^paragraph|^mono[12]/.test(name) ? 500 : 700 });
const INK = "var(--foreground-on-dark-primary-default)";
const INK2 = "var(--foreground-on-dark-secondary-default)";

// Данные по состоянию. Из ответа 0x87 «информация по адресу»: model, serial, installed (версия ПО; null — нули/пусто в
// ответе) и хвост по типу (напряжение, температура…); живые сигнал и батарея — из опроса 0x08. latest — каталог
// сервера по модели из ответа. Модели и серийные номера — примеры.
// MAC переносится только по двоеточиям.
const sdMac = (addr) => addr.split(":").flatMap((part, i) => (i ? [":", <wbr key={i} />, part] : [part]));

function sdData(state) {
  const latest = { tag: "2.20", fob: "1.08", relay: "2.05", siren: "1.15", pir: "1.30", door: "3.02" };
  const check = state === "checking" ? "loading" : state === "check-failed" ? "error" : "done";
  const dev = (key, kind, type, num, addr, model, serial, installed, extra = {}) => ({ key, kind, type, name: `${type} ${num}`, num, addr, link: "near", dbm: 52, model, serial, installed, extras: [], ...extra });
  const t1 = dev("t1", "tag", "Метка", 1, "F6:18:83:13:12:5D", "BT-760", "2207150042", "2.14", { v: "2,90", pct: 87 });
  const t2 = dev("t2", "tag", "Метка", 2, "C9:B5:B9:4C:13:6E", "BT-760", "2207150317", "2.20", { dbm: 49, v: "3,02", pct: 95 });
  const f1 = dev("f1", "fob", "Брелок", 1, "E1:94:28:CD:0C:15", "D-030", "2104020871", "1.06", { dbm: 61 });
  const r1 = dev("r1", "relay", "Радиореле", 1, "D4:0E:6A:71:B2:08", "BTR-101", "2301110254", "2.05", { link: "online", dbm: 58, extras: [["Напряжение", "12,4 В"], ["Состояние", "Не заблокировано"]] });
  const s1 = dev("s1", "siren", "Сирена RHM", 1, "CB:31:F0:9A:4E:77", "RHM-03BT", "2208300119", "1.12", { link: "online", dbm: 64, extras: [["Температура", "24 °C"]] });
  const p1 = dev("p1", "pir", "PIR-датчик", 1, "EE:7A:21:C3:90:5B", "PIR-100", "2302170066", "1.30", { link: "online", dbm: 55, extras: [["Напряжение", "3,01 В"], ["Температура", "21 °C"], ["Адрес датчика", "2"]] });
  const d1 = dev("d1", "door", "Датчик двери", 1, "F0:A3:C2:18:5D:9E", "DMS-100BT", "2210050731", "3.01", { link: "online", dbm: 57, extras: [["Напряжение", "3,05 В"], ["Температура", "19 °C"]] });
  const all = [t1, t2, f1, r1, s1, p1, d1];
  if (state === "normal") all.forEach((x) => { x.installed = latest[x.kind]; });
  // Без связи блок отвечает на 0x07 нулями и статусом «не на связи»: модель, серийный и версия — «нет данных».
  if (state === "offline-tag") Object.assign(t1, { link: "offline", dbm: null, v: null, model: null, serial: null, installed: null });
  if (state === "unknown-version") all.forEach((x) => { x.installed = null; });
  const groups = [["Метки", [t1, t2]], ["Брелоки", [f1]], ["Реле", [r1]], ["RHM / сирены", [s1]], ["PIR-датчики", [p1]], ["Датчики двери", [d1]]];
  return { check, latest, all, groups };
}
const sdNewer = (a, b) => { const p = (s) => s.split(".").map(Number); const [x, y] = [p(a), p(b)]; for (let i = 0; i < Math.max(x.length, y.length); i++) { if ((x[i] || 0) !== (y[i] || 0)) return (x[i] || 0) > (y[i] || 0); } return false; };
// Итог сравнения для устройства: update | actual | unknown | loading | error.
function sdFw(d, data) {
  if (d.link === "offline") return "offline";
  if (data.check === "loading") return "loading";
  if (data.check === "error") return "error";
  const latest = data.latest[d.kind];
  if (!d.installed) return "unknown";
  return sdNewer(latest, d.installed) ? "update" : "actual";
}

const SD_SVG = {};
function sdSvg(src) { if (!SD_SVG[src]) SD_SVG[src] = fetch(src).then((r) => (r.ok ? r.text() : "")).catch(() => ""); return SD_SVG[src]; }
function SdDevIcon({ kind, off, size = 56 }) {
  const src = `../peripheral-devices/icons/${SD_ICONS[kind] || "token"}.svg`;
  const [svg, setSvg] = React.useState("");
  React.useEffect(() => { let on = true; sdSvg(src).then((t) => on && setSvg(t)); return () => { on = false; }; }, [src]);
  const ic = Math.round(size * 0.78);
  return (
    <span aria-hidden="true" style={{ position: "relative", width: size, height: size, flex: "none", borderRadius: "var(--r-card-small-radius)", background: "var(--background-surface-highlight)", display: "grid", placeItems: "center" }}>
      <span className="sd-svg" style={{ width: ic, height: ic, color: off ? INK2 : "var(--success-default)" }} dangerouslySetInnerHTML={{ __html: svg }} />
      {off && <span style={{ position: "absolute", right: "calc(-1 * var(--space-4))", bottom: "calc(-1 * var(--space-4))", width: "var(--icon-m)", height: "var(--icon-m)", borderRadius: "var(--r-round-radius)", background: "var(--error-default)", display: "grid", placeItems: "center" }}><SdIcon icon="link_off" size={16} color="var(--background-surface-card)" /></span>}
    </span>
  );
}

// Статус — CmpTag plain: без подложки и рамки, точка 8 в тоне статуса + Additional0 капсом чернилами, без боковых отступов.
function SdStatusTag({ off, link }) {
  return (
    <span style={{ ...sdT("additional0"), display: "inline-flex", alignItems: "center", gap: "var(--space-8)", color: INK, textTransform: "uppercase", whiteSpace: "nowrap", flex: "none" }}>
      <span aria-hidden="true" style={{ width: "var(--space-8)", height: "var(--space-8)", flex: "none", borderRadius: "var(--r-round-radius)", background: off ? "var(--error-default)" : "var(--success-default)" }} />
      {off ? "Нет связи" : link === "online" ? "На связи" : "В зоне"}
    </span>
  );
}

function SdSignal({ dbm, cls }) {
  const lv = dbm <= 60 ? 4 : dbm <= 75 ? 3 : 2;
  return (
    <span style={{ display: "inline-flex", alignItems: "center", gap: "var(--space-8)", whiteSpace: "nowrap" }}>
      <span aria-label={`Сигнал: ${lv === 4 ? "отличный" : "хороший"}`} style={{ display: "inline-flex", alignItems: "flex-end", gap: 2, height: 20 }}>
        {[1, 2, 3, 4].map((i) => <span key={i} style={{ width: 4, height: 5 + i * 4, borderRadius: "var(--r-checkbox-radius)", background: i <= lv ? INK : "var(--border-light)" }} />)}
      </span>
      <span style={{ ...sdT("headline3"), color: INK, fontVariantNumeric: "tabular-nums" }}>{"\u2212" + dbm + " dBm"}</span>
      {cls && <span style={{ ...sdT("paragraph2"), color: INK2 }}>{lv === 4 ? "Отличный" : "Хороший"}</span>}
    </span>
  );
}

function SdBattery({ v, pct, cls }) {
  return (
    <span style={{ display: "inline-flex", flexWrap: "wrap", alignItems: "center", columnGap: "var(--space-8)", whiteSpace: "nowrap" }}>
      <span aria-label="Заряд 4 из 4" style={{ display: "inline-flex", alignItems: "center" }}>
        <span style={{ width: 24, height: 14, boxSizing: "border-box", border: `2px solid ${INK}`, borderRadius: "var(--r-checkbox-radius)", padding: 2, display: "flex", gap: 1 }}>{[1, 2, 3].map((i) => <span key={i} style={{ flex: 1, background: INK }} />)}</span>
        <span style={{ width: 3, height: 6, background: INK }} />
      </span>
      <span style={{ ...sdT("headline3"), color: INK, fontVariantNumeric: "tabular-nums" }}>{v} В</span>
      {cls && <span style={{ ...sdT("paragraph2"), color: INK2 }}>{pct} %</span>}
    </span>
  );
}

// Строка — как в peripheral-devices: версии в строке нет (она приходит только по запросу по адресу при тапе).
// busy — идёт запрос «информация по адресу»: спиннер на месте статуса, повторный тап игнорируется.
function SdRow({ d, selected, busy, onClick }) {
  const off = d.link === "offline";
  return (
    <button type="button" className="sd-hit" onClick={busy ? undefined : onClick} aria-busy={busy || undefined} aria-label={`${d.name}, ${off ? "нет связи" : d.link === "online" ? "на связи" : "в зоне"}${busy ? ", запрашиваем данные у блока" : ""}`}
      style={{ display: "flex", gap: "var(--space-16)", padding: "var(--space-16)", minHeight: "var(--h-list-item)", boxSizing: "border-box", borderRadius: "var(--r-list-item-radius)", border: `1px solid ${selected ? "var(--border-focus)" : "var(--border-highlight)"}`, background: off ? "var(--error-highlight)" : selected ? "var(--background-surface-highlight)" : "var(--background-surface-card)", color: INK, textAlign: "left", width: "100%" }}>
      <SdDevIcon kind={d.kind} off={off} />
      <span style={{ flex: 1, minWidth: 0, display: "flex", flexDirection: "column", gap: "var(--space-8)" }}>
        <span style={{ display: "flex", alignItems: "flex-start", gap: "var(--space-8)" }}>
          <span style={{ flex: 1, minWidth: 0, display: "flex", flexDirection: "column", gap: "var(--space-4)" }}>
            <span style={sdT("headline2")}>{d.name}</span>
            <span style={{ ...sdT("mono2"), color: INK2, letterSpacing: ".02em" }}>{sdMac(d.addr)}</span>
          </span>
          {busy ? <span data-busy style={{ display: "inline-flex", alignItems: "center", gap: "var(--space-8)", minHeight: "var(--h-tag)", flex: "none" }}><SdSpinner size={20} strokeWidth={2.5} progress={null} color={INK2} /><span style={{ ...sdT("paragraph3"), color: INK2 }}>Запрос…</span></span> : <SdStatusTag off={off} link={d.link} />}
        </span>
        {!off && (
          <span style={{ display: "flex", flexWrap: "wrap", alignItems: "center", columnGap: "var(--space-16)", rowGap: "var(--space-8)" }}>
            {d.dbm != null && <SdSignal dbm={d.dbm} />}
            {d.v && <SdBattery v={d.v} />}
          </span>
        )}
      </span>
    </button>
  );
}

function SdGroupHead({ title, count }) {
  return (
    <div style={{ display: "flex", alignItems: "center", minHeight: "var(--touch-min)", padding: "var(--space-8) var(--space-8) 0" }}>
      <span style={{ ...sdT("additional0"), color: INK2, textTransform: "uppercase", flex: 1 }}>{title}</span>
      {count != null && <span style={{ ...sdT("additional0"), color: INK2 }}>{count}</span>}
    </div>
  );
}

function SdBlockHeader() {
  const cell = (label, value, sub) => (
    <div style={{ flex: 1, minWidth: 0, display: "flex", flexDirection: "column", gap: "var(--space-4)" }}>
      <span style={{ ...sdT("additional0"), color: INK2 }}>{label}</span>
      <span style={sdT("headline2")}>{value}</span>
      {sub && <span style={{ ...sdT("paragraph3"), color: INK2 }}>{sub}</span>}
    </div>
  );
  return (
    <div style={{ display: "flex", gap: "var(--space-16)", padding: "var(--space-16)", borderRadius: "var(--r-card-medium-radius)", background: "var(--background-surface-card)", border: "1px solid var(--border-highlight)" }}>
      {cell("Базовый блок", "DX4GA_V13", "Прошивка 3.82")}
      {cell("BLE-модуль", "Версия 4.48")}
    </div>
  );
}

function SdSummary({ attention, total, online }) {
  const bad = attention > 0;
  return (
    <div style={{ display: "flex", alignItems: "center", gap: "var(--space-12)", minHeight: "var(--h-list-item)", boxSizing: "border-box", padding: "var(--space-12) var(--space-16)", borderRadius: "var(--r-card-medium-radius)", background: bad ? "var(--error-highlight)" : "var(--background-surface-card)", border: "1px solid var(--border-highlight)" }}>
      <SdIcon icon={bad ? "warning" : "check_circle"} size={32} color={bad ? "var(--error-default)" : "var(--success-default)"} />
      <div style={{ flex: 1, minWidth: 0, display: "flex", flexDirection: "column", gap: "var(--space-4)" }}>
        <span style={sdT("headline2")}>{bad ? `Требуют внимания: ${attention}` : "Все устройства на связи"}</span>
        <span style={{ ...sdT("paragraph3"), color: INK2 }}>Устройств: {total} · на связи: {online}</span>
      </div>
      {bad && <span style={{ ...sdT("headline3"), color: INK, textTransform: "uppercase", display: "inline-flex", alignItems: "center", minHeight: "var(--touch-min)" }}>Показать<SdIcon icon="chevron_right" size={24} color="var(--error-default)" /></span>}
    </div>
  );
}

// Блок «Версия ПО» — первым в карточке шита: подпись, значение и статус сервера в одну строку (с переносом). Без связи —
// «Нет данных», сервер не спрашиваем (модели из ответа нет).
function SdVersionBlock({ d, data, onRetry }) {
  const fw = sdFw(d, data);
  const latest = data.latest[d.kind];
  const status = {
    update: { icon: "arrow_circle_up", tint: "var(--info-default)", text: `Доступно обновление: ${latest}`, ink: true },
    actual: { icon: "check_circle", tint: "var(--success-default)", text: "Актуальная" },
    unknown: { icon: "cloud_done", tint: INK2, text: `На сервере: ${latest}` },
    loading: { spin: true, text: "Поиск обновлений…" },
    error: { icon: "cloud_off", tint: INK2, text: "Нет связи с сервером", retry: true },
    offline: { icon: "link_off", tint: INK2, text: "Устройство не на связи" },
  }[fw];
  return (
    <div data-row="version" style={{ display: "flex", flexDirection: "column", gap: "var(--space-4)" }}>
      <span style={{ ...sdT("paragraph3"), color: INK2 }}>Версия ПО</span>
      <span style={{ display: "flex", flexWrap: "wrap", alignItems: "center", columnGap: "var(--space-16)", rowGap: "var(--space-4)", minHeight: status.retry ? "var(--touch-min)" : undefined }}>
        <span style={{ ...sdT(d.installed ? "headline1" : "headline2"), color: d.installed ? INK : INK2, fontVariantNumeric: "tabular-nums" }}>{d.installed || "Нет данных"}</span>
        <span role="status" aria-live="polite" style={{ display: "inline-flex", alignItems: "center", gap: "var(--space-8)", flex: "1 1 auto", minWidth: 0 }}>
          {status.spin ? <span style={{ width: 24, height: 24, display: "grid", placeItems: "center", flex: "none" }}><SdSpinner size={20} strokeWidth={2.5} progress={null} color={INK2} /></span> : <SdIcon icon={status.icon} size={24} color={status.tint} />}
          <span style={{ ...sdT("paragraph2"), color: status.ink ? INK : INK2, flex: 1, minWidth: 0 }}>{status.text}</span>
          {status.retry && <SdButton type="Secondary" size="S" text="Повторить" icon="refresh" onClick={onRetry} aria-label="Повторить проверку версии" />}
        </span>
      </span>
    </div>
  );
}

// Ячейка сетки «подпись над значением» — 2 колонки; длинные значения переносятся внутри своей ячейки.
function SdCell({ label, children, mono, wide }) {
  return (
    <div style={{ display: "flex", flexDirection: "column", gap: "var(--space-4)", minWidth: 0, gridColumn: wide ? "1 / -1" : undefined }}>
      <span style={{ ...sdT("paragraph3"), color: INK2 }}>{label}</span>
      <span style={{ ...sdT(mono ? "mono2" : "headline3"), color: INK, overflowWrap: "anywhere" }}>{children}</span>
    </div>
  );
}

// Поля ответа по типу: модель и серийный (нет данных — ячейки не рисуем), тип, номер, адрес, сигнал, затем хвост типа.
function SdFields({ d }) {
  const off = d.link === "offline";
  return (
    <div data-grid="fields" style={{ display: "grid", gridTemplateColumns: "repeat(2, minmax(0, 1fr))", columnGap: "var(--space-16)", rowGap: "var(--space-12)" }}>
      {d.model && <SdCell label="Модель">{d.model}</SdCell>}
      {d.serial && <SdCell label="Серийный №">{d.serial}</SdCell>}
      <SdCell label="Тип">{d.type}</SdCell>
      <SdCell label="Номер">{d.num}</SdCell>
      <SdCell label="Адрес" mono>{sdMac(d.addr)}</SdCell>
      {!off && d.dbm != null && <SdCell label="Сигнал"><SdSignal dbm={d.dbm} /></SdCell>}
      {!off && d.v && <SdCell label="Батарея"><SdBattery v={d.v} pct={d.pct} cls /></SdCell>}
      {!off && d.extras.map(([l, v]) => <SdCell key={l} label={l}>{v}</SdCell>)}
    </div>
  );
}

function SdDetails({ d, data, onRetry, onUpdate, sheet }) {
  const off = d.link === "offline";
  const fw = sdFw(d, data);
  const accent = !off && (fw === "update" || fw === "unknown");
  const blink = d.kind === "tag" || d.kind === "door";
  const hint = off ? "Недоступно: устройство не на связи." : `${blink ? "«Поморгать» — светодиод устройства моргнёт. " : ""}«Обновить» — устройство перейдёт в режим прошивки, сессия с блоком закроется.`;
  const head = (
    <div style={{ display: "flex", alignItems: "center", gap: "var(--space-16)" }}>
      <SdDevIcon kind={d.kind} off={off} size={56} />
      <div style={{ flex: 1, minWidth: 0, display: "flex", flexDirection: "column", gap: "var(--space-8)", alignItems: "flex-start" }}>
        <span style={sdT("headline1")}>{d.name}</span>
        <SdStatusTag off={off} link={d.link} />
      </div>
    </div>
  );
  const live = !off && (
    <span style={{ display: "flex", alignItems: "center", gap: "var(--space-8)" }}>
      <span style={{ width: 8, height: 8, flex: "none", borderRadius: "var(--r-round-radius)", background: "var(--success-default)" }} />
      <span style={{ ...sdT("additional0"), color: INK2 }}>Обновляется каждые несколько секунд</span>
    </span>
  );
  const fields = (
    <div style={{ display: "flex", flexDirection: "column", gap: "var(--space-12)" }}>
      {off && (
        <div style={{ display: "flex", gap: "var(--space-12)", padding: "var(--space-12) var(--space-16)", borderRadius: "var(--r-card-small-radius)", background: "var(--error-highlight)", border: "1px solid var(--border-highlight)" }}>
          <SdIcon icon="link_off" size={24} color="var(--error-default)" />
          <span style={{ ...sdT("paragraph2"), color: INK }}>Устройство приживлено, но не отвечает: блок не знает модель, серийный номер и версию. Проверьте питание и расстояние до блока.</span>
        </div>
      )}
      <div style={{ display: "flex", flexDirection: "column", gap: "var(--space-12)", padding: "var(--space-12) var(--space-16)", borderRadius: "var(--r-card-small-radius)", background: "var(--background-surface-card)", border: "1px solid var(--border-highlight)" }}>
        <SdVersionBlock d={d} data={data} onRetry={onRetry} />
        <div style={{ height: 1, background: "var(--border-highlight)" }} />
        <SdFields d={d} />
      </div>
      {live}
    </div>
  );
  const actions = (
    <div style={{ display: "flex", flexDirection: "column", gap: "var(--space-8)" }}>
      <div style={{ display: "flex", flexWrap: "wrap", gap: "var(--space-8)" }}>
        {blink && <div style={{ flex: "1 1 160px" }}><SdButton type="Secondary" text="Поморгать" icon="flare" fullWidth disabled={off} /></div>}
        <div style={{ flex: "1 1 160px" }}><SdButton type={accent ? "Accent" : "Secondary"} text="Обновить" icon="system_update" fullWidth disabled={off} onClick={onUpdate} /></div>
      </div>
      <span style={{ ...sdT("paragraph3"), color: INK2 }}>{hint}</span>
    </div>
  );
  // В шите, как в коде (DetailsSheetBody): шапка и кнопки на месте, прокручиваются только поля.
  if (sheet) {
    return (
      <div style={{ flex: 1, minHeight: 0, display: "flex", flexDirection: "column", gap: "var(--space-16)" }}>
        {head}
        <div style={{ flex: "0 1 auto", minHeight: 0, overflowY: "auto" }}>{fields}</div>
        {actions}
      </div>
    );
  }
  return <div style={{ display: "flex", flexDirection: "column", gap: "var(--space-16)" }}>{head}{fields}{actions}</div>;
}

function SdConfirm({ d, data, onClose, onUpdate }) {
  const latest = data.latest[d.kind];
  return (
    <div style={{ position: "absolute", inset: 0, background: "var(--background-overlay)", display: "grid", placeItems: "center", padding: "var(--space-24)", zIndex: 5 }}>
      <div role="dialog" aria-modal="true" aria-label={`Обновить ${d.name}?`} style={{ width: "100%", maxWidth: 420, boxSizing: "border-box", padding: "var(--space-24)", borderRadius: "var(--r-dialog-radius)", background: "var(--surface-container-lowest)", border: "1px solid var(--border-highlight)", boxShadow: "var(--elevation-3)", display: "flex", flexDirection: "column", gap: "var(--space-16)" }}>
        <span style={sdT("headline1")}>Обновить {d.name}?</span>
        <div aria-label={`Сейчас ${d.installed || "неизвестно"}, будет ${latest}`} style={{ display: "flex", alignItems: "center", gap: "var(--space-16)", padding: "var(--space-16)", borderRadius: "var(--r-card-small-radius)", background: "var(--background-surface-highlight)" }}>
          <span style={{ display: "flex", flexDirection: "column", gap: "var(--space-4)" }}><span style={{ ...sdT("additional0"), color: INK2 }}>Сейчас</span><span style={{ ...sdT("mono0"), color: INK }}>{d.installed || "—"}</span></span>
          <SdIcon icon="arrow_forward" size={24} color={INK2} />
          <span style={{ display: "flex", flexDirection: "column", gap: "var(--space-4)" }}><span style={{ ...sdT("additional0"), color: INK2 }}>Будет</span><span style={{ ...sdT("mono0"), color: INK }}>{latest}</span></span>
        </div>
        <span style={{ ...sdT("paragraph2"), color: INK }}>Устройство перейдёт в режим прошивки. Сессия с блоком закроется — откроется поиск устройств, где нужно выбрать это устройство для прошивки.</span>
        <div style={{ display: "flex", justifyContent: "flex-end", gap: "var(--space-8)", flexWrap: "wrap" }}>
          <SdButton type="Tertiary" text="Отмена" onClick={onClose} />
          <SdButton type="Accent" text="Обновить" onClick={onUpdate} />
        </div>
      </div>
    </div>
  );
}

// Существующие шаги FirmwareStep после «Обновить» (тексты peripherals_firmware_*), без новых ключей.
function SdBootDialog({ step, d, onRetry, onClose }) {
  const failed = step === "failed";
  const title = failed ? "Не удалось перевести в режим прошивки" : step === "closing" ? "Закрываем сессию…" : "Переводим в режим прошивки…";
  const text = failed ? "Устройство не ответило. Поднесите его ближе к блоку и повторите." : step === "closing" ? "Устройство в режиме прошивки. Переходим к поиску устройств." : `${d.name}: ждём ответа устройства. Не отходите от машины.`;
  return (
    <div style={{ position: "absolute", inset: 0, background: "var(--background-overlay)", display: "grid", placeItems: "center", padding: "var(--space-24)", zIndex: 5 }}>
      <div role="dialog" aria-modal="true" aria-busy={!failed || undefined} aria-label={title} data-boot={step} style={{ width: "100%", maxWidth: 420, boxSizing: "border-box", padding: "var(--space-24)", borderRadius: "var(--r-dialog-radius)", background: "var(--surface-container-lowest)", border: "1px solid var(--border-highlight)", boxShadow: "var(--elevation-3)", display: "flex", flexDirection: "column", gap: "var(--space-16)" }}>
        <span style={{ display: "flex", alignItems: "center", gap: "var(--space-12)" }}>
          {failed ? <SdIcon icon="error" size={32} color="var(--error-default)" /> : step === "closing" ? <SdIcon icon="check_circle" size={32} color="var(--success-default)" /> : <SdSpinner size={32} strokeWidth={3} progress={null} color={INK} />}
          <span style={{ ...sdT("headline1"), flex: 1, minWidth: 0 }}>{title}</span>
        </span>
        <span role="status" aria-live="polite" style={{ ...sdT("paragraph2"), color: INK }}>{text}</span>
        {failed && (
          <div style={{ display: "flex", justifyContent: "flex-end", gap: "var(--space-8)", flexWrap: "wrap" }}>
            <SdButton type="Tertiary" text="Закрыть" onClick={onClose} />
            <SdButton type="Accent" text="Повторить" onClick={onRetry} />
          </div>
        )}
      </div>
    </div>
  );
}

// Итог успешного «Обновить»: все флоу работы с устройством закрыты, открыт поиск устройств (макет device-select).
function SdSearchFrame({ d }) {
  return (
    <div data-final="search" style={{ flex: 1, display: "flex", flexDirection: "column", alignItems: "center", justifyContent: "center", gap: "var(--space-16)", padding: "var(--space-24)", textAlign: "center" }}>
      <SdIcon icon="search" size={48} color={INK2} />
      <span style={sdT("headline1")}>Поиск устройств</span>
      <span style={{ ...sdT("paragraph2"), color: INK2, maxWidth: 420 }}>Сессия с блоком закрыта (блок сам рвёт соединение, когда {d.name.toLowerCase()} уходит в режим прошивки). Стек расширенного монтажа сброшен — открыт экран поиска, где монтажник выбирает устройство для прошивки.</span>
      <SdButton type="Secondary" text="Макет поиска устройств" icon="arrow_forward" onClick={() => window.psGo && window.psGo("device-select")} />
    </div>
  );
}

function SdTopBar({ wide }) {
  return (
    <header style={{ flex: "none", height: "var(--h-topbar)", display: "flex", alignItems: "center", gap: "var(--space-4)", padding: "0 var(--space-8)", borderBottom: "1px solid var(--border-highlight)" }}>
      <button type="button" className="sd-hit" aria-label="Назад" onClick={() => window.psGo && window.psGo("advanced-mount")} style={{ width: "var(--touch-min)", height: "var(--touch-min)", borderRadius: "var(--r-round-radius)", display: "grid", placeItems: "center", color: INK }}><SdIcon icon="arrow_back" size={24} /></button>
      <div style={{ flex: 1, minWidth: 0, display: "flex", flexDirection: "column" }}>
        <span style={{ ...sdT("headline2"), whiteSpace: "nowrap", overflow: "hidden", textOverflow: "ellipsis" }}>Устройства системы</span>
        <span style={{ ...sdT("paragraph3"), color: INK2 }}>DX4GA_V13 · Bluetooth</span>
      </div>
      {wide ? <SdButton type="Secondary" size="S" text="Приживление" icon="add_link" style={{ marginRight: "var(--space-8)" }} />
        : <button type="button" className="sd-hit" aria-label="Приживление устройств" style={{ width: "var(--touch-min)", height: "var(--touch-min)", borderRadius: "var(--r-round-radius)", display: "grid", placeItems: "center", color: INK }}><SdIcon icon="add_link" size={24} /></button>}
    </header>
  );
}

function SdScreen({ state = "update-available", sheet = "none", win = "compact", theme = "light", font = "normal", scale = 1, label }) {
  const W = SD_WINDOWS[win] || SD_WINDOWS.compact;
  const wide = W.w >= SD_WIDE_FROM;
  const initSel = () => (state === "info-loading" || state === "info-failed" ? null : SD_SHEET_KEY[sheet] ? SD_SHEET_KEY[sheet] : SD_BOOT[state] || state === "updating" ? "t1" : wide ? "t1" : null);
  const [data, setData] = React.useState(() => sdData(state));
  const [sel, setSel] = React.useState(initSel);
  // Запрос 0x07 по адресу: шит (панель) открывается только после ответа; loading — ключ строки, failed — снекбар.
  const [loading, setLoading] = React.useState(state === "info-loading" ? "t1" : null);
  const [failed, setFailed] = React.useState(state === "info-failed");
  const [confirm, setConfirm] = React.useState(state === "updating");
  const [boot, setBoot] = React.useState(SD_BOOT[state] || null);
  const [searched, setSearched] = React.useState(state === "search");
  React.useEffect(() => { setData(sdData(state)); setConfirm(state === "updating"); setBoot(SD_BOOT[state] || null); setSearched(state === "search"); setLoading(state === "info-loading" ? "t1" : null); setFailed(state === "info-failed"); }, [state]);
  React.useEffect(() => { setSel(initSel()); }, [sheet, wide, state]);
  const all = data.all;
  const d = all.find((x) => x.key === sel);
  const confirmDev = d || data.all[0];
  const offline = all.filter((x) => x.link === "offline").length;
  const retry = () => { setData({ ...data, check: "loading" }); setTimeout(() => setData((cur) => ({ ...cur, check: "done" })), 900); };
  const open = (key) => { if (loading) return; setFailed(false); setLoading(key); setTimeout(() => { setLoading(null); setSel(key); }, 900); };
  const update = () => { setConfirm(false); setBoot("waiting"); setTimeout(() => setBoot("closing"), 1200); setTimeout(() => { setBoot(null); setSel(null); setSearched(true); }, 2400); };
  const gutter = W.w >= 600 ? "var(--space-32)" : "var(--screen-padding-h)";
  const list = (
    <div style={{ display: "flex", flexDirection: "column", gap: "var(--space-12)", maxWidth: wide ? 640 : 720, margin: "0 auto", padding: `var(--space-16) ${gutter} var(--space-24)` }}>
      <SdBlockHeader />
      <SdSummary attention={offline} total={all.length} online={all.length - offline} />
      {data.groups.map(([title, items]) => (
        <React.Fragment key={title}>
          <SdGroupHead title={title} count={items.length} />
          {items.map((x) => <SdRow key={x.key} d={x} busy={loading === x.key} selected={wide && sel === x.key} onClick={() => open(x.key)} />)}
        </React.Fragment>
      ))}
    </div>
  );
  const panelWait = (
    <div role="status" aria-live="polite" style={{ display: "flex", alignItems: "center", gap: "var(--space-12)", minHeight: "var(--touch-min)" }}>
      <SdSpinner size={24} strokeWidth={2.5} progress={null} color={INK2} />
      <span style={{ ...sdT("paragraph2"), color: INK2 }}>Запрашиваем данные у блока…</span>
    </div>
  );
  const inner = (
    <div data-theme={theme} data-screen-label="Устройства системы" style={{ position: "relative", width: W.w, height: W.h, overflow: "hidden", display: "flex", flexDirection: "column", background: "var(--background-page-primary)", color: INK, fontFamily: "var(--font-sans)", ...(font === "large" ? SD_LARGE : null), ...(scale !== 1 ? { transform: `scale(${scale})`, transformOrigin: "top left" } : null) }}>
      {searched ? <SdSearchFrame d={confirmDev} /> : (
        <>
          <SdTopBar wide={wide} />
          <div style={{ flex: 1, minHeight: 0, display: "flex" }}>
            <div style={{ flex: 1, minWidth: 0, overflowY: "auto" }}>{list}</div>
            {wide && (
              <aside aria-label="Подробнее" style={{ width: W.w >= 1100 ? 460 : 380, flex: "none", overflowY: "auto", boxSizing: "border-box", padding: "var(--space-20) var(--space-24)", background: "var(--background-surface-card)", borderLeft: "1px solid var(--border-highlight)" }}>
                {loading ? panelWait : d ? <SdDetails d={d} data={data} onRetry={retry} onUpdate={() => setConfirm(true)} /> : <span style={{ ...sdT("paragraph2"), color: INK2 }}>Выберите устройство</span>}
              </aside>
            )}
          </div>
          {failed && (
            <div style={{ position: "absolute", left: "var(--space-16)", right: "var(--space-16)", bottom: "var(--space-24)", zIndex: 3, display: "flex", justifyContent: "center" }}>
              <SdSnackbar tone="error" message="Не удалось получить данные Метки 1 — блок не ответил" actionLabel="Повторить" onActionClick={() => open("t1")} style={{ width: "100%", maxWidth: 560 }} />
            </div>
          )}
          {!wide && d && (
            <div style={{ position: "absolute", inset: 0, background: "var(--background-overlay)", display: "flex", flexDirection: "column", justifyContent: "flex-end", zIndex: 4 }} onClick={(e) => e.target === e.currentTarget && setSel(null)}>
              <div role="dialog" aria-label="Подробнее" style={{ maxHeight: "80%", display: "flex", flexDirection: "column", boxSizing: "border-box", padding: "var(--space-8) var(--space-16) var(--space-24) var(--screen-padding-h)", borderRadius: "var(--r-sheet-radius) var(--r-sheet-radius) 0 0", background: "var(--background-page-primary)", boxShadow: "var(--elevation-3)" }}>
                <div style={{ display: "grid", placeItems: "center", height: "var(--space-24)" }}><span style={{ width: 40, height: 4, borderRadius: "var(--r-round-radius)", background: "var(--border-light)" }} /></div>
                <div style={{ display: "flex", alignItems: "center" }}>
                  <span style={{ ...sdT("additional0"), color: INK2, textTransform: "uppercase", flex: 1 }}>Подробнее</span>
                  <button type="button" className="sd-hit" aria-label="Закрыть" onClick={() => setSel(null)} style={{ width: "var(--touch-min)", height: "var(--touch-min)", borderRadius: "var(--r-round-radius)", display: "grid", placeItems: "center", color: INK }}><SdIcon icon="close" size={24} /></button>
                </div>
                <SdDetails sheet d={d} data={data} onRetry={retry} onUpdate={() => setConfirm(true)} />
              </div>
            </div>
          )}
          {confirm && <SdConfirm d={confirmDev} data={data} onClose={() => setConfirm(false)} onUpdate={update} />}
          {boot && <SdBootDialog step={boot} d={confirmDev} onClose={() => setBoot(null)} onRetry={update} />}
        </>
      )}
    </div>
  );
  if (scale === 1) return inner;
  return <div aria-label={label} style={{ width: Math.round(W.w * scale), height: Math.round(W.h * scale), overflow: "hidden", borderRadius: "var(--r-card-medium-radius)", border: "1px solid var(--border-highlight)", flex: "none" }}>{inner}</div>;
}

const SD_CSS = `.sd-svg svg{width:100%;height:100%;display:block}
.sd-svg svg [stroke]{vector-effect:non-scaling-stroke;stroke-width:2px}
.sd-hit{cursor:pointer;font:inherit;border:0;background:transparent;padding:0}
.sd-hit:focus-visible{outline:var(--w-focus-width) solid var(--border-focus);outline-offset:calc(-1 * var(--w-focus-width))}
@keyframes sdAppear{from{opacity:0}to{opacity:1}}
@media (prefers-reduced-motion:reduce){[data-mark]{animation:none!important}}`;

function SdSeg({ title, items, value, onChange }) {
  return (
    <div style={{ display: "flex", flexWrap: "wrap", alignItems: "center", gap: "var(--space-4)", padding: "var(--space-4)", borderRadius: "var(--r-card-small-radius)", background: "var(--background-surface-card)", border: "1px solid var(--border-highlight)" }}>
      <span style={{ ...sdT("paragraph3"), padding: "0 var(--space-8)", color: INK2 }}>{title}</span>
      {Object.entries(items).map(([k, l]) => (
        <button key={k} type="button" className="sd-hit" aria-pressed={value === k} onClick={() => onChange(k)} style={{ ...sdT("paragraph3"), fontWeight: 700, minHeight: "var(--touch-min)", padding: "0 var(--space-12)", borderRadius: "var(--r-buttons-radius)", background: value === k ? "var(--background-surface-primary)" : "transparent", color: value === k ? "var(--foreground-on-light-primary-default)" : INK }}>{l}</button>
      ))}
    </div>
  );
}

function SdProtoDemo() {
  const [state, setState] = React.useState(sdQ("state") || sdQ("scenario") || "update-available");
  const [sheet, setSheet] = React.useState(sdQ("sheet") || "none");
  const [win, setWin] = React.useState(sdQ("window") || sdQ("win") || "compact");
  const [theme, setTheme] = React.useState(sdQ("theme") || "light");
  const [font, setFont] = React.useState(sdQ("font") || "normal");
  const bare = sdQ("bare") === "1" || sdQ("bare") === "true";
  return (
    <div data-theme={theme} style={{ minHeight: "100vh", boxSizing: "border-box", display: "flex", flexDirection: "column", alignItems: "center", gap: "var(--space-16)", padding: bare ? 0 : "var(--space-24) var(--space-16)", background: "var(--background-surface-medium-highlight)", fontFamily: "var(--font-sans)", color: INK }}>
      <style>{SD_CSS}</style>
      {!bare && (
        <div style={{ display: "flex", flexWrap: "wrap", gap: "var(--space-8)", justifyContent: "center", maxWidth: 1320 }}>
          <SdSeg title="Состояние" items={SD_STATES} value={state} onChange={setState} />
          <SdSeg title="Шит" items={SD_SHEETS} value={sheet} onChange={setSheet} />
          <SdSeg title="Окно" items={Object.fromEntries(Object.entries(SD_WINDOWS).map(([k, v]) => [k, v.label]))} value={win} onChange={setWin} />
          <SdSeg title="Тема" items={{ light: "Светлая", dark: "Тёмная" }} value={theme} onChange={setTheme} />
          <SdSeg title="Шрифт" items={{ normal: "Обычный", large: "150 %" }} value={font} onChange={setFont} />
          <a href="SystemDevicesStates.dc.html" style={{ ...sdT("paragraph2"), fontWeight: 700, alignSelf: "center", padding: "0 var(--space-8)", color: INK }}>Все состояния рядом →</a>
        </div>
      )}
      <div style={{ borderRadius: bare ? 0 : "var(--r-card-large-radius)", overflow: "hidden", border: bare ? "none" : "1px solid var(--border-highlight)" }}>
        <SdScreen key={[state, sheet, win, theme, font].join()} state={state} sheet={sheet} win={win} theme={theme} font={font} />
      </div>
    </div>
  );
}

const SD_CANVAS = [
  ["Тап по строке → запрос «информация по адресу» (шит ещё не открыт)", [["info-loading", "none", "Запрос у блока"], ["info-failed", "none", "Блок не ответил"], ["update-available", "none", "Список (без версии в строках)"]]],
  ["Шит «Подробнее» по типам — версия ПО и поля ответа 0x87", [["update-available", "tag", "Метка: есть новее"], ["update-available", "fob", "Брелок: есть новее"], ["update-available", "relay", "Радиореле: актуальная"], ["update-available", "siren", "Сирена RHM: температура"], ["update-available", "pir", "PIR-датчик"], ["update-available", "door", "Датчик двери"]]],
  ["Шит — статусы версии и сервера", [["normal", "tag", "Актуальная"], ["checking", "tag", "Поиск обновлений"], ["check-failed", "tag", "Сервер недоступен"], ["unknown-version", "tag", "Нет данных о версии"], ["offline-tag", "tag", "Метка без связи (нули в ответе)"]]],
  ["«Обновить» → режим прошивки → поиск", [["updating", "tag", "Подтверждение"], ["entering", "tag", "Переводим (0x1A)"], ["closing", "tag", "Успех → закрываем"], ["boot-failed", "tag", "Не перешла"], ["search", "none", "Поиск устройств"]]],
];

function SdStatesDemo() {
  const theme = sdQ("theme") || "light";
  return (
    <div data-theme={theme} style={{ minHeight: "100vh", boxSizing: "border-box", padding: "var(--space-24)", background: "var(--background-surface-medium-highlight)", color: INK, fontFamily: "var(--font-sans)", display: "flex", flexDirection: "column", gap: "var(--space-32)" }}>
      <style>{SD_CSS}</style>
      <div style={{ display: "flex", flexDirection: "column", gap: "var(--space-8)" }}>
        <span style={sdT("title2")}>Устройства системы — версия ПО приживлённых устройств</span>
        <span style={{ ...sdT("paragraph2"), color: INK2 }}>Compact 412×915 в масштабе 0,5; прототип — <a href="SystemDevices.dc.html" style={{ color: INK }}>SystemDevices.dc.html</a></span>
      </div>
      {SD_CANVAS.map(([title, cells]) => (
        <section key={title} style={{ display: "flex", flexDirection: "column", gap: "var(--space-16)" }}>
          <span style={sdT("headline1")}>{title}</span>
          <div style={{ display: "flex", flexWrap: "wrap", gap: "var(--space-24)" }}>
            {cells.map(([st, sh, cap]) => (
              <figure key={st + sh} style={{ margin: 0, display: "flex", flexDirection: "column", gap: "var(--space-8)" }}>
                <figcaption style={sdT("headline3")}>{cap} <span style={{ ...sdT("mono2"), color: INK2 }}>?state={st}{sh !== "none" ? `&sheet=${sh}` : ""}</span></figcaption>
                <SdScreen state={st} sheet={sh} theme={theme} scale={0.5} label={cap} />
              </figure>
            ))}
          </div>
        </section>
      ))}
    </div>
  );
}

Object.assign(window, { SdProtoDemo, SdStatesDemo, SdScreen });
