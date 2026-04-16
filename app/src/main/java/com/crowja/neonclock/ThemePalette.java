package com.crowja.neonclock;

/**
 * 4 fixed neon palettes. Each defines a primary color (hours), secondary (seconds + accent),
 * and tertiary (date / AM/PM). Persisted as an int index in SharedPreferences.
 */
public final class ThemePalette {

    public static final int COUNT = 4;

    public final String name;
    public final int primary;     // hours + minutes glow
    public final int secondary;   // seconds + colon
    public final int tertiary;    // date + AM/PM

    private ThemePalette(String name, int primary, int secondary, int tertiary) {
        this.name = name;
        this.primary = primary;
        this.secondary = secondary;
        this.tertiary = tertiary;
    }

    public static ThemePalette get(int index) {
        switch (index) {
            case 1: // Matrix — green / yellow
                return new ThemePalette("matrix", 0xFF00FF66, 0xFFCCFF00, 0xFF66FFAA);
            case 2: // Warning — red / orange
                return new ThemePalette("warning", 0xFFFF003C, 0xFFFF8A00, 0xFFFFCC66);
            case 3: // Synthwave — purple / pink
                return new ThemePalette("synthwave", 0xFFB400FF, 0xFFFF66CC, 0xFF00E5FF);
            case 0:
            default: // Magenta / Cyan (default)
                return new ThemePalette("magenta-cyan", 0xFFFF00E5, 0xFF00E5FF, 0xFFCCFF00);
        }
    }

    public static int[] chipColors(int index) {
        ThemePalette p = get(index);
        return new int[]{ p.primary, p.secondary };
    }
}
