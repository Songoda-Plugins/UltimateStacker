---
title: "Stacking settings"
description: "Set global and per-type limits for mob and item stacks, tune block and experience behavior, and customize stack names and holograms."
order: 0
hidden: false
categoryOrder: 3
---

# Stacking settings

The <Text color="#38bdf8"><code>Modules</code></Text> section in <Text color="#38bdf8"><code>config.yml</code></Text> controls the global module switches and limits. Set a module's <Text color="#38bdf8"><code>Enabled</code></Text> value to <Text color="#38bdf8"><code>false</code></Text> to turn that feature off.

## Mobs

Mob stack rules are in <Text color="#38bdf8"><code>mobs.yml</code></Text>, under each Bukkit entity type. A per-type <Text color="#38bdf8"><code>Enabled</code></Text> switch and <Text color="#38bdf8"><code>Max Stack Size</code></Text> override the general mob behavior. A negative per-type maximum uses the global limit. Custom stack-name formats support <Text color="#38bdf8"><code>&lt;type&gt;</code></Text> and <Text color="#38bdf8"><code>&lt;amount&gt;</code></Text>.

See [Mob stacking](mob-stacking.md) for merge and task settings.

## Items

Item overrides are stored in <Text color="#38bdf8"><code>items.yml</code></Text>. Configure per-material enablement, a maximum, optional display name and format, and whether that item's hologram is shown. In <Text color="#38bdf8"><code>config.yml</code></Text>, set the whitelist, disabled materials, disabled worlds, global max size, and whether normally non-stackable items may merge.

## Blocks

Configure <Text color="#38bdf8"><code>Modules.Blocks.Allowed Blocks</code></Text> as a list of block materials. An empty list allows all blocks. Hologram formats use <Text color="#38bdf8"><code>&lt;block-name&gt;</code></Text> and <Text color="#38bdf8"><code>&lt;amount&gt;</code></Text>. <Text color="#38bdf8"><code>Sneak Break Behavior</code></Text> selects <Text color="#38bdf8"><code>DROP_ALL</code></Text> or <Text color="#38bdf8"><code>DROP_ONE</code></Text>; <Text color="#38bdf8"><code>Max Removable</code></Text> limits a single sneak-break, with zero or a negative value meaning no limit.

## Experience

Experience-orb settings include the merge radius, maximum value, and a list of worlds where merging is disabled. These settings do not enable or disable other modules.

## MiniMessage formats

Stack names and holograms use MiniMessage formatting. Available placeholders depend on the format: mobs and items use <Text color="#38bdf8"><code>&lt;type&gt;</code></Text> and <Text color="#38bdf8"><code>&lt;amount&gt;</code></Text>; block holograms use <Text color="#38bdf8"><code>&lt;block-name&gt;</code></Text> and <Text color="#38bdf8"><code>&lt;amount&gt;</code></Text>. Spawner formats use <Text color="#38bdf8"><code>&lt;type&gt;</code></Text> and <Text color="#38bdf8"><code>&lt;amount&gt;</code></Text>.
