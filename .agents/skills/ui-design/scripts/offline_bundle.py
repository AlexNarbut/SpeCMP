#!/usr/bin/env python3
"""Офлайн-сборка макетов фичи: чтобы `*.dc.html` открывались двойным кликом (file://).

Chrome на file:// блокирует fetch соседних `*.dc.html` (`<dc-import>`) и CSS-маски `url(icons/…svg)`.
Скрипт пишет `<папка>/offline.js`: тексты всех `*.dc.html` папки как `window.__resourceBlobs` (их читает
support.js) и все SVG/PNG из подпапок как data:-URI, которыми подменяются `url(...)` в inline-стилях.
Подключает `<script src="./offline.js">` перед `support.js` в каждом `*.dc.html`. Работает только на
file:// — через http макет грузит живые файлы. После правки макетов или иконок запусти скрипт снова.

    python3 offline_bundle.py design/features/<фича>
"""
import base64
import json
import pathlib
import re
import sys
import urllib.parse

TAG = '<script src="./offline.js"></script>'
RUNTIME = r"""
(function () {
  if (location.protocol !== 'file:') return;
  window.__resourceBlobs = window.__resourceBlobs || {};
  Object.keys(PAGES).forEach(function (k) {
    window.__resourceBlobs['./' + k] = new Blob([PAGES[k]], { type: 'text/html' });
  });
  var RE = /url\((['"]?)([^'")]+)\1\)/g;
  function swap(s) {
    return s.replace(RE, function (m, q, u) {
      var k = u.replace(/^\.\//, '').split('#')[0];
      return ASSETS[k] ? 'url("' + ASSETS[k] + '")' : m;
    });
  }
  function fix(el) {
    var s = el.getAttribute && el.getAttribute('style');
    if (!s || s.indexOf('url(') < 0) return;
    var n = swap(s);
    if (n !== s) el.setAttribute('style', n);
  }
  function scan(root) {
    if (root.nodeType !== 1) return;
    fix(root);
    root.querySelectorAll('[style*="url("]').forEach(fix);
  }
  new MutationObserver(function (ms) {
    ms.forEach(function (m) {
      if (m.type === 'attributes') fix(m.target);
      else m.addedNodes.forEach(scan);
    });
  }).observe(document.documentElement, { subtree: true, childList: true, attributes: true, attributeFilter: ['style'] });
  document.addEventListener('DOMContentLoaded', function () { scan(document.documentElement); });
})();
"""
MIME = {'.svg': 'image/svg+xml', '.png': 'image/png', '.jpg': 'image/jpeg', '.webp': 'image/webp'}


def main(folder: pathlib.Path) -> None:
    pages = {p.name: p.read_text(encoding='utf-8') for p in sorted(folder.glob('*.dc.html'))}
    if not pages:
        sys.exit(f'нет *.dc.html в {folder}')
    assets = {}
    for p in sorted(folder.rglob('*')):
        if p.suffix.lower() in MIME and p.is_file():
            key = p.relative_to(folder).as_posix()
            if p.suffix.lower() == '.svg':
                # без «;» — рантайм макетов режет inline-стиль по «;», base64-URI ломается
                assets[key] = 'data:image/svg+xml,' + urllib.parse.quote(p.read_text(encoding='utf-8'), safe='')
            else:
                assets[key] = f'data:{MIME[p.suffix.lower()]};base64,' + base64.b64encode(p.read_bytes()).decode()
    js = ('var PAGES = ' + json.dumps(pages, ensure_ascii=False) + ';\nvar ASSETS = ' + json.dumps(assets) + ';\n')
    (folder / 'offline.js').write_text('(function(){\n' + js + RUNTIME + '})();\n', encoding='utf-8')
    patched = []
    for name in pages:
        path = folder / name
        text = path.read_text(encoding='utf-8')
        if TAG in text:
            continue
        new, n = re.subn(r'(<script src="\./support\.js"></script>)', TAG + r'\n\1', text, count=1)
        if n:
            path.write_text(new, encoding='utf-8')
            patched.append(name)
    print(f'offline.js: {len(pages)} страниц, {len(assets)} картинок; подключён в: {", ".join(patched) or "уже был"}')


if __name__ == '__main__':
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    main(pathlib.Path(sys.argv[1]))
