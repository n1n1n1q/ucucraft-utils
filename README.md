# UCUCraft Utils

Server rules for PvP, combat tagging, item limits, and optional Simple Voice Chat integration, plus the
tab list: TPS and your ping under it, and one entry per player (`tab-list` in `config.yml`).

## Tab list

Each entry reads `[Country] Name ☾ 42 ms`. With [Countries](https://github.com/ucucraft/ucucraft-countries) installed, the tag is the player's country, the name takes the colour of their social rating tier (dark red for Hostile up to gold for Revered, set by `rating.tiers` in the Countries config), and ☾ marks a player Countries counts as away (`raid.afk.minutes` there, 5 by default; turning the view, chatting, commands and building reset it). Without Countries the entry is the plain name and ping. `countries: false` drops the Countries parts and `ping-in-names: false` the ping. The text is under `tab-list` in `lang/<locale>.yml`; servers updated from an older build keep their language file, so the new `player`, `country` and `afk` keys are added and the old `name` key is no longer used.

Targets Paper 26.4 and Java 25. Build from this checkout with `sh gradlew build`.

## Commands

| Command | Who | Effect |
|---|---|---|
| `/utils` or `/utils help` | everyone | List the commands you can use |
| `/utils pvp <add\|remove\|list> [player]` | everyone | Your PvP whitelist. Hits between two players who added each other do not start combat tagging |
| `/utils combat <player> [seconds]` | admin | Combat-tag a player, for testing |
| `/utils reload` | admin | Reload the configuration, modules and language |

## Permissions

| Permission | Default | Grants |
|---|---|---|
| `ucucraft.utils.use` | true | `/utils help`, `/utils pvp` |
| `ucucraft.utils.admin` | op | `/utils combat`, `/utils reload` |
| `ucucraft.utils.totem-limit.bypass` | false | No totem limit. Not granted to operators |

## Messages

Chat messages use the `[Server]` prefix in white (`[Сервер]` in Ukrainian). The combat tag countdown and respawn protection show in the action bar and mark it for the [Weather season line](https://github.com/ucucraft/ucucraft-map/blob/main/CONVENTIONS.md#sharing-the-action-bar). Everything else follows the [plugin conventions](https://github.com/ucucraft/ucucraft-map/blob/main/CONVENTIONS.md). `lang/en.yml` and `lang/uk.yml` hold the text; pick one with `language` in `config.yml`. New keys are added to an existing file on startup and edited values are kept.

[Server modules](src/main/java/com/ucucraft/utils/modules)
