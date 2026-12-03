package com.dogpound.littlebigredstone.logic.calculator;

import java.util.Locale;

/** Ported from Little Big Redstone's LogicCalculatorMode (Swedz, MIT). textureKey picks logic/calculator_&lt;key&gt;. */
public enum CalculatorMode {
    ADDITION("Addition"), SUBTRACTION("Subtraction");

    public final String label;

    CalculatorMode(String label) { this.label = label; }

    public String textureKey() { return name().toLowerCase(Locale.ROOT); }

    public static CalculatorMode byOrdinal(int i) {
        CalculatorMode[] v = values();
        return i >= 0 && i < v.length ? v[i] : ADDITION;
    }
}
