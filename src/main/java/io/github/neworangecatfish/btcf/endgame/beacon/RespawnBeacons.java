package io.github.neworangecatfish.btcf.endgame.beacon;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.recipe.logic.WoolColors;
import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import io.github.neworangecatfish.btcf.endgame.logic.BeaconRules;
import io.github.neworangecatfish.btcf.endgame.logic.BeaconRules.RespawnResult;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Respawn beacon: a working spawn-anchor beacon (soulforged steel block base) the player has bound with a right
 * click. After a death the player respawns beside it, if its pyramid level reaches (level 1: 160 blocks on each axis
 * from the death spot, 2: 2000, 3: any distance in the dimension, 4: any dimension). State lives in the player's
 * persistent data under {@code btcf_respawn_beacon}.
 */
public final class RespawnBeacons {
    private RespawnBeacons() {}

    public static final String KEY = BtcfInfo.MOD_ID + "_respawn_beacon";
    public static final int BIND_COOLDOWN = 60;
    public static final int SPOT_ATTEMPTS = 20;

    public record Binding(BlockPos pos, ResourceKey<Level> dimension) {}

    private static CompoundTag data(Player p) {
        CompoundTag root = p.getPersistentData();
        if (!root.contains(KEY)) root.put(KEY, new CompoundTag());
        return root.getCompound(KEY);
    }

    @Nullable
    public static Binding binding(Player p) {
        CompoundTag t = data(p);
        if (!t.contains("bx")) return null;
        ResourceKey<Level> dim = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(t.getString("bdim")));
        return new Binding(new BlockPos(t.getInt("bx"), t.getInt("by"), t.getInt("bz")), dim);
    }

    public static void bind(Player p, ServerLevel level, BlockPos pos) {
        CompoundTag t = data(p);
        t.putInt("bx", pos.getX());
        t.putInt("by", pos.getY());
        t.putInt("bz", pos.getZ());
        t.putString("bdim", level.dimension().location().toString());
        t.putLong("bound_at", level.getGameTime());
    }

    public static void clear(Player p) {
        CompoundTag t = data(p);
        for (String k : new String[]{"bx", "by", "bz", "bdim"}) t.remove(k);
    }

    public static void recordDeath(Player p, ServerLevel level) {
        CompoundTag t = data(p);
        t.putInt("dx", p.blockPosition().getX());
        t.putInt("dz", p.blockPosition().getZ());
        t.putString("ddim", level.dimension().location().toString());
    }

    /** Copies the stored state to a new player entity (death or dimension clone). */
    public static void copy(Player from, Player to) {
        to.getPersistentData().put(KEY, data(from).copy());
    }

    /** Right click on the beacon. Returns true when a sound should play (bound, or wool boots handed out). */
    public static boolean tryBind(ServerPlayer player, ServerLevel level, BlockPos pos, BtcfBeaconBlockEntity be, ItemStack held) {
        boolean sound = false;
        int woolColour = knitWoolColour(held);
        if (be.getLevels() == 4 && woolColour >= 0) {
            if (!player.getAbilities().instabuild) held.shrink(1);
            ItemStack boots = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(BtcfInfo.MOD_ID, "wool_boots")));
            // BTW dyes the boots the colour of the knit wool it took.
            boots.getOrCreateTagElement("display").putInt("color", WoolColors.RGB[woolColour]);
            if (!boots.isEmpty() && !player.getInventory().add(boots)) player.drop(boots, false);
            sound = true;
        }
        long now = level.getGameTime();
        long last = data(player).getLong("bound_at");
        if (!data(player).contains("bound_at") || now < last || now - last > BIND_COOLDOWN) {
            bind(player, level, pos);
            player.sendSystemMessage(Component.translatable("block.btcf.beacon.playerBound"), true);
            sound = true;
        }
        return sound;
    }

    /** The colour index of a knit wool item (BTW's one woolKnit item with 16 colours), or -1. */
    private static int knitWoolColour(ItemStack s) {
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(s.getItem());
        if (key == null || !key.getNamespace().equals(BtcfInfo.MOD_ID) || !key.getPath().endsWith("_knit_wool")) return -1;
        return WoolColors.indexOfWoolItemPath(key.getPath());
    }

    /** Looks at the bound beacon and answers whether a respawn there is possible, plus the level used. */
    public static RespawnResult validate(ServerPlayer player, @Nullable int[] levelOut) {
        Binding b = binding(player);
        if (b == null) return RespawnResult.MISSING;
        ServerLevel target = player.server.getLevel(b.dimension());
        if (target == null) return RespawnResult.MISSING;
        target.getChunk(b.pos()); // load it
        if (!(target.getBlockEntity(b.pos()) instanceof BtcfBeaconBlockEntity be) || be.getKind() != BeaconKind.SPAWN_ANCHOR) return RespawnResult.MISSING;
        int levels = be.getLevels();
        if (levelOut != null) levelOut[0] = levels;
        CompoundTag t = data(player);
        boolean same = t.getString("ddim").equals(b.dimension().location().toString());
        long dx = t.getInt("dx") - b.pos().getX();
        long dz = t.getInt("dz") - b.pos().getZ();
        return BeaconRules.checkRespawn(levels, same, dx, dz);
    }

    /** After the player respawned: move them beside the bound beacon when it is valid. Returns the result. */
    public static RespawnResult respawnAtBeacon(ServerPlayer player) {
        int[] lv = new int[1];
        RespawnResult r = validate(player, lv);
        if (r != RespawnResult.VALID) return r;
        Binding b = binding(player);
        ServerLevel target = player.server.getLevel(b.dimension());
        BlockPos spot = findSpot(target, b.pos(), lv[0], target.random);
        if (spot == null) return RespawnResult.OBSTRUCTED;
        // "across dimensions" is about where the player died: by now the new body already stands in the respawn dimension
        boolean cross = !data(player).getString("ddim").equals(b.dimension().location().toString());
        if (target != player.serverLevel()) {
            player.teleportTo(target, spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, player.getYRot(), player.getXRot());
        } else {
            player.teleportTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
            // during a respawn the line above moves the old body only, see HardcoreSpawn.move
            player.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
        }
        if (target.getBlockEntity(b.pos()) instanceof BtcfBeaconBlockEntity be) be.playerRespawned = true;
        BtcfAdvancementApi.fire(player, "steel_beacon_respawn", BtcfAdvancementApi.facts("cross_dimension", Boolean.toString(cross)));
        return RespawnResult.VALID;
    }

    /**
     * BTW getRandomValidSpawnAroundBeaconLocation: up to 20 tries, each on a step of the pyramid. The main offset is 0 or
     * a distance of 1 to the pyramid level along one axis, the other axis takes any offset within the level, and the feet
     * are as many steps down as the distance says. No other height is tried, so a built over pyramid obstructs the beacon.
     */
    @Nullable
    public static BlockPos findSpot(ServerLevel level, BlockPos beacon, int levels, RandomSource rnd) {
        int size = Math.max(1, levels);
        for (int attempt = 0; attempt < SPOT_ATTEMPTS; attempt++) {
            int distance = rnd.nextInt(size) + 1;
            int primary = rnd.nextInt(2) * distance;
            if (rnd.nextInt(2) == 0) primary = -primary;
            int secondary = rnd.nextInt(size * 2 + 1) - size;
            boolean swap = rnd.nextInt(2) == 0;
            BlockPos p = beacon.offset(swap ? secondary : primary, -(distance - 1), swap ? primary : secondary);
            if (isStandable(level, p)) return p;
        }
        return null;
    }

    private static boolean isStandable(ServerLevel level, BlockPos p) {
        BlockState below = level.getBlockState(p.below());
        if (!below.isFaceSturdy(level, p.below(), net.minecraft.core.Direction.UP)) return false;
        for (int i = 0; i < 2; i++) {
            BlockState s = level.getBlockState(p.above(i));
            if (s.blocksMotion() || !s.getFluidState().isEmpty()) return false;
        }
        return true;
    }
}
