# JMending

Плагин для SMP-серверов на Paper и Folia, который убирает халявную починку с AFK-ферм и переносит ремонт снаряжения в живое выживание. Уровни опыта с ферм продолжают качаться, а восстановление прочности зависит от источника и усталости.

## Возможности

- Множители починки по источнику опыта (`SPAWNER`, `FURNACE`, `VILLAGER_TRADE`, `FISHING`, `EXP_BOTTLE`, `TRIAL_SPAWNER`, `RAID`, боссы).
- Проверка толпы и тепловая карта чанка (`chunk-heat`) для отлова медленных воронок вроде ферм эндерменов.
- Персональная и глобальная усталость с линейным восстановлением и сохранением в SQLite (WAL) или MySQL/MariaDB.
- Защита от склейки сфер опыта (`WEIGHTED` или `MIN`).
- Аккумулятор дробного ремонта, чтобы мелкие сферы не округлялись в ноль.
- Переработка наковальни без `Too Expensive!` при ремонте материалом и опциональное Ядро починки (PDC-метка), падающее с боссов, рейдов и сундуков Trial Chambers / Ancient City / Bastion.
- Опциональный нерф книги Починки у библиотекарей (`KEEP`, `RARE`, `REMOVE`).
- Полная поддержка Folia, команды на Paper Brigadier и опциональный PlaceholderAPI.

## Команды и права

| Команда | Право | Описание |
| --- | --- | --- |
| `/jmend` (алиас `/mend`) | `jmending.use` | Текущие проценты починки и усталости игрока |
| `/jmend top` | `jmending.admin` | Топ выжженных источников на сервере |
| `/jmend reset <player\|all> [source]` | `jmending.admin` | Сброс усталости |
| `/jmend give <player> [amount]` | `jmending.admin` | Выдать Ядро починки |
| `/jmend reload` | `jmending.admin` | Перезагрузка `config.yml` и `messages.yml` |

Обход механики: `jmending.bypass` (по умолчанию `false`).

## Плейсхолдеры (PlaceholderAPI)

- `%jmending_last_mult%` - процент последнего срабатывания починки
- `%jmending_fatigue_<source>%` - процент игрока по источнику
- `%jmending_global_<source>%` - глобальный процент по источнику

## Требования

- Paper или Folia `26.2`
- Java `25+`

[English documentation](README.md)
