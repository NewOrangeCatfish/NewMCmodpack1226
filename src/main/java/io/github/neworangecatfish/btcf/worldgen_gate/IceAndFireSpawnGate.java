package io.github.neworangecatfish.btcf.worldgen_gate;

import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * No Ice and Fire creature spawns on its own before the Ender Dragon has been killed (owner, playtest 2: dragons and other
 * creatures were flying over the overworld on the first night). Natural and world generation spawns of any {@code iceandfire}
 * entity are refused; spawn eggs, commands, structures (gated by the tech tree pack) and the End fight (which adds its dragons
 * itself, and runs in the End) are untouched.
 */
@Mod.EventBusSubscriber(modid = io.github.neworangecatfish.btcf.BtcfInfo.MOD_ID)
public final class IceAndFireSpawnGate {
    private IceAndFireSpawnGate() {}

    public static final String NAMESPACE = "iceandfire";

    /** The rule without any game objects, so a unit test can check it. */
    public static boolean denies(String entityNamespace, boolean dragonDefeated, boolean inEnd, MobSpawnType type) {
        return NAMESPACE.equals(entityNamespace) && !dragonDefeated && !inEnd
                && (type == MobSpawnType.NATURAL || type == MobSpawnType.CHUNK_GENERATION);
    }

    @SubscribeEvent
    public static void naturalSpawns(MobSpawnEvent.PositionCheck e) {
        var key = ForgeRegistries.ENTITY_TYPES.getKey(e.getEntity().getType());
        if (key != null && denies(key.getNamespace(), DragonGate.defeated(), e.getLevel().getLevel().dimension() == Level.END, e.getSpawnType())) {
            e.setResult(Event.Result.DENY);
        }
    }
}
