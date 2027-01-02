package io.github.neworangecatfish.btcf.difficulty;

import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.mob.ShadowZombie;
import io.github.neworangecatfish.btcf.core.nightmare.MonsterTrickRules;
import io.github.neworangecatfish.btcf.core.difficulty.DifficultyMode;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;

/**
 * The world's difficulty mode rules that mobs, campfires, torches and lightning read (BTW's parameter names in the
 * comments). Set from the mode whenever {@code MobRules} is; the fields start at Standard.
 */
public final class ModeRules {
    private ModeRules() {}

    public static volatile double zombieFollowMultiplier = 1.0;        // ZombieFollowDistanceMultiplier
    public static volatile double creeperFollowMultiplier = 1.0;       // CreeperFollowDistanceMultiplier
    public static volatile double skeletonRangeMultiplier = 1.0;       // SkeletonTargetDistanceMultiplier
    public static volatile double verticalTargetDistance = 4.0;        // VerticalTargetDistance
    public static volatile boolean creepersBreachWalls;                // CanCreepersBreachWalls
    public static volatile boolean zombieVillagersBreakBlocks = true;  // CanZombieVillagersBreakBlocks
    public static volatile boolean endermenMovePlayers;                // CanEndermenMovePlayers
    public static volatile boolean skeletonsArePyromaniacs;            // AreSkeletonsPyromaniacs
    public static volatile boolean burningEntitiesSetFires;            // ShouldBurningEntitiesSetFires
    public static volatile boolean campfiresTrampled;                  // ShouldCampfiresBeTrampled
    public static volatile boolean ghastFireballsAngerPigmen = true;   // ShouldGhastFireballsAngerPigmen
    public static volatile boolean largeAnimalsKick = true;            // ShouldLargeAnimalsKick
    public static volatile float animalKickStrength = 1.0F;            // AnimalKickStrengthMultiplier
    public static volatile boolean lightningStartsFires = true;        // ShouldLightningStartFires
    public static volatile boolean netherTorchesStartFires = true;     // ShouldNetherCoalTorchesStartFires
    public static volatile boolean witherSkeletonsUnderground;         // ShouldWitherSkeletonsSpawnUnderground
    public static volatile boolean tallGrassDropsSeeds;                // ShouldTallGrassDropWheatSeeds

    public static void apply(DifficultyMode mode) {
        zombieFollowMultiplier = mode.getDouble("ZombieFollowDistanceMultiplier");
        creeperFollowMultiplier = mode.getDouble("CreeperFollowDistanceMultiplier");
        skeletonRangeMultiplier = mode.getDouble("SkeletonTargetDistanceMultiplier");
        verticalTargetDistance = mode.getDouble("VerticalTargetDistance");
        creepersBreachWalls = mode.getBool("CanCreepersBreachWalls");
        zombieVillagersBreakBlocks = mode.getBool("CanZombieVillagersBreakBlocks");
        endermenMovePlayers = mode.getBool("CanEndermenMovePlayers");
        skeletonsArePyromaniacs = mode.getBool("AreSkeletonsPyromaniacs");
        burningEntitiesSetFires = mode.getBool("ShouldBurningEntitiesSetFires");
        campfiresTrampled = mode.getBool("ShouldCampfiresBeTrampled");
        ghastFireballsAngerPigmen = mode.getBool("ShouldGhastFireballsAngerPigmen");
        largeAnimalsKick = mode.getBool("ShouldLargeAnimalsKick");
        animalKickStrength = (float) mode.getDouble("AnimalKickStrengthMultiplier");
        lightningStartsFires = mode.getBool("ShouldLightningStartFires");
        netherTorchesStartFires = mode.getBool("ShouldNetherCoalTorchesStartFires");
        witherSkeletonsUnderground = mode.getBool("ShouldWitherSkeletonsSpawnUnderground");
        tallGrassDropsSeeds = mode.getBool("ShouldTallGrassDropWheatSeeds");
    }

    /** How far up or down this mob notices a player. Nightmare Mode replaces BTW's value with its own. */
    public static double verticalTargetDistance(Mob mob) {
        if (NightmareState.enabled() && mob instanceof Monster) {
            return MonsterTrickRules.sightHeight(mob instanceof AbstractSkeleton, mob instanceof ShadowZombie);
        }
        return verticalTargetDistance;
    }

    /** The mobs that had BTW's target goal with its height limit. */
    public static boolean limitsHeight(Mob mob) {
        EntityType<?> type = mob.getType();
        return type == EntityType.ZOMBIE || type == EntityType.ZOMBIE_VILLAGER || type == EntityType.HUSK
                || type == EntityType.SKELETON || type == EntityType.STRAY || type == EntityType.WITHER_SKELETON
                || type == EntityType.CREEPER || type == EntityType.WITCH;
    }
}
