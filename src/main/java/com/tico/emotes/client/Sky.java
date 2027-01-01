package com.tico.emotes.client;

/** Céus disponíveis na aba Sky. Cores em RGB. */
public enum Sky {
    NORMAL("Normal", 0, 0, 0, 0, Fx.NONE),
    PRETO("Preto Total", 0x000000, 0x000000, 0x000000, 0, Fx.NONE),
    ESTRELAS("Noite Estrelada", 0x02030C, 0x141E46, 0x0A0F26, 1500, Fx.NONE),
    AURORA("Aurora Boreal", 0x020814, 0x0B2A33, 0x041016, 700, Fx.AURORA),
    AURORA_ROSA("Aurora Rosa", 0x0A0418, 0x3A1442, 0x12061A, 700, Fx.AURORA_PINK),
    SILENT_HILL("Silent Hill", 0x6E7072, 0x9A9C9E, 0x808284, 0, Fx.NONE),
    LUA_VERMELHA("Lua Vermelha", 0x120000, 0x5A0A0A, 0x200202, 500, Fx.RED_MOON),
    ECLIPSE("Lua Negra", 0x05030A, 0x3A2030, 0x0C0610, 400, Fx.BLACK_MOON),
    LUA_AZUL("Lua Azul Gigante", 0x030A1E, 0x16356B, 0x081430, 900, Fx.BLUE_MOON),
    METEOROS("Chuva de Meteoros", 0x03020E, 0x1C1440, 0x0A0820, 900, Fx.METEORS),
    GALAXIA("Galáxia", 0x010108, 0x0C0A20, 0x04040C, 2500, Fx.GALAXY),
    NEBULOSA("Nebulosa Roxa", 0x0E0420, 0x2A0C4A, 0x120628, 1200, Fx.NEBULA),
    POR_DO_SOL("Pôr do Sol", 0x2B3A78, 0xFF7A33, 0x7A2E3A, 0, Fx.SUNSET),
    SYNTHWAVE("Synthwave", 0x0D0221, 0xE0338A, 0x1A0533, 500, Fx.SYNTH),
    BURACO_NEGRO("Buraco Negro", 0x000004, 0x10081C, 0x000000, 1500, Fx.BLACK_HOLE),
    PLANETA("Planeta com Anéis", 0x02040E, 0x141C3C, 0x060A18, 1200, Fx.PLANET),
    MATRIX("Matrix", 0x000000, 0x022A0A, 0x000000, 0, Fx.MATRIX),
    TEMPESTADE("Tempestade", 0x14161C, 0x343844, 0x1C1E26, 0, Fx.STORM),
    ARCO_IRIS("Arco-íris", 0x4A8FE0, 0xBFE3FF, 0x8FC0F0, 0, Fx.RAINBOW),
    FOGOS("Fogos de Artifício", 0x03040E, 0x151A38, 0x07091A, 600, Fx.FIREWORKS),
    COMETA("Cometa", 0x020512, 0x0E2444, 0x050C1E, 1300, Fx.COMET),
    INFERNO("Inferno", 0x1A0200, 0xC03A00, 0x3A0800, 0, Fx.EMBERS);

    public enum Fx {
        NONE, AURORA, AURORA_PINK, RED_MOON, BLACK_MOON, BLUE_MOON, METEORS, GALAXY, NEBULA, SUNSET,
        SYNTH, BLACK_HOLE, PLANET, MATRIX, STORM, RAINBOW, FIREWORKS, COMET, EMBERS
    }

    public final String title;
    public final int top, horizon, bottom, stars;
    public final Fx fx;

    Sky(String title, int top, int horizon, int bottom, int stars, Fx fx) {
        this.title = title;
        this.top = top;
        this.horizon = horizon;
        this.bottom = bottom;
        this.stars = stars;
        this.fx = fx;
    }

    /** Céu escolhido (salvo na configuração). Só muda para quem escolheu. */
    public static Sky current() {
        for (Sky s : values()) {
            if (s.name().equals(EmoteConfig.get().sky)) return s;
        }
        return NORMAL;
    }
}
