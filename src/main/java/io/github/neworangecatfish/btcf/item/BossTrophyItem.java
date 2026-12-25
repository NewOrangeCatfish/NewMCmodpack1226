package io.github.neworangecatfish.btcf.item;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.Item;

/**
 * What a Wither or one of its stronger kin leaves behind. Its own skulls are still in the air when it dies, so like the
 * Nether Star the drop lies through explosions.
 */
public class BossTrophyItem extends Item {
    public BossTrophyItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean canBeHurtBy(DamageSource source) {
        return !source.is(DamageTypeTags.IS_EXPLOSION) && super.canBeHurtBy(source);
    }
}
