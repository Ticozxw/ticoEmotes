package com.tico.emotes.client;

import com.tico.emotes.EmoteServer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

import java.util.UUID;

public class TicoEmotesClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Pvp.register();
        Effects.register();
        TrailRenderer.register();
        Looks.register();
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof PlayerEntityRenderer playerRenderer) {
                helper.register(new FlagFeature(playerRenderer));
                helper.register(new CosmeticFeature(playerRenderer));
            }
        });

        KeyBinding menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.ticoemotes.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B, "category.ticoemotes"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menuKey.wasPressed()) {
                if (client.player != null && client.currentScreen == null) {
                    client.setScreen(new MenuScreen());
                }
            }
            ClientEmotes.tick(client);
            Pvp.tick(client);
            Looks.tick(client);
            Optimizer.tick(client);
        });

        ClientPlayNetworking.registerGlobalReceiver(EmoteServer.STATE, (client, handler, buf, sender) -> {
            UUID id = buf.readUuid();
            int emote = buf.readVarInt();
            int elapsed = buf.readVarInt();
            client.execute(() -> ClientEmotes.receive(id, emote, elapsed));
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
                client.execute(ClientEmotes::clear));
    }
}
