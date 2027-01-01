package com.tico.emotes.client;

/** Ajustes de um único cosmético. */
public class ItemStyle {
    public boolean custom = false, animate = true, glow = false;
    public int color1 = 0x9D4DFF, color2 = 0x5A1FA8, color3 = 0x1A0A30;
    public float scale = 1, width = 1, height = 1, x = 0, y = 0, z = 0, rotation = 0;
    public float speed = 1, opening = 0, alpha = 1, amount = 1;

    public static final String[] PRESET_NAMES = {"Purple Energy", "Red Demon", "Blue Galaxy", "Golden Legend",
            "Dark Shadow", "Neon Cyber", "Ice Storm"};
    private static final int[][] PRESETS = {
            {0xC070FF, 0x8A2BE2, 0x2A0A50}, {0xFF3040, 0x8A0A14, 0x200004}, {0x60B0FF, 0x5040E0, 0x0A0A40},
            {0xFFF0A0, 0xFFC020, 0x8A5A00}, {0x606070, 0x282830, 0x08080C}, {0x30FFF0, 0xFF30C0, 0x101040},
            {0xFFFFFF, 0x90E0FF, 0x2060A0}};

    public void preset(int i) {
        custom = true;
        color1 = PRESETS[i][0];
        color2 = PRESETS[i][1];
        color3 = PRESETS[i][2];
    }

    public static ItemStyle of(int category, int item) {
        return EmoteConfig.get().styles.computeIfAbsent(category + ":" + item, k -> new ItemStyle());
    }
}
