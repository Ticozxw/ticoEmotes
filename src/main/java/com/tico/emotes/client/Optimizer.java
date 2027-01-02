package com.tico.emotes.client;

import net.minecraft.client.MinecraftClient;

/** Limita o FPS quando a janela está em segundo plano. */
public final class Optimizer {
    private static Integer saved;

    public static void tick(MinecraftClient client) {
        boolean limit = EmoteConfig.get().optBackground && !client.isWindowFocused();
        if (limit && saved == null) {
            saved = client.options.getMaxFps().getValue();
            client.options.getMaxFps().setValue(10);
        } else if (!limit && saved != null) {
            client.options.getMaxFps().setValue(saved);
            saved = null;
        }
    }
}
