package io.github.neworangecatfish.btcf.endgame.soul;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.ZombieVillager;

/**
 * BTW's "put the soul back into a zombie villager": a soul urn that hits one starts the cure, 3600 to 6000 ticks, with
 * no weakness or golden apple needed. Behaviour of BTW CE 3.1.1's patched zombie (CC BY 4.0, specification).
 */
public final class SoulCure {
    private SoulCure() {}

    public static final int MIN_TICKS = 3600;
    public static final int SPREAD_TICKS = 2401;

    /** Starts the cure; false when this one is dead or already curing (the urn then keeps looking for another host). */
    public static boolean start(ZombieVillager zombie, ServerPlayer thrower) {
        if (!zombie.isAlive() || zombie.isConverting()) return false;
        CompoundTag tag = new CompoundTag();
        zombie.addAdditionalSaveData(tag);
        tag.putInt("ConversionTime", MIN_TICKS + zombie.getRandom().nextInt(SPREAD_TICKS));
        if (thrower != null) tag.putUUID("ConversionPlayer", thrower.getUUID());
        // reading the data back is the public way into vanilla's private startConverting
        zombie.readAdditionalSaveData(tag);
        return zombie.isConverting();
    }
}
