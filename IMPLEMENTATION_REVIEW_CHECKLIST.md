# UltimateStacker implementation review checklist

Generated from active Java type declarations in `UltimateStacker-Plugin/src/main/java` using a declaration regex with
comment filtering. Review each type for Folia ownership, concurrency, lifecycle, correctness, code quality, nullability,
and useful documentation where appropriate. Mark complete only after the class and its relevant callers/callbacks are
checked.

- [x] `OnlinePlayerNameCache` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/command/OnlinePlayerNameCache.java:21`
- [x] `StackerCommand` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/command/StackerCommand.java:45`
- [x] `StackerConfigOptions` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/command/StackerConfigOptions.java:17`
- [x] `StackerSnapshot` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/converter/StackerSnapshot.java:7`
- [x] `StackerConverter` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/converter/StackerConverter.java:5`
- [ ] `ConverterManager` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/converter/ConverterManager.java:20` (conversion
  remains Paper/Purpur-only and is rejected before source API access on Folia; completing it needs Folia-safe snapshots
  from the source plugins)
- [x] `ConverterReflection` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/converter/ConverterReflection.java:11`
- [x] `RoseStackerConverter` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/converter/impl/RoseStackerConverter.java:15`
  (RoseStacker `StackManager.getStackedSpawners()` copies per-world map contents into a new `HashMap`, and its API
  returns an unmodifiable wrapper over that detached map; conversion runs synchronously on Paper, and Folia is rejected
  before converter access. RoseStacker conversion is destination-added, not legacy parity)
- [x] `WildStackerConverter` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/converter/impl/WildStackerConverter.java:15`
- [x] `BlockConfig` - `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/config/BlockConfig.java:15`
- [x] `ExperienceConfig` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/config/ExperienceConfig.java:13`
- [x] `ItemSetting` - `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/config/item/ItemSetting.java:13`
- [x] `MobSetting` - `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/config/item/MobSetting.java:13`
- [x] `ItemConfig` - `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/config/ItemConfig.java:14`
- [x] `ItemsConfig` - `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/config/ItemsConfig.java:21`
- [x] `LootTablesConfig` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/config/LootTablesConfig.java:15`
- [x] `MobConfig` - `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/config/MobConfig.java:21`
- [x] `InstaKillRules` - `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/config/MobConfig.java:292`
- [x] `MergeMethod` - `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/config/MobConfig.java:296`
- [x] `MobLootGuiConfig` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/config/MobLootGuiConfig.java:16`
- [x] `Menu` - `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/config/MobLootGuiConfig.java:30`
- [x] `Item` - `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/config/MobLootGuiConfig.java:55`
- [x] `MobsConfig` - `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/config/MobsConfig.java:21`
- [x] `SpawnerConfig` - `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/config/SpawnerConfig.java:15`
  (spawner upgrades and GUI are enabled by default with configurable prices and level caps; explosion prevention still
  conservatively shields foreign-region blocks when enabled)
- [x] `SpawnerUpgradeGuiConfig` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/config/SpawnerUpgradeGuiConfig.java:14` (typed GUI
  configuration uses Title, Rows, Filler, and Items with material, position, text, actions, and condition fields)
- [x] `Filler` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/config/SpawnerUpgradeGuiConfig.java:31`
- [x] `Items` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/config/SpawnerUpgradeGuiConfig.java:39`
- [x] `Item` - `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/config/SpawnerUpgradeGuiConfig.java:68`
- [x] `SpawnerRecipeConfig` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/config/SpawnerRecipeConfig.java:22`
- [x] `SpawnerRecipe` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/config/SpawnerRecipeConfig.java:81`
- [x] `SpawnerRecipeGuiConfig` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/config/SpawnerRecipeGuiConfig.java:12`
- [x] `MainMenu` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/config/SpawnerRecipeGuiConfig.java:23`
- [x] `RecipeEditor` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/config/SpawnerRecipeGuiConfig.java:71`
- [x] `SpawnerTypesConfig` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/config/SpawnerTypesConfig.java:14`
- [x] `SpawnerTypeSetting` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/config/SpawnerTypeSetting.java:11`
- [x] `StackerConfig` - `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/config/StackerConfig.java:10`
- [x] `ImportLegacyStackDataMigration` -
  `database`
- [x] `SpawnerUpgradeSchemaMigration` -
  `database`
  (revision 8 adds upgrade columns idempotently and defaults pre-existing records to spawn count 4)
- [x] `LegacyConfigurationMigration` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/LegacyConfigurationMigration.java:21` (legacy
  settings and format conversion are migrated before language initialization; the language selector is consumed by
  `LegacyLanguageMigration`)
- [x] `LegacyLanguageMigration` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/LegacyLanguageMigration.java:34`
- [x] `DropCondition` - `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/loot/DropCondition.java:10`
- [x] `LootCondition` - `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/loot/LootCondition.java:18`
- [x] `LootEntry` - `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/loot/LootEntry.java:22`
- [x] `LootFunction` - `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/loot/LootFunction.java:13`
- [x] `LootPool` - `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/loot/LootPool.java:11`
- [x] `LootTable` - `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/loot/LootTable.java:19`
- [x] `LootableReader` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/loot/reader/LootableReader.java:41`
- [x] `SpawnerRepository` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/database/repository`
- [x] `StackedBlockRepository` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/database/repository`
- [x] `BlockStackData` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/block/BlockStackData.java:14`
- [x] `BlockStackListener` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/block/BlockStackListener.java:27`
- [x] `StackedBlockBreakMode` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/block/StackedBlockBreakMode.java:4`
- [x] `StackedBlockImpl` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/block/StackedBlockImpl.java:13`
- [x] `StackedBlockManagerImpl` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/block/StackedBlockManagerImpl.java:39`
- [x] `StackedBlockSnapshot` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/block/StackedBlockManagerImpl.java:701`
- [x] `ChunkKey` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/block/StackedBlockManagerImpl.java:763`
- [x] `AnimalBreedItems` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/AnimalBreedItems.java:23`
- [x] `LootEntryAdvancedConditionElement` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/gui/loot/entry/condition/LootEntryAdvancedConditionElement.java:35`
- [x] `LootEntryEntityConditionElement` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/gui/loot/entry/condition/LootEntryEntityConditionElement.java:21`
- [x] `LootEntryGeneralSettingsElement` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/gui/loot/entry/condition/LootEntryGeneralSettingsElement.java:30`
- [x] `LootEntryKillConditionElement` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/gui/loot/entry/condition/LootEntryKillConditionElement.java:17`
- [x] `LootEntryEditorContext` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/gui/loot/entry/LootEntryEditorContext.java:22`
- [x] `LootEntryEditorElement` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/gui/loot/entry/LootEntryEditorElement.java:3`
- [x] `LootEntryEditorElements` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/gui/loot/entry/LootEntryEditorElements.java:10`
- [x] `LootEntryGuiUtils` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/gui/loot/entry/LootEntryGuiUtils.java:27`
- [x] `IntegerRange` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/gui/loot/entry/LootEntryGuiUtils.java:165`
- [x] `ValueCondition` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/gui/loot/entry/LootEntryGuiUtils.java:168`
- [x] `ConditionToggle` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/gui/loot/entry/LootEntryGuiUtils.java:172`
- [x] `SlotCursor` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/gui/loot/entry/LootEntryGuiUtils.java:176`
- [x] `LootEditorAsync` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/gui/loot/LootEditorAsync.java:13`
- [x] `LootEditorContext` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/gui/loot/LootEditorContext.java:6`
- [x] `LootEditorInput` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/gui/loot/LootEditorInput.java:8`
- [x] `LootEditorNavigation` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/gui/loot/LootEditorNavigation.java:7`
- [x] `LootEditorSession` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/gui/loot/LootEditorSession.java:10`
- [x] `LootEditorSessionListener` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/gui/loot/LootEditorSessionListener.java:15`
- [x] `LootEditorUtils` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/gui/loot/LootEditorUtils.java:9`
- [x] `LootEntryEditorGui` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/gui/loot/LootEntryEditorGui.java:22`
- [x] `LootTableEditorGui` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/gui/loot/LootTableEditorGui.java:30`
- [x] `MobLootEditorGui` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/gui/loot/MobLootEditorGui.java:12`
- [x] `MobLootGuiLayout` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/gui/loot/MobLootGuiLayout.java:13`
- [x] `MobLootSelectorGui` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/gui/loot/MobLootSelectorGui.java:24`
- [x] `LootManagerImpl` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/LootManagerImpl.java:64`
- [x] `LootCatalogSnapshot` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/LootManagerImpl.java:1126`
- [x] `MobEntityStateCopy` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/MobEntityStateCopy.java:29`
- [x] `MobStackCandidates` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/MobStackCandidates.java:17`
  (invalid/null radii fall back safely and scans are bounded; foreign-region entities are intentionally skipped per the
  user's cross-region merge allowance)
- [x] `MobStackListener` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/MobStackListener.java:60`
- [x] `PlayerDamageContext` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/MobStackListener.java:164`
- [x] `PlayerLootSnapshotService` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/PlayerLootSnapshotService.java:44`
- [x] `ProjectileSourceSnapshot` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/PlayerLootSnapshotService.java:355`
- [x] `PlayerCombatSnapshot` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/PlayerLootSnapshotService.java:358`
- [x] `TimedPlayerLootSnapshot` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/PlayerLootSnapshotService.java:361`
- [x] `EntitySourceSnapshot` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/PlayerLootSnapshotService.java:364`
- [x] `PendingWeaponDamage` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/PlayerLootSnapshotService.java:367`
- [x] `StackBreedCooldownRegistry` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/StackBreedCooldownRegistry.java:18`
- [x] `StackedEntityImpl` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/StackedEntityImpl.java:17`
- [x] `StackedEntityManagerImpl` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/StackedEntityManagerImpl.java:60`
  (entity reads and both merge owners are region-checked with event-time validity rechecks; cross-region candidate
  merges are deliberately skipped)
- [x] `MobStackScheduler` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/task/MobStackScheduler.java`
  (delegates platform lifecycle to Core; one Paper world pass, native owner-bound Folia entity timers)
- [x] `MobStackTask` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/entity/task/MobStackTask.java`
  (pass-local processing state, repeatable retries, bounded overstack splitting, and owned candidate batches;
  see STACKING_PARITY_REVIEW.md for verification and runtime limits)
- [x] `ExperienceOrbListener` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/experience/listener/ExperienceOrbListener.java:22`
- [x] `OrbMerge` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/experience/listener/ExperienceOrbListener.java:96`
- [x] `StackedExperienceOrb` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/experience/StackedExperienceOrb.java:10`
- [x] `StackedExperienceOrbImpl` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/experience/StackedExperienceOrbImpl.java:11`
- [x] `StackedExperienceOrbManager` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/experience/StackedExperienceOrbManager.java:6`
- [x] `StackedExperienceOrbManagerImpl` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/experience/StackedExperienceOrbManagerImpl.java:13`
- [x] `ItemNameFormatter` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/item/ItemNameFormatter.java:23`
- [x] `ItemStackListener` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/item/listener/ItemStackListener.java:33`
- [x] `StackedItemImpl` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/item/StackedItemImpl.java:15`
- [x] `StackedItemManagerImpl` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/item/StackedItemManagerImpl.java:40`
- [x] `SpawnerListener` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/spawner/listener/SpawnerListener.java:62`
  (indexes spawner types during owning-chunk loads so foreign-region explosion cleanup and drops can run later on the
  block owner; break/place/unload events maintain the index; GUI interactions check both owners)
- [x] `SpawnerLocationKey` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/spawner/listener/SpawnerListener.java:652`
- [x] `SpawnerItemHandler` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/spawner/SpawnerItemHandler.java:23`
- [x] `SpawnerMobEffects` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/spawner/SpawnerMobEffects.java:14`
- [x] `SpawnerRecipeGui` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/spawner/SpawnerRecipeGui.java:25`
- [x] `SpawnerRecipeManager` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/spawner/SpawnerRecipeManager.java:29`
- [x] `SpawnerStackData` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/spawner/SpawnerStackData.java:14`
- [x] `SpawnerUpgradeGui` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/spawner/SpawnerUpgradeGui.java:25` (opens and
  refreshes on the player entity owner, refuses cross-region access, and reads a typed external layout)
- [x] `SpawnerUpgradeService` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/spawner/SpawnerUpgradeService.java:20`
  (implements four capped upgrades, Vault charging, persistence, live block application, and refund/rollback on failure)
- [x] `UpgradeSnapshot` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/spawner/SpawnerUpgradeService.java:204`
  (captures and restores persisted upgrade values when a purchase transaction fails)
- [x] `StackedSpawnerImpl` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/spawner/StackedSpawnerImpl.java:12`
- [x] `StackedSpawnerManagerImpl` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/spawner/StackedSpawnerManagerImpl.java:42`
  (normalized cache lookups and retrying deletion remain; `applyUpgrades` now routes to the upgrade service and persists
  captured base delays)
- [x] `ChunkKey` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/spawner/StackedSpawnerManagerImpl.java:539`
- [x] `StackClearManager` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/StackClearManager.java:41`
- [x] `ChunkLocation` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/StackClearManager.java:178`
- [x] `ChunkKey` - `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/StackClearManager.java:181`
- [x] `CleanupBatch` -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/StackClearManager.java:192`
- [x] Per-world stack cache lifecycle -
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/block/StackedBlockManagerImpl.java:65`,
  `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/stack/spawner/StackedSpawnerManagerImpl.java:76`
- [x] `UltimateStacker` - `UltimateStacker-Plugin/src/main/java/com/songoda/ultimatestacker/UltimateStacker.java:19`

## Findings fixed during the implementation review

- Delayed spawner-spawn callbacks recheck the current spawner type, spawn count, and stack amount on the owning region
  so a type conversion or stack change cannot commit stale spawn data.
- Entity and spawner stack removal now rejects any change that would leave an invalid zero amount.
- A cancelled spawner placement, including cancellation by a later `BlockPlaceEvent` listener, now routes through one
  region-owned rollback that retries database deletion independently of the normal invalid-record cleanup policy; `SKIP`
  and `WARN` cannot discard its cache entry while retaining the rejected row.
- Spawner cache reads now normalize locations consistently, so yaw or pitch on an imported or persisted `Location`
  cannot bypass loaded-record validation, deletion, or hologram updates.
- Spawner upgrade purchases now reject unknown and unimplemented upgrade types before charging, and only report success
  when Vault confirms the withdrawal.
- Stacked block records with null or blank materials are kept out of the cache, and the implementation enforces the
  public non-null material contract.
- Ignored PDC keys are parsed and validated when `MobConfig` loads; invalid entries warn once per load and are ignored
  instead of throwing during entity stacking.
- Legacy stack data migration targets the original stack tables in the configured H2 database.
- Entity stack merges now fire the cancellable `MobStackEvent` before amounts change; cancelled or event-invalidated
  entity pairs remain unmerged.
- Invalid initial entity stack data now falls back to one, and createStack rejects non-positive amounts.
- Explicit loot calculation ignores malformed player UUIDs when determining player kill and damage status.
- Baby-growth splits now restore the source stack and retry markers if spawning or initializing the split entity fails.
- Vanilla loot imports now preserve and evaluate nested `any_of`, `all_of`, inverted, and random chance conditions
  instead of flattening them into conjunctions.
- Added `/ultimatestacker convert <plugin>` for RoseStacker and WildStacker through reflective optional-plugin adapters;
  conversion skips unloaded chunks and already managed locations, and persists each spawner through the destination
  manager. Of the converters exposed by the legacy plugin, only WildStacker had a data-transfer implementation;
  StackMob's entity and spawner conversion methods were empty before its plugin was disabled. Legacy UltimateStacker
  database import remains automatic at startup.
- Malformed legacy YAML now aborts configuration migration before the completion marker is written, leaving the source
  file intact. H2 migration tests assert destination values, idempotence, conflicting-row handling, and source-table
  preservation.
- Legacy `System.Language Mode` now imports the mapped legacy locale values into the current MiniMessage `lang.yml`
  before SongodaCore initializes language data, and reloads translated values while preserving manual modern overrides.
- Spawn egg conversion now checks legacy per-entity permissions, requires one egg per spawner by default, persists
  natural spawners after conversion, and restores the prior block type if persistence fails.
- Entity breed splits now create and validate the new entity before committing source-stack and held-item changes, with
  rollback on failure.
- Corrupt entity, item, and experience stack values now recover to valid amounts; item, block, and orb managers also
  clamp invalid config values and respect disabled-world/eligibility settings.
- Stacked-item UUID index cleanup now runs at `MONITOR` for uncancelled chunk unload and item despawn events, so a later
  plugin cancellation cannot remove the Folia foreign-entity guard for an item that remains alive.
- Loot table GUI child references are read under the shared mutation lock.
- `LootTable.getEntries()` now returns entries from both the legacy flat map and modern pools, and `isEmpty()` includes
  configured roll bounds as promised by the public API.
- The Folia startup enumeration concern was cleared: the plugin descriptor uses `load: STARTUP`, so chunk listeners
  register before world chunks load.

## Folia capability boundaries and evidence

- Cross-region mob merges are intentionally skipped per the user's instruction. Converter operations are rejected on
  Folia because the source plugin APIs do not provide region-safe snapshots. Foreign-region spawner explosions use type
  metadata indexed during owning-chunk loads; unknown foreign blocks are never read off-region.
- The code uses SongodaCore `SchedulerUtils`; neither POM declares a direct Folia dependency. `plugin.yml` still
  declares `folia-supported: true`. Source review and compilation are static evidence only; a live Folia runtime check
  has not been performed.
- A sweep of plugin scheduler call sites found no additional ownership violation: global tasks mutate plugin-wide
  configuration, recipe, or loot-table state; the asynchronous cleanup task prunes concurrent snapshot caches; world and
  entity access is routed through location or entity schedulers. Player-facing callbacks return to the sender's entity
  scheduler.
- `StackClearManager.parsePeriod` rejects overflow using checked multiplication; huge unit values no longer wrap into
  short timer periods. It is region-owned for world access: its global timer snapshots only the concurrent
  chunk-coordinate map, scans each loaded chunk through its location scheduler, and removes each candidate through its
  entity scheduler. `/killall` routes completion messages to the sender's owning scheduler.
- Mob split and replacement paths use `MobEntityStateCopy` for names, equipment, tame ownership, and the species traits
  compared for stacking. Mob stacking in `MobStackCandidates`, `MobStackTask`, and `StackedEntityManagerImpl`
  deliberately skips candidates owned by another region, avoiding off-region entity access.
- Spawner deletion cache lookups use normalized block locations, and deletion retries cover explosions and cancelled
  placements. Explosion drops and persistence cleanup are deferred until the owning region confirms the block was
  removed; tracked and natural spawners use chunk-load cached type metadata. When explosion prevention is enabled, only
  known foreign spawners are removed from the blast list; unrelated blocks remain eligible to explode. Spawner upgrades
  are destination-only and are now implemented.

## Implemented destination spawner upgrade feature

- `StackedSpawnerManager.applyUpgrades` applies persisted spawn count, range, nearby cap, and spawn-rate-scaled delays.
  Upgrade prices/caps and GUI layout are configurable; revision 8 handles old persisted spawner rows. Runtime purchase
  behavior still needs a live server check with an economy provider.

## Converter support constraint

- `/ultimatestacker convert RoseStacker|WildStacker` is available for Paper without optional compile-time dependencies.
  On Folia, converter discovery returns no converters and the command rejects conversion before scheduling or reading
  either source API, so there is no current cross-region snapshot race. Conversion remains unavailable on Folia.
  RoseStacker's current `StackManager` implementation copies stacked-spawner entries into a new `HashMap`, then
  `RoseStackerAPI` wraps that map as unmodifiable; the converter therefore receives a detached collection snapshot on
  Paper. RoseStacker conversion has no legacy counterpart.
- `/ultimatestacker convert UltimateStacker` now explains that same-plugin legacy database records are imported
  automatically at startup. The removed reflective adapter could not work against the baseline API: it called
  `getSpawnerStackManager()` and `getStacks()`, neither of which exists there.

## Build and artifact evidence

- `mvn clean compile` passed for the full reactor after the stale delayed spawner-spawn state guard, API nullability
  Javadoc correction, persisted-break failure handling, and uncancelled item lifecycle cleanup changes were added.
- After implementing spawner upgrades and revising the GUI schema, `mvn clean test-compile` passed for the full reactor;
  `mvn -pl UltimateStacker-Plugin -Dtest=SpawnerUpgradeSchemaMigrationTest test` passed its H2 legacy-schema fixture (1
  test, no failures/errors).
- `git diff --check` passed. `release.yml` now lists only Paper and Purpur for Modrinth; no direct Folia API dependency
  appears in the Maven POMs.
- `mvn package '-Dmaven.antrun.skip=true' -DskipTests` passed and produced
  `UltimateStacker-Plugin/target/UltimateStacker-3.0.0.jar`; tests were skipped and the configured local test-server
  copy was skipped.
- A prior package run before the latest mob-radius guard ran 17 tests with no failures or errors. Those results do not
  cover the latest source edit.
- The latest shaded JAR contains `plugin.yml`, `LegacyLanguageMigration`, the UltimateStacker API, SongodaCore, and
  VInject runtime classes.
- The freshly rebuilt shaded JAR contains `PlayerLootSnapshot`, `MobConfig`, `StackedEntityManagerImpl`,
  `StackedBlockImpl`, `StackedBlockManagerImpl`, `LootTable`, and `plugin.yml`.
- These source, test, and artifact checks do not prove plugin startup or Folia runtime safety; no Paper or Folia server
  was run.
