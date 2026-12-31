package com.tico.emotes;

public enum Emote {
    JAMAL("jamal", "Passinho do Jamal", 0xFFFFC83D, 80),
    BAILAO("bailao", "Bailão Batendo Coxa", 0xFFFF5C8A, 487),
    BANDEIRAO("bandeirao", "Bandeirão", 0xFFE0542F, 100);

    public final String id;
    public final String title;
    public final int color;
    /** Duração de um ciclo da animação, em ticks (20 = 1 s). */
    public final int loopTicks;

    Emote(String id, String title, int color, int loopTicks) {
        this.id = id;
        this.title = title;
        this.color = color;
        this.loopTicks = loopTicks;
    }

    public static Emote byIndex(int i) {
        return i >= 0 && i < values().length ? values()[i] : null;
    }
}
