# Testing and known bugs

This file feeds the repo's GitHub issues. Each `###` entry under **Known bugs** becomes a Bug issue, and each one under **To test** a Testing issue. After adding entries, run `python3 scripts/sync_issues.py <path to this checkout>` from [ucucraft/.github](https://github.com/ucucraft/.github). It opens the missing issues and writes their numbers after the headings. When an issue is closed, remove its entry.

## Known bugs

No known bugs.

## To test

### PvP whitelist and combat tagging · #5

**Kind:** Needs testing · **Environment:** scratch Paper 26.4 server, two real clients

- [ ] Hits between two players who added each other with `/utils pvp add` don't start combat tagging
- [ ] A one-sided entry still tags
- [ ] The combat tag countdown in the action bar; logging out while tagged is handled as configured
- [ ] `/utils combat <player> [seconds]` as admin

### Item limits and respawn protection · #6

**Kind:** Needs testing

- [ ] The totem limit applies, and `ucucraft.utils.totem-limit.bypass` lifts it (operators don't get it automatically)
- [ ] Respawn protection shows in the action bar and ends as configured

### Simple Voice Chat integration · #7

**Kind:** Needs testing · **Environment:** with Simple Voice Chat and two clients that have the mod

- [ ] The voice features from `config.yml` work, and the plugin starts cleanly without Simple Voice Chat

### Tab list with Countries on the live server · #8

**Kind:** Needs testing · **Environment:** live server with Countries, then a server without Countries

Checked locally with two clients: country tag, Revered gold and Hostile dark red names, ☾ after a minute idle and gone after a chat line.

- [ ] Names change colour when a rating crosses a tier, within a few seconds
- [ ] Leaving or joining a country updates the tag
- [ ] Without Countries the entries are plain names with ping, and nothing is logged
- [ ] A tab-list plugin such as TAB, if one is ever installed, does not fight these names
