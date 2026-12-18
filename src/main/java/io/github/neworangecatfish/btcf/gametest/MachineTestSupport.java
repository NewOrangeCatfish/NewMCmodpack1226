package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.machine.MechanicalConsumer;
import io.github.neworangecatfish.btcf.machine.recipe.MachineRecipe;
import io.github.neworangecatfish.btcf.machine.recipe.MachineRecipeKind;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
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
        for (net.minecraft.world.entity.Entity e : helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.Entity.class, room,
                x -> !(x instanceof net.minecraft.world.entity.player.Player))) {
            e.discard();
        }
    }

    static void power(GameTestHelper helper, BlockPos rel, boolean on) {
        MechanicalConsumer.setMechOn(helper.getLevel(), helper.absolutePos(rel), on);
    }

    /** Adds a test recipe to the server's recipe manager (ids are unique per test, so no clash). */
    static void addRecipe(ServerLevel level, MachineRecipe recipe) {
        RecipeManager manager = level.getRecipeManager();
        List<Recipe<?>> all = new ArrayList<>(manager.getRecipes());
        all.removeIf(r -> r.getId().equals(recipe.getId()));
        all.add(recipe);
        manager.replaceRecipes(all);
    }

    static MachineRecipe recipe(String name, MachineRecipeKind kind, Ingredient input, Ingredient filter, String block,
            String outputBlock, List<ItemStack> results, List<ItemStack> secondary, int rotations, boolean souls) {
        List<Ingredient> inputs = input == null ? List.of() : List.of(input);
        List<Integer> counts = input == null ? List.of() : List.of(1);
        return new MachineRecipe(new ResourceLocation("btcf", "test/" + name), kind, inputs, counts,
                filter == null ? Ingredient.EMPTY : filter, block == null ? "" : block, outputBlock == null ? "" : outputBlock,
                results, secondary, rotations, souls);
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
