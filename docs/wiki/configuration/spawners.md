---
title: "Spawner settings"
description: "Configure stacked spawner limits, pickup and explosion drops, natural spawners, custom entities, holograms, upgrades, and recipes."
order: 2
hidden: false
categoryOrder: 3
---

# Spawner settings

Spawner controls live under <Text color="#38bdf8"><code>Modules.Spawners</code></Text> in <Text color="#38bdf8"><code>config.yml</code></Text>. The module can be disabled independently of mob stacking.

## Placement, pickup, and drops

Set <Text color="#38bdf8"><code>Max Stack Size</code></Text> to limit how many spawners combine. Settings control whether sneaking is needed to collect a stacked spawner, whether sneaking adds the full stack, and the drop chance after TNT or creeper explosions. Silk Touch and direct-to-inventory delivery have separate options.

Naturally generated spawners are not tracked stacks by default. To enable their custom break behavior, configure <Text color="#38bdf8"><code>Natural Spawners.Enabled</code></Text>. Permission requirements and behavior for players without <Text color="#38bdf8"><code>ultimatestacker.break.natural</code></Text> can also be configured.

## Entity types

Per-type spawn and display settings are in <Text color="#38bdf8"><code>spawners.yml</code></Text>. Custom entity support is configurable, and the plugin descriptor lists MythicMobs as an optional dependency. Use the type IDs recognized by the installed server or entity provider.

Spawner names, item names, and holograms support <Text color="#38bdf8"><code>&lt;type&gt;</code></Text> and <Text color="#38bdf8"><code>&lt;amount&gt;</code></Text>. Automatic translation uses client locale for standard mob names; keep the type placeholder outside gradients while translation is enabled.

## Spawn eggs

When <Text color="#38bdf8"><code>Eggs Convert Spawners</code></Text> is enabled and <Text color="#38bdf8"><code>Disable Mob Egg Usage</code></Text> is false, players can use a spawn egg on a spawner to change its type. The player needs <Text color="#a78bfa"><code>ultimatestacker.egg.&lt;ENTITY_TYPE&gt;</code></Text>, such as <Text color="#a78bfa"><code>ultimatestacker.egg.ZOMBIE</code></Text>. With <Text color="#38bdf8"><code>Require Egg Per Spawner</code></Text> enabled, the player must have one egg for each spawner in the stack; otherwise the conversion uses one egg. Creative players do not consume eggs.

## Upgrades

Set <Text color="#38bdf8"><code>Upgrades.Enabled</code></Text> to control the upgrade system and set each upgrade's base cost, the shared cost multiplier, and the maximum level for spawn rate, entity count, spawn range, and spawn count. The upgrade GUI has a separate enabled setting. These values configure calculated upgrade costs and limits; tiers are not defined as a separate arbitrary benefit table.

Purchasing upgrades requires an enabled economy provider. Each upgrade's price is its base cost multiplied by <Text color="#38bdf8"><code>Cost Multiplier</code></Text> raised to its current level. Check your economy integration if a player cannot purchase an upgrade.

## Recipes

Custom spawner recipes are disabled by default. Set <Text color="#38bdf8"><code>Recipes.Enabled</code></Text> to <Text color="#38bdf8"><code>true</code></Text> and define recipes in <Text color="#38bdf8"><code>spawner_recipes.yml</code></Text>. Use <Text color="#38bdf8"><code>/ultimatestacker recipes</code></Text> to open the recipe interface in game.
