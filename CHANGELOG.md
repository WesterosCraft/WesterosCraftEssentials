# Changelog

Entries for 1.4.9 and older were written later, from the Modrinth release notes and the git history. Some version numbers were skipped.

## 1.5.3+mc1.21.1 (2027-01-02)

### Fixed

- Auto-restore now covers WesterosBlocks' half, tall and big doors, under `allDoors` or by ID in `doors`.
- `protectFromAdventurePlayers` now also stops adventure-mode players using items on mobs (shearing, dyeing, feeding, naming, leashing), taking an allay's item, placing boats and lily pads, throwing eggs, and changing blocks with arrows or thrown items.
- Auto-restore ignores clicks on iron doors and iron trapdoors. Before, a guest's click made a door that redstone opened afterwards shut again.
- With `rankTeams` on, spectators and invisible players no longer show to players of the same rank.
- Turning `rankTeams` off with `/wce reload` removes the badges within 2 seconds. Before, they stayed until each player left.
- Mistakes inside `rankTeams` in the main config are reported like those in the rest of the file.
- `forceAdventureMode` no longer takes creative mode away on a teleport within the same world, only on a world change.
- `/hat` with nothing in hand says what it did, or asks you to hold an item.
- With `disableHunger` on, the hunger bar no longer flickers.

## 1.5.2+mc1.21.1 (2026-12-26)

### Fixed

- `protectFromAdventurePlayers` now also stops adventure-mode players changing blocks by right-clicking: emptying flower pots, picking berries, putting out candles, moving dragon eggs, tuning note blocks, and using a held item on cauldrons, beehives, campfires, pumpkins and similar blocks.

## 1.5.1+mc1.21.1 (2026-12-23)

### Fixed

- Changing world no longer creates a stray chunk in the new world at the place where the player stood in the old one. These appeared far outside the borders.

## 1.5.0+mc1.21.1 (2026-12-19)

### Added

- `rankTeams`: name tags and the player list show each player's LuckPerms rank badge, and the player list sorts by rank. Off by default.
- `mentionPing`: a player hears a sound when their name is in a chat message. Off by default.
- The rank badge font (`westeroscraft:ranks`, the font `rankTeams` uses by default) is now in the mod, so players see the badges without a resource pack.

### Changed

- The GitHub build workflow is gone, so nothing runs on GitHub. Build and test locally with `./gradlew build` before pushing.

## 1.4.16+mc1.21.1 (2026-12-13)

### Changed

- Version numbers now end with the Minecraft version, like `1.4.16+mc1.21.1`.
- The license is now Apache 2.0. Versions up to 1.4.15 were published in this repository under CC0 1.0.
- The log message for an updated config file now also mentions corrected names.

## 1.4.15 (2026-12-13)

### Added

- Misspelled or misplaced settings are reported in the server log and by `/wce reload`, with the likely right name. This also covers field names in `item-restrictions.json`.
- Capital letters in setting names no longer matter, in either config file. `alldoors` works the same as `allDoors`, and the main config is corrected to the usual spelling.
- Names starting with `_` are never reported, so they can be used for notes.

### Fixed

- Settings the mod doesn't recognise are no longer deleted from the main config at startup.
- The main config is only rewritten when a setting is missing from it, so comments in a complete file are kept.
- A true/false setting with any other value now uses its default and is reported. Before, text such as `"yes"` counted as false.

## 1.4.14 (2026-12-13)

### Before you update

- The three new settings are on by default, including when they are missing from an existing config.

### Added

- `disableRandomTicks` treats the `randomTickSpeed` game rule as 0 in every world. This stops all growth and decay, and also snow building up, water freezing, farmland drying, copper oxidizing and amethyst growing.
- `disableCoralDeath` stops coral dying out of water.
- `disableEggHatching` stops turtle eggs, sniffer eggs and frogspawn hatching.

## 1.4.13 (2026-12-13)

### Fixed

- Using a denied item on an empty flower pot, lectern, chiseled bookshelf or decorated pot now shows the denial message. Before, there was no message and the item looked used up on the player's screen.

## 1.4.12 (2026-12-13)

### Before you update

- `protectFromAdventurePlayers` is on by default, including when it is missing from an existing config. It applies to everyone in adventure mode, including staff.
- A rule with neither `denied_groups` nor `denied_permissions` is now skipped and reported. Before, it denied everyone.

### Added

- `protectFromAdventurePlayers` stops adventure-mode players taking armor from armor stands, hurting mobs, breaking armor stands, vehicles, leads and end crystals, trampling turtle eggs, or using items with `can_break` or `can_place_on` data.
- LuckPerms permissions for item restrictions: `wcessentials.restrictions.bypass`, `wcessentials.restrictions.bypass.<name>`, and the rule fields `denied_permissions` and `allowed_permissions`.
- Rule field `name`, used in the log and in the bypass permission.
- `right_click` mode, which covers both `use` and `interact`.
- Mistakes in `item-restrictions.json`, such as unknown IDs, modes or groups, are written to the server log and shown on `/wce reload`.
- A warning in the log when auto-restore is enabled but no blocks are selected.

### Changed

- Denial messages appear above the hotbar instead of in chat.
- Only a denied item's own action is blocked, so players holding one can still open doors, press buttons and mount horses.
- `container_menu` rules now cover ender chests and container entities, such as chest minecarts and chest boats. Placing a block against a container while sneaking is no longer blocked.
- IDs without a namespace mean `minecraft:`.
- Group names in rules match in any case.

## 1.4.11 (2026-12-13)

### Added

- `/ptime set night`.

### Changed

- `/wce reload` also reloads the main config.

### Fixed

- An invalid config file no longer crashes the server at startup, and the settings already in use are kept.
- Auto-restore treats both halves of a door as one, and plays sounds for gates and trapdoors.
- Item restrictions in `use` mode cover right-clicking entities.
- `blockHangingItemChanges` protects paintings.
- `disableFluidTicking` stops flow caused by neighbouring blocks, and stops lava starting fires.
- `vineSurviveAny` and `bambooSurviveAny` allow placement without support.

## 1.4.10 (2026-12-13)

### Changed

- Built with Fabric Loader 0.20.1, Fabric API 0.116.19 and LuckPerms API 5.5. The minimum Fabric Loader is still 0.18.4.

## 1.4.9 (2026-07-15)

### Added

- `/hat`, for operators and players with the `westeroscraft.hat` permission.
- `disableSaplingGrowth`, `disableSweetBerryGrowth`, `disableCocoaGrowth`, `disableChorusGrowth` and `disablePitcherCropGrowth`.

### Changed

- Config files moved to `config/westeros-essentials/`.

## 1.4.8 (2026-06-06)

### Added

- `container_menu_except`, which exempts blocks from a `container_menu` rule.

### Removed

- `/nv`. Gamma Utils does the same job.

## 1.4.7 (2026-05-29)

### Added

- Item restrictions cover breaking paintings.

## 1.4.6 (2026-05-03)

- Version bump only.

## 1.4.4 (2026-04-16)

### Added

- `/wce reload`.
- `blocks` and `container_menu` rules, which stop players right-clicking chosen blocks or opening containers.

### Fixed

- Item restrictions not blocking items.

## 1.3 (2026-04-14)

### Fixed

- Item restrictions, which were first added the day before.

## 1.2.0 (2026-03-14)

Not released on Modrinth.

### Added

- `disableItemDrops`, which deletes items that players drop.

## 1.1.0 (2026-02-08)

### Added

- More block behaviour settings, ported from the Minecraft 1.18 mod.
- The README.

## 1.0.0 (2026-02-07)

- First release, with settings for plant growth, falling blocks and more, and the `/ptime`, `/pweather` and `/nv` commands.
