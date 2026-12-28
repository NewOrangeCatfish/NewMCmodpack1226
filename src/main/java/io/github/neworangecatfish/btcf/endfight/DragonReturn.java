package io.github.neworangecatfish.btcf.endfight;

import com.mojang.logging.LogUtils;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Keeps the trial dragons where a player can reach them. Two things in Ice and Fire put one out of reach over the End's
 * void (both ran in the real client). A dragon takes off only from the ground, from water or from below the world's floor,
 * so one that is not flying falls under the island first. And one that stops flying with its flight time still counted
 * "wants to land" and pushes itself down until it touches ground, which there is none of. Either way it comes to life
 * again under the island and presses against the underside for good (80 seconds at height 6 under 47 blocks).
 * A falling dragon is therefore sent flying again, and one that no player can see under the island is brought back.
 * Neither touches its health or its attacks.
 */
public final class DragonReturn {
    /** A dragon falling over the void below this height is caught. The End's arrival platform is at 48. */
    public static final double CATCH_Y = 40;
    /** Below this a dragon nobody can see is out of the fight, whether or not the island is over it. */
    public static final double LOW_Y = 30;
    /** Below this it is brought back at once: Ice and Fire's own take-off can sink it into void damage (below -64). */
    public static final double VOID_Y = -16;
    /** Steps (seconds) a dragon may be out of sight under the island before it is brought back. */
    public static final int LOST_STEPS = 6;
    private static final double SIGHT_RANGE = 128;

    private DragonReturn() {}

    /** Sends a falling dragon with nothing under it flying again. Returns true when it did. */
    public static boolean catchFall(ServerLevel end, Entity dragon) {
        if (dragon.onGround() || dragon.getY() >= CATCH_Y || dragon.getDeltaMovement().y >= -0.2 || groundBelow(end, dragon)) {
            return false;
        }
        takeWing(dragon);
        return true;
    }

    /** Out of the fight: under the island (or far down) where no player can see it. */
    public static boolean outOfReach(ServerLevel end, Entity dragon, List<? extends Player> players) {
        AABB box = dragon.getBoundingBox();
        boolean under = dragon.getY() < LOW_Y
                || end.getHeight(Heightmap.Types.MOTION_BLOCKING, dragon.getBlockX(), dragon.getBlockZ()) > box.maxY;
        if (!under) {
            return false;
        }
        Vec3 middle = box.getCenter();
        Vec3 top = new Vec3(middle.x, box.maxY - 0.5, middle.z);
        for (Player p : players) {
            if (p.isAlive() && !p.isSpectator() && (sees(end, p, middle) || sees(end, p, top))) {
                return false;
            }
        }
        return true;
    }

    /**
     * Stops a fall and puts an Ice and Fire dragon in flight; its own AI flies on from there. Flying, not hovering: a
     * hovering dragon that has flown before goes straight back to wanting to land. The names are the mod's own, read by
     * reflection because we have no compile dependency on it; anything else (the tests' stand-ins) only stops falling.
     */
    public static void takeWing(Entity dragon) {
        Vec3 v = dragon.getDeltaMovement();
        dragon.setDeltaMovement(v.x, Math.max(0.0, v.y), v.z);
        dragon.fallDistance = 0;
        try {
            Class<?> type = dragon.getClass();
            Method flying = type.getMethod("setFlying", boolean.class);
            Method hovering = type.getMethod("setHovering", boolean.class);
            Field flyTicks = type.getField("flyTicks");
            flyTicks.setInt(dragon, 0);
            hovering.invoke(dragon, false);
            flying.invoke(dragon, true);
        } catch (NoSuchMethodException | NoSuchFieldException e) {
            // not an Ice and Fire dragon
        } catch (ReflectiveOperationException e) {
            LogUtils.getLogger().warn("btcf endfight: could not send a dragon flying", e);
        }
    }

    /** Is there any block under the dragon's middle? */
    public static boolean groundBelow(ServerLevel end, Entity dragon) {
        BlockPos.MutableBlockPos p = dragon.blockPosition().mutable();
        int from = Math.min(p.getY(), end.getMaxBuildHeight()) - 1;
        for (int y = from; y >= end.getMinBuildHeight(); y--) {
            if (!end.getBlockState(p.setY(y)).isAir()) {
                return true;
            }
        }
        return false;
    }

    private static boolean sees(ServerLevel end, Player player, Vec3 point) {
        Vec3 eye = player.getEyePosition();
        return eye.distanceTo(point) <= SIGHT_RANGE && end.clip(new ClipContext(eye, point, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
    }
}
