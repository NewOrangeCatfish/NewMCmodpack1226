package io.github.neworangecatfish.btcf.villager;

import com.google.common.collect.ImmutableSet;
import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Registry entries for the BTW villager system: five professions with a point of interest type each. The POI types match
 * no block, so villagers never claim a job site (BTW has none): a villager gets one of the five professions by itself.
 */
public final class BtcfVillagers {
    private BtcfVillagers() {}

    public static final String[] PROFESSIONS = {"farmer", "librarian", "priest", "blacksmith", "butcher"};
    /** Nightmare Mode: a librarian turns into this during an eclipse. Registered like the others, but never picked at random. */
    public static final String MERCHANT = "merchant";
    private static final String[] REGISTERED = {"farmer", "librarian", "priest", "blacksmith", "butcher", MERCHANT};

    public static final DeferredRegister<PoiType> POI = DeferredRegister.create(ForgeRegistries.POI_TYPES, BtcfInfo.MOD_ID);
    public static final DeferredRegister<VillagerProfession> PROFESSION_REGISTER =
            DeferredRegister.create(ForgeRegistries.VILLAGER_PROFESSIONS, BtcfInfo.MOD_ID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, BtcfInfo.MOD_ID);

    public static final Map<String, RegistryObject<VillagerProfession>> PROFESSION = new LinkedHashMap<>();

    public static final RegistryObject<EntityType<BtcfVillager>> VILLAGER = ENTITIES.register("villager",
            () -> EntityType.Builder.of(BtcfVillager::new, MobCategory.MISC).sized(0.6F, 1.95F).clientTrackingRange(10)
                    .build("btcf:villager"));

    static {
        for (int i = 0; i < REGISTERED.length; i++) {
            String name = REGISTERED[i];
            // PoiType is a record: equal records cannot be registered twice, so each one gets a different ticket count.
            int tickets = i + 1;
            POI.register(name, () -> new PoiType(Set.of(), tickets, 1));
            ResourceKey<PoiType> key = ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE,
                    new net.minecraft.resources.ResourceLocation(BtcfInfo.MOD_ID, name));
            PROFESSION.put(name, PROFESSION_REGISTER.register(name,
                    () -> new VillagerProfession(BtcfInfo.MOD_ID + ":" + name, holder -> holder.is(key), holder -> false,
                            ImmutableSet.of(), ImmutableSet.of(), null)));
        }
    }

    public static void register(IEventBus bus) {
        POI.register(bus);
        PROFESSION_REGISTER.register(bus);
        ENTITIES.register(bus);
    }

    /** Short name (farmer, ...) of a BTW profession, or null for any other. */
    public static String counterpart(VillagerProfession p) {
        if (p == VillagerProfession.LIBRARIAN || p == VillagerProfession.CARTOGRAPHER) {
            return "librarian";
        }
        if (p == VillagerProfession.FARMER || p == VillagerProfession.FISHERMAN || p == VillagerProfession.SHEPHERD
                || p == VillagerProfession.FLETCHER) {
            return "farmer";
        }
        if (p == VillagerProfession.CLERIC) {
            return "priest";
        }
        if (p == VillagerProfession.ARMORER || p == VillagerProfession.WEAPONSMITH || p == VillagerProfession.TOOLSMITH
                || p == VillagerProfession.MASON) {
            return "blacksmith";
        }
        if (p == VillagerProfession.BUTCHER || p == VillagerProfession.LEATHERWORKER) {
            return "butcher";
        }
        return null;
    }

    public static String nameOf(VillagerProfession p) {
        for (Map.Entry<String, RegistryObject<VillagerProfession>> e : PROFESSION.entrySet()) {
            if (e.getValue().isPresent() && e.getValue().get() == p) {
                return e.getKey();
            }
        }
        return null;
    }
}
