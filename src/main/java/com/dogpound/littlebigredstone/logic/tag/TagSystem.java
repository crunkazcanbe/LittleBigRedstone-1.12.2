package com.dogpound.littlebigredstone.logic.tag;

import net.minecraft.util.math.BlockPos;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Wireless tag channels, shared by every microchip in every dimension (static, not saved: emitters re-register on
 * their next tick). Port of Little Big Redstone's MicrochipTagSystem + LogicTagAwareness (Swedz, MIT):
 * label -> owner -> one ticket per emitting chip (dimension + position) -> signal. Every ticket is also listed under
 * {@link #GLOBAL}. A sensor sees the strongest signal of its owner's tickets when there are at least {@code threshold}.
 * Per chip, emits are collected during the tick and applied after it (preTick / emit / postTick), like the original.
 */
public final class TagSystem {
    public static final UUID GLOBAL = new UUID(0, 0);

    private static final Map<String, Map<UUID, Map<Object, Integer>>> TICKETS = new ConcurrentHashMap<>();
    private static final Map<Object, ChipEmits> CHIPS = new ConcurrentHashMap<>();

    private static final class ChipEmits {
        Map<String, Integer> started = new HashMap<>();
        Set<String> stopped = new HashSet<>();
    }

    private static Object key(int dimension, BlockPos pos) {
        return new AbstractMap.SimpleImmutableEntry<>(dimension, pos.toImmutable());
    }

    public static int sense(UUID owner, String label, int threshold) {
        Map<UUID, Map<Object, Integer>> section = TICKETS.get(label);
        Map<Object, Integer> group = section == null ? null : section.get(owner);
        if (group == null || group.size() < threshold) return 0;
        int best = 0;
        for (int s : group.values()) best = Math.max(best, s);
        return best;
    }

    // ---- per-chip emits (the tile calls preTick / postTick / removed, emitters call emit) ----

    public static void preTick(int dimension, BlockPos pos) {
        ChipEmits e = CHIPS.get(key(dimension, pos));
        if (e == null) return;
        e.stopped = e.started.keySet();       // view of the old map: re-emitting removes the label from it
        e.started = new HashMap<>();
    }

    public static void emit(int dimension, BlockPos pos, String label, int signal) {
        ChipEmits e = CHIPS.computeIfAbsent(key(dimension, pos), k -> new ChipEmits());
        if (e.started.put(label, signal) == null) e.stopped.remove(label);
    }

    public static void postTick(int dimension, BlockPos pos, UUID placedBy) {
        Object k = key(dimension, pos);
        ChipEmits e = CHIPS.get(k);
        if (e == null) return;
        UUID owner = placedBy == null ? GLOBAL : placedBy;
        for (String label : e.stopped) stopEmit(k, owner, label);
        for (Map.Entry<String, Integer> s : e.started.entrySet()) startEmit(k, owner, s.getKey(), s.getValue());
        if (e.started.isEmpty()) CHIPS.remove(k);
    }

    /** chip broken or unloaded: all its emits stop */
    public static void removed(int dimension, BlockPos pos, UUID placedBy) {
        Object k = key(dimension, pos);
        ChipEmits e = CHIPS.remove(k);
        if (e == null) return;
        UUID owner = placedBy == null ? GLOBAL : placedBy;
        for (String label : e.stopped) stopEmit(k, owner, label);
        for (String label : e.started.keySet()) stopEmit(k, owner, label);
    }

    // ---- tickets ----

    private static void startEmit(Object chip, UUID owner, String label, int signal) {
        Map<UUID, Map<Object, Integer>> section = TICKETS.computeIfAbsent(label, l -> new ConcurrentHashMap<>());
        section.computeIfAbsent(owner, o -> new ConcurrentHashMap<>()).put(chip, signal);
        if (!owner.equals(GLOBAL)) section.computeIfAbsent(GLOBAL, o -> new ConcurrentHashMap<>()).put(chip, signal);
    }

    private static void stopEmit(Object chip, UUID owner, String label) {
        Map<UUID, Map<Object, Integer>> section = TICKETS.get(label);
        if (section == null) return;
        remove(section, owner, chip);
        if (!owner.equals(GLOBAL)) remove(section, GLOBAL, chip);
        if (section.isEmpty()) TICKETS.remove(label);
    }

    private static void remove(Map<UUID, Map<Object, Integer>> section, UUID owner, Object chip) {
        Map<Object, Integer> group = section.get(owner);
        if (group == null) return;
        group.remove(chip);
        if (group.isEmpty()) section.remove(owner);
    }

    /** forget everything (server stopped) */
    public static void clear() {
        TICKETS.clear();
        CHIPS.clear();
    }

    private TagSystem() {}
}
