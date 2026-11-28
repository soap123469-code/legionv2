package com.legionmod.thelegion.village;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Aldeas y puestos ya tratados, y cuando le toca la proxima invasion a cada jugador. */
public class LegionWorldData extends SavedData {
    public final Set<Long> improved = new HashSet<>();      // aldeas mejoradas
    public final Set<Long> fortified = new HashSet<>();     // puestos de saqueadores con fortaleza
    public final Map<UUID, Long> nextInvasion = new HashMap<>();

    public static LegionWorldData load(CompoundTag tag) {
        LegionWorldData d = new LegionWorldData();
        for (long l : tag.getLongArray("Improved")) d.improved.add(l);
        for (long l : tag.getLongArray("Fortified")) d.fortified.add(l);
        CompoundTag inv = tag.getCompound("NextInvasion");
        for (String k : inv.getAllKeys()) {
            try {
                d.nextInvasion.put(UUID.fromString(k), inv.getLong(k));
            } catch (IllegalArgumentException ignored) { }
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putLongArray("Improved", toArray(improved));
        tag.putLongArray("Fortified", toArray(fortified));
        CompoundTag inv = new CompoundTag();
        for (Map.Entry<UUID, Long> e : nextInvasion.entrySet()) inv.putLong(e.getKey().toString(), e.getValue());
        tag.put("NextInvasion", inv);
        return tag;
    }

    private static long[] toArray(Set<Long> set) {
        long[] arr = new long[set.size()];
        int i = 0;
        for (long l : set) arr[i++] = l;
        return arr;
    }

    public static LegionWorldData get(MinecraftServer server) {
        return server.overworld().getDataStorage()
                .computeIfAbsent(LegionWorldData::load, LegionWorldData::new, "thelegion_world");
    }
}
