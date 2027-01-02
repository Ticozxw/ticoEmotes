package com.tico.emotes.client;

/** Estilo de texto de um elemento. */
public class FontStyle {
    public static final String[] ELEMENTS = {"FPS", "CPS", "Ping", "Combo", "Informações", "Teclas", "Dano",
            "Nicknames", "Menus"};
    public static final int FPS = 0, CPS = 1, PING = 2, COMBO = 3, INFO = 4, KEYS = 5, DAMAGE = 6, NICK = 7, MENU = 8;

    public String font = "";
    public float size = 1, spacing = 0, alpha = 1;
    public boolean bold, italic, shadow = true, outline, glow, gradient, animate;
    public int color1 = 0xD9B8FF, color2 = 0x9D4DFF, outlineColor = 0x10001C;
    public int align = 0;

    public static FontStyle of(int element) {
        return EmoteConfig.get().fonts.computeIfAbsent(ELEMENTS[element], k -> {
            FontStyle s = new FontStyle();
            if (element == MENU) {
                s.font = "Montserrat.ttf";
                s.color1 = 0xF2ECFF;
                s.shadow = false;
                s.size = .9f;
            }
            return s;
        });
    }
}
