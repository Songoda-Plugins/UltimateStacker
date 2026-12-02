---
title: "Custom mob loot"
description: "Use UltimateStacker's in-game loot editor and loot table configuration to control drops from stacked mobs."
order: 3
hidden: false
categoryOrder: 3
---

# Custom mob loot

UltimateStacker can use custom loot for supported mob types. Per-mob custom loot switches are stored in <Text color="#38bdf8"><code>mobs.yml</code></Text>; loot definitions are stored in the <Text color="#38bdf8"><code>LootTables</code></Text> directory. Use <Text color="#38bdf8"><code>/ultimatestacker loot</code></Text> to open the editor, or <Text color="#38bdf8"><code>/ultimatestacker loot &lt;type&gt;</code></Text> to select a type directly.

The editor lets an administrator browse mob loot and edit tables in game. Loot behavior for stacked kills also depends on mob stacking settings such as rerolling custom drops and whole-stack death handling.

## Enable or disable custom loot

Run <Text color="#38bdf8"><code>/ultimatestacker customloots enable</code></Text> or <Text color="#38bdf8"><code>/ultimatestacker customloots disable</code></Text> to change the custom-loot switch for configured spawnable living entity types at once. Use the per-type loot option in <Text color="#38bdf8"><code>mobs.yml</code></Text> when only selected mobs should use custom loot.

<Callout variant="warning">
Editing loot changes gameplay rewards. Back up the loot configuration before making large changes, and test representative mob deaths after editing.
</Callout>
