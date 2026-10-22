---
title: "Performance and cleanup"
description: "Tune UltimateStacker's mob check task, Folia global check limit, item and entity cleanup schedules, and module load."
order: 4
hidden: false
categoryOrder: 3
---

# Performance and cleanup

Start performance tuning by enabling only the stacking modules your server uses. Each feature can be disabled independently.

## Mob checks

The mob stacking task can be disabled with <Text color="#38bdf8"><code>Modules.Mobs.Task.Enabled</code></Text>. If enabled, tune <Text color="#38bdf8"><code>Task.Interval</code></Text> and review the log timing option while profiling. On Folia, <Text color="#38bdf8"><code>Task.Max Checks Per Second</code></Text> caps periodic checks across the server; zero removes the cap. This limiter does not apply to Paper.

Increasing the interval or lowering the Folia cap reduces periodic check frequency, which may delay some merges. Monitor the server under representative player and entity load when choosing values.

## Scheduled removal

<Text color="#38bdf8"><code>Schedules.Remove Stacked Items</code></Text> and <Text color="#38bdf8"><code>Schedules.Remove Stacked Entities</code></Text> each have an enable switch, period, and optional log setting. Both are disabled by default. Periods use a number with a unit, such as <Text color="#38bdf8"><code>30s</code></Text>, <Text color="#38bdf8"><code>15m</code></Text>, or <Text color="#38bdf8"><code>1h</code></Text>. These schedules remove tracked stacks; use carefully and make sure their periods match your cleanup policy.

## World exclusions and limits

Mob, item, and experience settings include world exclusions. Per-type maximum stack sizes help limit individual stack growth; global module limits provide a fallback. Reducing merge radius and max sizes may help control stack behavior in dense areas.
