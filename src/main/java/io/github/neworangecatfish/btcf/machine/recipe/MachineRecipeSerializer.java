package io.github.neworangecatfish.btcf.machine.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;

/** JSON and network format of {@link MachineRecipe}. */
public class MachineRecipeSerializer implements RecipeSerializer<MachineRecipe> {
    private final MachineRecipeKind kind;

    public MachineRecipeSerializer(MachineRecipeKind kind) {
        this.kind = kind;
    }

    @Override
    public MachineRecipe fromJson(ResourceLocation id, JsonObject json) {
        List<Ingredient> inputs = new ArrayList<>();
        List<Integer> counts = new ArrayList<>();
        if (json.has("inputs")) {
            for (JsonElement e : GsonHelper.getAsJsonArray(json, "inputs")) {
                JsonObject o = GsonHelper.convertToJsonObject(e, "inputs entry");
                inputs.add(Ingredient.fromJson(o.get("ingredient")));
                counts.add(GsonHelper.getAsInt(o, "count", 1));
            }
        } else if (json.has("input")) {
            inputs.add(Ingredient.fromJson(json.get("input")));
            counts.add(GsonHelper.getAsInt(json, "count", 1));
        }
        Ingredient filter = json.has("filter") ? Ingredient.fromJson(json.get("filter")) : Ingredient.EMPTY;
        String block = GsonHelper.getAsString(json, "block", "");
        String outputBlock = GsonHelper.getAsString(json, "output_block", "");
        List<ItemStack> results = stacks(json, "results");
        List<ItemStack> secondary = stacks(json, "secondary");
        int rotations = GsonHelper.getAsInt(json, "rotations", 0);
        boolean souls = GsonHelper.getAsBoolean(json, "souls", false);
        check(inputs, block, outputBlock, results, id);
        return new MachineRecipe(id, kind, inputs, counts, filter, block, outputBlock, results, secondary, rotations, souls);
    }

    private void check(List<Ingredient> inputs, String block, String outputBlock, List<ItemStack> results, ResourceLocation id) {
        boolean ok = switch (kind) {
            case MILLSTONE -> inputs.size() == 1 && !results.isEmpty();
            case SAW -> !block.isEmpty() && !results.isEmpty();
            case TURNTABLE -> !block.isEmpty() && !outputBlock.isEmpty();
            case HOPPER_FILTER -> inputs.size() == 1;
            case PISTON_PACKING -> !inputs.isEmpty() && !outputBlock.isEmpty();
        };
        if (!ok) {
            throw new JsonSyntaxException("Machine recipe " + id + " (" + kind.id + ") is missing required fields");
        }
    }

    private static List<ItemStack> stacks(JsonObject json, String key) {
        List<ItemStack> out = new ArrayList<>();
        if (json.has(key)) {
            JsonArray arr = GsonHelper.getAsJsonArray(json, key);
            for (JsonElement e : arr) {
                out.add(ShapedRecipe.itemStackFromJson(GsonHelper.convertToJsonObject(e, key + " entry")));
            }
        }
        return out;
    }

    @Override
    public MachineRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        List<Ingredient> inputs = new ArrayList<>();
        List<Integer> counts = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            inputs.add(Ingredient.fromNetwork(buf));
            counts.add(buf.readVarInt());
        }
        Ingredient filter = Ingredient.fromNetwork(buf);
        String block = buf.readUtf();
        String outputBlock = buf.readUtf();
        List<ItemStack> results = readStacks(buf);
        List<ItemStack> secondary = readStacks(buf);
        int rotations = buf.readVarInt();
        boolean souls = buf.readBoolean();
        return new MachineRecipe(id, kind, inputs, counts, filter, block, outputBlock, results, secondary, rotations, souls);
    }

    @Override
    public void toNetwork(FriendlyByteBuf buf, MachineRecipe r) {
        buf.writeVarInt(r.inputs.size());
        for (int i = 0; i < r.inputs.size(); i++) {
            r.inputs.get(i).toNetwork(buf);
            buf.writeVarInt(r.inputCounts.get(i));
        }
        r.filter.toNetwork(buf);
        buf.writeUtf(r.block);
        buf.writeUtf(r.outputBlock);
        writeStacks(buf, r.results);
        writeStacks(buf, r.secondary);
        buf.writeVarInt(r.rotations);
        buf.writeBoolean(r.souls);
    }

    private static List<ItemStack> readStacks(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        List<ItemStack> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            out.add(buf.readItem());
        }
        return out;
    }

    private static void writeStacks(FriendlyByteBuf buf, List<ItemStack> stacks) {
        buf.writeVarInt(stacks.size());
        for (ItemStack s : stacks) {
            buf.writeItem(s);
        }
    }
}
