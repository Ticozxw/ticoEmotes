package com.tico.emotes;

public enum Emote {
    JAMAL("jamal", "Passinho do Jamal", 0xFFFFC83D),
    BAILAO("bailao", "Bailão Batendo Coxa", 0xFFFF5C8A),
    DEFAULT_DANCE("default_dance", "Default Dance", 0xFF4DA6FF),
    ORANGE_JUSTICE("orange", "Orange Justice", 0xFFFF8A2A);

    /** Duração de um ciclo: 80 ticks = 4 s. Cada áudio deve ter 4 s. */
    public static final int LOOP_TICKS = 80;

    public final String id;
    public final String title;
    public final int color;

    Emote(String id, String title, int color) {
        this.id = id;
        this.title = title;
        this.color = color;
    }

    public static Emote byIndex(int i) {
        return i >= 0 && i < values().length ? values()[i] : null;
    }
}
