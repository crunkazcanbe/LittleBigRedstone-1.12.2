package com.dogpound.littlebigredstone.chip;

/** Size of a logic component on the microchip grid, in 16-pixel cells. Ported from Little Big Redstone (Swedz, MIT). */
public final class LogicGridSize {
    public final int width, height;

    public LogicGridSize(int width, int height) {
        this.width = width;
        this.height = height;
    }

    public int widthPixels() { return width * 16; }
    public int heightPixels() { return height * 16; }

    /** top-left y of port {@code index} of {@code totalPorts} (same spacing maths as the original) */
    public int portTopLeftCornerY(int y, int index, int totalPorts) {
        int portPadding = heightPixels() / totalPorts;
        int remaining = heightPixels() - portPadding * totalPorts;
        return y - 8 + portPadding * index + portPadding / 2 + (int) Math.ceil(remaining / 2f);
    }

    @Override public boolean equals(Object o) {
        return o instanceof LogicGridSize && ((LogicGridSize) o).width == width && ((LogicGridSize) o).height == height;
    }
    @Override public int hashCode() { return width * 31 + height; }
}
