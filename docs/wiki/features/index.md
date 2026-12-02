---
title: "Features"
description: "Explore UltimateStacker modules for mobs, dropped items, blocks, spawners, experience orbs, custom loot, and hologram display."
order: 0
hidden: false
categoryOrder: 2
---

# UltimateStacker features

UltimateStacker offers five independently configurable stacking modules. Each module has its own maximum and behavior settings; display options such as names and holograms can be configured separately.

| Module | What it does | Main settings |
| --- | --- | --- |
| Mobs | Merges eligible living entities and can apply stack-aware death and loot behavior. | Merge radius, merge method, per-type rules, stack task, disabled worlds, and name format. |
| Items | Combines dropped item entities. | Per-material rules, max size, whitelist, disabled items/worlds, and holograms. |
| Blocks | Tracks matching block stacks at their locations. | Allowed block types, sneak-break behavior, direct drops, max removable amount, and holograms. |
| Spawners | Tracks stacks of spawners and their entity types. | Pickup and explosion drops, custom entities, type behavior, optional upgrades, and recipes. |
| Experience | Merges nearby experience orbs. | Merge radius, maximum value, and disabled worlds. |

## Item pickup

Player inventories and hoppers collect the stored quantity of a dropped item stack through shared transfer logic. A destination accepts as much as fits; any remainder stays on the dropped entity. One hopper pickup event can collect multiple inventory slots from that one dropped stack. See the [stacked item transfer API](../item-transfer-api.md) for Bukkit inventory and custom storage integrations.

## Mob loot

Custom loot tables can be configured and edited through the in-game loot editor. Table entries support conditions and functions. Review the [loot guide](../configuration/loot.md) before changing the defaults.

## Names and holograms

Mob and item stack names can show the type and amount. Item, block, and spawner holograms are independently controlled by their module settings. Formats use MiniMessage and module-specific placeholders. Keep placeholders outside gradient tags when automatic client-language translation is enabled for type names.

## Optional compatibility

The descriptor declares soft dependencies for WorldGuard and MythicMobs. MythicMobs support can be configured for custom entities; other plugin integrations depend on installed APIs and the corresponding module settings.

For existing RoseStacker or WildStacker installations, see [Importing stacked spawners](importing.md). Legacy UltimateStacker data uses a separate startup migration described in [Getting started](../getting-started/index.md).
