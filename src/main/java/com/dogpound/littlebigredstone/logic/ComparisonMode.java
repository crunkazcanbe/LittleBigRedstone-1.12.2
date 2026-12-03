package com.dogpound.littlebigredstone.logic;

/** <=, ==, >= tests used by IO inputs and comparators. Ported from Little Big Redstone (Swedz, MIT). */
public enum ComparisonMode {
    LESS_THAN_OR_EQUAL_TO("≤"), EQUAL_TO("="), GREATER_THAN_OR_EQUAL_TO("≥");

    public final String symbol;

    ComparisonMode(String symbol) { this.symbol = symbol; }

    public boolean test(double input, double setting) {
        switch (this) {
            case LESS_THAN_OR_EQUAL_TO: return input <= setting;
            case EQUAL_TO:              return input == setting;
            default:                    return input >= setting;
        }
    }

    public static ComparisonMode byOrdinal(int i) {
        ComparisonMode[] v = values();
        return i >= 0 && i < v.length ? v[i] : GREATER_THAN_OR_EQUAL_TO;
    }
}
