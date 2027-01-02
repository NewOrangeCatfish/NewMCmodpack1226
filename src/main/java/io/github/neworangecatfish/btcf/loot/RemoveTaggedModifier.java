package io.github.neworangecatfish.btcf.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.neworangecatfish.btcf.BtcfInfo;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Global loot modifier {@code btcf:remove_tagged}: takes every item of one item tag out of chest, mob, barter, fishing
 * and archaeology loot, of any mod. Block drops (tables under {@code blocks/}) are left alone, so a placed block still
 * comes back when broken. The pickaxe ladder uses it with {@code btcf:ladder_no_loot} (pack btcf_techtree_tinkers).
 */
public final class RemoveTaggedModifier extends LootModifier {
    public static final DeferredRegister<Codec<? extends IGlobalLootModifier>> SERIALIZERS =
            DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, BtcfInfo.MOD_ID);

    public static final RegistryObject<Codec<RemoveTaggedModifier>> CODEC = SERIALIZERS.register("remove_tagged", () ->
            RecordCodecBuilder.create(inst -> codecStart(inst)
                    .and(ResourceLocation.CODEC.fieldOf("tag").forGetter(m -> m.tag.location()))
                    .apply(inst, RemoveTaggedModifier::new)));

    private final TagKey<Item> tag;

    private RemoveTaggedModifier(LootItemCondition[] conditions, ResourceLocation tag) {
        super(conditions);
        this.tag = TagKey.create(Registries.ITEM, tag);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        ResourceLocation table = context.getQueriedLootTableId();
        if (table == null || !table.getPath().startsWith("blocks/")) {
            loot.removeIf(stack -> stack.is(tag));
        }
        return loot;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC.get();
    }
}
