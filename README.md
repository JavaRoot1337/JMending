# JMending

Anti-farm Mending rebalance for Paper and Folia SMP servers. Experience from AFK farms still gives levels, while item durability repair rewards live gameplay.

## Features

- Source-aware mending multipliers (`SPAWNER`, `FURNACE`, `VILLAGER_TRADE`, `FISHING`, `EXP_BOTTLE`, `TRIAL_SPAWNER`, `RAID`, bosses).
- Crowd density check and chunk heat map (`chunk-heat`) to detect funnel farms such as Enderman grinders.
- Personal and global fatigue with linear recovery and persistent SQLite (WAL) or MySQL/MariaDB storage.
- Experience orb merge protection (`WEIGHTED` or `MIN` strategy).
- Fractional repair accumulator so small orbs never round down to zero repair.
- Anvil overhaul preventing `Too Expensive!` on material repairs plus optional PDC-tagged Repair Core catalyst drops from bosses, raids, and Trial Chambers/Ancient City/Bastion loot.
- Optional villager Mending trade mode (`KEEP`, `RARE`, `REMOVE`).
- Full Folia support, Paper Brigadier commands, and optional PlaceholderAPI expansion.

## Commands & Permissions

| Command | Permission | Description |
| --- | --- | --- |
| `/jmend` (alias `/mend`) | `jmending.use` | Show current repair multipliers and recent fatigue |
| `/jmend top` | `jmending.admin` | Show globally fatigued sources |
| `/jmend reset <player\|all> [source]` | `jmending.admin` | Reset player or global fatigue |
| `/jmend give <player> [amount]` | `jmending.admin` | Give Repair Core catalyst items |
| `/jmend reload` | `jmending.admin` | Reload `config.yml` and `messages.yml` |

Bypass permission: `jmending.bypass` (default `false`).

## Placeholders (PlaceholderAPI)

- `%jmending_last_mult%` - last mending multiplier percentage
- `%jmending_fatigue_<source>%` - player fatigue percentage for source key
- `%jmending_global_<source>%` - global fatigue percentage for source key

## Requirements

- Paper or Folia `26.2`
- Java `25+`

[Русская документация](READMERU.md)
