package com.dogpound.littlebigredstone;

import com.dogpound.littlebigredstone.item.ProgramInstaller;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** The floppy-disk overlay's numbers: pieces on the chip are reused first, then the inventory; the rest is missing. */
class InstallPreviewTest {
    @Test
    void splitsPresentAndMissing() {
        Map<String, Integer> need = new HashMap<>(), chip = new HashMap<>(), inv = new HashMap<>();
        need.put("and", 3); need.put("bit", 10); need.put("io", 2); need.put("not", 1);
        chip.put("and", 1); chip.put("bit", 12); chip.put("latch", 4);
        inv.put("and", 1); inv.put("io", 5);

        Map<String, int[]> r = ProgramInstaller.split(need, chip, k -> inv.getOrDefault(k, 0));

        assertArrayEquals(new int[] { 2, 1 }, r.get("and"));    // 1 on the chip + 1 carried, 1 short
        assertArrayEquals(new int[] { 10, 0 }, r.get("bit"));   // the chip alone has enough
        assertArrayEquals(new int[] { 2, 0 }, r.get("io"));     // inventory has spare
        assertArrayEquals(new int[] { 0, 1 }, r.get("not"));    // nowhere
        assertFalse(r.containsKey("latch"));                    // leftovers on the chip are not listed
    }
}
