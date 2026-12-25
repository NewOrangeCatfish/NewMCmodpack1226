package io.github.neworangecatfish.btcf.endfight;

import com.mojang.logging.LogUtils;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.end.EndDragonFight;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

/** Called by {@code EndDragonFightMixin}: should vanilla's dragon spawn code be held back in this level? */
public final class EndFightGate {
    // SRG names of EndDragonFight fields (ObfuscationReflectionHelper maps them in dev and in production).
    private static final String F_DRAGON_KILLED = "f_64068_";
    private static final String F_DRAGON_UUID = "f_64070_";
    private static final String F_NEEDS_SCAN = "f_64071_";

    private EndFightGate() {}

    public static boolean holdsVanillaDragon(ServerLevel level) {
        if (level.dimension() != Level.END || level.getServer() == null || !EndFightController.available()) {
            return false;
        }
        return EndFightData.get(level.getServer()).machine().holdsVanillaDragon(true);
    }

    /**
     * Makes sure the Ender Dragon exists: when the trial lets it go, vanilla's own check can wait for ever (it needs the
     * whole arena to tick, a player within 192 blocks of the island, and a world that has not already marked the dragon as
     * killed, ran in the owner's playtest: no dragon came). This clears a stale "dragon killed" flag and creates the dragon
     * the way {@code EndDragonFight.createNewDragon} does. Returns true when a dragon exists afterwards.
     */
    public static boolean releaseEmperor(ServerLevel end) {
        EndDragonFight fight = end.getDragonFight();
        if (fight == null) {
            return !end.getDragons().isEmpty();
        }
        try {
            set(fight, F_DRAGON_KILLED, Boolean.FALSE);
            set(fight, F_NEEDS_SCAN, Boolean.FALSE);
            if (!end.getDragons().isEmpty()) {
                set(fight, F_DRAGON_UUID, end.getDragons().get(0).getUUID());
                return true;
            }
            end.getChunkAt(new BlockPos(0, 128, 0));
            EnderDragon dragon = EntityType.ENDER_DRAGON.create(end);
            if (dragon == null) {
                return false;
            }
            dragon.setDragonFight(fight);
            dragon.setFightOrigin(BlockPos.ZERO);
            dragon.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
            dragon.moveTo(0, 128, 0, end.random.nextFloat() * 360.0F, 0.0F);
            boolean added = end.addFreshEntity(dragon);
            if (added) {
                set(fight, F_DRAGON_UUID, (UUID) dragon.getUUID());
            }
            return added;
        } catch (ReflectiveOperationException | RuntimeException ex) {
            LogUtils.getLogger().warn("btcf endfight: could not release the Ender Dragon", ex);
            return false;
        }
    }

    private static void set(EndDragonFight fight, String srg, Object value) throws ReflectiveOperationException {
        ObfuscationReflectionHelper.findField(EndDragonFight.class, srg).set(fight, value);
    }
}
