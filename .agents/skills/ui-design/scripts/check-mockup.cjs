// Проверка макета так, как его откроет владелец (file://). Запуск — через check.sh.
//
// Обзор (без --state/--themes/--window): ошибки JS, битые картинки и маски, пустые <dc-import>, вся страница
// кусками, с --click — прокликивание кнопок (меняется ли экран, есть ли анимация).
//
// Снимки состояний (есть --state, --themes или --window): по каждому сочетанию состояние × тема × окно макет
// открывается с query `?state=…&window=…&theme=…`. Макеты *.dc.html читают пропсы — скрипт подставляет их
// значения по умолчанию до загрузки: state → `state`|`scenario`, window → `window`|`win`|`frame`,
// theme → `theme`, остальные ключи query — одноимённые пропсы, `bare` = true (без демо-панели). Снимается
// экран ([data-shot="screen"], иначе единственный [data-screen-label]), иначе вся страница. Тема ещё и
// навязывается атрибутом data-theme (--no-force-theme — для холстов, где темы стоят рядом). Для каждого снимка —
// размерный гейт (касание < 48, текст < 12) и с --gray серая копия (macOS sips).
//
//   check.sh <файл> [--click] [--max-clicks N] [--width W] [--out DIR]
//   check.sh <файл> [--state <имя|query>]… [--themes light,dark] [--window compact,medium,expanded]
//                   [--no-force-theme] [--full] [--gray] [--scale N] [--out DIR]
const { chromium } = require('playwright');
const fs = require('node:fs');
const path = require('node:path');
const { execFileSync } = require('node:child_process');
const { pathToFileURL } = require('node:url');

const args = process.argv.slice(2);
const opt = (k, d) => (args.includes(k) ? args[args.indexOf(k) + 1] : d);
const many = k => args.flatMap((a, i) => (a === k && args[i + 1] ? [args[i + 1]] : []));
const target = args[0];
if (!target || target.startsWith('--')) {
  console.error('usage: check.sh <файл.html|url> [--click] [--state S]… [--themes light,dark] [--window compact,medium,expanded] [--full] [--gray] [--out DIR]');
  process.exit(2);
}
const url = /^(https?|file):/.test(target) ? target : pathToFileURL(path.resolve(target)).href;
const click = args.includes('--click');
const width = Number(opt('--width', 1440));
const maxClicks = Number(opt('--max-clicks', 120));
const scale = Number(opt('--scale', 1));
const states = many('--state');
const themesArg = opt('--themes', null);
const windowsArg = opt('--window', null);
const shotsMode = states.length > 0 || themesArg !== null || windowsArg !== null;
const forceTheme = themesArg !== null && !args.includes('--no-force-theme');
const fullOnly = args.includes('--full');
const gray = args.includes('--gray');
const baseName = path.basename(target).replace(/(\.dc)?\.html$/, '');
const out = opt('--out', path.join('.ai', 'output', 'ui-design', 'check', baseName));
fs.mkdirSync(out, { recursive: true });

const WINDOWS = {
  compact: { size: [412, 915], props: ['compact', 'phone'] },
  landscape: { size: [915, 412], props: ['landscape', 'phone-landscape'] },
  medium: { size: [800, 1280], props: ['medium', 'tablet'] },
  expanded: { size: [1280, 800], props: ['expanded', 'desktop', 'tablet-landscape'] },
};
const SELF_FETCH = /Access to fetch at 'file:.*\.dc\.html[^']*' from origin 'null'|net::ERR_FAILED/;
const slug = s => s.replace(/[^\w.-]+/g, '-').replace(/^-+|-+$/g, '') || 'x';

function parseState(s) {
  if (!s) return {};
  const q = new URLSearchParams(s.replace(/^\?/, '').includes('=') ? s.replace(/^\?/, '') : 'state=' + s);
  return Object.fromEntries(q.entries());
}

// Выполняется в странице до её скриптов: пропсы *.dc.html и тема.
function pageInit(cfg) {
  const { query, windows, force } = cfg;
  const pick = (meta, names, values) => {
    for (const n of names) {
      const m = meta[n];
      if (!m) continue;
      const opts = Array.isArray(m.options) ? m.options : null;
      const v = opts ? values.find(x => opts.includes(x)) : values[0];
      if (v === undefined) return `проп «${n}»: нет значения ${values.join('|')} среди ${opts.join(', ')}`;
      m.default = m.tsType === 'boolean' ? v === 'true' || v === true : m.tsType === 'number' ? Number(v) : v;
      return null;
    }
    return undefined;
  };
  window.__checkNotes = [];
  document.addEventListener('DOMContentLoaded', () => {
    const el = document.querySelector('script[data-dc-script][data-props]');
    if (!el) return;
    let meta;
    try { meta = JSON.parse(el.getAttribute('data-props')); } catch (_) { return; }
    const notes = window.__checkNotes;
    const used = new Set();
    const apply = (key, names, values) => {
      used.add(key);
      const r = pick(meta, names, values);
      if (r === undefined) notes.push(`у макета нет пропа для ${key} (${names.join('|')}) — макет должен читать ?${key}= сам`);
      else if (r) notes.push(r);
    };
    if (query.state !== undefined) apply('state', ['state', 'scenario'], [query.state]);
    if (query.window !== undefined) apply('window', ['window', 'win', 'frame'], [query.window, ...(windows[query.window] || [])]);
    if (query.theme !== undefined) { const r = pick(meta, ['theme'], [query.theme]); if (r) notes.push(r); }
    for (const k of Object.keys(query)) if (!used.has(k) && meta[k]) pick(meta, [k], [query[k]]);
    if (meta.bare) meta.bare.default = true;
    el.setAttribute('data-props', JSON.stringify(meta));
  }, { capture: true });
  if (!force || !query.theme) return;
  const t = query.theme;
  const paint = () => {
    const d = document.documentElement;
    if (d && d.getAttribute('data-theme') !== t) d.setAttribute('data-theme', t);
    document.querySelectorAll('[data-theme]').forEach(n => { if (n.getAttribute('data-theme') !== t) n.setAttribute('data-theme', t); });
  };
  new MutationObserver(paint).observe(document, { subtree: true, childList: true, attributes: true, attributeFilter: ['data-theme'] });
}

// В странице: размеры интерактивного и текста внутри корня (offset* — без учёта масштаба кадра).
function sizeGate(rootSel) {
  const root = (rootSel && document.querySelector(rootSel)) || document.body;
  const vis = el => { const r = el.getBoundingClientRect(); const cs = getComputedStyle(el); return r.width > 0 && r.height > 0 && cs.visibility !== 'hidden' && cs.display !== 'none'; };
  const name = el => ((el.getAttribute('aria-label') || el.innerText || el.getAttribute('title') || el.tagName).trim().replace(/\s+/g, ' ').slice(0, 40));
  const touch = [];
  for (const el of root.querySelectorAll('button, a[href], [role=button], [role=tab], [role=switch], [role=checkbox], [role=radio], input, select, textarea, [onclick], [tabindex]:not([tabindex="-1"])')) {
    if (!vis(el) || el.closest('[aria-hidden=true]')) continue;
    const w = el.offsetWidth, h = el.offsetHeight;
    if (w && h && (w < 48 || h < 48)) touch.push(`${name(el)} — ${w}×${h}`);
  }
  const text = [];
  const seen = new Set();
  const walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT);
  while (walker.nextNode()) {
    const n = walker.currentNode;
    if (!n.textContent.trim() || !n.parentElement || !vis(n.parentElement)) continue;
    const px = parseFloat(getComputedStyle(n.parentElement).fontSize);
    const key = n.textContent.trim().slice(0, 30) + px;
    if (px < 12 && !seen.has(key)) { seen.add(key); text.push(`«${n.textContent.trim().slice(0, 30)}» — ${px}px`); }
  }
  return { touchBelow48: touch.slice(0, 40), textBelow12: text.slice(0, 40) };
}

async function collectBroken(page) {
  return page.evaluate(async () => {
    const urls = new Set();
    const broken = [];
    for (const el of document.querySelectorAll('*')) {
      const cs = getComputedStyle(el);
      for (const v of [cs.maskImage, cs.webkitMaskImage, cs.backgroundImage]) {
        for (const m of (v || '').matchAll(/url\("?([^")]+)"?\)/g)) urls.add(m[1]);
      }
      if (el.tagName === 'IMG' && el.getBoundingClientRect().width > 0 && !el.naturalWidth) broken.push('img ' + el.src);
    }
    for (const u of urls) {
      if (u === 'data:image/svg+xml' || u.endsWith(',')) { broken.push('пустой data-URI'); continue; }
      const ok = await new Promise(r => { const i = new Image(); i.onload = () => r(i.naturalWidth > 0 || /svg/.test(u)); i.onerror = () => r(false); i.src = u; });
      if (!ok) broken.push(u.slice(0, 120));
    }
    const emptyImports = [...document.querySelectorAll('[data-dc-placeholder], dc-import')].length;
    return { broken, emptyImports };
  });
}

async function fullPageChunks(page, prefix) {
  const [w, h] = await page.evaluate(() => [document.documentElement.scrollWidth, document.documentElement.scrollHeight]);
  const files = [];
  for (let y = 0, i = 0; y < h; y += 4000, i++) {
    const f = path.join(out, `${prefix}${String(i).padStart(2, '0')}.png`);
    await page.screenshot({ path: f, fullPage: true, clip: { x: 0, y, width: w, height: Math.min(4000, h - y) } });
    files.push(f);
  }
  return { size: [w, h], files };
}

function toGray(f) {
  const g = f.replace(/\.png$/, '-gray.png');
  try {
    execFileSync('sips', ['-m', '/System/Library/ColorSync/Profiles/Generic Gray Gamma 2.2 Profile.icc', f, '--out', g], { stdio: 'ignore' });
    return g;
  } catch (_) { return null; }
}

const watch = (page, bucket) => {
  page.on('pageerror', e => bucket.push('JS: ' + e.message));
  page.on('console', m => { if (m.type() === 'error' && !SELF_FETCH.test(m.text())) bucket.push('console: ' + m.text().slice(0, 200)); });
};

async function overview(browser) {
  const ctx = await browser.newContext({ viewport: { width, height: 1000 }, deviceScaleFactor: scale });
  const rep = { url, errors: [], broken: [], emptyImports: 0, clicks: [] };
  const open = async page => { await page.goto(url, { waitUntil: 'load' }); await page.waitForTimeout(1500); };
  const page = await ctx.newPage();
  watch(page, rep.errors);
  await open(page);
  const full = await fullPageChunks(page, 'page-');
  rep.size = full.size;
  rep.shots = full.files;
  Object.assign(rep, await collectBroken(page));

  if (click) {
    const sel = 'button:visible, [role=button]:visible, a[href^="#"]:visible';
    const n = await page.locator(sel).count();
    rep.buttons = n;
    for (let i = 0; i < Math.min(n, maxClicks); i++) {
      const errs = [];
      const p = await ctx.newPage();
      watch(p, errs);
      await open(p);
      const b = p.locator(sel).nth(i);
      const label = ((await b.getAttribute('aria-label')) || (await b.innerText().catch(() => '')) || '').trim().replace(/\s+/g, ' ').slice(0, 40);
      const before = await p.screenshot();
      let ok = true;
      try { await b.click({ timeout: 3000 }); } catch (e) { ok = false; errs.push('click: ' + e.message.split('\n')[0]); }
      await p.waitForTimeout(120);
      const anims = await p.evaluate(() => document.getAnimations().length);
      await p.waitForTimeout(900);
      const after = await p.screenshot();
      const f = path.join(out, `click-${String(i).padStart(3, '0')}.png`);
      fs.writeFileSync(f, after);
      rep.clicks.push({ i, label, ok, changed: !before.equals(after), anims, errs, shot: f });
      await p.close();
    }
  }
  await ctx.close();
  fs.writeFileSync(path.join(out, 'report.json'), JSON.stringify(rep, null, 2));
  const summary = {
    url, size: rep.size, shots: rep.shots.length, out,
    errors: [...new Set(rep.errors)].slice(0, 20),
    brokenImages: rep.broken.slice(0, 20),
    clicked: rep.clicks.length,
    clickErrors: rep.clicks.filter(c => c.errs.length).map(c => `${c.i} «${c.label}»: ${c.errs[0]}`),
    noChangeAfterClick: rep.clicks.filter(c => c.ok && !c.changed).map(c => `${c.i} «${c.label}»`),
    withAnimation: rep.clicks.filter(c => c.anims > 0).length,
  };
  console.log(JSON.stringify(summary, null, 1));
  return summary.errors.length || summary.brokenImages.length || summary.clickErrors.length ? 1 : 0;
}

async function shots(browser) {
  const themes = themesArg ? themesArg.split(',').filter(Boolean) : [null];
  const wins = windowsArg ? windowsArg.split(',').filter(Boolean) : [null];
  for (const w of wins) if (w && !WINDOWS[w]) { console.error(`--window: ${w}? (${Object.keys(WINDOWS).join(', ')})`); return 2; }
  const stateList = states.length ? states : [null];
  const windowsMap = Object.fromEntries(Object.entries(WINDOWS).map(([k, v]) => [k, v.props]));
  const results = [];
  for (const st of stateList) for (const th of themes) for (const w of wins) {
    const query = parseState(st);
    if (w) query.window = w;
    if (th) query.theme = th;
    const u = new URL(url);
    for (const [k, v] of Object.entries(query)) u.searchParams.set(k, v);
    // *.dc.html с bare растягивают экран на всё окно, поэтому окно браузера = опорное окно класса.
    const vp = w ? WINDOWS[w].size : [width, 1000];
    const ctx = await browser.newContext({ viewport: { width: vp[0], height: vp[1] }, deviceScaleFactor: scale, colorScheme: th === 'dark' ? 'dark' : 'light' });
    await ctx.addInitScript(pageInit, { query, windows: windowsMap, force: forceTheme });
    const page = await ctx.newPage();
    const errors = [];
    watch(page, errors);
    await page.goto(u.href, { waitUntil: 'load' });
    await page.waitForTimeout(1500);
    const notes = await page.evaluate(() => window.__checkNotes || []);
    const name = [th || 'default', w, st && slug(st.replace(/^\?/, ''))].filter(Boolean).join('-');
    let shot, kind, rootSel = null;
    const screenSel = fullOnly ? null : await page.evaluate(() => {
      if (document.querySelector('[data-shot="screen"]')) return '[data-shot="screen"]';
      return document.querySelectorAll('[data-screen-label]').length === 1 ? '[data-screen-label]' : null;
    });
    if (screenSel) {
      rootSel = screenSel;
      shot = path.join(out, `${name}.png`);
      await page.locator(screenSel).first().screenshot({ path: shot });
      kind = 'screen';
    } else {
      const full = await fullPageChunks(page, `${name}-page-`);
      shot = full.files[0];
      kind = full.files.length > 1 ? `page (${full.files.length} частей)` : 'page';
    }
    const gate = await page.evaluate(sizeGate, rootSel);
    const broken = await collectBroken(page);
    results.push({
      shot, kind, query: u.search, notes, gray: gray ? toGray(shot) : undefined,
      errors: [...new Set(errors)].slice(0, 10), brokenImages: broken.broken.slice(0, 10), ...gate,
    });
    await ctx.close();
  }
  fs.writeFileSync(path.join(out, 'shots.json'), JSON.stringify(results, null, 2));
  console.log(JSON.stringify({ url, out, shots: results }, null, 1));
  return results.some(r => r.errors.length || r.brokenImages.length || r.notes.length) ? 1 : 0;
}

(async () => {
  let browser;
  try { browser = await chromium.launch({ channel: 'chrome' }); } catch { browser = await chromium.launch(); }
  const code = shotsMode ? await shots(browser) : await overview(browser);
  await browser.close();
  process.exit(code);
})();
