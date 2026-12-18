package io.github.neworangecatfish.btcf.worldgen;

import com.mojang.logging.LogUtils;
import io.github.neworangecatfish.btcf.BtcfInfo;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import org.slf4j.Logger;

/**
 * BTW CE's mob caps (per 256 active chunks in 1.6.4, the same idea as the vanilla per-chunk-count formula): monsters
 * 90 (vanilla 1.20.1: 70) and water creatures 10 (vanilla: 5). {@link MobCategory} keeps the cap in a private final
 * field with no hook, so the field is found by its vanilla value and set by reflection once at startup. If the field
 * cannot be found the caps stay vanilla and a warning is logged.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class SpawnCaps {
    private static final Logger LOGGER = LogUtils.getLogger();
    public static final int MONSTER_CAP = 90;
    public static final int WATER_CREATURE_CAP = 10;

    private SpawnCaps() {}

    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            setMax(MobCategory.MONSTER, 70, MONSTER_CAP);
            setMax(MobCategory.WATER_CREATURE, 5, WATER_CREATURE_CAP);
        });
    }

    /** Sets the cap of {@code category} from {@code vanilla} to {@code wanted}. Returns false (and logs) if it cannot. */
    public static boolean setMax(MobCategory category, int vanilla, int wanted) {
        if (category.getMaxInstancesPerChunk() == wanted) {
            return true;
        }
        Field found = null;
        try {
            for (Field f : MobCategory.class.getDeclaredFields()) {
                if (f.getType() == int.class && !Modifier.isStatic(f.getModifiers())) {
                    f.setAccessible(true);
                    if (f.getInt(category) == vanilla) {
                        if (found != null) {
                            LOGGER.warn("MobCategory {}: more than one int field equals {}, cap left at vanilla", category.getName(), vanilla);
                            return false;
                        }
                        found = f;
                    }
                }
            }
            if (found == null) {
                LOGGER.warn("MobCategory {}: no int field equals {}, cap left at vanilla", category.getName(), vanilla);
                return false;
            }
            found.setInt(category, wanted);
            return category.getMaxInstancesPerChunk() == wanted;
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOGGER.warn("MobCategory {}: could not set the cap ({}), left at vanilla", category.getName(), e.toString());
            return false;
        }
    }
}
