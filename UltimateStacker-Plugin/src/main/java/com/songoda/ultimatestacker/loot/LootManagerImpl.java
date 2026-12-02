package com.songoda.ultimatestacker.loot;

import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.core.hooks.internal.ReloadHook;
import com.songoda.core.vinject.annotation.RegisterReloadHook;
import com.songoda.ultimatestacker.UltimateStacker;
import com.songoda.ultimatestacker.api.modules.loot.LootContext;
import com.songoda.ultimatestacker.api.modules.loot.LootManager;
import com.songoda.ultimatestacker.config.LootTablesConfig;
import com.songoda.ultimatestacker.config.MobConfig;
import com.songoda.ultimatestacker.loot.LootTable;
import com.songoda.ultimatestacker.loot.evaluator.LootCatalogSnapshot;
import com.songoda.ultimatestacker.loot.evaluator.LootDropGenerator;
import com.songoda.ultimatestacker.loot.evaluator.LootTableCopier;
import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.component.Component;
import net.vortexdevelopment.vinject.annotation.lifecycle.PostConstruct;
import net.vortexdevelopment.vinject.di.ConfigurationContainer;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;

import org.bukkit.inventory.ItemStack;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;


import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicReference;

@Component
@RegisterReloadHook(priority = 0)
public class LootManagerImpl implements LootManager, ReloadHook {

    private final Map<EntityType, LootTable> runtimeLootTables = new ConcurrentHashMap<>();
    private final AtomicReference<LootCatalogSnapshot> lootCatalog = new AtomicReference<>(LootCatalogSnapshot.EMPTY);
    @Inject
    private LootTablesConfig lootTablesConfig;
    @Inject
    private MobConfig mobConfig;

    private static String resolveEntitySpawnReason(Entity entity) {
        return entity.getEntitySpawnReason().name();
    }

    @PostConstruct
    public void loadLootCatalog() {
        publishLootCatalog();
    }

    @Override
    public void onReload() {
        publishLootCatalog();
    }

    @Override
    public @NotNull LootTable getLootTable(@NotNull Entity entity) {
        return getModelLootTable(entity);
    }

    private LootTable getModelLootTable(Entity entity) {
        String specializedId = getSpecializedId(entity);
        if (specializedId != null) {
            LootTable table = findLootTable(specializedId);
            if (table != null && !table.isEmpty()) {
                return table;
            }
        }
        return getModelLootTable(entity.getType());
    }

    private synchronized LootTable findLootTable(String id) {
        synchronized (LootTablesConfig.MUTATION_LOCK) {
            if (lootTablesConfig != null) {
                List<LootTable> tables = lootTablesConfig.getTables();
                if (tables != null) {
                    for (LootTable table : tables) {
                        if (matches(table.getId(), id)) {
                            return table;
                        }
                    }
                }
            }
            return null;
        }
    }

    private String getSpecializedId(Entity entity) {
        return LootTableCopier.getSpecializedId(entity);
    }

    @Override
    public @NotNull LootTable getLootTable(@NotNull EntityType entityType) {
        return getModelLootTable(entityType);
    }

    private synchronized LootTable getModelLootTable(EntityType entityType) {
        synchronized (LootTablesConfig.MUTATION_LOCK) {
            String id = entityType.name().toLowerCase(Locale.ROOT);
            if (lootTablesConfig != null) {
                List<LootTable> tables = lootTablesConfig.getTables();
                if (tables != null) {
                    for (LootTable table : tables) {
                        if (table.getEntityTypeEnum() == entityType) {
                            return table;
                        }
                        if (matches(table.getId(), id)) {
                            return table;
                        }
                    }
                }

                // Create and add if not found in config
                LootTable table = new LootTable(entityType);
                if (tables != null) {
                    tables.add(table);
                } else {
                    runtimeLootTables.put(entityType, table);
                }
                return table;
            }

            return runtimeLootTables.computeIfAbsent(entityType, LootTable::new);
        }
    }

    @Override
    public synchronized void setLootTable(@NotNull EntityType entityType, @NotNull com.songoda.ultimatestacker.api.modules.loot.LootTable lootTable) {
        synchronized (LootTablesConfig.MUTATION_LOCK) {
            runtimeLootTables.put(entityType, copyTable(lootTable));
            publishLootCatalog();
        }
    }

    @Override
    public synchronized void addLootEntry(@NotNull EntityType entityType, @NotNull com.songoda.ultimatestacker.api.modules.loot.entry.LootEntry entry) {
        synchronized (LootTablesConfig.MUTATION_LOCK) {
            LootTable table = getModelLootTable(entityType);
            table.addEntry(entry);
            publishLootCatalog();
        }
    }

    @Override
    public synchronized void removeLootEntry(@NotNull EntityType entityType, @NotNull com.songoda.ultimatestacker.api.modules.loot.entry.LootEntry entry) {
        synchronized (LootTablesConfig.MUTATION_LOCK) {
            LootTable table = getModelLootTable(entityType);
            if (table != null) {
                table.removeEntry(entry);
                publishLootCatalog();
            }
        }
    }

    @Override
    public @Nullable LootTable getLootTable(@NotNull String id) {
        return getModelLootTable(id);
    }

    private synchronized LootTable getModelLootTable(String id) {
        synchronized (LootTablesConfig.MUTATION_LOCK) {
            if (lootTablesConfig != null) {
                List<LootTable> tables = lootTablesConfig.getTables();
                if (tables != null) {
                    for (LootTable table : tables) {
                        if (matches(table.getId(), id)) {
                            return table;
                        }
                    }
                }

                // Create new
                LootTable table = new LootTable(id);
                if (tables != null) {
                    tables.add(table);
                }
                return table;
            }
            return null;
        }
    }

    private boolean matches(String tableId, String inputId) {
        if (tableId == null || inputId == null) {
            return false;
        }
        String normalizedTable = tableId.toLowerCase(Locale.ROOT).replace("_", "/");
        String normalizedInput = inputId.toLowerCase(Locale.ROOT).replace("_", "/").replace("minecraft:", "");
        return normalizedTable.equals(normalizedInput);
    }

    @Override
    public synchronized void addLootEntry(@NotNull String tableId, @NotNull com.songoda.ultimatestacker.api.modules.loot.entry.LootEntry entry) {
        synchronized (LootTablesConfig.MUTATION_LOCK) {
            LootTable table = getModelLootTable(tableId);
            if (table != null) {
                table.addEntry(entry);
                publishLootCatalog();
            }
        }
    }

    @Override
    public synchronized void removeLootEntry(@NotNull String tableId, @NotNull com.songoda.ultimatestacker.api.modules.loot.entry.LootEntry entry) {
        synchronized (LootTablesConfig.MUTATION_LOCK) {
            LootTable table = getModelLootTable(tableId);
            if (table != null) {
                table.removeEntry(entry);
                publishLootCatalog();
            }
        }
    }

    @Override
    public @NotNull Map<ItemStack, BigInteger> generateLoot(@NotNull LootContext context) {
        return LootDropGenerator.generateLoot(context, lootCatalog.get(), mobConfig);
    }

    @Override
    public @NotNull BigInteger generateExp(@NotNull LootContext context) {
        return LootDropGenerator.generateExp(context, lootCatalog.get());
    }


    @Override
    public synchronized Map<EntityType, com.songoda.ultimatestacker.api.modules.loot.LootTable> getAllLootTables() {
        synchronized (LootTablesConfig.MUTATION_LOCK) {
            Map<EntityType, com.songoda.ultimatestacker.api.modules.loot.LootTable> all = new LinkedHashMap<>();
            if (lootTablesConfig != null && lootTablesConfig.getTables() != null) {
                for (LootTable table : lootTablesConfig.getTables()) {
                    EntityType type = table.getEntityTypeEnum();
                    if (type != null) {
                        all.put(type, table);
                    }
                }
            }
            all.putAll(runtimeLootTables);
            return all;
        }
    }

    @Override
    public synchronized @NotNull Collection<String> getLootTableIds() {
        synchronized (LootTablesConfig.MUTATION_LOCK) {
            LinkedHashSet<String> ids = new LinkedHashSet<>();
            if (lootTablesConfig != null && lootTablesConfig.getTables() != null) {
                for (LootTable table : lootTablesConfig.getTables()) {
                    if (table.getId() != null) {
                        ids.add(table.getId());
                    }
                }
            }
            runtimeLootTables.values().stream()
                    .map(LootTable::getId)
                    .filter(Objects::nonNull)
                    .forEach(ids::add);
            return List.copyOf(ids);
        }
    }

    private synchronized LootTable copyTable(com.songoda.ultimatestacker.api.modules.loot.LootTable source) {
        return LootTableCopier.copyTable(source);
    }

    @Override
    public synchronized void saveLootTables() {
        synchronized (LootTablesConfig.MUTATION_LOCK) {
            try {
                if (lootTablesConfig != null && lootTablesConfig.getTables() != null) {
                    for (LootTable table : lootTablesConfig.getTables()) {
                        ConfigurationContainer.getInstance().saveItemObject(table);
                    }
                }
            } finally {
                // Keep runtime generation consistent with the editor model even if persistence fails.
                publishLootCatalog();
            }
        }
    }

    @Override
    public synchronized void editLootTables(Runnable edit) {
        synchronized (LootTablesConfig.MUTATION_LOCK) {
            Objects.requireNonNull(edit, "edit").run();
            saveLootTables();
        }
    }

    @Override
    public CompletionStage<Void> editLootTablesAsync(Runnable edit) {
        Objects.requireNonNull(edit, "edit");
        CompletableFuture<Void> result = new CompletableFuture<>();
        try {
            SchedulerUtils.runTask(UltimateStacker.getInstance(), () -> {
                try {
                    editLootTables(edit);
                    result.complete(null);
                } catch (Throwable throwable) {
                    result.completeExceptionally(throwable);
                }
            });
        } catch (Throwable throwable) {
            result.completeExceptionally(throwable);
        }
        return result;
    }

    private void publishLootCatalog() {
        Map<String, LootTable> byId = new LinkedHashMap<>();
        Map<EntityType, LootTable> byType = new HashMap<>();
        Map<EntityType, LootTable> runtimeByType = new HashMap<>();
        IdentityHashMap<com.songoda.ultimatestacker.api.modules.loot.LootTable, LootTable> copies = new IdentityHashMap<>();

        synchronized (LootTablesConfig.MUTATION_LOCK) {
            if (lootTablesConfig != null && lootTablesConfig.getTables() != null) {
                for (LootTable source : new ArrayList<>(lootTablesConfig.getTables())) {
                    LootTable table = copyTable(source, copies);
                    if (table.getId() != null) {
                        byId.putIfAbsent(normalizeTableId(table.getId()), table);
                    }
                    EntityType type = table.getEntityTypeEnum();
                    if (type != null) {
                        byType.putIfAbsent(type, table);
                    }
                }
            }

            for (Map.Entry<EntityType, LootTable> entry : runtimeLootTables.entrySet()) {
                LootTable table = copyTable(entry.getValue(), copies);
                runtimeByType.put(entry.getKey(), table);
                if (table.getId() != null) {
                    byId.putIfAbsent(normalizeTableId(table.getId()), table);
                }
            }
        }

        lootCatalog.set(new LootCatalogSnapshot(
                Collections.unmodifiableMap(byId),
                Collections.unmodifiableMap(byType),
                Collections.unmodifiableMap(runtimeByType)
        ));
    }

    private LootTable copyTable(com.songoda.ultimatestacker.api.modules.loot.LootTable source,
                                IdentityHashMap<com.songoda.ultimatestacker.api.modules.loot.LootTable, LootTable> copies) {
        return LootTableCopier.copyTable(source, copies);
    }

    private String normalizeTableId(String tableId) {
        return tableId.toLowerCase(Locale.ROOT).replace("_", "/").replace("minecraft:", "");
    }
}


