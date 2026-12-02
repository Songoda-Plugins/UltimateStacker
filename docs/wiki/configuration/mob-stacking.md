---
title: "Mob stacking"
description: "Configure mob merge radius and method, per-type limits, periodic checks, Folia rate limiting, and stacked mob names."
order: 1
hidden: false
categoryOrder: 3
---

# Mob stacking

Mob stacking behavior is configured under <Text color="#38bdf8"><code>Modules.Mobs</code></Text> in <Text color="#38bdf8"><code>config.yml</code></Text>. Per-type settings are in <Text color="#38bdf8"><code>mobs.yml</code></Text>.

## Merge rules

- <Text color="#38bdf8"><code>Merge Radius</code></Text> sets how close eligible mobs must be to merge.
- <Text color="#38bdf8"><code>Merge Method</code></Text> chooses which entity is retained: <Text color="#38bdf8"><code>OLDEST</code></Text>, <Text color="#38bdf8"><code>YOUNGEST</code></Text>, or <Text color="#38bdf8"><code>DEFAULT</code></Text>.
- <Text color="#38bdf8"><code>Minimum Stack Amount</code></Text> sets the minimum size represented by a stack.
- <Text color="#38bdf8"><code>Max Stack Size</code></Text> sets the global cap. Type-specific values in <Text color="#38bdf8"><code>mobs.yml</code></Text> can use a negative value to inherit the global maximum.
- <Text color="#38bdf8"><code>Disabled Worlds</code></Text> excludes worlds from mob stacking.

Additional options control whole-chunk searches, stack reasons, active stack matching checks, instant-kill behavior, and how stacked deaths handle loot and experience. Run <Text color="#38bdf8"><code>/ultimatestacker options</code></Text> for server-version-specific option values.

## Periodic stacking task

<Text color="#38bdf8"><code>Modules.Mobs.Task.Enabled</code></Text> controls periodic mob checks. Disabling it stops the periodic task; spawn-time stacking is controlled separately by stack reasons and does not depend solely on this setting. <Text color="#38bdf8"><code>Task.Interval</code></Text> is measured in server ticks. <Text color="#38bdf8"><code>Task.Log Execution Time</code></Text> logs scan timing for profiling.

On Folia, <Text color="#38bdf8"><code>Task.Max Checks Per Second</code></Text> sets a server-wide cap for periodic checks dispatched each second. Set it to <Text color="#38bdf8"><code>0</code></Text> to remove the cap. Paper ignores this setting. A lower cap reduces checking load but can make nearby mobs wait longer before periodic merging.

## Display names

Enable <Text color="#38bdf8"><code>Display Stack In Name</code></Text> to show stacked mob names. The format accepts <Text color="#38bdf8"><code>&lt;type&gt;</code></Text> and <Text color="#38bdf8"><code>&lt;amount&gt;</code></Text>. Automatic translation can use each client's language; keep <Text color="#38bdf8"><code>&lt;type&gt;</code></Text> outside MiniMessage gradient tags when this option is enabled.
