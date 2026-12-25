package io.github.neworangecatfish.btcf.fx;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.event.PlayLevelSoundEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

/**
 * BTW CE 3.1.1 sounds (CC BY 4.0, see CREDITS.md) in the resource namespace {@code btcf_fx}: the gloom bite, souls, chisel, hoe,
 * loom, and the door, trapdoor, chest, item frame, painting and enderman sets. Like {@code MobSounds} they are played in place of
 * the vanilla sound where BTW replaced it: doors, trapdoors, chests, item frames and paintings.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FxSounds {
    private FxSounds() {}

    public static final String NAMESPACE = "btcf_fx";

    private static SoundEvent event(String path) {
        return SoundEvent.createVariableRangeEvent(new ResourceLocation(NAMESPACE, path));
    }

    public static final SoundEvent GLOOM_BITE = event("misc.gloom.bite");
    public static final SoundEvent SOUL_SCREAM = event("misc.soul.scream");
    public static final SoundEvent SOUL_SPREAD = event("misc.soul.spread");
    /** BTW's hurt sound on every step of a badly hindered player (the vanilla "classic hurt" file). */
    public static final SoundEvent LIMP = event("entity.player.limp");
    public static final SoundEvent SOUL_POSSESSION_COMPLETE = event("misc.soul.possession_complete");
    public static final SoundEvent CHISEL_STONE = event("item.chisel.stone");
    public static final SoundEvent CHISEL_WOOD = event("item.chisel.wood");
    public static final SoundEvent HOE_TILL = event("item.hoe.till");
    public static final SoundEvent LOOM_WORKING = event("block.loom.working");
    public static final SoundEvent LOOM_FINISHED = event("block.loom.finished");
    public static final SoundEvent DOOR_OPEN = event("block.door.open");
    public static final SoundEvent DOOR_CLOSE = event("block.door.close");
    public static final SoundEvent IRON_DOOR_OPEN = event("block.iron_door.open");
    public static final SoundEvent IRON_DOOR_CLOSE = event("block.iron_door.close");
    public static final SoundEvent TRAPDOOR_OPEN = event("block.trapdoor.open");
    public static final SoundEvent TRAPDOOR_CLOSE = event("block.trapdoor.close");
    public static final SoundEvent CHEST_OPEN = event("block.chest.open");
    public static final SoundEvent CHEST_CLOSE = event("block.chest.close");
    public static final SoundEvent FRAME_ADD_ITEM = event("entity.itemframe.add_item");
    public static final SoundEvent FRAME_BREAK = event("entity.itemframe.break");
    public static final SoundEvent FRAME_PLACE = event("entity.itemframe.place");
    public static final SoundEvent FRAME_REMOVE_ITEM = event("entity.itemframe.remove_item");
    public static final SoundEvent FRAME_ROTATE_ITEM = event("entity.itemframe.rotate_item");
    public static final SoundEvent PAINTING_BREAK = event("entity.painting.break");
    public static final SoundEvent PAINTING_PLACE = event("entity.painting.place");
    public static final SoundEvent ENDERMAN_CHANGE_DIMENSION = event("entity.enderman.change_dimension");

    private static final Map<ResourceLocation, SoundEvent> REPLACEMENTS = new HashMap<>();

    static {
        put(SoundEvents.WOODEN_DOOR_OPEN, DOOR_OPEN);
        put(SoundEvents.WOODEN_DOOR_CLOSE, DOOR_CLOSE);
        put(SoundEvents.IRON_DOOR_OPEN, IRON_DOOR_OPEN);
        put(SoundEvents.IRON_DOOR_CLOSE, IRON_DOOR_CLOSE);
        put(SoundEvents.WOODEN_TRAPDOOR_OPEN, TRAPDOOR_OPEN);
        put(SoundEvents.WOODEN_TRAPDOOR_CLOSE, TRAPDOOR_CLOSE);
        put(SoundEvents.CHEST_OPEN, CHEST_OPEN);
        put(SoundEvents.CHEST_CLOSE, CHEST_CLOSE);
        put(SoundEvents.ITEM_FRAME_ADD_ITEM, FRAME_ADD_ITEM);
        put(SoundEvents.ITEM_FRAME_BREAK, FRAME_BREAK);
        put(SoundEvents.ITEM_FRAME_PLACE, FRAME_PLACE);
        put(SoundEvents.ITEM_FRAME_REMOVE_ITEM, FRAME_REMOVE_ITEM);
        put(SoundEvents.ITEM_FRAME_ROTATE_ITEM, FRAME_ROTATE_ITEM);
        put(SoundEvents.PAINTING_BREAK, PAINTING_BREAK);
        put(SoundEvents.PAINTING_PLACE, PAINTING_PLACE);
    }

    private static void put(SoundEvent vanilla, SoundEvent btw) {
        REPLACEMENTS.put(vanilla.getLocation(), btw);
    }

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
