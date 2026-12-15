# tools/voice-test-backend

- Область: локальный тестовый бэкенд голоса на Python (FastAPI + GigaAM-v4 + Silero VAD + T-lite через `llama-server`) — эталонная реализация контракта «Ассистент 2.0» (методы 1–4, Interpret — только очистка) для проверки приложения без настоящего бэкенда. Не часть приложения и не продакшен. Руководство — `tools/voice-test-backend/docs/guide.md`, контракт — `tools/voice-test-backend/docs/api-contract.html`, отличия от контракта — `tools/voice-test-backend/docs/contract-deviations.md`.
- Gradle каталог не видит: ни сборка, ни `scriptTest`, ни Spotless/detekt/CPD его не касаются; Python в цепочку проверок Gradle не добавлять. Проверка после правок — `.venv/bin/python -m pytest -q` из этого каталога (моделей не нужно); поведение с моделями — `./run.sh` и `tools/stream_wav.py`.
- Пути в скриптах — только относительно каталога (`cd "$(dirname "$0")"`): клон может лежать где угодно. Модели — `models/` или `VOICE_MODELS_DIR`; `scripts/setup.sh --link-models <dir>` переиспользует уже скачанные (симлинк).
- Не коммитить: `models/` (5+ ГБ), `.venv/`, `logs/` (журнал фраз и записи голоса — персональные данные). Всё в `.gitignore` каталога.
- Новая переменная окружения — в `voicelocal/config.py` (или `run.sh`) и в таблицу раздела 4 руководства; изменение поведения относительно контракта — пункт в `tools/voice-test-backend/docs/contract-deviations.md`.
- Клиент приложения к этому сервису — `composeApp` `assistant/devvoice` (только debug Android/desktop), выбор сервера — «Настройки → Сервер голоса» (`feature/app-settings`).
