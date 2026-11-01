---
title: "Importing stacked spawners"
description: "Move stacked spawners from RoseStacker or WildStacker to UltimateStacker and understand conversion limits."
order: 1
hidden: false
categoryOrder: 2
---

# Importing stacked spawners

UltimateStacker can import stacked spawners from RoseStacker or WildStacker when the source plugin is installed and available. The converter imports spawner stacks, not every type of stack or the other plugin's configuration.

1. Stop the server and back up the world and both plugins' data.
2. Install UltimateStacker alongside the source plugin and start a Paper or Purpur server.
3. Make sure the chunks containing the spawners you want to import are loaded.
4. Run <Text color="#fbbf24"><code>/ultimatestacker convert RoseStacker</code></Text> or <Text color="#fbbf24"><code>/ultimatestacker convert WildStacker</code></Text>. The permission is <Text color="#a78bfa"><code>ultimatestacker.command.convert</code></Text>.
5. Check the reported converted and skipped counts and inspect representative spawners before removing the old plugin.

The converter skips locations in unloaded chunks and locations that are no longer spawners. A failed individual import is also skipped and logged. Conversion is unavailable on Folia, so perform it on a suitable Paper or Purpur copy of the server and verify the result before transferring data back.

## Coming from an older UltimateStacker

Legacy UltimateStacker database records are handled during startup migration, not by the RoseStacker or WildStacker converter. See [Getting started](../getting-started/index.md) for backup and upgrade guidance.
