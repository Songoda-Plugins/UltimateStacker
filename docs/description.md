# Stack mobs, items, blocks, spawners, and experience orbs

Keep busy Minecraft servers easier to manage with **UltimateStacker**. The plugin combines nearby mobs, dropped items, blocks, spawners, and experience orbs into configurable stacks, helping reduce entity clutter while keeping stack sizes, drops, and player interactions under your control.

Configure each module independently. Set stack limits globally or by mob and item type, choose how blocks are added and broken, control spawner drops and upgrades, and tune mob merging, loot, and experience-orb behavior. Use MiniMessage formats to customize stack names and holograms.

## Stacking features

- **Mob stacking:** merge eligible nearby mobs, set per-type limits, and control merge behavior, stack names, death handling, and custom loot.
- **Item stacking:** combine dropped items, configure allowed and disabled materials, set per-item limits, and optionally stack normally non-stackable items.
- **Block stacking:** add matching blocks to a stack, choose whether sneaking breaks one or all, and configure direct-to-inventory drops and holograms.
- **Spawner stacking:** combine spawners, set type-specific behavior, configure pickup and explosion drops, and optionally enable upgrade menus and custom crafting recipes.
- **Experience stacking:** merge nearby experience orbs while setting a maximum value and worlds where merging is disabled.

## Control each module

Enable only the stacking features you want. Configure global limits and individual mob or item settings, then adjust hologram text, world exclusions, loot, and spawner behavior to match your server. The periodic mob-stacking task can be disabled separately from instant stacking on spawn; Folia servers also have a configurable global limit for periodic checks.

## Get started

Install the plugin jar in your server's <Text color="#38bdf8"><code>plugins</code></Text> folder and start the server. UltimateStacker supports Paper, Purpur, and Folia; the plugin descriptor targets Minecraft 1.18.2 and newer. Start with the [installation and setup guide](wiki/getting-started/index.md), then visit the [configuration guide](wiki/configuration/index.md) for module settings.

Use <Text color="#38bdf8"><code>/ultimatestacker</code></Text> for the command overview. Administrators can open the mob loot editor, give custom spawner items, spawn stacked mobs, manage recipes, clear stacks, and reload configuration. See [commands and permissions](wiki/getting-started/commands-permissions.md) for the full list.

<Callout variant="info">
**Start with the modules you need.** Each module has its own enabled setting and stack limits, so you can introduce item or mob stacking without enabling every feature.
</Callout>
