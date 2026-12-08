# Тестовый бэкенд голоса (`tools/voice-test-backend`)

Руководство для разработчика, который видит проект впервые: что это, как поставить с нуля, как подключить приложение и
как устроен код.

## 1. Что это и чего от него не ждать

Локальный голосовой сервис по контракту «Ассистент 2.0 — контракт с бэкендом» v0.1. Копия контракта —
[`voice-api-contract.html`](voice-api-contract.html), где сервис от него отходит —
[`voice-test-backend-deviations.md`](voice-test-backend-deviations.md). С сервисом приложение можно проверить на живом
распознавании речи, пока настоящего бэкенда Specialist нет.

Это **эталонная реализация контракта для локальной проверки**, а не продакшен:

- авторизацию не проверяет (только пишет в лог, какой заголовок пришёл);
- работает по HTTP/WS без TLS, на одной машине, на одного-двух пользователей;
- `Interpret` только чистит текст (слова-паразиты, самоисправления), команд ассистента не определяет;
- методы 5 (`ws/assistant`) и 6 (обратная связь) не реализованы;
- нет масштабирования, мониторинга, лимитов по пользователям в базе — всё в памяти процесса.

Это не часть приложения: Gradle этот каталог не собирает и не тестирует, у сервиса свой Python, свои тесты и свои
скрипты.

| Метод | Что делает |
|---|---|
| `GET /api/Voice/Info` | статус (`ok` / `degraded` без LLM / `unavailable` пока грузится), возможности, пределы, версии моделей |
| `POST /api/Voice/Transcribe` | WAV (multipart) → текст, по желанию с `partials` |
| `WS /api/voice/ws/transcribe` | поток PCM → `speech` / `partial` / `final` |
| `POST /api/Voice/Interpret` | **только очистка**: `cleaned_text`; `action: null`, без альтернатив |

Модели:

| Что | Модель | Откуда | Размер | Лицензия |
|---|---|---|---|---|
| распознавание | GigaAM-v4 RNNT, голова `e2e` (пунктуация и цифры), потоковый режим, контекст 160 мс | pip-пакет `gigaam` (GitHub `salute-developers/GigaAM`, коммит в `requirements.txt`), веса — CDN Сбера при первой загрузке | ~465 МБ | MIT |
| конец фразы | Silero VAD | внутри pip-пакета `silero-vad` 6.3 | — | MIT |
| очистка текста | T-lite-it-2.1, GGUF Q4_K_M | Hugging Face `t-tech/T-lite-it-2.1-GGUF`, sha256 сверяется | ~4,7 ГБ (5,0 ГБ десятичных) | Apache 2.0 |
| сервер LLM | `llama-server` из llama.cpp (Homebrew) | `brew install llama.cpp` | — | MIT |

Ответ LLM ограничен JSON-схемой (`{"cleaned_text": "..."}`), а результат дополнительно проверяет защита чисел
(раздел 10).

## 2. Требования

Проверено: macOS на Apple Silicon (M4 Pro, 24 ГБ), Python 3.12.7, llama.cpp 1.1.1 из Homebrew.

- **Диск:** ~7 ГБ — модели 5,2 ГБ, `.venv` ~1 ГБ, плюс журнал и записи фраз в `logs/`.
- **Память:** ~7 ГБ, пока сервис запущен: процесс сервиса ~1,7 ГБ (phys_footprint, модель на GPU), `llama-server`
  ~4 ГБ RSS (модель отображена в память). Без LLM (`--no-llm`) — ~2 ГБ.
- **Homebrew**, **Python 3.12** (`brew install python@3.12`): под него есть все колёса (torch, onnxruntime).
  `scripts/setup.sh` сам ставит `llama.cpp` и `ffmpeg`, если их нет.
- `adb` (Android SDK platform-tools) — только для телефона по USB.

Другие платформы — **не проверялись**, честно о том, что известно из кода:

- **Intel Mac.** Не поддерживается как есть: в `requirements.txt` закреплён `torch==2.15.0`, а колёс PyTorch для macOS
  x86_64 у новых версий нет. MPS там тоже нет.
- **Linux, CPU.** Код платформенно не привязан, распознавание пойдёт на CPU (`VOICE_ASR_DEVICE=auto` выбирает `mps`
  или `cpu`). Но `setup.sh` ищет Python и ставит инструменты через Homebrew, `run.sh` берёт LAN-адрес через macOS
  `route`/`ipconfig` (есть запасной `hostname -I`), `tools/bench.py` использует macOS `footprint`, а тест
  `tests/test_scripts.py` на не-macOS пропускается. Ставить вручную: venv + `pip install -r requirements.txt`,
  llama.cpp — сборкой или пакетом, затем `scripts/download_models.sh`.
- **NVIDIA (CUDA).** Явно не поддержано и не проверено. `VOICE_ASR_DEVICE` передаётся в `gigaam.load_model` как есть,
  и GigaAM умеет `cuda`, так что `VOICE_ASR_DEVICE=cuda` должен работать с CUDA-сборкой torch; `auto` CUDA не выбирает.
  `run.sh` запускает `llama-server -ngl 99`, это сработает с CUDA-сборкой llama.cpp. Оба пути не запускались.

## 3. Установка с нуля

```bash
cd tools/voice-test-backend
scripts/setup.sh
```

`setup.sh` по шагам:

1. ищет Python 3.12 (`PYTHON=...` — свой путь, иначе `python3.12` из `PATH` или `/opt/homebrew/bin/python3.12`);
2. ставит через Homebrew `llama.cpp` и `ffmpeg`, если их нет;
3. создаёт `.venv` и ставит `requirements.txt` (~1 ГБ, в основном torch);
4. запускает `scripts/download_models.sh`: GigaAM в `models/gigaam` (через сам пакет `gigaam`, с CDN Сбера), GGUF в
   `models/llm` (`curl -C -` с докачкой, затем проверка sha256). Уже скачанное не качается заново.

Опции:

| Команда | Что делает |
|---|---|
| `scripts/setup.sh --link-models <папка>` | модели уже скачаны в другом месте (например, в другом клоне): делает симлинк `models -> <папка>` и только проверяет файлы |
| `VOICE_MODELS_DIR=<папка> scripts/setup.sh` | держать модели в `<папка>` без симлинка; ту же переменную тогда экспортировать и для `./run.sh` |
| `scripts/setup.sh --no-models` | только `.venv`, зависимости и инструменты |
| `SKIP_LLM=1 scripts/download_models.sh` | скачать только ASR (для работы с `--no-llm`) |

Модели, `.venv` и `logs/` в git не попадают (`tools/voice-test-backend/.gitignore`).

## 4. Запуск и остановка

```bash
./run.sh            # llama-server на 127.0.0.1:8086 + сервис на 0.0.0.0:8085, ждёт готовности, печатает адреса
./run.sh --no-llm   # без LLM (= VOICE_LLM_ENABLED=0): Info "degraded", Interpret — processed_by "fallback"
./run.sh --no-adb   # не делать adb reverse (= VOICE_ADB_REVERSE=0)
./stop.sh           # из другого терминала: останавливает всё, что запустил run.sh
```

`run.sh` запускает оба процесса и ждёт, пока `Info` ответит `"status": "ok"` (с `--no-llm` — `"degraded"`), не дольше
`VOICE_START_TIMEOUT` секунд. Затем печатает адреса: для desktop, для телефона по USB, для эмулятора и LAN-адрес Mac.
Если есть `adb` и подключено устройство, сам выполняет `adb reverse tcp:<порт> tcp:<порт>` и при остановке убирает
проброс. Дальше показывает лог сервиса.

- Ctrl+C или `./stop.sh` сначала мягко останавливает сервис (идущие фразы получают `final` с
  `end_reason: "server_shutdown"`, новые — `unavailable`; через 5 с процесс выходит, второй сигнал — сразу), затем
  llama-server.
- Если на порту LLM уже отвечает чужой llama-server, run.sh им пользуется и не останавливает.
- Если порт сервиса занят, run.sh не стартует. PID-ы — в `logs/run.pids`; `stop.sh` справляется и тогда, когда сам
  run.sh уже убит.
- ASR грузится ~5 с (при первом запуске после установки — дольше). Пока грузится, `Info` отвечает
  `"status": "unavailable"`, а WS — HTTP 503 `unavailable`.
- Логи: `logs/voice.log`, `logs/llama.log`. В логе видно, какой заголовок авторизации пришёл
  (`auth: authorization | spec-api-key | none`).
- Второй экземпляр на той же машине — другие порты: `VOICE_PORT=8095 LLM_PORT=8096 ./run.sh --no-adb` и
  `VOICE_PORT=8095 LLM_PORT=8096 ./stop.sh`. Памяти на два llama-server нужно ~5 ГБ сверху.

### Переменные окружения

Значения по умолчанию — из `voicelocal/config.py` и `run.sh`.

| Переменная | По умолчанию | Смысл |
|---|---|---|
| `VOICE_HOST` / `VOICE_PORT` | `0.0.0.0` / `8085` | адрес сервиса |
| `VOICE_MODELS_DIR` | `models` (в каталоге сервиса) | где лежат `gigaam/` и `llm/`; читают сервис, `run.sh` и `download_models.sh` |
| `VOICE_ASR_MODEL` | `v4_rnnt` | модель GigaAM |
| `VOICE_ASR_DEVICE` | `auto` | `mps` / `cpu` / любое устройство torch; `auto` — MPS, если есть, иначе CPU |
| `VOICE_ASR_CONTEXT_MS` | `160` | будущий контекст GigaAM: 160 / 320 / 640 |
| `VOICE_ASR_STEP_MS` | `160` | как часто звук уходит в модель (частота `partial`) |
| `VOICE_ASR_FINAL` | `stream` | `stream` — финал из потока (~100 мс); `offline` — повторное распознавание всей фразы (лучше пунктуация, +100…600 мс) |
| `VOICE_VAD` | `silero` | `energy` — простой порог громкости (для отладки) |
| `VOICE_VAD_THRESHOLD`, `VOICE_VAD_PAUSE_MS` | `0.5`, `600` | порог речи и пауза для `speech: stopped` |
| `VOICE_SILENCE_END_MS`, `VOICE_NO_SPEECH_MS`, `VOICE_MAX_UTTERANCE_MS` | 5000, 5000, 60000 | пределы из раздела 11 контракта |
| `VOICE_MAX_FILE_BYTES` | 4000000 | предел файла в Transcribe |
| `VOICE_SESSIONS_PER_USER` | 1 | сверх этого — `busy` |
| `VOICE_MAX_SESSIONS` | 4 | одновременных фраз на сервер; сверх — `overloaded` с `retry_after_ms` 3000 |
| `VOICE_IDLE_TIMEOUT_MS` | 10000 | нет ни кадров, ни ping: фраза и соединение закрываются |
| `VOICE_LLM_ENABLED`, `VOICE_LLM_URL`, `VOICE_LLM_TIMEOUT_MS` | 1, `http://127.0.0.1:<LLM_PORT>`, 5000 | LLM очистки |
| `VOICE_LLM_NAME` | `t-lite-it-2.1-q4_k_m` | имя модели в `Info.versions.llm` и журнале |
| `VOICE_LLM_GGUF`, `LLM_PORT` | `$VOICE_MODELS_DIR/llm/T-lite-it-2.1-Q4_K_M.gguf`, 8086 | для `run.sh` |
| `VOICE_JOURNAL`, `VOICE_JOURNAL_DIR`, `VOICE_JOURNAL_AUDIO` | 1, `logs`, 1 | журнал фраз и запись звука |
| `VOICE_JOURNAL_RETENTION_DAYS` | 90 | срок хранения журнала и звука в днях; 0 — хранить всё |
| `VOICE_LOG_DIR`, `VOICE_START_TIMEOUT`, `VOICE_ADB_REVERSE` | `logs`, 180, 1 | для `run.sh` / `stop.sh` |
| `VOICE_PYTHON`, `LLAMA_SERVER`, `ADB` | `.venv/bin/python`, `llama-server`, `adb` | какие программы запускает `run.sh` (тесты подставляют заглушки) |
| `PYTHON` | `python3.12` из `PATH` | для `scripts/setup.sh` |

Относительные пути считаются от каталога сервиса (`run.sh` переходит в него сам).

## 5. Как подключить приложение

Прямой клиент тестового бэкенда есть только в **отладочной** сборке Android и desktop (`composeApp`,
`assistant/devvoice`; в релизе и на iOS его нет). Выбор сервера — в приложении: **Настройки → Сервер голоса** →
«Тестовый бэкенд» и поле «Адрес тестового бэкенда» (по умолчанию `http://localhost:8085`). Выбор действует со
следующей фразы. Пути методов те же, что в контракте.

- **Desktop** (на этом же Mac): `http://localhost:8085`. Запуск — отладочный, из Gradle/IDE, не из пакета.
- **Android по USB:** `adb reverse tcp:8085 tcp:8085` (run.sh делает сам, если телефон подключён к моменту запуска),
  в приложении — `http://localhost:8085`. Эмулятор — так же через `adb reverse` или по адресу
  `http://10.0.2.2:8085`.
- **Android по Wi‑Fi** в той же сети: `http://<LAN-адрес Mac>:8085`, адрес печатает `run.sh`. Открытый HTTP
  разрешён только в debug-сборке (`androidApp/src/debug/res/xml/network_security_config.xml`). Сервис слушает
  `0.0.0.0`; если телефон не достучится — см. раздел 9.

Сквозная проверка клиента приложения против запущенного сервиса:
`SPECMP_VOICE_E2E_URL=http://localhost:8085 SPECMP_VOICE_E2E_SAMPLES=$PWD/tools/voice-test-backend/samples
./gradlew :composeApp:jvmTest --tests '*DevVoiceBackendE2ETest*' -i` (из корня репозитория; без
`SPECMP_VOICE_E2E_URL` тест пропускается).

## 6. API

Реализованы методы 1–4 контракта; Interpret — только очистка. Все отличия от контракта и места, где контракт молчит,
с предложениями правок — в [`voice-test-backend-deviations.md`](voice-test-backend-deviations.md). Главное для
клиента: `action: null` вместо `"NONE"`, в `partial` уже есть пунктуация, `stable_chars` может уменьшаться,
`end_reason: "idle_timeout"`, `busy` считается по ключу авторизации или IP, Info всегда отвечает 200.

Ошибки — в формате контракта `{code, message, request_id, retry_after_ms?}`.

Проверка вручную (сервис запущен):

```bash
curl -s localhost:8085/api/Voice/Info | python3 -m json.tool

# поток как у SDK: кадры по 20 мс в реальном времени, uint32 big-endian seq с 1, в конце stop
.venv/bin/python tools/stream_wav.py samples/ru_warmup.wav
# конец по тишине: после файла 6 с нулей без stop
.venv/bin/python tools/stream_wav.py samples/ru_autostart.wav --no-stop --tail-silence-ms 6000
.venv/bin/python tools/stream_wav.py samples/en_turbo.wav --lang en
# другой адрес и фраза без сохранения
.venv/bin/python tools/stream_wav.py samples/ru_firmware.wav --url http://127.0.0.1:8095 --no-store

# Transcribe (файл)
curl -s -F file=@samples/ru_firmware.wav -F lang=ru -F with_partials=true localhost:8085/api/Voice/Transcribe

# Interpret (только очистка)
curl -s localhost:8085/api/Voice/Interpret -H 'content-type: application/json' -H 'Spec-api-key: test' \
  -d '{"session_id":"3f1c2a9e-0000-0000-0000-000000000001","lang":"ru","expect":"command",
       "text":"Короче, поставь время прогрева: 10. Нет, 20 минут."}'
# -> {"raw_text":"Короче, поставь время прогрева: 10. Нет, 20 минут.","cleaned_text":"Поставь время прогрева 20 минут.",
#     "lang":"ru","action":null,"confidence":null,"alternatives":[],..."processed_by":"model","timings_ms":{...}}
```

Свои записи для проверки: `say -v Milena -o x.aiff "текст" && afconvert -f WAVE -d LEI16@16000 -c 1 x.aiff x.wav`.

## 7. Журнал фраз и записи голоса

Сервис записывает каждую законченную фразу — WS (`final`, а также `cancel`, ошибку и пропажу после разрыва) и
Transcribe — и каждый вызов Interpret одной JSON-строкой в `logs/phrases-YYYY-MM-DD.jsonl`. В строке: время, `kind`
(`stream|file|interpret`), `status`; `session_id`, `conversation_id`, `trigger`; `client` — какой заголовок
авторизации пришёл, 8 символов sha256 ключа и IP; `lang`, `audio_ms`, `speech_ms`, `end_reason`, число `partials`,
`resumes`; `raw_text`, `cleaned_text`, `processed_by`, `fallback_reason`; `timings_ms` и `versions`.

Звук фразы — `logs/audio/<дата>/<session_id>.wav` (16 кГц, моно, PCM16): ровно то, что получил сервер, после
приведения к 16 кГц. У Interpret с `expect: "pin"` текст не пишется.

- `store: false` в `start` WS (или в `start` продолжения после разрыва): ни звука, ни текста — ни в журнале, ни в
  логе сервиса; в журнал попадают только `time`, `kind`, `status`, `session_id`, `stored: false`, `audio_ms`,
  `end_reason`. Проверить: `tools/stream_wav.py <wav> --no-store`.
- Срок хранения — 90 дней (`VOICE_JOURNAL_RETENTION_DAYS`): `phrases-<дата>.jsonl` и `audio/<дата>` старше срока
  удаляются при старте и затем раз в сутки. `report.html` и прочие файлы не трогаются.
- Выключить журнал — `VOICE_JOURNAL=0`, только звук — `VOICE_JOURNAL_AUDIO=0`.

```bash
.venv/bin/python tools/journal.py                          # последние 20 фраз таблицей; Interpret того же session_id — в той же строке
.venv/bin/python tools/journal.py -n 100 --days 7 --html   # + logs/report.html: raw и cleaned рядом, плееры звука
```

**Приватность.** Записи голоса и тексты в `logs/` — персональные данные тех, кто говорил. Они лежат только локально;
не коммитьте их (каталог в `.gitignore`), не пересылайте и не выкладывайте. Для общих проверок — `store: false`,
`VOICE_JOURNAL_AUDIO=0` или синтезированные записи из `samples/`.

## 8. Тесты, тестовый клиент, замеры

```bash
.venv/bin/python -m pytest -q     # 110 тестов, ~20 с, моделей не нужно
```

Тесты не грузят модели: ASR подменён заглушкой, вместо Silero — энергетический VAD, LLM тоже подменён. Покрыто:
кодирование и разбор протокола; конец фразы на синтетическом звуке (тишина после речи, нет речи, предел длины,
короткий щелчок, пауза короче предела); WS-сценарии (stop, cancel, ping, повторные и пропущенные кадры, несколько фраз
в соединении, повтор final, переподключение, `busy`, `overloaded`, 503 при рукопожатии); ошибки HTTP; защита чисел;
журнал фраз (WS, отмена, тишина, Transcribe 44,1 кГц стерео → 16 кГц моно, Interpret, скрытие PIN, опасные
`session_id`, `tools/journal.py`, `store: false`, срок хранения); `run.sh`/`stop.sh` с заглушками вместо
llama-server, сервиса и adb (только macOS).

`tools/stream_wav.py` — тестовый клиент потока (раздел 6, `--help`). `tools/bench.py` — замеры против запущенного
сервиса: `.venv/bin/python tools/bench.py [--url http://127.0.0.1:8085 --port 8085 --llm-port 8086] [--runs 3]`.

Замер 8 декабря 2026, M4 Pro 24 ГБ, `--runs 3`, медианы (на той же машине параллельно работал второй экземпляр
сервиса, так что это скорее верхняя оценка):

| Фраза | Финал ASR | После очистки | 1-й partial, мс | Интервал partial, мс | Final после stop, мс | RTF ASR | Конец по тишине, мс | Transcribe, мс | Interpret, мс |
|---|---|---|---|---|---|---|---|---|---|
| Ну это, покажи время автозапуска | Ну это покажи время автозапуска. | Покажи время автозапуска. | 822 | 229 | 118 | 0,39 | 5155 | 599 | 412 |
| Короче поставь время прогрева десять, нет, двадцать минут | Короче, поставь время прогрева: 10. Нет, 20 минут. | Поставь время прогрева 20 минут. | 681 | 233 | 91 | 0,36 | 5220 | 969 | 529 |
| Какая прошивка стоит | Какая прошивка стоит? | Какая прошивка стоит? | 829 | 158 | 141 | 0,44 | 5159 | 356 | 415 |
| Um, like, show me the turbo timer settings | Like, show me the turbo timer settings. | Show me the turbo timer settings. | 1337 | 192 | 78 | 0,39 | 5222 | 741 | 431 |

Память: сервис — phys_footprint 1675 МБ, llama-server — RSS 3989 МБ. Первый вызов Interpret после старта медленнее
(~2 с: прогрев LLM).

## 9. Если что-то не работает

| Симптом | Что делать |
|---|---|
| Модель не скачивается | Повторить `scripts/download_models.sh` — GGUF докачивается (`curl -C -`). Ошибка sha256 — удалить `models/llm/*.gguf` и скачать заново. GigaAM качается с CDN Сбера — проверить доступ к нему (VPN/прокси). Модели уже есть в другом месте — `--link-models` или `VOICE_MODELS_DIR`. |
| `Python 3.12 not found` | `brew install python@3.12` или `PYTHON=/путь/к/python3.12 scripts/setup.sh`. |
| MPS недоступен | В логе `ASR v4_rnnt loaded on cpu` — сервис работает на CPU, медленнее. Проверить: `.venv/bin/python -c "import torch; print(torch.backends.mps.is_available())"`. MPS есть только на Apple Silicon с macOS 12.3+ и arm64-Python (не под Rosetta). Принудительно — `VOICE_ASR_DEVICE=cpu`. |
| `port 8085 is already in use` | Уже запущен другой экземпляр: `./stop.sh` или `lsof -nP -iTCP:8085 -sTCP:LISTEN`. Либо другие порты: `VOICE_PORT=… LLM_PORT=…`. |
| Info `degraded`, Interpret — `processed_by: "fallback"` | LLM не отвечает: смотреть `logs/llama.log`. llama-server грузит 4,7 ГБ — на холодном диске дольше; `run.sh` ждёт до `VOICE_START_TIMEOUT` (180 с) и затем предупреждает. Не хватает памяти — `./run.sh --no-llm`. Причина отказа — поле `fallback_reason`. |
| `no llama-server` | `brew install llama.cpp` или `./run.sh --no-llm`. |
| Телефон не достучится по Wi‑Fi | Телефон и Mac в одной сети (гостевые и корпоративные Wi‑Fi часто изолируют клиентов); адрес — тот, что печатает `run.sh`; брандмауэр macOS должен пускать входящие для Python; сборка — debug (cleartext). Проверить с телефона в браузере `http://<IP>:8085/api/Voice/Info`. Надёжнее — USB и `adb reverse`. |
| WS отвечает 503 | ASR ещё грузится или сервис останавливается — подождать `Info` `ok`. |

## 10. Как это устроено

```
voicelocal/
  __main__.py   запуск: Settings из env → GigaAmEngine + Interpreter → FastAPI под uvicorn; первый сигнал — мягкая остановка
  config.py     все переменные окружения и пределы
  server.py     FastAPI: Info, Transcribe, Interpret, ws/transcribe; ошибки {code, message, request_id}; одно WS-соединение
  protocol.py   разбор и проверка сообщений протокола, коды ошибок
  session.py    одна фраза: кадры → VAD → GigaAM → partial / final
  vad.py        конец фразы (Silero или энергетический)
  asr.py        GigaAM: потоковое и файловое распознавание, один поток на модель
  manager.py    учёт фраз: busy, overloaded, продолжение после разрыва, повтор final
  cleanup.py    очистка через llama-server (промпт, few-shot, JSON-схема)
  numbers.py    извлечение чисел (цифры и слова, ru/en) и защита чисел
  journal.py    журнал фраз, запись звука, удаление старого
tools/          stream_wav.py, journal.py, bench.py
tests/          pytest; tests/fakes — заглушки сервиса и llama-server для run.sh
scripts/        setup.sh, download_models.sh, proc.sh (общие функции run.sh/stop.sh)
```

**Поток фразы (WS).** Клиент шлёт `start` → `manager` проверяет `busy`/`overloaded` до `ready` → сервер отвечает
`ready` → двоичные кадры (`uint32 BE seq` + PCM16 16 кГц моно) идут в очередь `session` → Silero VAD окнами по 32 мс
→ GigaAM порциями по `VOICE_ASR_STEP_MS` → `partial` (`rev` растёт, `stable_chars` — граница уже неизменных слов) →
по `stop` или по VAD — `final`. Все вызовы модели идут через один поток (`AsrWorker`). После разрыва фраза хранится
15 с, её продолжает `start` с тем же `session_id`; `final` хранится 60 с — повторный `start` получает `ready` и тот же
`final`. Interpret клиент вызывает отдельно, после `final`.

**Конец фразы** (`vad.py`) считается по часам звука, а не по настенным: `started` — речь ≥ 96 мс; `stopped` — пауза
≥ 600 мс; `silence` — после речи `silence_end_ms` тишины; `no_speech` — речи нет `no_speech_ms` (текст пустой);
`max_duration` — фраза длиннее `max_utterance_ms`. Нет ни кадров, ни ping `idle_timeout_ms` — `final` с
`end_reason: "idle_timeout"` и закрытие соединения.

**Очистка с защитой чисел** (`cleanup.py` + `numbers.py`). LLM получает системный промпт (убрать паразитов, повторы,
оставить исправленный вариант при самоисправлении, ничего не добавлять) и few-shot примеры; ответ ограничен
JSON-схемой. Затем проверка: числа извлекаются из цифр и слов («двести пятьдесят три» = 253); в результате не должно
быть чисел, которых не было на входе; число с входа может пропасть только при самоисправлении («нет», «вернее»,
«точнее», «то есть», "no", "I mean"… и затем число, которое осталось); пустой результат или заметно длиннее входа —
модель что-то добавила. При любом нарушении, ошибке или выключенной LLM — `cleaned_text = raw_text`,
`processed_by: "fallback"`, причина в `fallback_reason`.
