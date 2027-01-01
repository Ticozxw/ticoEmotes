package com.tico.emotes;

import net.fabricmc.api.ModInitializer;

public class TicoEmotes implements ModInitializer {
    public static final String MOD_ID = "ticoemotes";

    @Override
    public void onInitialize() {
        EmoteServer.register();
        CosmeticServer.register();
    }
}
