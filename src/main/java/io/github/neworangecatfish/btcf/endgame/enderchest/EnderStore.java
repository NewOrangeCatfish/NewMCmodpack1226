package io.github.neworangecatfish.btcf.endgame.enderchest;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * The 27 slot inventories behind BTW ender chests, kept in the overworld's saved data under string keys:
 * antenna level 0 = one inventory per chest, 1 = per dimension "low power", 2 = per dimension, 3 = whole world, 4 = the player's own.
 */
public final class EnderStore extends SavedData {
    private static final String NAME = "btcf_ender_chests";
    private final Map<String, SimpleContainer> containers = new HashMap<>();

    public static EnderStore get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(EnderStore::load, EnderStore::new, NAME);
    }

    public static String chestKey(Level level, BlockPos pos) {
        return "chest:" + level.dimension().location() + ":" + pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    /** The inventory for an antenna level (0 to 3) at a chest; level 4 is {@link Player#getEnderChestInventory()} and is not stored here. */
    public static String keyFor(int antennaLevel, Level level, BlockPos pos) {
        return switch (antennaLevel) {
            case 0 -> chestKey(level, pos);
            case 1 -> "low:" + level.dimension().location();
            case 2 -> "dimension:" + level.dimension().location();
            default -> "global";
        };
    }

    public SimpleContainer container(String key) {
        return containers.computeIfAbsent(key, k -> {
            SimpleContainer c = new SimpleContainer(27);
            c.addListener(x -> setDirty());
            return c;
        });
    }

    public boolean has(String key) {
        return containers.containsKey(key);
    }

    /** Takes the inventory out of the store (the chest was broken); null when it never held anything. */
    public SimpleContainer remove(String key) {
        SimpleContainer c = containers.remove(key);
        if (c != null) setDirty();
        return c;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Map.Entry<String, SimpleContainer> e : containers.entrySet()) {
            CompoundTag t = new CompoundTag();
            t.putString("Key", e.getKey());
            t.put("Items", e.getValue().createTag());
            list.add(t);
        }
        tag.put("Containers", list);
        return tag;
    }

    public static EnderStore load(CompoundTag tag) {
        EnderStore s = new EnderStore();
        for (Tag raw : tag.getList("Containers", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) raw;
            SimpleContainer c = s.container(t.getString("Key"));
            c.fromTag(t.getList("Items", Tag.TAG_COMPOUND));
        }
        return s;
    }
}
