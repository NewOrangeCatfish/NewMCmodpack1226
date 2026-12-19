package io.github.neworangecatfish.btcf.mob;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.event.PlayLevelSoundEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;

/**
 * BTW CE 3.1.1 mob sounds (CC BY 4.0, see CREDITS.md) for the vanilla squid and witch, and the priest level-up. They live in their own
 * resource namespace {@code btcf_mobs} so the generated {@code btcf} sounds.json is left alone, and replace the vanilla sound
 * when the game is about to play it. BTW CE ships no wolf howl file (its howl behaviours use the vanilla wolf sounds).
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class MobSounds {
    private MobSounds() {}

    public static final String NAMESPACE = "btcf_mobs";

    private static SoundEvent event(String path) {
        return SoundEvent.createVariableRangeEvent(new ResourceLocation(NAMESPACE, path));
    }

    public static final SoundEvent SQUID_AMBIENT = event("entity.squid.ambient");
    public static final SoundEvent SQUID_HURT = event("entity.squid.hurt");
    public static final SoundEvent SQUID_DEATH = event("entity.squid.death");
    public static final SoundEvent WITCH_AMBIENT = event("entity.witch.ambient");
    public static final SoundEvent WITCH_HURT = event("entity.witch.hurt");
    public static final SoundEvent WITCH_DEATH = event("entity.witch.death");
    public static final SoundEvent WITCH_DRINK = event("entity.witch.drink");
    public static final SoundEvent WITCH_THROW = event("entity.witch.throw");
    public static final SoundEvent PRIEST_LEVEL = event("entity.villager.priest_level");

    private static final Map<ResourceLocation, SoundEvent> REPLACEMENTS = Map.of(
            SoundEvents.SQUID_AMBIENT.getLocation(), SQUID_AMBIENT,
            SoundEvents.SQUID_HURT.getLocation(), SQUID_HURT,
            SoundEvents.SQUID_DEATH.getLocation(), SQUID_DEATH,
            SoundEvents.WITCH_AMBIENT.getLocation(), WITCH_AMBIENT,
            SoundEvents.WITCH_HURT.getLocation(), WITCH_HURT,
            SoundEvents.WITCH_DEATH.getLocation(), WITCH_DEATH,
            SoundEvents.WITCH_DRINK.getLocation(), WITCH_DRINK,
            SoundEvents.WITCH_THROW.getLocation(), WITCH_THROW);

    /** The BTW replacement of a vanilla sound id, or null. */
    public static SoundEvent replacement(ResourceLocation vanilla) {
        return REPLACEMENTS.get(vanilla);
    }

    @SubscribeEvent
    public static void replace(PlayLevelSoundEvent event) {
        Holder<SoundEvent> sound = event.getSound();
        if (sound == null) {
            return;
        }
        SoundEvent r = REPLACEMENTS.get(sound.value().getLocation());
        if (r != null) {
            event.setSound(Holder.direct(r));
        }
    }
}
