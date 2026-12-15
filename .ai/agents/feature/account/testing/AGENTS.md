# feature/account/testing

## Scope

Общие тестовые дублёры `feature/account` (пакет `ru.alarmtrade.specmp.feature.account.testing`). Код в `commonMain`, сборка — `specmp.kmp.library`; подключается **только** в тестовых source set'ах: `commonTest.dependencies { implementation(project(":feature:account:testing")) }` (Konsist `testing-modules-test-only`). Потребители — `feature/account-ui`, `feature/main`, `feature/support-chat`, `feature/community-maps`, `feature/tech-requests`.

## Состав

- `FakeAccountRepository(profile)` — ответы `profile`/`contactsResult`/`passwordResult`/`deleteResult`/`avatarResult`, падение `profileCrash`, `profileGate` (пока не завершён — чтение профиля ждёт), `gate` (пока не завершён — правки, пароль и удаление ждут), записи `contactUpdates`/`passwordChanges`/`uploadedAvatars`/`deletions`/`profileCalls`; успешные правка контактов и загрузка аватара шлют профиль в `profileUpdates`. `testAccountProfile` — профиль по умолчанию.

## Rules

- Сама `feature/account` модуль не подключает (цикл через тестовую конфигурацию).
- Подробно: `docs/patterns.md` → «Тестовые дублёры».
