---
title: "Getting started"
description: "Install UltimateStacker on Paper, Purpur, or Folia, choose enabled stacking modules, and find the first settings to configure."
order: 0
hidden: false
categoryOrder: 1
---

# Getting started

UltimateStacker stacks mobs, dropped items, blocks, spawners, and experience orbs. Each module can be enabled or disabled independently, so you can start with only the features your server needs.

## Compatibility

The plugin descriptor targets Minecraft 1.18.2 and newer and declares Folia support. Paper and Purpur are also supported. Compatibility with third-party plugins or custom entities depends on their APIs and your configuration.

## Install

1. Stop the server.
2. Place the UltimateStacker jar in the server's <Text color="#38bdf8"><code>plugins</code></Text> folder.
3. Start the server and let UltimateStacker create its data folder and configuration files.
4. Edit <Text color="#38bdf8"><code>plugins/UltimateStacker/config.yml</code></Text> to enable modules and choose limits.
5. Restart the server or use <Text color="#fbbf24"><code>/ultimatestacker reload</code></Text> after changing supported configuration values.

The plugin stores stack records in its H2 database. Keep regular backups of the complete <Text color="#38bdf8"><code>plugins/UltimateStacker</code></Text> folder, including the database and configuration files.

## Upgrading from an older UltimateStacker

Stop the server and back up the whole plugin folder and database before upgrading. On startup, UltimateStacker converts recognized legacy configuration keys and language messages and imports legacy block and spawner stack records when the old database tables are present. Configuration files changed by the migration are backed up alongside the originals. Existing settings and data should be checked after the first start; test the upgrade on a copy of your server before using it on a live world.

To import spawners from RoseStacker or WildStacker instead, see [Importing stacked spawners](../features/importing.md).

## Choose your modules

Open <Text color="#38bdf8"><code>config.yml</code></Text> and review the <Text color="#38bdf8"><code>Modules</code></Text> section. Items, blocks, mobs, spawners, and experience each have an <Text color="#38bdf8"><code>Enabled</code></Text> setting and their own controls. Mob- and item-specific behavior is stored in <Text color="#38bdf8"><code>mobs.yml</code></Text> and <Text color="#38bdf8"><code>items.yml</code></Text>.

## Try the commands

Run <Text color="#38bdf8"><code>/ultimatestacker</code></Text> to see the command overview. The <Text color="#38bdf8"><code>/us</code></Text> and <Text color="#38bdf8"><code>/stacker</code></Text> aliases are also registered. See [commands and permissions](commands-permissions.md) for admin nodes and examples.

## First checks

- If mobs do not merge, check that the Mobs module and periodic task are enabled, the world is not excluded, and the entity type is enabled in <Text color="#38bdf8"><code>mobs.yml</code></Text>.
- If dropped items do not merge, check the Items module, world exclusions, disabled-item list, and item-specific setting.
- If a module is active but stacks do not display as expected, review its stack-name or hologram settings. Holograms can be disabled independently.

<Callout variant="info">
**Change one module at a time while setting up.** This makes it easier to confirm which limits and display settings produce the behavior you want.
</Callout>
