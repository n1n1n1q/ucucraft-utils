# UCUCraft Utils agent guide

Start with `UcucraftUtils`, `src/main/resources/config.yml` and the classes under `modules`. Keep global combat and item rules here. Country permissions and equipment milestones belong in Countries.

[Server modules](src/main/java/com/ucucraft/utils/modules) · [Plugin conventions](https://github.com/ucucraft/ucucraft-map/blob/main/CONVENTIONS.md) · [Workspace map](https://github.com/ucucraft/ucucraft-map/blob/main/WORKSPACE_MAP.md)

Build from this checkout with Java 25 and `sh gradlew build`.

- Known bugs and what is still to test live in [TESTING.md](TESTING.md), one GitHub issue per entry. Add an entry when you find a bug or leave something untested, then run `scripts/sync_issues.py` from ucucraft/.github to open its issue.
