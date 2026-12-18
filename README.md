# UCUCraft Utils

Server rules for PvP, combat tagging, item limits, and optional Simple Voice Chat integration, plus the
tab list: TPS and your ping under it, and each player's ping beside their name (`tab-list` in `config.yml`).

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
