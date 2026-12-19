package io.github.neworangecatfish.btcf.gametest;

import com.google.gson.JsonParser;
import io.github.neworangecatfish.btcf.heat.MechPower;
import io.github.neworangecatfish.btcf.machine.block.PoweredEntityBlock;
import io.github.neworangecatfish.btcf.recipe.BtcfRecipe;
import io.github.neworangecatfish.btcf.recipe.BtcfSerializer;
import net.minecraft.world.item.crafting.RecipeSerializer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Shared helpers of the machine GameTests. */
final class MachineTestSupport {
    private MachineTestSupport() {
    }

    /** Stone floor at y=0 of the 9x9 room. */
    static void floor(GameTestHelper helper) {
        clean(helper);
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 9; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            }
        }
    }

    /** Removes entities left in the room by an earlier run (the dev world persists between runs). */
    static void clean(GameTestHelper helper) {
        BlockPos a = helper.absolutePos(new BlockPos(0, 0, 0));
        AABB room = new AABB(a.getX(), a.getY(), a.getZ(), a.getX() + 9, a.getY() + 9, a.getZ() + 9);
        for (BlockPos p : BlockPos.betweenClosed(a, a.offset(8, 8, 8))) {
            MechPower.force(helper.getLevel(), p, null); // drop power pins of earlier tests (the pins are static)
        }
        for (net.minecraft.world.entity.Entity e : helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.Entity.class, room,
                x -> !(x instanceof net.minecraft.world.entity.player.Player))) {
            e.discard();
        }
    }

    /**
     * Switches a machine on or off the way the power network would: the answer of the power query is pinned for this
     * position (the same hook the heat tests use), then the machine re-reads it now. The real axle line is tested
     * once in {@code machineRunsOnAxlePower}.
     */
    static void power(GameTestHelper helper, BlockPos rel, boolean on) {
        BlockPos abs = helper.absolutePos(rel);
        ServerLevel level = helper.getLevel();
        MechPower.force(level, abs, on);
        var block = level.getBlockState(abs).getBlock();
        if (block instanceof PoweredEntityBlock b) {
            b.refreshPower(level, abs);
        } else if (block instanceof io.github.neworangecatfish.btcf.machine.block.SawBlock saw) {
            saw.refreshPower(level, abs);
        }
    }

    /** Takes a test recipe out again: the recipe manager is shared with the other threads' tests, which count recipes. */
    static void removeTestRecipe(ServerLevel level, String name) {
        RecipeManager manager = level.getRecipeManager();
        List<Recipe<?>> all = new ArrayList<>(manager.getRecipes());
        if (all.removeIf(r -> r.getId().equals(new ResourceLocation("btcf", "test/machine_" + name)))) {
            manager.replaceRecipes(all);
        }
    }

    /** Adds a test recipe (btcf JSON, "order" -100 so it wins the first-match lookup) to the server's recipe manager. */
    @SuppressWarnings("unchecked")
    static <T extends BtcfRecipe> void addRecipe(ServerLevel level, RecipeSerializer<T> serializer, String name, String json) {
        ResourceLocation id = new ResourceLocation("btcf", "test/machine_" + name);
        T recipe = ((BtcfSerializer<T>) serializer).fromJson(id, JsonParser.parseString(json).getAsJsonObject());
        RecipeManager manager = level.getRecipeManager();
        List<Recipe<?>> all = new ArrayList<>(manager.getRecipes());
        all.removeIf(r -> r.getId().equals(id));
        all.add(recipe);
        manager.replaceRecipes(all);
    }

    static int countItems(GameTestHelper helper, Item item, BlockPos rel, double radius) {
        Vec3 c = Vec3.atCenterOf(helper.absolutePos(rel));
        int n = 0;
        for (ItemEntity e : helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(c, c).inflate(radius))) {
            if (e.getItem().is(item)) {
                n += e.getItem().getCount();
            }
        }
        return n;
    }

    static ItemEntity spawnStack(GameTestHelper helper, ItemStack stack, double x, double y, double z) {
        Vec3 abs = helper.absoluteVec(new Vec3(x, y, z));
        ItemEntity e = new ItemEntity(helper.getLevel(), abs.x, abs.y, abs.z, stack);
        e.setDeltaMovement(Vec3.ZERO);
        helper.getLevel().addFreshEntity(e);
        return e;
    }
}
