# Mob stacking parity review

Reference: `H:/Dev/Songoda/UltimateStackerLegacy`, version 4.10.0.
Destination: UltimateStacker 5.0.0-SNAPSHOT using SongodaCore 5.0.2-SNAPSHOT.
Scope: periodic processing, chunk discovery, candidate search, instant stacking,
merge invariants, related configuration migration, and optional stacking protections.
The legacy checkout was read without edits.

## Legacy algorithm

`tasks/StackingTask.java` schedules one asynchronous coordinator, defaulting to five
ticks. It obtains living-entity snapshots synchronously, filters those snapshots,
then queues the actual merges synchronously. Each unprocessed base absorbs every
compatible neighboring stack that fits. It writes the survivor once for that group.
There is no per-chunk repeating task or persistent unsuccessful-search marker.

The reference is not a safe Folia scheduler: it reads live entity state asynchronously,
shares a mutable processed list across queued work, and snapshots the world list only
when constructed. Those implementation defects are not reproduced.

## Findings and corrections

| Area | Regression found | Current implementation |
| --- | --- | --- |
| Discovery and timers | One timer per loaded chunk, including empty and disabled worlds | Core `EntityTaskScheduler`: one synchronous Paper scan timer; Folia native entity timers with add/load discovery, safe coordinate bootstrap, retirement, interval updates, and explicit close |
| Disabled processing | Chunk arrays still enumerated while the mob module was disabled | Paper checks enabled before obtaining worlds or entities; Folia skips processing through the enabled predicate |
| Retrying | A failed search wrote a session marker that could suppress stacking until reload | No persistent negative-result cache; each pass has a fresh local processed set |
| Crowd throughput | Periodic processing stopped after its first successful pair | Every eligible candidate can be absorbed in one visit; the common path writes the survivor once |
| Public events | Batching could change cancellation behavior | Registered `MobStackEvent` listeners keep pairwise events; the batch path also checks cancellation and revalidates live source/target amounts and locations |
| Configured minimum | Pair-level minimum made five single mobs unable to form a minimum-five stack | Minimum is checked against the eligible group before any mob is consumed; existing stacks can continue to grow |
| Amount safety | Self-merge removed its host; event callbacks could invalidate cached wrappers | Distinct hosts, same world, ownership, live PDC snapshots, event revalidation, and a scoped reentrancy guard |
| Initial spawner amount | Amount above the maximum was discarded | Full amount retained; periodic splitting preserves the remainder and caps creation at 16 new hosts per visit |
| Split failure | Preparation exceptions could leave an extra child or lose a source amount | Initialize the child before decrementing the source; remove failed children and restore committed source amounts |
| Eligibility | Instant spawning bypassed custom-name and surface rules | Shared manager eligibility for task, instant stacking, and direct API merges; ground or swimming for non-flying mobs |
| Trait checks | Many migrated checks were ignored, and differing equipment could disappear | Legacy AI, baby, size, profession, saddle, horse, fish, and other supported checks restored; protected equipment prevents merging |
| Split traits | Some traits compared during merging were not copied to split hosts | AI, zombie age, equipment, horse, villager, fish, phantom, fox, hoglin, and modern checked traits copied |
| Survivor selection | Instant spawning could merge flying mobs upwards | Shared lower-flying/oldest/youngest selection |
| Paper spatial search | A square of chunk entity arrays was scanned for every ordinary search | Native spatial query through Core; Folia reads only owned, loaded chunks and owned entities |
| Search migration | Legacy search diameter was copied as a modern half-extent | Legacy value is divided by two; explicit modern values are preserved |
| Whole-chunk migration | A legacy block distance became a chunk distance and widened the search | Migrated configurations use radius unit `BLOCKS` and preserve the legacy perimeter-plus-center enumeration; existing modern settings retain `CHUNKS` |
| Protections | WorldGuard `mob-stacking` and MythicMobs identification were missing | Shared optional Core hooks, WorldGuard flag registration during load, and direct custom-mob lookup with class-scoped cached accessors |

## Reproducible operation checks

`MobStackTaskParityTest` executes the production task and manager using mutable PDC
fixtures and an instrumented spatial query. These are operation counts, not elapsed-time
or TPS benchmarks and not execution of the old plugin JAR.

| Scenario | Result in one owner-local pass |
| --- | --- |
| 100 single mobs, sufficient capacity, no external merge listener | One spatial query, one survivor amount write, amount 100 preserved |
| 100 single mobs with legacy default capacity 15 and minimum 5 | Seven resulting hosts, seven spatial queries and seven survivor amount writes, amount 100 preserved |
| Five single mobs with minimum 5 | One stack forms in one visit |
| Four single mobs with minimum 5 | No partial consumption |
| Isolated mobs move together on a later pass | They merge, including when world daylight time is unchanged |
| Amount 30 with maximum 10 | Three positive stacks of 10, no zero-sized extra host |
| Amount 10^40 with maximum 10 | At most 16 new hosts in one visit; the full remainder is conserved |
| Legacy whole-chunk radius 1 at chunk center | One chunk entity array read, rather than nine |
| Legacy block radius 32 at chunk center | 17 chunk entity array reads, preserving perimeter plus center |

Additional tests cover event cancellation, source and target mutation, reentrant calls,
self-merges, partial transfers, named mobs, protected equipment, flying selection,
split rollback, selected copied traits, migration precedence, native timer retirement,
reload interval changes, and class inspection without native Folia task classes.

## Deliberate safety and compatibility differences

- Legacy does not support Folia. Cross-region merges remain excluded; both hosts must
  be owned by the executing region. No asynchronous transfer pretends to be an atomic merge.
- Folia timers are attached to eligible living entities, not empty chunks. Core retains
  only live task handles for cancellation; no UUID/entity gameplay registry was added.
- The legacy minimum and per-type stack-count fields were read but unused. The current
  configuration implements them; tests prevent its minimum from deadlocking formation.
- New configuration defaults are not silently changed to legacy defaults. Migration
  preserves submitted values and effective search geometry. Previously migrated modern
  files and explicit modern radius choices are not guessed or rewritten retroactively.
- Legacy overstack splitting, surface logic, and custom-mob blacklist handling contained
  defects. Positive amounts, grounded/swimming intent, and custom-state protection take
  precedence over reproducing those defects.
- External merge listeners and optional protection providers add real work. Their
  cancellation and protection behavior is preserved instead of bypassed for timing claims.

## Validation and remaining runtime work

UltimateStacker reactor tests and packaging are run against the locally installed Core
snapshot: `mvn clean verify -Dmaven.antrun.skip=true` passes with 63 tests, no failures,
and no server-copy step. The rebuilt JAR contains the new scheduler, excludes the old
chunk listener, and embeds byte-identical Core scheduler/query/hook classes from the
installed snapshot.

Core's 35 focused ownership, ticker, hook, and spatial-query tests pass. Its full
suite runs 76 tests with the previously existing single failure in
`SongodaPluginLifecycleTest.registersBuiltInDatabaseAndYamlSerializers`, unrelated to
stacking. The local Core install uses `-DskipTests` after the focused tests; this is not
a claim that its full test suite is green. Reactor-wide `mvn clean install -DskipTests`
successfully compiles production and test sources before installing the local snapshot.

No live Paper/Folia load test or profiler capture has been performed. Matching fixture
operation counts verifies the removed algorithmic regressions; it cannot prove equal
milliseconds, TPS, or memory use on a real server. Runtime acceptance requires the same
settings and mob scenes on legacy/current Paper, followed by Folia movement, chunk
unload/reload, interval reload, shutdown, and installed WorldGuard/MythicMobs checks.
