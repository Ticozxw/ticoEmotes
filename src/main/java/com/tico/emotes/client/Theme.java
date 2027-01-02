package com.tico.emotes.client;

/** Cores do menu, derivadas do destaque e do fundo escolhidos. */
public final class Theme {
    public static int mix(int a, int b, float f) {
        int r = (int) ((a >> 16 & 255) * (1 - f) + (b >> 16 & 255) * f);
        int g = (int) ((a >> 8 & 255) * (1 - f) + (b >> 8 & 255) * f);
        int bl = (int) ((a & 255) * (1 - f) + (b & 255) * f);
        return r << 16 | g << 8 | bl;
    }

    public static int accent() {
        return 0xFF000000 | EmoteConfig.get().accent;
    }

    public static int panel() {
        int a = (int) (Math.max(.4f, Math.min(1f, EmoteConfig.get().menuAlpha)) * 255);
        return a << 24 | EmoteConfig.get().background;
    }

    /** Fundo com um pouco de branco (f) — para barra lateral, filtros e cartões. */
    public static int surface(float f) {
        return 0xFF000000 | mix(EmoteConfig.get().background, 0xFFFFFF, f);
    }

    /** Fundo puxado para a cor de destaque (f). */
    public static int tint(float f) {
        return 0xFF000000 | mix(EmoteConfig.get().background, EmoteConfig.get().accent, f);
    }
}
