package com.efkrdnz.magical.inscription.core;

/** A design with what the engraver called it, the colour it lights in and what is written along its edge. */
public record Drawing(Design design, String name, int light, Flourish flourish) {
    public static final int LIGHT = 0x60AAFF;
    public static final int MAX_NAME = 32;

    public Drawing {
        name = cleanName(name);
        light &= 0xFFFFFF;
        flourish = flourish == null ? Flourish.NONE : flourish;
    }

    public Drawing(Design design, String name, int light) {
        this(design, name, light, Flourish.NONE);
    }

    public static Drawing blank(PlateKind plate) {
        return new Drawing(Design.empty(plate), "", LIGHT);
    }

    public Drawing with(Design next) {
        return new Drawing(next, name, light, flourish);
    }

    public Drawing named(String next) {
        return new Drawing(design, next, light, flourish);
    }

    public Drawing lit(int next) {
        return new Drawing(design, name, next, flourish);
    }

    public Drawing written(Flourish next) {
        return new Drawing(design, name, light, next);
    }

    /** One line of it, with nothing a chat would read as formatting. */
    public static String cleanName(String name) {
        if (name == null) {
            return "";
        }
        StringBuilder kept = new StringBuilder();
        for (int i = 0; i < name.length() && kept.length() < MAX_NAME; i++) {
            char c = name.charAt(i);
            if (c >= ' ' && c != '\u007f' && c != '§' && !Character.isSurrogate(c)) {
                kept.append(c);
            }
        }
        return kept.toString().strip();
    }
}
