package com.tico.emotes;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Repassa a escolha de cosméticos entre quem tem o mod. Só números visuais. */
public final class CosmeticServer {
    public static final Identifier CHANNEL = new Identifier(TicoEmotes.MOD_ID, "cosmetics");
    public static final int SLOTS = 9;
    private static final Map<UUID, int[]> LOOKS = new HashMap<>();

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(CHANNEL, (server, player, handler, buf, sender) -> {
            int[] look = new int[SLOTS];
            for (int i = 0; i < SLOTS; i++) look[i] = buf.readVarInt();
            server.execute(() -> {
                LOOKS.put(player.getUuid(), look);
                for (ServerPlayerEntity other : PlayerLookup.all(server)) {
                    send(other, player.getUuid(), look);
                }
            });
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                LOOKS.forEach((id, look) -> send(handler.player, id, look)));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> LOOKS.remove(handler.player.getUuid()));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> LOOKS.clear());
    }

    private static void send(ServerPlayerEntity to, UUID id, int[] look) {
        if (!ServerPlayNetworking.canSend(to, CHANNEL)) return;
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeUuid(id);
        for (int value : look) buf.writeVarInt(value);
        ServerPlayNetworking.send(to, CHANNEL, buf);
    }
}
