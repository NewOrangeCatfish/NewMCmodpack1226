package io.github.neworangecatfish.btcf.endfight;

import io.github.neworangecatfish.btcf.core.endfight.Element;
import io.github.neworangecatfish.btcf.core.endfight.EndFightMachine;
import io.github.neworangecatfish.btcf.core.endfight.EndFightPhase;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** World data of the Elemental Trial: phase, kills, interlude counter and the UUIDs of the living trial dragons. */
public class EndFightData extends SavedData {
    private static final String NAME = "btcf_endfight";

    private EndFightMachine machine = new EndFightMachine();
    private final Map<Element, UUID> dragons = new EnumMap<>(Element.class);
    /** The world was checked once for "dragon already killed before the trial existed". */
    private boolean checkedLegacy;
    /** Extra crystal towers placed so far (config endfight.extra-crystals is the target). */
    private int towersPlaced;
    /** Element bits whose XP was paid. A reset of the trial does not clear it, so no dragon pays twice. */
    private int xpPaid;
    /** Everyone who has joined this attempt at the trial: the dragons' toughness goes by how many. */
    private final Set<UUID> fighters = new HashSet<>();

    public EndFightMachine machine() {
        return machine;
    }

    /** A new machine is a new attempt: nobody has joined it yet. */
    public void setMachine(EndFightMachine m) {
        machine = m;
        fighters.clear();
        setDirty();
    }

    public int fighterCount() {
        return fighters.size();
    }

    /** Counts a player in, once however often they die and come back. */
    public void join(UUID player) {
        if (fighters.add(player)) {
            setDirty();
        }
    }

    public void clearFighters() {
        fighters.clear();
        setDirty();
    }

    public Map<Element, UUID> dragons() {
        return dragons;
    }

    public boolean checkedLegacy() {
        return checkedLegacy;
    }

    public void setCheckedLegacy(boolean v) {
        checkedLegacy = v;
        setDirty();
    }

    public int towersPlaced() {
        return towersPlaced;
    }

    public void setTowersPlaced(int n) {
        towersPlaced = Math.max(0, n);
        setDirty();
    }

    public boolean xpPaid(Element e) {
        return (xpPaid & e.bit()) != 0;
    }

    public void setXpPaid(Element e) {
        xpPaid |= e.bit();
        setDirty();
    }

    /** For the GameTests, which share one world. */
    public void clearXpPaid() {
        xpPaid = 0;
        setDirty();
    }

    public static EndFightData load(CompoundTag t) {
        EndFightData d = new EndFightData();
        EndFightPhase phase;
        try {
            phase = EndFightPhase.valueOf(t.getString("Phase"));
        } catch (IllegalArgumentException e) {
            phase = EndFightPhase.NOT_STARTED;
        }
        d.machine = EndFightMachine.restore(phase, t.getInt("Killed"), t.getInt("InterludeLeft"), t.getInt("EmptyTicks"));
        d.checkedLegacy = t.getBoolean("CheckedLegacy");
        d.towersPlaced = t.getInt("TowersPlaced");
        d.xpPaid = t.getInt("XpPaid");
        for (Tag id : t.getList("Fighters", Tag.TAG_INT_ARRAY)) {
            d.fighters.add(NbtUtils.loadUUID(id));
        }
        CompoundTag ids = t.getCompound("Dragons");
        for (Element e : Element.values()) {
            if (ids.hasUUID(e.name())) {
                d.dragons.put(e, ids.getUUID(e.name()));
            }
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        t.putString("Phase", machine.phase().name());
        t.putInt("Killed", machine.killedMask());
        t.putInt("InterludeLeft", machine.interludeLeft());
        t.putInt("EmptyTicks", machine.emptyTicks());
        t.putBoolean("CheckedLegacy", checkedLegacy);
        t.putInt("TowersPlaced", towersPlaced);
        t.putInt("XpPaid", xpPaid);
        ListTag joined = new ListTag();
        fighters.forEach(id -> joined.add(NbtUtils.createUUID(id)));
        t.put("Fighters", joined);
        CompoundTag ids = new CompoundTag();
        dragons.forEach((e, id) -> ids.putUUID(e.name(), id));
        t.put("Dragons", ids);
        return t;
    }

    public static EndFightData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(EndFightData::load, EndFightData::new, NAME);
    }
}
