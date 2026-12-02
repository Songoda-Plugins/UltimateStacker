package com.songoda.ultimatestacker.loot.evaluator;

import com.songoda.core.compatibility.entity.CompatibleEntity;
import com.songoda.core.compatibility.entity.impl.CompatibleFrog;
import com.songoda.ultimatestacker.api.common.Keys;
import com.songoda.ultimatestacker.api.modules.loot.PlayerLootSnapshot;
import com.songoda.ultimatestacker.loot.DropCondition;
import com.songoda.ultimatestacker.loot.LootCondition;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Axolotl;
import org.bukkit.entity.Cat;
import org.bukkit.entity.Entity;
import org.bukkit.entity.MushroomCow;
import org.bukkit.entity.Panda;
import org.bukkit.entity.Parrot;
import org.bukkit.entity.Raider;
import org.bukkit.entity.Sheep;
import org.bukkit.entity.Villager;
import org.bukkit.entity.ZombieVillager;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public final class LootConditionEvaluator {

    private LootConditionEvaluator() {
    }

    public static String resolveEntitySpawnReason(Entity entity) {
        return entity.getEntitySpawnReason().name();
    }

    public static boolean checkConditions(List<String> conditions, List<LootCondition> expressions, Entity entity,
                                          PlayerLootSnapshot killerSnapshot, boolean playerKilled, boolean playerDamaged,
                                          String deathCause) {
        boolean isBaby = (entity instanceof Ageable ageable && !ageable.isAdult());

        boolean hasBabyCondition = false;
        if (conditions != null) {
            for (String cond : conditions) {
                if (cond.equals(DropCondition.IS_BABY.name())) {
                    hasBabyCondition = true;
                    break;
                }
            }
        }
        if (!hasBabyCondition && expressions != null) {
            hasBabyCondition = expressions.stream().anyMatch(LootConditionEvaluator::containsBabyCondition);
        }

        if (isBaby && !hasBabyCondition) {
            return false;
        }

        if (conditions != null) {
            for (String cond : conditions) {
                if (cond == null) {
                    continue;
                }
                boolean inverted = cond.startsWith("!");
                String actualCond = inverted ? cond.substring(1) : cond;

                boolean result = checkSingleCondition(actualCond, entity, killerSnapshot, playerKilled, playerDamaged, deathCause, isBaby);
                if (inverted) {
                    result = !result;
                }

                if (!result) {
                    return false;
                }
            }
        }
        if (expressions != null) {
            for (LootCondition expression : expressions) {
                if (!checkConditionExpression(expression, entity, killerSnapshot, playerKilled, playerDamaged, deathCause, isBaby)) {
                    return false;
                }
            }
        }
        return true;
    }

    public static boolean containsBabyCondition(LootCondition condition) {
        if (condition == null) {
            return false;
        }
        if ("LEAF".equals(condition.getType()) && DropCondition.IS_BABY.name().equals(condition.getValue())) {
            return true;
        }
        return condition.getTerms() != null && condition.getTerms().stream().anyMatch(LootConditionEvaluator::containsBabyCondition);
    }

    public static boolean checkConditionExpression(LootCondition condition, Entity entity, PlayerLootSnapshot killerSnapshot,
                                                   boolean playerKilled, boolean playerDamaged, String deathCause, boolean isBaby) {
        if (condition == null || condition.getType() == null) {
            return true;
        }
        List<LootCondition> terms = condition.getTerms() == null ? List.of() : condition.getTerms();
        return switch (condition.getType()) {
            case "ALL_OF" ->
                    terms.stream().allMatch(term -> checkConditionExpression(term, entity, killerSnapshot, playerKilled, playerDamaged, deathCause, isBaby));
            case "ANY_OF" ->
                    terms.stream().anyMatch(term -> checkConditionExpression(term, entity, killerSnapshot, playerKilled, playerDamaged, deathCause, isBaby));
            case "NOT" ->
                    terms.isEmpty() || !checkConditionExpression(terms.get(0), entity, killerSnapshot, playerKilled, playerDamaged, deathCause, isBaby);
            case "RANDOM_CHANCE" ->
                    ThreadLocalRandom.current().nextDouble() < Math.max(0.0, Math.min(1.0, condition.getChance() + condition.getLootingBonus() * killerSnapshot.lootingLevel()));
            case "LEAF" -> {
                String value = condition.getValue();
                boolean inverted = value != null && value.startsWith("!");
                boolean result = checkSingleCondition(inverted ? value.substring(1) : value, entity, killerSnapshot, playerKilled, playerDamaged, deathCause, isBaby);
                yield inverted ? !result : result;
            }
            default -> true;
        };
    }

    public static boolean checkSingleCondition(String cond, Entity entity, PlayerLootSnapshot killerSnapshot,
                                               boolean playerKilled, boolean playerDamaged, String deathCause, boolean isBaby) {
        Boolean fixedConditionResult = switch (cond) {
            case "IS_ADULT" -> entity != null && !isBaby;
            case "IS_BABY" -> entity != null && isBaby;
            case "minecraft:killed_by_player", "KILLED_BY_PLAYER", "REQUIRE_PLAYER_KILL" -> playerKilled;
            case "REQUIRE_PLAYER_DAMAGE" -> playerDamaged;
            case "REQUIRE_LOOTING" -> killerSnapshot.lootingLevel() > 0;
            case "CHARGED_CREEPER", "FROG_WARM", "FROG_COLD", "FROG_TEMPERATE" ->
                    deathCause != null && deathCause.equals(cond);
            case "SKELETON_SHOT" -> deathCause != null
                    && (deathCause.equals("SKELETON") || deathCause.equals("WITHER_SKELETON") || deathCause.equals("STRAY"));
            case "KILLED_BY_FROG" -> deathCause != null && deathCause.startsWith("FROG");
            case "ZOMBIEFIED" -> entity instanceof ZombieVillager;
            case "RAID_CAPTAIN" -> entity instanceof Raider raider && raider.isPatrolLeader();
            case "ON_FIRE" -> entity != null && entity.getFireTicks() > 0;
            case "KILLED_BY_FIRE_ASPECT" -> killerSnapshot.fireAspectLevel() > 0;
            case "SMELTED_LOOT" ->
                    (entity != null && entity.getFireTicks() > 0) || killerSnapshot.fireAspectLevel() > 0;
            default -> null;
        };
        if (fixedConditionResult != null) {
            return fixedConditionResult;
        }

        int separatorIndex = cond.indexOf(':');
        if (separatorIndex < 0) {
            return true;
        }
        String conditionName = cond.substring(0, separatorIndex);
        String[] conditionParts = conditionName.equals("PDC") ? cond.split(":", 4) : cond.split(":");
        return switch (conditionName) {
            case "SHEEP_COLOR" -> entity instanceof Sheep sheep
                    && sheep.getColor().name().equalsIgnoreCase(conditionParts[1]);
            case "AXOLOTL_VARIANT" -> entity instanceof Axolotl axolotl
                    && axolotl.getVariant().name().equalsIgnoreCase(conditionParts[1]);
            case "FROG_VARIANT" -> entity != null && CompatibleEntity.FROG.isEntity(entity)
                    && new CompatibleFrog(entity).getVariant().toString().equalsIgnoreCase(conditionParts[1]);
            case "CAT_TYPE" -> {
                if (!(entity instanceof Cat cat)) {
                    yield false;
                }
                String type = conditionParts[1];
                try {
                    NamespacedKey catType = (NamespacedKey) cat.getClass().getMethod("getCatType").invoke(cat);
                    yield catType != null && catType.getKey().equalsIgnoreCase(type);
                } catch (Exception e) {
                    yield cat.getCatType().name().equalsIgnoreCase(type);
                }
            }
            case "VILLAGER_TYPE" -> {
                String type = conditionParts[1];
                if (entity instanceof Villager villager) {
                    yield villager.getVillagerType().getKey().getKey().equalsIgnoreCase(type);
                }
                if (entity instanceof ZombieVillager zombieVillager) {
                    yield zombieVillager.getVillagerType().getKey().getKey().equalsIgnoreCase(type);
                }
                yield false;
            }
            case "VILLAGER_PROFESSION" -> {
                String profession = conditionParts[1];
                if (entity instanceof Villager villager) {
                    yield villager.getProfession().toString().equalsIgnoreCase(profession);
                }
                if (entity instanceof ZombieVillager zombieVillager) {
                    yield zombieVillager.getVillagerProfession().toString().equalsIgnoreCase(profession);
                }
                yield false;
            }
            case "MOOSHROOM_VARIANT" -> entity instanceof MushroomCow mooshroom
                    && mooshroom.getVariant().name().equalsIgnoreCase(conditionParts[1]);
            case "PARROT_VARIANT" -> entity instanceof Parrot parrot
                    && parrot.getVariant().name().equalsIgnoreCase(conditionParts[1]);
            case "PANDA_VARIANT" -> entity instanceof Panda panda
                    && panda.getMainGene().name().equalsIgnoreCase(conditionParts[1]);
            case "SPAWN_REASON" -> {
                if (entity == null) {
                    yield false;
                }
                String entityReason = entity.getPersistentDataContainer().get(Keys.SPAWN_REASON, PersistentDataType.STRING);
                if (entityReason == null) {
                    entityReason = resolveEntitySpawnReason(entity);
                }
                yield entityReason != null && entityReason.equalsIgnoreCase(conditionParts[1]);
            }
            case "VEHICLE" -> {
                if (entity == null) {
                    yield false;
                }
                Entity vehicle = entity.getVehicle();
                yield vehicle != null && vehicle.getType().name().equalsIgnoreCase(conditionParts[1]);
            }
            case "PDC" -> {
                if (entity == null || conditionParts.length != 4) {
                    yield false;
                }
                try {
                    NamespacedKey key = new NamespacedKey(conditionParts[1], conditionParts[2]);
                    String expected = conditionParts[3];
                    PersistentDataContainer pdc = entity.getPersistentDataContainer();

                    if (pdc.has(key, PersistentDataType.STRING)) {
                        String val = pdc.get(key, PersistentDataType.STRING);
                        if (expected.equalsIgnoreCase(val)) {
                            yield true;
                        }
                    }
                    if (pdc.has(key, PersistentDataType.INTEGER)) {
                        Integer val = pdc.get(key, PersistentDataType.INTEGER);
                        if (String.valueOf(val).equals(expected)) {
                            yield true;
                        }
                    }
                    if (pdc.has(key, PersistentDataType.DOUBLE)) {
                        Double val = pdc.get(key, PersistentDataType.DOUBLE);
                        if (String.valueOf(val).equals(expected)) {
                            yield true;
                        }
                    }
                    if (pdc.has(key, PersistentDataType.BYTE)) {
                        Byte val = pdc.get(key, PersistentDataType.BYTE);
                        String expClean = expected.replace("b", "").replace("B", "");
                        if (String.valueOf(val).equals(expClean)) {
                            yield true;
                        }
                        if (expected.equalsIgnoreCase("true") && val == 1) {
                            yield true;
                        }
                        if (expected.equalsIgnoreCase("false") && val == 0) {
                            yield true;
                        }
                    }
                } catch (Exception ignored) {
                }
                yield false;
            }
            default -> true;
        };
    }
}
