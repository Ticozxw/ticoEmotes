package com.tico.emotes;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

public final class EmoteServer {
    public static final Identifier REQUEST = new Identifier(TicoEmotes.MOD_ID, "request");
    public static final Identifier STATE = new Identifier(TicoEmotes.MOD_ID, "state");
    private static final int STOP = -1;
    private static final int COOLDOWN = 10;

    private record Active(Emote emote, int startTick, Vec3d pos, RegistryKey<World> world) {}

    private static final Map<UUID, Active> ACTIVE = new HashMap<>();
    private static final Map<UUID, Integer> LAST_START = new HashMap<>();

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(REQUEST, (server, player, handler, buf, sender) -> {
            int index = buf.readVarInt();
            server.execute(() -> handle(server, player, index));
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            Iterator<Map.Entry<UUID, Active>> it = ACTIVE.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<UUID, Active> e = it.next();
                ServerPlayerEntity p = server.getPlayerManager().getPlayer(e.getKey());
                Active a = e.getValue();
                if (p == null || !canDance(p) || p.hurtTime > 0 || p.isSneaking()
                        || p.getWorld().getRegistryKey() != a.world()
                        || p.getPos().squaredDistanceTo(a.pos()) > 0.04) {
                    it.remove();
                    broadcast(server, e.getKey(), STOP, 0);
                }
            }
        });

        // Quem entra depois recebe as danças em andamento.
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                ACTIVE.forEach((id, a) -> {
                    if (ServerPlayNetworking.canSend(handler.player, STATE)) {
                        ServerPlayNetworking.send(handler.player, STATE,
                                packet(id, a.emote().ordinal(), server.getTicks() - a.startTick()));
                    }
                }));

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID id = handler.player.getUuid();
            LAST_START.remove(id);
            if (ACTIVE.remove(id) != null) broadcast(server, id, STOP, 0);
        });

        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            ACTIVE.clear();
            LAST_START.clear();
        });
    }

    private static boolean canDance(ServerPlayerEntity p) {
        return p.isAlive() && !p.isSpectator() && !p.isSleeping() && !p.hasVehicle()
                && !p.isFallFlying() && !p.isSwimming();
    }

    private static void handle(MinecraftServer server, ServerPlayerEntity player, int index) {
        UUID id = player.getUuid();
        if (index == STOP) {
            if (ACTIVE.remove(id) != null) broadcast(server, id, STOP, 0);
            return;
        }
        Emote emote = Emote.byIndex(index);
        if (emote == null || !canDance(player) || player.isSneaking() || !player.isOnGround()) return;

        Active current = ACTIVE.get(id);
        if (current != null && current.emote() == emote) return;

        int now = server.getTicks();
        Integer last = LAST_START.get(id);
        if (last != null && now >= last && now - last < COOLDOWN) return;

        LAST_START.put(id, now);
        ACTIVE.put(id, new Active(emote, now, player.getPos(), player.getWorld().getRegistryKey()));
        broadcast(server, id, index, 0);
    }

    private static PacketByteBuf packet(UUID id, int emote, int elapsed) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeUuid(id);
        buf.writeVarInt(emote);
        buf.writeVarInt(elapsed);
        return buf;
    }

    private static void broadcast(MinecraftServer server, UUID id, int emote, int elapsed) {
        for (ServerPlayerEntity p : PlayerLookup.all(server)) {
            if (ServerPlayNetworking.canSend(p, STATE)) {
                ServerPlayNetworking.send(p, STATE, packet(id, emote, elapsed));
            }
        }
    }
}
