# WesterosCraftEssentials

Server utilities for the [WesterosCraft](https://westeroscraft.com) creative server: it keeps the world from changing on its own (no melting, decay, growth or spreading), protects the build from guests, and adds personal time and weather. Minecraft 1.21.1, Fabric.

- Download: [Modrinth](https://modrinth.com/mod/westeroscraftessentials)
- Player guide: [westeroscraft.com/docs/modpack/westerosessentials](https://westeroscraft.com/docs/modpack/westerosessentials)
- Agent and contributor notes: [AGENTS.md](AGENTS.md)


What changed in each version is in the [changelog](CHANGELOG.md).

## Features
A `/ptime` command to allow players to set their own time without affecting the server's time, see [Personal time and weather](#personal-time-and-weather)

A `/pweather` command to allow players to set their own weather without affecting the server's weather

`/wc verify CODE` links a player's Minecraft name to their westeroscraft.com account, see [Website link](#website-link)

A /hat command to wear the held item (permission level 2, or the LuckPerms permission `westeroscraft.hat`)

Doors, gates and trapdoors that reset themselves after a guest opens or closes them, see [Auto-restore](#auto-restore)

Adventure mode for guests, see [Adventure mode](#adventure-mode)

`/wce reload` (permission level 2) reloads the main config and the item restriction rules without a restart. If a file is invalid, the settings already in use are kept. Turning off the bamboo, crop, leaf, nether wart, plant or fluid growth options this way only takes full effect after a restart.

A large array of mixins to keep the world from changing. Each has a setting in `config/westeros-essentials/westeroscraft-essentials.json`, which is created on first run:

| Config                    | Default | Notes                                                                      |
|---------------------------|---------|----------------------------------------------------------------------------|
| disableRandomTicks        | true    | Stops random ticks, the cause of most natural changes, see [Random ticks](#random-ticks) |
| disableCoralDeath         | true    | Stops coral dying out of water                                             |
| disableEggHatching        | true    | Stops turtle eggs, sniffer eggs and frogspawn hatching                     |
| disableIceMelt            | true    | Disables ice melting, including the ice made by Frost Walker boots         |
| disableSnowMelt           | true    | Disables snow melt                                                         |
| snowLayerSurviveAny       | true    | Allows snow layers to be placed in places ordinarily not allowed           |
| doPreventLeafDecay        | true    | Prevents leaf decay                                                        |
| disableCropGrowth         | true    | Prevents crop growth                                                       |
| cropSurviveAny            | true    | Allows crops to be placed in places ordinarily not allowed                 |
| disableBambooSpread       | true    | Prevents bamboo spread                                                     |
| bambooSurviveAny          | true    | Allows bamboo to be placed in places ordinarily not allowed                |
| disableGrassSpread        | true    | Prevents grass and mycelium from spreading, or dying when covered          |
| disableFluidTicking       | true    | Prevents water and lava from spreading, and lava from starting fires       |
| blockWitherSpawn          | true    | Prevents wither spawning                                                   |
| disableMushroomGrowFade   | true    | Prevents mushroom growth                                                   |
| mushroomSurviveAny        | true    | Allows mushrooms to be placed in places ordinarily not allowed             |
| forceAdventureMode        | true    | Puts guests in adventure mode, see [Adventure mode](#adventure-mode)       |
| protectFromAdventurePlayers | true  | Stops adventure-mode players changing the world, see [Adventure mode](#adventure-mode) |
| disableCactusGrowth       | true    | Prevents Cactus growth                                                     |
| cactusSurviveAny          | true    | Allows cactus to be placed in places ordinarily not allowed                |
| disableFallingBlocks      | true    | Prevents blocks such as sand and gravel from experiencing gravity          |
| disableFarmStomping       | true    | Stops farmland turning back into dirt, from trampling or drying out        |
| disableHunger             | true    | Disables hunger                                                            |
| disablePlantGrowFade      | true    | Prevents kelp, cave vines, weeping vines and twisting vines from growing   |
| blockHangingItemChanges   | true    | Only creative players can break paintings, or break or change item frames   |
| disableTNTExplode         | true    | Disables TNT explosions. TNT that is lit still disappears                  |
| disableNetherWartGrowFade | true    | Prevents nether wart growth                                                |
| disableStemGrowFade       | true    | Prevents stem growth                                                       |
| disableSugarCaneGrowFade  | true    | Prevents sugar cane growth                                                 |
| sugarCaneSurviveAny       | true    | Allows sugar cane to be placed in places ordinarily not allowed            |
| disableVineGrowFade       | true    | Prevents Vine growth                                                       |
| vineSurviveAny            | true    | Allows vines to be placed in places ordinarily not allowed                 |
| disableDripstoneTransfer  | true    | Prevents dripstone from drying mud and lava farming                        |
| disableSaplingGrowth      | true    | Prevents saplings from growing (bonemeal still works)                      |
| disableSweetBerryGrowth   | true    | Prevents sweet berry bush growth                                           |
| disableCocoaGrowth        | true    | Prevents cocoa growth                                                      |
| disableChorusGrowth       | true    | Prevents chorus flower growth                                              |
| disablePitcherCropGrowth  | true    | Prevents pitcher crop growth                                               |
| disableItemDrops          | true    | Deletes items that players drop, including on death without keepInventory  |
| rankTeams.enabled         | false   | Name tags and player list show the LuckPerms rank, see [Rank name tags](#rank-name-tags) |
| mentionPing               | false   | Plays a sound to a player whose name is in a chat message                  |

### Mistakes in the config

Capital letters in setting names don't matter, so `alldoors` works the same as `allDoors`.

If a setting is misspelled or in the wrong place, it stays in the file and does nothing. The server log names it and suggests the right name at startup, and `/wce reload` shows the same message. A true/false setting with any other value uses its default and is reported too. The same check covers field names in `item-restrictions.json`.

Settings missing from the file are added to it with their defaults. Names starting with `_` are never reported, so you can use them for notes.

### Random ticks

Minecraft makes most natural changes through random ticks, which the game rule `randomTickSpeed` controls for each world. `disableRandomTicks` treats that rule as 0 in every world, whatever it is set to. It covers every block, including blocks from other mods. The plant growth settings above only matter if you turn it off.

Bonemeal still works, and so do changes caused by players or redstone.

### Stray chunks after a world change

Minecraft remembers the block a player stands on, even after they change world, and creates a chunk at that position in the new world. The mod clears it on every world change, so these chunks no longer appear. There is no setting for this.

## Personal time and weather

These commands run on the player's own client, so the mod has to be installed there. They need no permission.

| Command | Effect |
|---|---|
| `/ptime set <time>` | Sets your time to `sunrise`, `day`, `morning`, `noon`, `afternoon`, `sunset`, `night`, `midnight` or a number of ticks |
| `/ptime setrelative ahead <time>` | Moves your time forward |
| `/ptime setrelative behind <time>` | Moves your time back |
| `/ptime reset` | Goes back to the server's time |
| `/pweather <weather>` | Sets your weather to `clear`, `rain` or `thunder` |
| `/pweather reset` | Goes back to the server's weather |

## Auto-restore

When a player with the LuckPerms permission `wcessentials.autorestore` opens or closes a door, gate or trapdoor, it goes back to its original state after a delay. Changes made in creative mode are permanent. It does nothing without LuckPerms.

No blocks are selected by default, so it has no effect until you choose some under `autoRestore` in `config/westeros-essentials/westeroscraft-essentials.json`:

| Field | Default | Description |
|---|---|---|
| `enabled` | `true` | Turns the feature on |
| `delaySeconds` | `30` | Seconds before a block is reset. Using it again restarts the delay |
| `permission` | `wcessentials.autorestore` | Permission whose holders' changes are reset |
| `allDoors`, `allGates`, `allTrapDoors` | `false` | Applies to every block of that type |
| `doors`, `gates`, `trapDoors` | `[]` | Block IDs to apply to, if not all of them |

## Adventure mode

With `forceAdventureMode` on, players with the LuckPerms permission `wcessentials.forceadventuremode` are put in adventure mode when they join. When they change dimension, they are put back in adventure mode if they are in creative.

With `protectFromAdventurePlayers` on, players in adventure mode can't:

- take or swap armor on armor stands
- hurt mobs, or break armor stands, vehicles, leads and end crystals, including with projectiles
- trample turtle eggs, on foot or while riding
- break or place blocks using items with `can_break` or `can_place_on` data
- change a block with the item they hold, such as filling a cauldron, planting a flower pot, shearing a pumpkin or beehive, or putting food on a campfire. The click counts as empty-handed instead, so doors and levers still work
- empty flower pots, composters, jukeboxes and chiseled bookshelves, pick berries, put out candles, eat cake, tune note blocks, use respawn anchors or move dragon eggs

This applies to everyone in adventure mode, including staff, and doesn't need LuckPerms. Riding and fighting other players still work.

## Rank name tags

With `rankTeams.enabled` on, every online player is put in a scoreboard team for their LuckPerms primary group. This needs LuckPerms; without it nothing happens.

- The name tag shows the group's `badge` meta value in front of the name, drawn in the font `rankTeams.badgeFont` (default `westeroscraft:ranks`, from the resource pack). Set it with `lp group <group> meta set badge "<character>"`.
- The player list sorts by group weight, highest first. Teams are named `wcr<9999 - weight>_<group>`, because the client sorts by team name.
- `rankTeams.nameColor` is the name colour on the name tag: one of the 16 Minecraft colour names (default `white`). Name tags can't use other colours.
- Players already in a team that isn't one of these are left alone. The teams are updated every 2 seconds and when a player joins, and a player is taken out of their team when they leave.

```json
"rankTeams": { "enabled": true, "badgeFont": "westeroscraft:ranks", "nameColor": "white" },
"mentionPing": true
```

`mentionPing` matches whole online player names in chat, with or without `@` and with any capitals. The sender doesn't hear their own ping. The highlight in chat comes from StyledChat (`parse_mentions`), not from this mod.

## Item Restrictions

Item restrictions allow server admins to prevent specific players from using items, right-clicking blocks or opening containers. Rules are defined in `config/westeros-essentials/item-restrictions.json`, which is created automatically on first run with two inactive example rules.

Restrictions are checked server-side only. The file can be reloaded at runtime without a server restart using `/wce reload` or `/reload`. If the file is invalid, the rules already in use are kept and the problem is written to the server log.

Mistakes in a valid file, such as an item ID or LuckPerms group that doesn't exist, are written to the server log whenever the file is loaded, and shown to whoever runs `/wce reload`. Everything else in the file still applies.

### LuckPerms integration

Group membership is resolved via LuckPerms. LuckPerms is an optional dependency — if it is not installed, only rules with `denied_groups: ["*"]` (wildcard) take effect, and the others are reported in the log.

A player also counts as being in every group their own group inherits. If builders inherit `default`, then `denied_groups: ["default"]` denies builders too, unless `builder` is in `allowed_groups`.

| Permission | Effect |
|---|---|
| `wcessentials.restrictions.bypass` | Exempt from every rule |
| `wcessentials.restrictions.bypass.<name>` | Exempt from the rule with that `name` (lower case, with anything other than letters, digits, `_` and `-` written as `-`) |

Rules can also use any permission you choose, with `denied_permissions` and `allowed_permissions`. Unlike groups, permissions follow LuckPerms contexts such as `world`. Anyone with the `*` permission also has the bypass permission.

### Config format

```json
{
  "rules": [
    {
      "name": "fire",
      "items": ["minecraft:flint_and_steel", "minecraft:lava_bucket"],
      "modes": ["right_click"],
      "denied_groups": ["default"],
      "allowed_groups": ["moderator", "admin"],
      "message": "You don't have permission to use this item."
    }
  ]
}
```

### Rule fields

| Field | Required | Description |
|---|---|---|
| `name` | No | Short name used in the log and in the bypass permission |
| `items` | One of these three | Item IDs the rule applies to (e.g. `"minecraft:tnt"`) |
| `blocks` | One of these three | Block IDs that can't be right-clicked (e.g. `"minecraft:lever"`). Placing something against the block while sneaking still works |
| `container_menu` | One of these three | `true` stops menus opening from any block (chest, furnace, ender chest, crafting table) or container entity (chest minecart, chest boat) |
| `container_menu_except` | No | Block or entity IDs that `container_menu` leaves alone |
| `modes` | No | Which interactions to block, see the table below. Defaults to `all`. `blocks` and `container_menu` need `interact` |
| `denied_groups` | This or `denied_permissions` | LuckPerms group names that are blocked. Use `"*"` to deny all players. A rule that denies nobody, such as `[]` here and no `denied_permissions`, is switched off |
| `denied_permissions` | This or `denied_groups` | LuckPerms permissions whose holders are blocked |
| `allowed_groups` | No | LuckPerms group names that are **exempt**. Always wins over the denied lists |
| `allowed_permissions` | No | LuckPerms permissions whose holders are **exempt**. Always wins over the denied lists |
| `message` | No | Shown above the hotbar on denial. Defaults to `"You cannot use this item."` |

IDs without a namespace mean `minecraft:`. An ID that starts with `!` is a regular expression that must match the whole ID, so `"!minecraft:.*_boat"` covers every boat but not rafts.

### Modes

| Mode | Blocks |
|---|---|
| `use` | Right-clicking with the item in air or on an entity |
| `interact` | Right-clicking a block while holding the item |
| `right_click` | Both `use` and `interact` |
| `attack` | Left-clicking an entity while holding the item |
| `all` | Everything above |

Multiple modes can be combined in the list, e.g. `["use", "attack"]`.

Use `right_click` for buckets, boats and spawn eggs. Minecraft counts placing boats and emptying buckets as `use`, even when aimed at a block, so `interact` alone doesn't stop them.

A rule for `minecraft:painting` with the `attack` mode also stops players breaking paintings, whatever they are holding.

Only the item's own action is blocked. A player holding a denied item can still open doors, press buttons and mount horses.

### Multiple rules

Multiple rules can target the same item. The **first matching rule** in the file that applies to the player is used — subsequent rules for the same item are not evaluated.

```json
{
  "rules": [
    {
      "items": ["minecraft:tnt"],
      "modes": ["all"],
      "denied_groups": ["*"],
      "allowed_groups": ["admin"],
      "message": "TNT is restricted to admins only."
    },
    {
      "items": ["minecraft:flint_and_steel"],
      "modes": ["use", "interact"],
      "denied_groups": ["default"],
      "allowed_groups": ["builder", "moderator", "admin"],
      "message": "You don't have permission to use flint and steel."
    }
  ]
}
```

## Website link

The build server can talk to westeroscraft.com. It is off unless `config/westeros-essentials/website.json` turns it on, and it only runs on a dedicated server, so players' copies of the mod never use it. The file is created on first start:

```json
{
  "enabled": false,
  "siteUrl": "https://westeroscraft.com",
  "secret": "",
  "outboxSeconds": 15,
  "trustProxyLogins": false,
  "rankGroups": { "admin": "admin", "maester": "maester", "warden": "warden", "steward": "steward", "builder": "builder", "apprentice": "apprentice" }
}
```

| Setting          | Notes |
|------------------|-------|
| enabled          | Turns the link on |
| siteUrl          | The website. Must be `https://`, or `http://localhost` for testing |
| secret           | The shared secret. The website holds the same value as `MC_LINK_SECRET`. Never share this file |
| outboxSeconds    | How often the server asks the website for messages, at least 5 |
| trustProxyLogins | The link refuses to start when the server doesn't check logins with Mojang (`online-mode=false`), because a name then proves nothing. Set this to true only behind a proxy that checks logins itself |
| rankGroups       | Website rank to LuckPerms group. When the website says a player's rank changed, the player gets that group and loses the other groups listed here. Groups not listed are never touched |

How it works: the server always makes the call, so no port needs opening. Each request is signed with the secret (HMAC-SHA256 over the time, a one-off value, the address and the body); the website refuses anything unsigned, changed, replayed or more than 5 minutes old, so the server's clock must be right. Messages that can't be sent wait in `website-queue.json`; `website-state.json` remembers how far the outbox has been read. Web calls run on their own threads and never slow the game.

Commands:

- `/wc verify CODE`: anyone. The player gets the code from the Link account page on the website, and their name is linked at once.
- `/wc web status`: permission level 2 or `westeroscraft.web.admin`. Shows whether the link is on, the last answer and the last problem.
- `/wc web test`: the same permission. Sends one signed message and says whether the website accepted it.

`/wce reload` rereads `website.json` and restarts the link.

## License

[Apache License 2.0](LICENSE)
