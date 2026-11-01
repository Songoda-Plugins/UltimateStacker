---
title: "Commands and permissions"
description: "UltimateStacker command syntax, aliases, administrator permission nodes, and common stack management commands."
order: 1
hidden: false
categoryOrder: 1
---

# Commands and permissions

The root command is <Text color="#38bdf8"><code>/ultimatestacker</code></Text>, with aliases <Text color="#38bdf8"><code>/us</code></Text> and <Text color="#38bdf8"><code>/stacker</code></Text>. Command permissions default to operators through the framework's command registration.

| Command | Permission | Purpose |
| --- | --- | --- |
| <Text color="#38bdf8"><code>/ultimatestacker</code></Text> | None | Show the command overview. |
| <Text color="#38bdf8"><code>/ultimatestacker reload</code></Text> | <Text color="#38bdf8"><code>ultimatestacker.command.reload</code></Text> | Reload configuration and registered reload hooks. |
| <Text color="#38bdf8"><code>/ultimatestacker loot [type]</code></Text> | <Text color="#38bdf8"><code>ultimatestacker.command.loot</code></Text> | Open the mob loot editor, optionally at a mob or loot table. Player only. |
| <Text color="#38bdf8"><code>/ultimatestacker give &lt;player&gt; &lt;type&gt; [amount]</code></Text> | <Text color="#38bdf8"><code>ultimatestacker.command.give</code></Text> | Give a player custom spawner items. Amount defaults to 1. |
| <Text color="#38bdf8"><code>/ultimatestacker spawn &lt;type&gt; [amount]</code></Text> | <Text color="#38bdf8"><code>ultimatestacker.command.spawn</code></Text> | Spawn a stacked living entity at the command sender. Player only. |
| <Text color="#38bdf8"><code>/ultimatestacker recipes</code></Text> | <Text color="#38bdf8"><code>ultimatestacker.command.recipes</code></Text> | Open the spawner recipe interface. Player only. |
| <Text color="#38bdf8"><code>/ultimatestacker customloots &lt;enable\|disable&gt;</code></Text> | <Text color="#38bdf8"><code>ultimatestacker.command.customloots</code></Text> | Enable or disable custom loot for configured living entity types. |
| <Text color="#38bdf8"><code>/ultimatestacker killall &lt;items\|entities\|mobs&gt;</code></Text> | <Text color="#38bdf8"><code>ultimatestacker.command.killall</code></Text> | Remove tracked stacked items or entities. |
| <Text color="#38bdf8"><code>/ultimatestacker options [stack_instakill\|stacking_checks]</code></Text> | <Text color="#38bdf8"><code>ultimatestacker.command.options</code></Text> | Show valid values for the mob instant-kill and active stacking-check settings. |
| <Text color="#38bdf8"><code>/ultimatestacker convert &lt;plugin&gt;</code></Text> | <Text color="#38bdf8"><code>ultimatestacker.command.convert</code></Text> | Import stacked spawners from RoseStacker or WildStacker on Paper or Purpur. See [importing stacked spawners](../features/importing.md). |

## Additional permissions

These permissions are declared in <Text color="#38bdf8"><code>plugin.yml</code></Text> and default to operators:

| Permission | Purpose |
| --- | --- |
| <Text color="#38bdf8"><code>ultimatestacker.break.natural</code></Text> | Allows the configured custom drop behavior for untracked, naturally generated spawners when natural spawner handling is enabled and permission is required. |
| <Text color="#38bdf8"><code>ultimatestacker.bypass.silktouch</code></Text> | Bypasses the Silk Touch requirement when collecting spawners. |
| <Text color="#38bdf8"><code>ultimatestacker.command.convert</code></Text> | Allows importing supported stacked spawner data. |

Spawn-egg conversion also checks <Text color="#a78bfa"><code>ultimatestacker.egg.&lt;ENTITY_TYPE&gt;</code></Text> for the egg's entity type. See [Spawner settings](../configuration/spawners.md) for the related switches and egg cost.

<Hint>
  Use <Text color="#38bdf8"><code>/ultimatestacker options</code></Text> to see accepted instant-kill and stacking-check values for the server version.
</Hint>
