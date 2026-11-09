## UltimateStacker: Minecraft mob, item, and spawner stacking

UltimateStacker is a Minecraft mob stacking plugin that can also stack dropped items, blocks, spawners, and experience orbs. Enable each module independently, then set the limits, drops, and display options that fit your survival, SkyBlock, or economy server.

## Stacking built around your server

- Configure mob merging, per-type limits, stack names, and custom loot.
- Control dropped item and block stacks, including pickup, break, and drop behavior.
- Tune spawner stacks, drops, upgrades, and recipes.
- Merge experience orbs with configurable limits and world exclusions.
- Run on Paper, Purpur, or Folia, with Folia-aware mob processing and configurable check limits.

## Choose which stacks your server needs

Start with the feature that solves your server's immediate problem. A survival server might merge dropped resources and experience while leaving mobs separate. A SkyBlock economy might use mob and spawner stacking together, with different limits for each entity type. The module switches let you make those choices without enabling every stacking system.

Mob configuration controls which types may merge, how large their stacks can become, and how their amounts are displayed. Item settings can vary by material, including whether a material is enabled, its maximum stack size, and its hologram. Block stacks have their own allowed materials and removal behavior, so withdrawing a building resource does not need to follow the same rules as breaking a spawner.

## Keep quantities and rewards understandable

Stack names and holograms make stored quantities visible to players. Customize their formats to match your server and decide which item displays should be shown. Mob loot configuration lets you choose rewards for your stacking setup instead of assuming that one death should always behave like a single vanilla mob.

Tune checks and limits to the world you actually run. Stacking reduces the number of separate objects in selected workflows, but it is not a promise to fix every source of server lag. Begin with conservative limits, test farms and pickup behavior, and check interactions with your protection and economy setup before expanding the feature to more worlds.

## Migration and developer tools

Edit mob loot in game with the loot editor, including configurable loot tables. Moving from RoseStacker or WildStacker? Import stacked spawners on Paper or Purpur with the source plugin installed. Conversion handles spawner stacks and is unavailable on Folia; see the [import guide](https://songoda-reborn.com/plugins/ultimatestacker/wiki/features/importing-stacked-spawners) before starting. Plugin developers can use the stacked item transfer API to move item quantities into inventories or custom storage while preserving any unaccepted remainder.

Enable only the modules you need and adjust each one as your server grows. See the [UltimateStacker wiki](https://songoda-reborn.com/plugins/ultimatestacker/wiki) for setup, configuration, commands, and API details, and check the [release history](https://songoda-reborn.com/plugins/ultimatestacker/versions) for Minecraft compatibility.
