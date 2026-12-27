# PiBackRemake

[![Paper](https://img.shields.io/badge/Paper-1.21-2f6fb3?style=flat-square)](https://papermc.io/)
![Minecraft](https://img.shields.io/badge/Minecraft-1.21-3fa34d?style=flat-square)
![Java](https://img.shields.io/badge/Java-21-orange?style=flat-square)
![Version](https://img.shields.io/badge/version-1.3.0-blue?style=flat-square)

Плагин возврата инвентаря после смерти через удобное меню. Он сохраняет записи о смертях, даёт администратору вернуть предметы полностью или частично, телепортирует к месту смерти и умеет чистить старые записи. Хранилище — SQLite или память.

[Скачать последний релиз](https://github.com/InkVortexOff/PiBackRemake/releases/latest) · [Все релизы](https://github.com/InkVortexOff/PiBackRemake/releases) · [Сообщить о проблеме](https://github.com/InkVortexOff/PiBackRemake/issues)

## Возможности

- **Записи о смертях** — сохраняются инвентарь и координаты момента смерти.
- **Полный и частичный возврат** — вернуть весь инвентарь или отдельные предметы.
- **Выбор цели** — администратор может работать с записями любого игрока.
- **Телепорт к месту смерти** — если разрешено в конфиге.
- **Хранилище на выбор** — `sqlite` (файл `deaths.db`) или `memory`.
- **Лимиты и автоочистка** — до 1000 записей на игрока, удаление записей старше N дней.
- **Экспорт базы** — выгрузка снимка БД (внешняя отправка по умолчанию выключена).
- **Уведомления и звуки** — оповещения игроку и администраторам, звуки меню.

## Команды

| Команда | Описание |
| --- | --- |
| `/piback` | Открыть своё меню возврата (алиасы: `pb`, `pib`) |
| `/piback <игрок>` | Открыть меню записей игрока |
| `/piback help` | Справка |
| `/piback stats` | Записи по игрокам |
| `/piback wipe [all\|<игрок>\|picked [игрок]]` | Очистка записей |
| `/piback database <status\|weight\|vacuum\|export\|open\|closed>` | Управление базой данных |
| `/piback reload` | Перезагрузка конфигурации |

## Права

| Право | Назначение |
| --- | --- |
| `piback.use` | Открыть собственное меню возврата |
| `piback.view` | Просматривать записи других игроков |
| `piback.restore` | Полный возврат инвентаря |
| `piback.restore.partial` | Частичный возврат предметов |
| `piback.teleport` | Телепорт к месту смерти |
| `piback.clear` | Удалять записи о смертях |
| `piback.wipe` | Массовая очистка записей |
| `piback.stats` | Статистика записей |
| `piback.database` | Управление БД |
| `piback.reload` | Перезагрузка конфигурации |
| `piback.notify` | Уведомления о смертях игроков |
| `piback.admin` | Все права PiBackRemake |

## Установка

1. Скачайте `PiBackRemake-1.3.0.jar` со страницы релизов.
2. Положите jar в папку `plugins/` сервера Paper.
3. Установите библиотеку [PiLib](https://github.com/InkVortexOff/PiLib).
4. Запустите сервер. Конфигурация — в `plugins/PiBackRemake/config.yml`, база — `deaths.db`.

## Конфигурация

```yaml
storage:
  mode: sqlite
  file: deaths.db

limits:
  max-records-per-player: 1000

restore:
  require-empty-inventory: true
  allow-partial-restore: true
  allow-teleport: true
  allow-clear-record: true
  allow-choose-target: true
  pending-return-on-join: true
```

## Сборка из исходников

```bash
mvn clean package
```

Готовый jar появится в `target/PiBackRemake-1.3.0.jar`. Перед сборкой установите `pi-lib` (`mvn install`).

## Автор

Разработано студией **InkVortexOff** — автор **f1xal**.

## Лицензия

MIT — см. файл [LICENSE](LICENSE).
