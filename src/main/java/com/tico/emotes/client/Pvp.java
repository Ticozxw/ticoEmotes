package com.tico.emotes.client;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;

import java.util.ArrayList;
import java.util.List;

/** Trails, auras, efeitos de hit/kill, combo e HUD. Tudo local: só aparece para você. */
public final class Pvp {
    public static final String[] TRAILS = {"Desligado", "Energia", "Luz", "Fogo", "Elétrico", "Estrelas",
            "Mágico", "Sombras", "Gradiente", "Linhas", "Geométrico", "Fita 3D", "Arco-íris"};
    public static final String[] AURAS = {"Desligado", "Roxa", "Vermelha", "Azul", "Dourada", "Sombria",
            "Elétrica", "Fogo", "Mágica"};
    public static final String[] HITS = {"Desligado", "Sangue", "Elétrico", "Estrelas", "Corações", "Roxo",
            "Magia", "Fogo", "Crítico"};
    public static final String[] KILLS = {"Desligado", "Raio", "Explosão", "Buraco Negro", "Meteoro", "Dragão",
            "Corações", "Almas", "Fogos", "Tornado", "Confete", "Ender", "Totem", "Sangue", "Arco-íris"};
    public static final String[] HUD = {"FPS", "CPS", "Ping", "Coordenadas", "Teclas", "Combo", "Sprint", "Armadura"};

    private static final List<Long> LEFT = new ArrayList<>();
    private static final List<Long> RIGHT = new ArrayList<>();
    private static long ticks, attackTick = -100, hitTick = -100;
    private static PlayerEntity target;
    private static boolean pending;
    private static int combo;

    public static void register() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient && player == MinecraftClient.getInstance().player
                    && entity instanceof PlayerEntity other && other.hurtTime == 0) {
                if (target != other) combo = 0;
                target = other;
                attackTick = ticks;
                pending = true;
            }
            return ActionResult.PASS;
        });
        HudRenderCallback.EVENT.register((ctx, tickDelta) -> hud(ctx));
    }

    public static void click(int button) {
        if (button == 0) LEFT.add(System.currentTimeMillis());
        if (button == 1) RIGHT.add(System.currentTimeMillis());
    }

    public static void tick(MinecraftClient client) {
        long limit = System.currentTimeMillis() - 1000;
        LEFT.removeIf(t -> t < limit);
        RIGHT.removeIf(t -> t < limit);
        if (client.world == null || client.player == null) {
            target = null; // não segura o mundo antigo na memória
            combo = 0;
            return;
        }
        if (client.isPaused()) return;
        ticks++;
        EmoteConfig cfg = EmoteConfig.get();

        // Hit confirmado: o alvo atacado levou dano logo em seguida.
        if (pending && target != null) {
            if (target.hurtTime > 0) {
                pending = false;
                hitTick = ticks;
                combo++;
                Effects.spawn(false, cfg.hit, target.getPos());
            } else if (ticks - attackTick > 12) {
                pending = false;
            }
        }
        if (ticks - hitTick > 60 || client.player.hurtTime == 9) combo = 0;
        // Eliminação: quem você acertou há pouco morreu diante de você.
        if (target != null && ticks - hitTick < 60 && (target.isDead() || target.getHealth() <= 0)) {
            Effects.spawn(true, cfg.kill, target.getPos());
            target = null;
        }
    }

    private static void hud(DrawContext ctx) {
        MinecraftClient c = MinecraftClient.getInstance();
        if (c.player == null || c.options.hudHidden || c.options.debugEnabled) return;
        EmoteConfig cfg = EmoteConfig.get();
        List<String> lines = new ArrayList<>();
        if (on(cfg, 0)) lines.add("FPS: " + c.getCurrentFps());
        if (on(cfg, 1)) lines.add("CPS: " + LEFT.size() + " | " + RIGHT.size());
        if (on(cfg, 2) && c.getNetworkHandler() != null) {
            PlayerListEntry entry = c.getNetworkHandler().getPlayerListEntry(c.player.getUuid());
            if (entry != null) lines.add("Ping: " + entry.getLatency() + " ms");
        }
        if (on(cfg, 3)) lines.add("XYZ: " + c.player.getBlockX() + " " + c.player.getBlockY() + " " + c.player.getBlockZ());
        if (on(cfg, 5) && combo > 1) lines.add("Combo: " + combo);
        if (on(cfg, 6)) lines.add(c.player.isSprinting() ? "Sprint: sim" : "Sprint: não");
        int y = 4;
        for (String line : lines) {
            ctx.fill(2, y - 2, c.textRenderer.getWidth(line) + 8, y + 9, 0x90140A22);
            ctx.drawTextWithShadow(c.textRenderer, line, 5, y, 0xFFD9B8FF);
            y += 12;
        }
        if (on(cfg, 4)) {
            key(ctx, c, "W", 23, y, 19, c.options.forwardKey.isPressed());
            key(ctx, c, "A", 3, y + 20, 19, c.options.leftKey.isPressed());
            key(ctx, c, "S", 23, y + 20, 19, c.options.backKey.isPressed());
            key(ctx, c, "D", 43, y + 20, 19, c.options.rightKey.isPressed());
            key(ctx, c, "Shift", 3, y + 40, 29, c.options.sneakKey.isPressed());
            key(ctx, c, "Espaço", 33, y + 40, 39, c.options.jumpKey.isPressed());
        }
        if (on(cfg, 7)) {
            int x = ctx.getScaledWindowWidth() - 20, ay = ctx.getScaledWindowHeight() / 2 - 36;
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                    EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack stack = c.player.getEquippedStack(slot);
                if (!stack.isEmpty()) {
                    ctx.drawItem(stack, x, ay);
                    ctx.drawItemInSlot(c.textRenderer, stack, x, ay);
                }
                ay += 18;
            }
        }
    }

    private static boolean on(EmoteConfig cfg, int i) {
        return (cfg.hud & 1 << i) != 0;
    }

    private static void key(DrawContext ctx, MinecraftClient c, String text, int x, int y, int w, boolean down) {
        ctx.fill(x, y, x + w, y + 19, down ? 0xD09D4DFF : 0x90140A22);
        ctx.drawCenteredTextWithShadow(c.textRenderer, text, x + w / 2, y + 6, 0xFFFFFFFF);
    }
}
