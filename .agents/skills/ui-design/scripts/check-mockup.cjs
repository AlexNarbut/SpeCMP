// Проверка макета так, как его откроет владелец (file://): ошибки JS, битые картинки и маски, пустые
// <dc-import>, скриншоты всей страницы кусками и прокликивание кнопок с проверкой, что после клика экран
// меняется и запускаются анимации. Запуск — через check.sh.
//   check.sh <файл.dc.html> [--click] [--max-clicks 120] [--width 1440] [--out <папка>]
const { chromium } = require('playwright');
const fs = require('node:fs');
const path = require('node:path');
const { pathToFileURL } = require('node:url');

const args = process.argv.slice(2);
const opt = (k, d) => (args.includes(k) ? args[args.indexOf(k) + 1] : d);
const target = args[0];
if (!target) { console.error('usage: check.sh <файл.dc.html|url> [--click] [--max-clicks N] [--width W] [--out DIR]'); process.exit(2); }
const url = /^(https?|file):/.test(target) ? target : pathToFileURL(path.resolve(target)).href;
const click = args.includes('--click');
const width = Number(opt('--width', 1440));
const maxClicks = Number(opt('--max-clicks', 120));
const out = opt('--out', path.join('.ai-design', 'check', path.basename(target).replace(/\.html$/, '')));
fs.mkdirSync(out, { recursive: true });

const SELF_FETCH = /Access to fetch at 'file:.*\.dc\.html' from origin 'null'|net::ERR_FAILED/;

(async () => {
  let browser;
  try { browser = await chromium.launch({ channel: 'chrome' }); } catch { browser = await chromium.launch(); }
  const ctx = await browser.newContext({ viewport: { width, height: 1000 } });
  const rep = { url, errors: [], broken: [], emptyImports: 0, clicks: [] };

  const watch = (page, bucket) => {
    page.on('pageerror', e => bucket.push('JS: ' + e.message));
    page.on('console', m => { if (m.type() === 'error' && !SELF_FETCH.test(m.text())) bucket.push('console: ' + m.text().slice(0, 200)); });
  };
  const open = async page => { await page.goto(url, { waitUntil: 'load' }); await page.waitForTimeout(1500); };

  const page = await ctx.newPage();
  watch(page, rep.errors);
  await open(page);

  const [w, h] = await page.evaluate(() => [document.documentElement.scrollWidth, document.documentElement.scrollHeight]);
  rep.size = [w, h];
  rep.shots = [];
  for (let y = 0, i = 0; y < h; y += 4000, i++) {
    const f = path.join(out, `page-${String(i).padStart(2, '0')}.png`);
    await page.screenshot({ path: f, fullPage: true, clip: { x: 0, y, width: w, height: Math.min(4000, h - y) } });
    rep.shots.push(f);
  }

  Object.assign(rep, await page.evaluate(async () => {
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
  }));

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
  await browser.close();
  process.exit(summary.errors.length || summary.brokenImages.length || summary.clickErrors.length ? 1 : 0);
})();
