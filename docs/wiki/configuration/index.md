---
title: "Configuration"
description: "Configure UltimateStacker modules, stack limits, mob behavior, spawner settings, loot, names, holograms, and cleanup schedules."
order: 0
hidden: false
categoryOrder: 3
---

# Configuration

UltimateStacker creates configuration files in <Text color="#38bdf8"><code>plugins/UltimateStacker</code></Text>. Main module and behavior settings are in <Text color="#38bdf8"><code>config.yml</code></Text>; mob and item overrides are in <Text color="#38bdf8"><code>mobs.yml</code></Text> and <Text color="#38bdf8"><code>items.yml</code></Text>. Loot tables and GUI layouts use their own files.

## Configuration guides

| File or feature | Guide |
| --- | --- |
| Global module toggles, limits, and per-type overrides | [Stacking settings](stacking.md) |
| Mob merging, task interval, and Folia check limiter | [Mob stacking](mob-stacking.md) |
| Spawner drops, names, upgrades, and recipes | [Spawner settings](spawners.md) |
| Custom mob loot tables | [Loot](loot.md) |
| Scheduled cleanup and performance controls | [Performance](performance.md) |

## Reload changes

Use <Text color="#38bdf8"><code>/ultimatestacker reload</code></Text> to reload configuration through the plugin's reload hooks. A server restart is recommended after changing settings that affect registered recipes or platform initialization.

<Callout variant="info">
**Back up the plugin folder before editing or upgrading.** It contains configuration, locale, loot data, and the H2 database used for persistent stack records.
</Callout>
