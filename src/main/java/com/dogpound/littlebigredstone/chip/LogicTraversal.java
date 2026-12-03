package com.dogpound.littlebigredstone.chip;

import java.util.*;

/**
 * Order the components so each one ticks after the components feeding it (loops are broken, not followed).
 * Same algorithm as Little Big Redstone's LogicTraversal (Swedz, MIT).
 */
public final class LogicTraversal {
    private LogicTraversal() {}

    public static List<LogicEntry> buildOrder(Microchip microchip) {
        List<LogicEntry> order = new ArrayList<>();
        Set<Wire> wiresUsed = new HashSet<>();
        List<LogicEntry> starts = new ArrayList<>();
        for (LogicEntry e : microchip.components()) {
            if (e.component.inputPorts() == 0 || microchip.wires().getByInputSlot(e.slot).isEmpty()) {
                order.add(e);
                starts.add(e);
            }
        }
        for (LogicEntry e : starts) recursivelyBuildOrder(microchip, e, order, wiresUsed);

        // only the LAST occurrence of each entry counts
        Set<LogicEntry> touched = new HashSet<>();
        LinkedList<LogicEntry> finalOrder = new LinkedList<>();
        for (int i = order.size() - 1; i >= 0; i--) {
            LogicEntry e = order.get(i);
            if (touched.add(e)) finalOrder.addFirst(e);
        }
        return Collections.unmodifiableList(new ArrayList<>(finalOrder));
    }

    private static void recursivelyBuildOrder(Microchip chip, LogicEntry entry, List<LogicEntry> order, Set<Wire> wiresUsed) {
        List<LogicEntry> toBuild = new ArrayList<>();
        for (Wire w : chip.wires().getByOutputSlot(entry.slot)) {
            if (!wiresUsed.add(w)) continue;
            LogicEntry target = chip.components().get(w.inSlot);
            if (target == null) continue;
            if (order.contains(target)) {
                if (hasChild(chip, target, target, new LinkedHashSet<>())) continue;   // a loop: stop here
                for (Wire again : chip.wires().getByOutputSlot(target.slot)) wiresUsed.remove(again);
            }
            order.add(target);
            toBuild.add(target);
        }
        for (LogicEntry t : toBuild) recursivelyBuildOrder(chip, t, order, wiresUsed);
    }

    private static boolean hasChild(Microchip chip, LogicEntry entry, LogicEntry search, Set<LogicEntry> seen) {
        Set<LogicEntry> found = new LinkedHashSet<>();
        for (Wire w : chip.wires().getByOutputSlot(entry.slot)) {
            LogicEntry child = chip.components().get(w.inSlot);
            if (child == search) return true;
            if (child != null && seen.add(child)) found.add(child);
        }
        for (LogicEntry child : found) if (hasChild(chip, child, search, seen)) return true;
        return false;
    }
}
