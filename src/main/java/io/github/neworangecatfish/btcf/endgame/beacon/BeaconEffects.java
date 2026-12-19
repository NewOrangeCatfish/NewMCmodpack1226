package io.github.neworangecatfish.btcf.endgame.beacon;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.endgame.EndgameRegistry;
import io.github.neworangecatfish.btcf.endgame.SoulforgedArmor;
import io.github.neworangecatfish.btcf.endgame.logic.BeaconRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.registries.ForgeRegistries;

/** What each beacon effect does to a player or to the world. Server side only. */
public final class BeaconEffects {
    private BeaconEffects() {}

    /** Mobs and spawn rules count monsters against this cap (+25%) for the ender antenna. */
    public static final int MONSTER_CAP = 90;
    /** Night vision flickers below 200 ticks in 1.20.1, so it is granted a little longer than BTW's 180. */
    public static final int NIGHT_VISION_DURATION = 240;

    /** Applies the effect of one beacon kind at the given pyramid level to a player (the per-player update). */
    public static void applyToPlayer(ServerPlayer player, BeaconKind kind, int level) {
        switch (kind) {
            case HASTE -> potion(player, MobEffects.DIG_SPEED, kind.effectDuration(), level - 1);
            case FORTUNE -> potion(player, EndgameRegistry.FORTUNE.get(), kind.effectDuration(), level - 1);
            case LOOTING -> potion(player, EndgameRegistry.LOOTING.get(), kind.effectDuration(), level - 1);
            case TRUE_SIGHT -> potion(player, EndgameRegistry.TRUE_SIGHT.get(), kind.effectDuration(), 0);
            case NIGHT_VISION -> potion(player, MobEffects.NIGHT_VISION, NIGHT_VISION_DURATION, 0);
            case HELLFIRE -> potion(player, MobEffects.FIRE_RESISTANCE, kind.effectDuration(), 0);
            case NAUSEA -> nausea(player, kind);
            case COMPANION -> {
                if (level >= BeaconRules.COMPANION_MIN_LEVEL && player.getRandom().nextInt(BeaconRules.COMPANION_ROLL) == 0) {
                    dropDung(player);
                }
            }
            default -> { }
        }
    }

    private static void potion(ServerPlayer p, MobEffect effect, int duration, int amplifier) {
        p.addEffect(new MobEffectInstance(effect, duration, Math.max(0, amplifier), true, true));
    }

    private static void nausea(ServerPlayer p, BeaconKind kind) {
        if (p.getAbilities().instabuild || SoulforgedArmor.wearingFullSuit(p)) return;
        potion(p, MobEffects.CONFUSION, kind.effectDuration(), 0);
        // vanilla poison ticks every 25 ticks at amplifier 0; BTW adds poison when the world tick lines up with that
        if (p.level().getGameTime() % 25L == 0L) potion(p, MobEffects.POISON, kind.effectDuration(), 0);
    }

    /** The companion beacon: the player leaves a dung item behind them, if there is open room. */
    public static boolean dropDung(ServerPlayer p) {
        var item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(BtcfInfo.MOD_ID, "dung"));
        if (item == null) return false;
        float yaw = p.getYHeadRot() / 180.0F * (float) Math.PI;
        double vx = Mth.sin(yaw), vz = -Mth.cos(yaw);
        BlockPos at = BlockPos.containing(p.getX() + vx, p.getY() + 0.25, p.getZ() + vz);
        BlockState s = p.level().getBlockState(at);
        if (!(s.isAir() || s.canBeReplaced() || !s.getFluidState().isEmpty() || s.is(Blocks.FIRE))) return false;
        ItemEntity e = new ItemEntity(p.level(), p.getX() + vx, p.getY() + 0.25, p.getZ() + vz, new ItemStack(item));
        e.setDeltaMovement(vx * 0.5, p.getRandom().nextGaussian() * 0.05 + 0.2, vz * 0.5);
        e.setPickUpDelay(10);
        p.level().addFreshEntity(e);
        p.level().playSound(null, p, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.2F, 1.25F);
        return true;
    }

    // ---------------------------------------------------------------- ambient (world) updates

    /** Called every tick for each working beacon of a kind with a world effect. */
    public static void ambientUpdate(ServerLevel level, BeaconLocations.Point point) {
        switch (point.kind) {
            case SPAWN_ANCHOR -> blight(level, point);
            case ENDER_ANTENNA -> enderAntenna(level, point);
            default -> { }
        }
    }

    private static void blight(ServerLevel level, BeaconLocations.Point p) {
        if (level.random.nextInt(BeaconRules.BLIGHT_ROLL) != 0) return;
        int range = BeaconRules.BLIGHT_RANGE[p.level];
        int x = p.pos.getX() + level.random.nextInt(range * 2 + 1) - range;
        int z = p.pos.getZ() + level.random.nextInt(range * 2 + 1) - range;
        int y = level.getMinBuildHeight() + level.random.nextInt(level.getHeight());
        BlockPos pos = new BlockPos(x, y, z);
        if (!level.isLoaded(pos)) return;
        if (level.getBlockState(pos).is(Blocks.GRASS_BLOCK)) {
            Block blight = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(BtcfInfo.MOD_ID, "blight_level_0"));
            if (blight != null && blight != Blocks.AIR) level.setBlockAndUpdate(pos, blight.defaultBlockState());
        }
    }

    private static void enderAntenna(ServerLevel level, BeaconLocations.Point p) {
        int chance = BeaconRules.ENDER_SPAWN_CHANCE[p.level];
        if (level.random.nextInt(BeaconRules.ENDER_SPAWN_ROLL) >= chance) return;
        boolean end = level.dimension() == net.minecraft.world.level.Level.END;
        if (countMonsters(level) >= MONSTER_CAP + (MONSTER_CAP >> 2)) return;
        int range = BeaconRules.ENDER_SPAWN_RANGE[p.level];
        int x = p.pos.getX() + level.random.nextInt(range * 2 + 1) - range;
        int z = p.pos.getZ() + level.random.nextInt(range * 2 + 1) - range;
        if (!level.isLoaded(new BlockPos(x, p.pos.getY(), z))) return;
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        int y = level.getMinBuildHeight() + level.random.nextInt(Math.max(1, top - level.getMinBuildHeight()));
        BlockPos pos = new BlockPos(x, y, z);
        if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() || !level.getFluidState(pos).isEmpty()) return;
        if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) return;
        EntityType<? extends Mob> type = end ? EntityType.SILVERFISH : EntityType.ENDERMAN;
        Mob mob = type.create(level);
        if (mob == null) return;
        mob.moveTo(x + 0.5, y, z + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
        if (!level.noCollision(mob) || level.containsAnyLiquid(mob.getBoundingBox())) {
            mob.discard();
            return;
        }
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null, null);
        level.addFreshEntity(mob);
        level.levelEvent(2247, pos, 0);
    }

    static int countMonsters(ServerLevel level) {
        int n = 0;
        for (var e : level.getAllEntities()) if (e instanceof Monster) n++;
        return n;
    }

    /** True when {@code pos} lies where a jungle-repel beacon forbids natural jungle spiders. */
    public static boolean jungleSpiderRepelled(ServerLevel level, BlockPos pos) {
        return BeaconLocations.get(level).levelAt(BeaconKind.JUNGLE_REPEL, pos.getX(), pos.getZ()) > 0;
    }

}
