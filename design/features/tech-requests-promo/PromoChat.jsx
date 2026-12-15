// PromoChat — чат техподдержки для песочницы «Заявки на техпомощь»: плашка «вопрос по монтажу → заявка».
// Как сейчас (v=base) — SupportChatApp без изменений. Решение (v=A) рисует тот же ChatScreen; в кадре
// подменяются глобальные блоки SupportChatScreens.jsx (сам файл не меняется):
//   OfflineBanner — тонкая плашка под шапкой с «Скрыть» (ChatScreen ставит его под шапкой,
//   флаг offline здесь означает «плашка открыта», onRetry — «скрыть»);
//   Composer — исходный Composer, обёрнутый для слежения за фокусом поля (на телефоне плашка
//   уступает место клавиатуре).

const PC_DS = window.PandoraSpecDesignSystem_b8d6e1;
const PC_SCS = window.SupportChatScreens;
const PC_Ctx = React.createContext({});

const PC_TEXT = {
  strip: "Вопрос по монтажу? В заявке ответят точнее и быстрее — специалист перезвонит. В чате ответа можно ждать дольше.",
  action: "Оформить заявку",
};

const pcTicket = () => window.psTicket && window.psTicket("Чат техподдержки", "");

function PcStrip({ onClose }) {
  return (
    <div role="note" aria-label="Подсказка: заявка на техпомощь" style={{ flex: "0 0 auto", background: "var(--background-surface-card)", borderBottom: "1px solid var(--border-highlight)" }}>
      <div style={{ maxWidth: 840, margin: "0 auto", display: "flex", alignItems: "flex-start", gap: 12, padding: "10px 4px 4px 16px", boxSizing: "border-box" }}>
        <PC_DS.CmpIcon icon="phone_callback" size={22} color="var(--on-surface-variant)" style={{ marginTop: 2 }} />
        <div style={{ flex: 1, minWidth: 0, display: "flex", flexDirection: "column", gap: 2 }}>
          <PC_DS.CmpText variant="bodyMedium" color="var(--on-surface)" style={{ textWrap: "pretty" }}>{PC_TEXT.strip}</PC_DS.CmpText>
          <div style={{ display: "flex", marginLeft: -12 }}>
            <PC_DS.CmpButton type="Tertiary" size="S" text={PC_TEXT.action} icon="phone_callback" onClick={pcTicket} />
          </div>
        </div>
        <PC_DS.CmpIconButton icon="Close" contentDescription="Скрыть подсказку" onClick={onClose} style={{ marginTop: -6 }} />
      </div>
    </div>
  );
}

function pcInstall() {
  window.OfflineBanner = function PromoStrip({ onRetry }) { return <PcStrip onClose={onRetry} />; };
  const OrigComposer = window.Composer;
  window.Composer = function PromoComposer(props) {
    const ctx = React.useContext(PC_Ctx);
    const ref = React.useRef(null);
    return (
      <div ref={ref} style={{ flex: "0 0 auto" }}
        onFocusCapture={() => ctx.setFocused(true)}
        onBlurCapture={(e) => { if (!ref.current.contains(e.relatedTarget)) ctx.setFocused(false); }}>
        <OrigComposer {...props} />
      </div>
    );
  };
}

function PcChat({ s, desktop }) {
  const [rows, setRows] = React.useState(() => (s === "empty" ? [] : PC_SCS.SC_HISTORY));
  const [draft, setDraft] = React.useState("");
  const [stripOpen, setStripOpen] = React.useState(true);
  const [focused, setFocused] = React.useState(false);
  const seq = React.useRef(0);

  const onSend = () => {
    const text = draft.trim();
    if (!text) return;
    setRows((rs) => [...rs, { id: `p${++seq.current}`, from: "me", kind: "text", text, time: "10:05", status: "sent" }]);
    setDraft("");
  };

  const strip = stripOpen && (desktop || !focused);

  // Плашка сжимает историю, а ChatScreen докручивает её вниз только при новых строках.
  React.useEffect(() => {
    const toEnd = () => {
      const list = document.querySelector('[data-screen-label] div[style*="overflow: auto"]');
      if (list) list.scrollTop = list.scrollHeight;
    };
    toEnd();
    const ts = [250, 800].map((ms) => setTimeout(toEnd, ms));
    return () => ts.forEach(clearTimeout);
  }, [strip]);

  return (
    <PC_Ctx.Provider value={{ setFocused }}>
      <PC_SCS.ChatScreen
        rows={rows}
        offline={strip}
        onRetry={() => setStripOpen(false)}
        draft={draft}
        onDraft={setDraft}
        onSend={onSend}
        isDesktop={desktop}
      />
    </PC_Ctx.Provider>
  );
}

window.PromoRender = ({ s, v }) => {
  const desktop = window.innerWidth >= 840;
  const scenario = s === "empty" ? "empty" : "dialog";
  if (v === "base") return <window.SupportChatApp scenario={scenario} platform={desktop ? "desktop" : "mobile"} />;
  pcInstall();
  return <PcChat s={scenario} desktop={desktop} />;
};
