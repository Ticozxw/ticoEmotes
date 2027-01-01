package com.tico.emotes.client;

import com.tico.emotes.CosmeticServer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Cosméticos de cada jogador. Ordem: asas, chapéu, capa, pet, mãos, espada, cópias, aura 3D, andar. */
public final class Looks {
    private static final Map<UUID, int[]> OTHERS = new HashMap<>();
    private static final Map<UUID, Deque<Vec3d>> HISTORY = new HashMap<>();
    private static int[] sent;
    private static int wait;

    private static int[] own() {
        EmoteConfig c = EmoteConfig.get();
        return new int[]{c.wings, c.hat, c.cape, c.pet, c.hand, c.swing, c.ghost, c.aura3d, c.walk};
    }

    /** @return os cosméticos a desenhar, ou null se nenhum deve aparecer. */
    public static int[] of(UUID id) {
        MinecraftClient client = MinecraftClient.getInstance();
        EmoteConfig cfg = EmoteConfig.get();
        if (client.player != null && client.player.getUuid().equals(id)) return cfg.showCosmetics ? own() : null;
        return cfg.showOthers ? OTHERS.get(id) : null;
    }

    public static Deque<Vec3d> history(UUID id) {
        return HISTORY.get(id);
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(CosmeticServer.CHANNEL, (client, handler, buf, sender) -> {
            UUID id = buf.readUuid();
            int[] max = {CosmeticFeature.WINGS.length, CosmeticFeature.HATS.length, CosmeticFeature.CAPES.length,
                    CosmeticFeature.PETS.length, CosmeticFeature.HANDS.length, CosmeticFeature.SWINGS.length,
                    CosmeticFeature.GHOSTS.length, CosmeticFeature.AURAS.length, CosmeticFeature.WALKS.length};
            int[] look = new int[CosmeticServer.SLOTS];
            for (int i = 0; i < look.length; i++) look[i] = Math.max(0, Math.min(max[i] - 1, buf.readVarInt()));
            client.execute(() -> OTHERS.put(id, look));
        });
    }

    public static void tick(MinecraftClient client) {
        if (client.world == null || client.player == null) {
            OTHERS.clear();
            HISTORY.clear();
            sent = null;
            return;
        }
        if (wait > 0) wait--;
        int[] now = own();
        if (wait == 0 && !Arrays.equals(now, sent) && ClientPlayNetworking.canSend(CosmeticServer.CHANNEL)) {
            PacketByteBuf buf = PacketByteBufs.create();
            for (int value : now) buf.writeVarInt(value);
            ClientPlayNetworking.send(CosmeticServer.CHANNEL, buf);
            sent = now;
            wait = 10;
        }
        if (client.isPaused()) return;
        HISTORY.keySet().removeIf(id -> client.world.getPlayerByUuid(id) == null);
        for (PlayerEntity player : client.world.getPlayers()) {
            int[] look = of(player.getUuid());
            if (look == null || look[6] == 0) {
                HISTORY.remove(player.getUuid());
                continue;
            }
            Deque<Vec3d> past = HISTORY.computeIfAbsent(player.getUuid(), k -> new ArrayDeque<>());
            past.addFirst(player.getPos());
            while (past.size() > 13) past.removeLast();
        }
    }
}
