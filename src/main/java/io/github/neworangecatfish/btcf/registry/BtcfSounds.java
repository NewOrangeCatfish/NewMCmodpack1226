package io.github.neworangecatfish.btcf.registry;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.registry.spec.RegistrySpec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.SoundType;
import net.minecraftforge.common.util.ForgeSoundType;
import net.minecraftforge.registries.RegistryObject;

import java.util.HashMap;
import java.util.Map;

/**
 * BTW block sounds. Each BTW sound folder (bone, stone_brick, ...) becomes three events:
 * {@code block.<dir>.break}, {@code .step}, {@code .place}. The files live in assets/btcf/sounds/block/<dir>/.
 */
public final class BtcfSounds {
    private record Triple(RegistryObject<SoundEvent> brk, RegistryObject<SoundEvent> step, RegistryObject<SoundEvent> place) {}

    private static final Map<String, Triple> EVENTS = new HashMap<>();
    private static final Map<String, SoundType> TYPES = new HashMap<>();

    private BtcfSounds() {}

    static void init() {
        for (RegistrySpec.SoundDir d : RegistrySpec.sounds().dirs) {
            RegistryObject<SoundEvent> b = event("block." + d.dir + ".break");
            RegistryObject<SoundEvent> s = event("block." + d.dir + ".step");
            RegistryObject<SoundEvent> p = event("block." + d.dir + ".place");
            EVENTS.put(d.dir, new Triple(b, s, p));
        }
    }

    private static RegistryObject<SoundEvent> event(String id) {
        return BtcfRegistries.SOUND_EVENTS.register(id,
                () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(BtcfInfo.MOD_ID, id)));
    }

    /** SoundType from a spec reference (a vanilla type name, or a BTW sound folder with volume and pitch). */
    public static SoundType soundType(RegistrySpec.SoundRef ref) {
        if (ref == null) return SoundType.STONE;
        if (ref.vanilla != null) {
            return switch (ref.vanilla) {
                case "WOOD" -> SoundType.WOOD;
                case "METAL" -> SoundType.METAL;
                case "GRASS" -> SoundType.GRASS;
                case "WOOL" -> SoundType.WOOL;
                case "SAND" -> SoundType.SAND;
                case "GRAVEL" -> SoundType.GRAVEL;
                case "GLASS" -> SoundType.GLASS;
                case "CROP" -> SoundType.CROP;
                case "SLIME_BLOCK" -> SoundType.SLIME_BLOCK;
                default -> SoundType.STONE;
            };
        }
        String key = ref.btcf + "|" + ref.volume + "|" + ref.pitch;
        return TYPES.computeIfAbsent(key, k -> {
            Triple t = EVENTS.get(ref.btcf);
            if (t == null) throw new IllegalStateException("no sound folder " + ref.btcf);
            return new ForgeSoundType(ref.volume, ref.pitch, t.brk()::get, t.step()::get, t.place()::get, t.step()::get, t.step()::get);
        });
    }

    public static int eventCount() {
        return EVENTS.size() * 3;
    }
}
