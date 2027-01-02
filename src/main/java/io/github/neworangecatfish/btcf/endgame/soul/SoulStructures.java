package io.github.neworangecatfish.btcf.endgame.soul;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.SnowGolem;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/**
 * What a soul does when it lands on a golem or wither build (BTW UrnEntity.attemptToCreateGolemOrWither). Golem and wither
 * bodies are NOT built by placing the head: the head waits until a soul urn hits the build.
 * Snow golem: head on two snow blocks. Iron golem: head on two iron blocks plus one iron block on each side of the
 * middle one. Wither: a row of three infused skulls (BTW skull type 5) on a row of three bone blocks with a fourth bone block under
 * the middle one (overworld only). Block sets are tags, so data packs can add blocks.
 */
public final class SoulStructures {
    private SoulStructures() {}

    public static final TagKey<net.minecraft.world.level.block.Block> GOLEM_HEADS = tag("golem_heads");
    public static final TagKey<net.minecraft.world.level.block.Block> SNOW_BODY = tag("snow_golem_body");
    public static final TagKey<net.minecraft.world.level.block.Block> IRON_BODY = tag("iron_golem_body");
    public static final TagKey<net.minecraft.world.level.block.Block> WITHER_BODY = tag("wither_body");

    private static TagKey<net.minecraft.world.level.block.Block> tag(String n) {
        return TagKey.create(Registries.BLOCK, new ResourceLocation(BtcfInfo.MOD_ID, n));
    }

    private static boolean is(Level l, BlockPos p, TagKey<net.minecraft.world.level.block.Block> t) {
        return l.getBlockState(p).is(t);
    }

    private static boolean isWitherHead(Level l, BlockPos p) {
        return l.getBlockState(p).is(io.github.neworangecatfish.btcf.endgame.EndgameRegistry.INFUSED_SKULL.get())
                || l.getBlockState(p).is(io.github.neworangecatfish.btcf.endgame.EndgameRegistry.INFUSED_WALL_SKULL.get());
    }

    /** Scan from the hit block up to two blocks, then the sideways iron golem case. Returns true when a build was turned into a mob. */
    public static boolean attempt(ServerLevel level, BlockPos hit) {
        for (int dy = 0; dy <= 2; dy++) {
            BlockPos p = hit.above(dy);
            if (is(level, p, GOLEM_HEADS)) return golem(level, p);
            if (isWitherHead(level, p)) return wither(level, p);
            if (!is(level, p, SNOW_BODY) && !is(level, p, IRON_BODY) && !is(level, p, WITHER_BODY)) break;
        }
        if (is(level, hit, IRON_BODY)) {
            BlockPos above = hit.above();
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                BlockPos p = above.offset(dx, 0, dz);
                if (is(level, p, GOLEM_HEADS)) return golem(level, p);
            }
        }
        return false;
    }

    private static void clear(ServerLevel level, BlockPos... ps) {
        for (BlockPos p : ps) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
        for (BlockPos p : ps) level.blockUpdated(p, Blocks.AIR);
    }

    /** Nightmare Mode: no Wither of either kind is called below sea level or high in the sky of the overworld. */
    private static boolean wrongHeight(ServerLevel level, BlockPos head) {
        if (!io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled() || level.dimension() != Level.OVERWORLD) return false;
        String key;
        if (head.getY() < io.github.neworangecatfish.btcf.core.nightmare.WitherRules.SUMMON_MIN_Y) key = "bosses.btcf.wither_summon_sealevel";
        else if (head.getY() > io.github.neworangecatfish.btcf.core.nightmare.WitherRules.SUMMON_MAX_Y) key = "bosses.btcf.wither_summon_too_high";
        else return false;
        var player = level.getNearestPlayer(head.getX(), head.getY(), head.getZ(), -1.0, false);
        if (player != null) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(key).withStyle(net.minecraft.ChatFormatting.YELLOW));
        }
        return true;
    }

    static boolean golem(ServerLevel level, BlockPos head) {
        BlockPos b1 = head.below(), b2 = head.below(2);
        if (is(level, b1, SNOW_BODY) && is(level, b2, SNOW_BODY)) {
            clear(level, head, b1, b2);
            SnowGolem g = EntityType.SNOW_GOLEM.create(level);
            g.moveTo(head.getX() + 0.5, head.getY() - 1.95, head.getZ() + 0.5, 0, 0);
            level.addFreshEntity(g);
            return true;
        }
        if (is(level, b1, IRON_BODY) && is(level, b2, IRON_BODY)) {
            boolean alongX = is(level, b1.west(), IRON_BODY) && is(level, b1.east(), IRON_BODY);
            boolean alongZ = is(level, b1.north(), IRON_BODY) && is(level, b1.south(), IRON_BODY);
            if (alongX || alongZ) {
                clear(level, head, b1, b2);
                if (alongX) clear(level, b1.west(), b1.east()); else clear(level, b1.north(), b1.south());
                IronGolem g = EntityType.IRON_GOLEM.create(level);
                g.setPlayerCreated(true);
                g.moveTo(head.getX() + 0.5, head.getY() - 1.95, head.getZ() + 0.5, 0, 0);
                level.addFreshEntity(g);
            }
            return true; // BTW counts a valid iron stack as handled even without arms
        }
        return false;
    }

    static boolean wither(ServerLevel level, BlockPos head) {
        if (wrongHeight(level, head)) return false;
        if (io.github.neworangecatfish.btcf.nightmare.bloodwither.BloodRitual.attempt(level, head)) return true; // Nightmare Mode: Blood Bones build calls the Bloodwither
        if (io.github.neworangecatfish.btcf.underworld.AwakenedRitual.attempt(level, head)) return true; // the Underworld's Awakened Wither
        if (head.getY() < level.getMinBuildHeight() + 2 || level.dimension() != Level.OVERWORLD) return false;
        for (int axis = 0; axis < 2; axis++) {
            for (int off = -2; off <= 0; off++) {
                BlockPos start = axis == 0 ? head.offset(0, 0, off) : head.offset(off, 0, 0);
                BlockPos step = axis == 0 ? new BlockPos(0, 0, 1) : new BlockPos(1, 0, 0);
                BlockPos h0 = start, h1 = start.offset(step), h2 = start.offset(step).offset(step);
                if (isWitherHead(level, h0) && isWitherHead(level, h1) && isWitherHead(level, h2)
                        && is(level, h0.below(), WITHER_BODY) && is(level, h1.below(), WITHER_BODY) && is(level, h2.below(), WITHER_BODY)
                        && is(level, h1.below(2), WITHER_BODY)) {
                    clear(level, h0, h1, h2, h0.below(), h1.below(), h2.below(), h1.below(2));
                    WitherBoss w = EntityType.WITHER.create(level);
                    BlockPos base = h1.below(2);
                    w.moveTo(base.getX() + 0.5, base.getY() + 0.55, base.getZ() + 0.5, axis == 0 ? 0.0F : 90.0F, 0.0F);
                    w.yBodyRot = axis == 0 ? 0.0F : 90.0F;
                    w.makeInvulnerable();
                    level.addFreshEntity(w);
                    BtcfAdvancementApi.fireNear(level, head, 16.0, "summon_wither", java.util.Map.of());
                    return true;
                }
            }
        }
        return false;
    }

}
