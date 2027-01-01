package com.tico.emotes.client;

import com.tico.emotes.Emote;
import com.tico.emotes.EmoteServer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

public final class ClientEmotes {
    private static final float FADE = 5f;

    private static final class State {
        Emote emote;
        long start;
        long stoppedAt = -1;
        EmoteSound sound;
        Vec3d origin;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();
    private static long ticks;
    private static Perspective previousPerspective;

    public record Frame(Pose pose, float weight) {}

    public static void request(int index) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!ClientPlayNetworking.canSend(EmoteServer.REQUEST)) {
            if (client.player != null) {
                client.player.sendMessage(Text.literal("O servidor não tem o TicoEmotes."), true);
            }
            return;
        }
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeVarInt(index);
        ClientPlayNetworking.send(EmoteServer.REQUEST, buf);
    }

    public static void receive(UUID id, int index, int elapsed) {
        MinecraftClient client = MinecraftClient.getInstance();
        boolean self = client.player != null && client.player.getUuid().equals(id);
        Emote emote = Emote.byIndex(index);
        State state = STATES.get(id);

        if (emote == null) {
            if (state != null && state.stoppedAt < 0) {
                state.stoppedAt = ticks;
                silence(state);
            }
            if (self) restorePerspective();
            return;
        }
        long start = ticks - elapsed;
        if (state != null && state.stoppedAt < 0 && state.emote == emote && Math.abs(state.start - start) < 5) return;
        if (state != null) silence(state);

        State next = new State();
        next.emote = emote;
        next.start = start;
        STATES.put(id, next);

        if (self && EmoteConfig.get().thirdPerson && previousPerspective == null) {
            previousPerspective = client.options.getPerspective();
            client.options.setPerspective(Perspective.THIRD_PERSON_FRONT);
        }
    }

    public static void tick(MinecraftClient client) {
        if (client.world == null || client.isPaused()) return;
        ticks++;
        Iterator<Map.Entry<UUID, State>> it = STATES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, State> e = it.next();
            State s = e.getValue();
            if (s.stoppedAt >= 0) {
                if (ticks - s.stoppedAt > FADE) it.remove();
                continue;
            }
            PlayerEntity player = client.world.getPlayerByUuid(e.getKey());
            if (player == null) {
                silence(s);
                continue;
            }
            // Seu próprio personagem: para na hora ao andar, pular ou agachar, sem esperar o servidor.
            if (player == client.player) {
                if (s.origin == null) s.origin = player.getPos();
                if (player.isSneaking() || player.getPos().squaredDistanceTo(s.origin) > 0.09) {
                    s.stoppedAt = ticks;
                    silence(s);
                    restorePerspective();
                    request(-1);
                    continue;
                }
            }
            // O próprio arquivo de áudio inteiro fica em loop enquanto o emote estiver ativo.
            if (s.sound == null) {
                s.sound = new EmoteSound(player, s.emote, EmoteConfig.get().volume);
                client.getSoundManager().play(s.sound);
            }
        }
    }

    private static void silence(State s) {
        if (s.sound != null) {
            s.sound.cancel();
            MinecraftClient.getInstance().getSoundManager().stop(s.sound);
            s.sound = null;
        }
    }

    public static Frame frame(UUID id, float tickDelta) {
        State s = STATES.get(id);
        if (s == null) return null;
        float t = ticks - s.start + tickDelta;
        float weight = Math.min(1f, t / FADE);
        if (s.stoppedAt >= 0) {
            t = s.stoppedAt - s.start;
            weight = Math.min(1f, t / FADE) * Math.max(0f, 1f - (ticks - s.stoppedAt + tickDelta) / FADE);
        }
        return new Frame(Pose.of(s.emote, t), Math.max(0f, weight));
    }

    public static void clear() {
        STATES.values().forEach(ClientEmotes::silence);
        STATES.clear();
        restorePerspective();
    }

    private static void restorePerspective() {
        if (previousPerspective != null) {
            MinecraftClient.getInstance().options.setPerspective(previousPerspective);
            previousPerspective = null;
        }
    }
}
