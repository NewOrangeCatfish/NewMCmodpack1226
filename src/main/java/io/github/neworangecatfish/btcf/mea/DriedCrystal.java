package io.github.neworangecatfish.btcf.mea;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;

/** What {@code EndCrystalMixin} adds to an End crystal for M.E.A.'s dried crystals. */
public interface DriedCrystal {
    boolean btcf$isDried();

    void btcf$setDried(boolean dried);

    /** Ticks of charge a dried crystal has taken from healthy ones. */
    int btcf$charge();

    void btcf$setCharge(int ticks);

    /** The healthy crystal that is charging this dried one, or null. Not saved: it is picked again after loading. */
    EndCrystal btcf$charger();

    void btcf$setCharger(EndCrystal crystal);

    /** Not named {@code is}: the renamer takes that for {@code Entity.is} and leaves callers behind (check_jar_links). */
    static boolean isDried(Entity e) {
        return e instanceof DriedCrystal d && d.btcf$isDried();
    }
}
