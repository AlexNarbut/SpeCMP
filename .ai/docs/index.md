# `.ai/` — агенты: правила, скиллы, субагенты, задачи

Конфиги всех агентов (Claude Code, Codex, Kimi Code, Gemini CLI, Grok Build) собираются из одного источника `.ai/`
скриптом `.ai/generate.sh`. Сгенерированное руками не правим; скиллы и субагенты в обход `.ai/` запрещены.

## Раскладка

```
.ai/
  rules.md                          # общие правила → CLAUDE.md, AGENTS.md, GEMINI.md
  agents/<путь>/AGENTS.md           # правила модуля → <путь>/AGENTS.md
  skills/<skill>/
    SKILL.md                        # скилл
    roles/<role>.md                 # субагенты скилла (необязательно)
    scripts/ templates/ references/ # ресурсы скилла
  hooks/*.json                      # хуки агентов → .claude/settings.json, .gemini/settings.json, .codex/hooks.json
  docs/                             # документация агентских процессов (этот файл, ui-test/, perf-bench.md, ui-design.md, product-spec.md)
  generate.sh                       # .ai/* → конфиги всех агентов
  output/                           # не в git
    <skill>/                        #   выводы скиллов
    tasks/<YYYY-MM-DD>-<имя>/       #   задачи агентов: README.md + поддокументы
```

В `docs/` — только документация проекта; правила и процессы агентов туда не пишутся.

| Источник | Результат | Кто читает |
|---|---|---|
| `rules.md` | `CLAUDE.md` | Claude Code, Grok |
| | `AGENTS.md` | Codex, Kimi, Grok |
| | `GEMINI.md` (`@.ai/rules.md`) | Gemini CLI |
| `agents/<путь>/AGENTS.md` | `<путь>/AGENTS.md` | все |
| `skills/<s>/` целиком | `.agents/skills/<s>/` | Codex, Kimi, Gemini; ресурсы скиллов — для всех |
| `skills/<s>/SKILL.md` | `.claude/skills/<s>/SKILL.md` (только он) | Claude Code, Grok |
| `skills/<s>/roles/*.md` | `.claude/agents/<name>.md`, `.codex/agents/<name>.toml`, `.agents/agents/<name>.md`, `.gemini/agents/<name>.md` | соответствующий агент |

Ресурсы скилла после генерации лежат только в `.agents/skills/<s>/` — в `SKILL.md` и ролях ссылаемся на них как
`.agents/skills/<s>/…`. В `.ai/*.md` верхнего уровня кладётся только `rules.md` (генератор склеивает их все в
`CLAUDE.md`); документы — в `.ai/docs/`.

## Выводы скиллов — `.ai/output/<skill>/`

| Скилл | Вывод |
|---|---|
| `ui-test` | `.ai/output/ui-test/<feature>-<YYYY-MM-DD>/` ([`ui-test/index.md`](ui-test/index.md)) |
| `qa-brief` | `.ai/output/qa-brief/<slug>/` |
| `perf-audit` | `.ai/output/perf-audit/<slug>/` |
| `perf-bench` | `.ai/output/perf-bench/{runs,baselines}/` ([`perf-bench.md`](perf-bench.md)) |
| `icon-design` | `.ai/output/icon-design/<YYYY-MM-DD>-<slug>/` |
| `office-hours`, `product-spec` | папка задачи: `.ai/output/tasks/<задача>/spec/` ([`product-spec.md`](product-spec.md)) |
| `plan-review` | папка задачи: `<задача>/plan-review/`, журнал `<задача>/PLAN-REVIEW.md` |
| `ui-design` | `.ai/output/ui-design/{refs,check,tools}/`; макеты, брифы, концепты, критика, `DESIGN.md`, `taste.md` — в `design/` (в git) ([`ui-design.md`](ui-design.md)) |

Новый скилл пишет вывод в `.ai/output/<имя-скилла>/`. Результат, который должен попасть в репозиторий, — в
профильную папку проекта (`design/`, код, `docs/`).

## Задачи — `.ai/output/tasks/<YYYY-MM-DD>-<имя>/`

- Дата — день начала, имя — короткое kebab-case на английском (`2026-12-20-design-skills`).
- `README.md`: постановка, план с этапами, решения, открытые вопросы, статус. Рядом — поддокументы по этапам и темам
  (`stage-1-*.md`, запросы к бэку, ревью, логи, скриншоты). Продолжение задачи — в её же папке; соседние задачи —
  относительными ссылками `../<задача>/…`.
- `.claude/tasks/` — старые задачи, новые туда не заводятся.

## Ссылки на файлы вне git

Документы и код в git не ссылаются на `.ai/output/*`, `.claude/tasks/*` и всё из `.gitignore`: у других
разработчиков такие ссылки ведут в никуда. Нужное содержимое кратко вписывается в сам документ или переносится в git.
Проверка пути — `git check-ignore <путь>`.

## Новый скилл и субагент

1. `.ai/skills/<name>/SKILL.md` (frontmatter `name`, `description` — по нему агент решает, запускать ли скилл).
2. Субагенты — `roles/<role>.md` (frontmatter `name`, `description`, `claude_model`, `claude_tools`, `codex_effort`,
   `gemini_max_turns`, `gemini_timeout_mins`; образец — `.ai/skills/ui-test/roles/`). Если субагенты в агенте
   недоступны, скилл выполняет роль сам по `.agents/skills/<skill>/roles/<role>.md`.
3. `.ai/generate.sh`, закоммитить `.ai/` вместе со сгенерированным. Сверка — pre-commit хук `ai-generate`
   (`.ai/generate.sh --check`).
