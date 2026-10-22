# UltimateStacker API review checklist

Generated from active Java type declarations in `UltimateStacker-API/src/main/java` using a declaration regex with
comment filtering. Check a type only after reviewing nullability annotations, public Javadocs, formatting, and API
contract quality.

- [x] `CleanupAction` - `UltimateStacker-API/src/main/java/com/songoda/ultimatestacker/api/common/CleanupAction.java:6`
- [x] `Keys` - `UltimateStacker-API/src/main/java/com/songoda/ultimatestacker/api/common/Keys.java:18`
- [x] `Module` - `UltimateStacker-API/src/main/java/com/songoda/ultimatestacker/api/common/Module.java:6`
- [x] `NaturalSpawnerNoPermissionBehavior` -
  `UltimateStacker-API/src/main/java/com/songoda/ultimatestacker/api/common/NaturalSpawnerNoPermissionBehavior.java:7`
- [x] `Stackable` - `UltimateStacker-API/src/main/java/com/songoda/ultimatestacker/api/common/Stackable.java:16`
- [x] `BlockStackEvent` -
  `UltimateStacker-API/src/main/java/com/songoda/ultimatestacker/api/event/block/BlockStackEvent.java:13`
- [x] `CancellableEventBase` -
  `UltimateStacker-API/src/main/java/com/songoda/ultimatestacker/api/event/CancellableEventBase.java:8`
- [x] `MobStackEvent` -
  `UltimateStacker-API/src/main/java/com/songoda/ultimatestacker/api/event/entity/MobStackEvent.java:15`
- [x] `EventBase` - `UltimateStacker-API/src/main/java/com/songoda/ultimatestacker/api/event/EventBase.java:10`
- [x] `ItemStackEvent` -
  `UltimateStacker-API/src/main/java/com/songoda/ultimatestacker/api/event/item/ItemStackEvent.java:13`
- [x] `StackedItemSpawnEvent` -
  `UltimateStacker-API/src/main/java/com/songoda/ultimatestacker/api/event/item/StackedItemSpawnEvent.java:16`
- [x] `UltimateStackerLoadEvent` -
  `UltimateStacker-API/src/main/java/com/songoda/ultimatestacker/api/event/plugin/UltimateStackerLoadEvent.java:11`
- [x] `SpawnerBreakEvent` -
  `UltimateStacker-API/src/main/java/com/songoda/ultimatestacker/api/event/spawner/SpawnerBreakEvent.java:14`
- [x] `SpawnerPlaceEvent` -
  `UltimateStacker-API/src/main/java/com/songoda/ultimatestacker/api/event/spawner/SpawnerPlaceEvent.java:14`
- [x] `LootEntry` -
  `UltimateStacker-API/src/main/java/com/songoda/ultimatestacker/api/modules/loot/entry/LootEntry.java:16`
- [x] `LootManager` -
  `UltimateStacker-API/src/main/java/com/songoda/ultimatestacker/api/modules/loot/LootManager.java:21`
- [x] `LootTable` - `UltimateStacker-API/src/main/java/com/songoda/ultimatestacker/api/modules/loot/LootTable.java:13`
- [x] `PlayerLootSnapshot` -
  `UltimateStacker-API/src/main/java/com/songoda/ultimatestacker/api/modules/loot/PlayerLootSnapshot.java:11`
- [x] `StackedBlock` -
  `UltimateStacker-API/src/main/java/com/songoda/ultimatestacker/api/modules/stack/block/StackedBlock.java:10`
- [x] `StackedBlockManager` -
  `UltimateStacker-API/src/main/java/com/songoda/ultimatestacker/api/modules/stack/block/StackedBlockManager.java:20`
- [x] `StackedEntity` -
  `UltimateStacker-API/src/main/java/com/songoda/ultimatestacker/api/modules/stack/entity/StackedEntity.java:14`
- [x] `StackedEntityManager` -
  `UltimateStacker-API/src/main/java/com/songoda/ultimatestacker/api/modules/stack/entity/StackedEntityManager.java:22`
- [x] `StackedItem` -
  `UltimateStacker-API/src/main/java/com/songoda/ultimatestacker/api/modules/stack/item/StackedItem.java:17`
- [x] `StackedItemManager` -
  `UltimateStacker-API/src/main/java/com/songoda/ultimatestacker/api/modules/stack/item/StackedItemManager.java:22`
- [x] `StackedSpawner` -
  `UltimateStacker-API/src/main/java/com/songoda/ultimatestacker/api/modules/stack/spawner/StackedSpawner.java:8`
- [x] `StackedSpawnerManager` -
  `UltimateStacker-API/src/main/java/com/songoda/ultimatestacker/api/modules/stack/spawner/StackedSpawnerManager.java:17`
  (the implementation now applies persisted upgrade values through SongodaCore's scheduler ownership checks)
- [x] `UltimateStackerApi` -
  `UltimateStacker-API/src/main/java/com/songoda/ultimatestacker/api/UltimateStackerApi.java:20`

## Findings fixed during the follow-up review

- Expanded `StackedSpawnerManager.createStackedSpawner` nullability documentation to include persistence failure and
  cancellation by a `SpawnerPlaceEvent` listener.
- Added dedicated Bukkit handler lists to `ItemStackEvent` and `StackedItemSpawnEvent`; both had inherited the shared
  base handler list.
- Corrected `LootManager.editLootTables` documentation: its default method runs on the caller thread and does not
  serialize concurrent mutations, although the UltimateStacker implementation currently adds synchronization.
- Corrected `SpawnerBreakEvent.getHandlers()` documentation and generalized `Stackable.getAmount()` wording to match
  their actual contracts.
- Documented that `StackedEntityManager.createStack` requires a positive amount; the implementation now enforces this
  before writing the entity stack value.
- Scoped `MobStackEvent` to cancellable entity merges, documented the target stack visible to listeners, and wired the
  event into `mergeStack` before amount mutation.
- Documented and enforced non-negative enchantment levels in the public `PlayerLootSnapshot` record constructor.

## Spawner upgrade API contract

- `StackedSpawner` exposes typed upgrade value accessors, and the manager applies those values through the plugin
  implementation. All spawner upgrade value access must occur on the owning region.

