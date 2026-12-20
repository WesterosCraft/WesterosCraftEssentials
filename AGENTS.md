# AGENTS.md

Guidance for AI coding agents (and humans) working in this repository.
`CLAUDE.md` imports this file and adds the architecture notes for Claude Code.

## What this is

WesterosCraftEssentials is the WesterosCraft server's utility mod. It keeps a
creative build world static (mixins that stop ice and snow melt, leaf decay,
crop and plant growth, fluid flow, falling blocks, TNT and more, each with a
config switch), adds per-player `/ptime` and `/pweather`, `/hat`, guest
protections (forced adventure mode, item restriction rules, doors and gates
that reset after a guest uses them) and `/wce reload`. Mod id
`westeroscraftessentials`; runs on client and server.

How it works, in short (details in `CLAUDE.md` and `README.md`):

- Each behaviour is a mixin in `src/main/java/westeroscraft/mixin/`,
  registered in `westeroscraft-essentials.mixins.json`, and gated by a field
  in `config/WesterosCraftConfig.java`
  (`config/westeros-essentials/westeroscraft-essentials.json`).
- Item restrictions: `restriction/ItemRestrictionManager` reads
  `config/westeros-essentials/item-restrictions.json`.
- Permissions go through LuckPerms when it is installed
  (`LuckPermsIntegration`), for example `wcessentials.autorestore`,
  `wcessentials.forceadventuremode`, `wcessentials.restrictions.bypass` and
  `westeroscraft.hat`. Without LuckPerms these checks fail closed; commands
  such as `/hat` fall back to operator level 2.
- Website link (`westeroscraft.web`): server-only, off without
  `config/westeros-essentials/website.json`. Signs requests the same way as
  the website's `src/server/mc-link/signature.ts` (the minecraft-server-link ADR in
  westeroscraft-tanstack); `SignerTest` holds a shared fixed vector, so a
  change on one side must change both.
- Mojang mappings. Version: `mod_version` in `gradle.properties`.

## Docs and links

Read these before changing behaviour:

- `README.md` in this repo: commands, every config option, auto-restore,
  adventure mode and item restriction rules.
- `CHANGELOG.md` in this repo: what changed in each version.
- Player and server-owner page on WesterosCraft:
  https://westeroscraft.com/docs/modpack/westerosessentials
  (it gives the config path as `config/westeroscraft-essentials.json`; the
  code uses `config/westeros-essentials/westeroscraft-essentials.json`)
- Modrinth: https://modrinth.com/mod/westeroscraftessentials
- LuckPerms docs and API: https://luckperms.net/wiki/Home,
  https://luckperms.net/wiki/Developer-API
- Fabric docs for 1.21.1 (mixins, events): https://docs.fabricmc.net/1.21.1/develop/

There is no GitHub wiki for this repo.

## Working rules

- Work on branch `fabric-1.21.1` of
  github.com/WesterosCraft/WesterosCraftEssentials (`origin`). Ask Jacob
  before pushing.
- Don't bump the version until Jacob says to release this mod. Until then,
  keep working on the same unreleased version and add to its `CHANGELOG.md`
  entry. The next version is the one right after the last released version.
  Never reuse a released version.
- Versions are semantic, with the Minecraft version on the end, like
  `1.4.16+mc1.21.1`. Major: breaks worlds or configs. Minor: new features,
  blocks or settings. Patch: fixes, dependency bumps, license or metadata.
  Beta or release is set by the Modrinth channel, never in the number.
- Test on the local dev server before any release.
- When you add a config option, add it to the README table too.
