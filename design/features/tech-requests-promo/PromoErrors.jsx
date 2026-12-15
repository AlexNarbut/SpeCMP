// PromoErrors — экраны ошибок и помощи для песочницы «Заявки на техпомощь».
// Как сейчас (v=base) — существующие экраны без изменений. Предложение (v=promo) — те же экраны,
// у которых в этом кадре подменены только блоки помощи: глобальные функции и данные исходных
// файлов переопределяются здесь, сами файлы не меняются. Кадр = отдельный iframe, поэтому
// подмена не задевает соседние кадры «как сейчас».

const PE_DS = window.PandoraSpecDesignSystem_b8d6e1;
const PE_CHAT_TEXT = "Написать в чат поддержки";

function peBypassPromo() {
  const H52 = { height: 52 };
  window.HelpBtns = function PromoHelpBtns({ from, text, primary }) {
    const go = () => window.psTicket && window.psTicket(from, text);
    return primary
      ? <PE_DS.CmpButton type="Accent" text="Заявка на техпомощь" icon="phone_callback" fullWidth style={H52} onClick={go} />
      : <PE_DS.CmpOutlinedButton text="Заявка на техпомощь" icon="phone_callback" fullWidth style={H52} onClick={go} />;
  };
  const OrigBanner = window.Banner;
  window.Banner = function PromoBanner(props) {
    if (typeof props.children === "string" && props.children.indexOf("Исчерпано число попыток") === 0)
      return <OrigBanner {...props}>Исчерпано число попыток Clone. Оставьте заявку на техпомощь.</OrigBanner>;
    return <OrigBanner {...props} />;
  };
}

function peFastMountPromo() {
  // FastMount.jsx замкнут в IIFE: его Dock/TextBtn недоступны снаружи. TextBtn рисует DS.CmpTextButton
  // во время рендера, поэтому кнопку чата убираем через неё (только в этом кадре).
  const OrigText = PE_DS.CmpTextButton;
  PE_DS.CmpTextButton = function PromoTextButton(props) {
    return props.text === PE_CHAT_TEXT ? null : <OrigText {...props} />;
  };
}

function peFirmwarePromo() {
  // Блок в режиме обновления — заявку не создать (canCreate), поэтому кнопку чата просто убираем.
  const OrigOutlined = window.CmpOutlinedButton;
  window.CmpOutlinedButton = function PromoOutlined(props) {
    return props.text === "Написать в поддержку" ? null : <OrigOutlined {...props} />;
  };
}

// Ассистент — без изменений (только v=base). Сценарий: открыть тему «Поддержка» или ввести запрос без совпадений.
function peLeaf(text) {
  const own = (n) => Array.from(n.childNodes).filter((c) => c.nodeType === 3).map((c) => c.textContent).join("").trim();
  return Array.from(document.querySelectorAll("#root *")).find((n) => own(n) === text);
}
function peClick(text) { const n = peLeaf(text); if (n) n.click(); return !!n; }
function peType(value) {
  const input = document.querySelector("#root input");
  if (!input) return false;
  const set = Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, "value").set;
  set.call(input, value);
  input.dispatchEvent(new Event("input", { bubbles: true }));
}
function peRunAssistant(s) {
  const steps = s === "topic" ? [() => peClick("Поддержка")] : [() => peType("кондиционер")];
  // Шаг повторяется, пока нужный элемент не появится (переходы ассистента анимированы).
  const run = (i, tries) => {
    if (i >= steps.length || tries > 40) return;
    if (steps[i]() === false) return setTimeout(() => run(i, tries + 1), 150);
    setTimeout(() => run(i + 1, 0), 600);
  };
  setTimeout(() => run(0, 0), 900);
}

window.PromoRender = ({ f, s, v }) => {
  const promo = v === "promo";
  if (f === "bypass") {
    if (promo) peBypassPromo();
    return s === "bypass"
      ? <window.BypassCloneApp view="bypass" bypassScenario="err_short" />
      : <window.BypassCloneApp view="clone" cloneScenario={s === "clone_zero" ? "zero" : "error"} />;
  }
  if (f === "fm") {
    if (promo) peFastMountPromo();
    return <window.FastMountApp preset="F10c" frozen forceLayout="compact" onHome={() => {}} />;
  }
  if (f === "fw") {
    if (promo) peFirmwarePromo();
    return <window.FirmwareApp view="update" phase="error" platform="mobile" />;
  }
  if (f === "asst") {
    window.K = window.AsstKit;
    peRunAssistant(s);
    return <window.AssistantScreen profile="ble" preset="first" />;
  }
  return null;
};
