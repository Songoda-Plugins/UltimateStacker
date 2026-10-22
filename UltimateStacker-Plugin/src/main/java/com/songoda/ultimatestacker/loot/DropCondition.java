package com.songoda.ultimatestacker.loot;

import lombok.Getter;
import org.bukkit.entity.EntityType;

import java.util.Set;
import java.util.function.Predicate;

@Getter
public enum DropCondition {
    REQUIRE_PLAYER_DAMAGE("Require player to damage the entity", type -> true),
    REQUIRE_PLAYER_KILL("Require player to kill the entity", type -> true),
    MIN_STACK_SIZE("Minimum stack size required", type -> true),
    PER_STACK_SCALING("Scale drops based on stack size", type -> true),
    KILLED_BY_PLAYER("Killed by Player", type -> true),
    CHARGED_CREEPER("Killed by Charged Creeper", type -> type == EntityType.CREEPER || type == EntityType.ZOMBIE || type == EntityType.SKELETON || type == EntityType.PIGLIN),
    SKELETON_SHOT("Killed by Skeleton", type -> type == EntityType.CREEPER),
    KILLED_BY_FROG("Killed by Frog", type -> type == EntityType.MAGMA_CUBE || type == EntityType.SLIME),
    FROG_WARM("Killed by Warm Frog", type -> type == EntityType.MAGMA_CUBE || type == EntityType.SLIME),
    FROG_COLD("Killed by Cold Frog", type -> type == EntityType.MAGMA_CUBE || type == EntityType.SLIME),
    FROG_TEMPERATE("Killed by Temperate Frog", type -> type == EntityType.MAGMA_CUBE || type == EntityType.SLIME),
    RAID_CAPTAIN("Must be a Raid Captain", type -> Set.of(EntityType.PILLAGER, EntityType.VINDICATOR, EntityType.EVOKER, EntityType.RAVAGER, EntityType.WITCH).contains(type)),
    PERSISTENT_DATA("Check for specific Persistent Data (PDC)", type -> true),
    REQUIRE_LOOTING("Require Looting Enchantment", type -> true),
    ON_FIRE("Entity must be on fire", type -> true),
    KILLED_BY_FIRE_ASPECT("Killed with a Fire Aspect weapon", type -> true),
    SMELTED_LOOT("Entity on fire or killed by Fire Aspect", type -> true),
    SHEEP_COLOR("Check for specific sheep color", type -> type == EntityType.SHEEP),
    FROG_VARIANT("Check for specific frog variant", type -> type.name().contains("FROG")),
    SPAWN_REASON("Check for specific spawn reason", type -> true),
    AXOLOTL_VARIANT("Check for specific axolotl variant", type -> type == EntityType.AXOLOTL),
    VILLAGER_TYPE("Check for specific villager type", type -> type == EntityType.VILLAGER || type == EntityType.ZOMBIE_VILLAGER),
    VILLAGER_PROFESSION("Check for specific villager profession", type -> type == EntityType.VILLAGER || type == EntityType.ZOMBIE_VILLAGER),
    CAT_TYPE("Check for specific cat type", type -> type == EntityType.CAT),
    ZOMBIEFIED("Entity must be zombified (Zombie Villager)", type -> type == EntityType.ZOMBIE_VILLAGER),
    MOOSHROOM_VARIANT("Check for specific mooshroom variant", type -> type.name().contains("MOOSHROOM")),
    PARROT_VARIANT("Check for specific parrot variant", type -> type == EntityType.PARROT),
    PANDA_VARIANT("Check for specific panda variant", type -> type == EntityType.PANDA),
    IS_ADULT("Entity must be an adult", type -> true),
    IS_BABY("Entity must be a baby", type -> true),
    VEHICLE("Entity must be riding a specific vehicle", type -> true);


    private final String description;
    private final Predicate<EntityType> relevancePredicate;

    DropCondition(String description, Predicate<EntityType> relevancePredicate) {
        this.description = description;
        this.relevancePredicate = relevancePredicate;
    }

    public boolean isRelevant(EntityType type, java.util.List<String> currentConditions) {
        if (currentConditions != null && currentConditions.stream().anyMatch(c -> c != null && c.startsWith(this.name()))) {
            return true;
        }
        if (type == null) {
            return true;
        }
        return relevancePredicate.test(type);
    }
}

