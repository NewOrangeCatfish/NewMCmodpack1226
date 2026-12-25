package io.github.neworangecatfish.btcf.registry;

import com.mojang.logging.LogUtils;
import io.github.neworangecatfish.btcf.registry.spec.RegistrySpec;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import org.slf4j.Logger;

import java.lang.reflect.Method;

/**
 * Fire chances (BTW chanceToEncourageFire / abilityToCatchFire) for blocks that have them in the spec.
 * {@code FireBlock.setFlammable} is private and Forge 1.20.1 has no public registry, so this calls it by reflection
 * (Forge's reflection helper maps the SRG name; the Mojang name is the fallback). Access transformers were tried first
 * and only worked in the dev environment, not for the SRG-named production jar (inferred), so they are not used.
 */
public final class BtcfFlammability {
    private static final Logger LOGGER = LogUtils.getLogger();

    private BtcfFlammability() {}

    public static int apply() {
        Method m = find();
        if (m == null) return 0;
        FireBlock fire = (FireBlock) Blocks.FIRE;
        int n = 0;
        for (RegistrySpec.BlockSpec b : RegistrySpec.blocks().blocks) {
            if (b.flammable == null) continue;
            try {
                m.invoke(fire, BtcfBlocks.get(b.name), b.flammable[0], b.flammable[1]);
                n++;
            } catch (ReflectiveOperationException e) {
                LOGGER.error("cannot set flammability of {}", b.name, e);
            }
        }
        return n;
    }

    private static Method find() {
        try {
            return ObfuscationReflectionHelper.findMethod(FireBlock.class, "m_53444_", Block.class, int.class, int.class);
        } catch (RuntimeException first) {
            try {
                Method m = FireBlock.class.getDeclaredMethod("setFlammable", Block.class, int.class, int.class);
                m.setAccessible(true);
                return m;
            } catch (ReflectiveOperationException second) {
                LOGGER.error("FireBlock.setFlammable not found, BTW flammability is not applied", second);
                return null;
            }
        }
    }
}
