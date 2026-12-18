package com.shahedmod;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Долги игроков (в изумрудах). Хранится в мире. */
public class Credits extends SavedData {

    public static class Debt {
        public int amount;
        public long due;        // игровое время, к которому надо вернуть
        public long lastWave;   // когда приезжали спортики в последний раз
        public int waves;
        public boolean warned;
    }

    private final Map<UUID, Debt> map = new HashMap<>();

    public Credits() {
    }

    public static Credits get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(Credits::new, Credits::load, null),
                "shahedmod_credits");
    }

    public Debt at(UUID id) {
        return map.get(id);
    }

    public Map<UUID, Debt> all() {
        return map;
    }

    public void put(UUID id, Debt d) {
        map.put(id, d);
        setDirty();
    }

    public void remove(UUID id) {
        if (map.remove(id) != null) {
            setDirty();
        }
    }

    public static Credits load(CompoundTag tag, HolderLookup.Provider lookup) {
        Credits c = new Credits();
        ListTag list = tag.getList("debts", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            Debt d = new Debt();
            d.amount = t.getInt("amount");
            d.due = t.getLong("due");
            d.lastWave = t.getLong("lastWave");
            d.waves = t.getInt("waves");
            d.warned = t.getBoolean("warned");
            c.map.put(t.getUUID("id"), d);
        }
        return c;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        ListTag list = new ListTag();
        for (Map.Entry<UUID, Debt> en : map.entrySet()) {
            CompoundTag t = new CompoundTag();
            t.putUUID("id", en.getKey());
            t.putInt("amount", en.getValue().amount);
            t.putLong("due", en.getValue().due);
            t.putLong("lastWave", en.getValue().lastWave);
            t.putInt("waves", en.getValue().waves);
            t.putBoolean("warned", en.getValue().warned);
            list.add(t);
        }
        tag.put("debts", list);
        return tag;
    }
}
