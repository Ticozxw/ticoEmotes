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
    public static final String[] HUD = {"FPS", "CPS", "Ping", "Coordenadas", "Teclas", "Combo", "Sprint", "Armadura", "Dano"};

    private static final List<Long> LEFT = new ArrayList<>();
    private static final List<Long> RIGHT = new ArrayList<>();
    private static long ticks, attackTick = -100, hitTick = -100;
    private static PlayerEntity target;
    private static boolean pending;
    private static int combo;
    private static float healthBefore, damage;
    private static long damageAt;

    public static void register() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient && player == MinecraftClient.getInstance().player
                    && entity instanceof PlayerEntity other && other.hurtTime == 0) {
                if (target != other) combo = 0;
                target = other;
                healthBefore = other.getHealth();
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
                float lost = healthBefore - target.getHealth();
                if (lost > 0) { // alguns servidores escondem a vida; aí nada aparece
                    damage = lost;
                    damageAt = System.currentTimeMillis();
                }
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
        int width = ctx.getScaledWindowWidth();
        float[] y = {4, 4, 4}; // próxima linha à esquerda, no centro e à direita
        if (on(cfg, 0)) line(ctx, y, width, "FPS: " + c.getCurrentFps(), FontStyle.FPS);
        if (on(cfg, 1)) line(ctx, y, width, "CPS: " + LEFT.size() + " | " + RIGHT.size(), FontStyle.CPS);
        if (on(cfg, 2) && c.getNetworkHandler() != null) {
            PlayerListEntry entry = c.getNetworkHandler().getPlayerListEntry(c.player.getUuid());
            if (entry != null) line(ctx, y, width, "Ping: " + entry.getLatency() + " ms", FontStyle.PING);
        }
        if (on(cfg, 3)) line(ctx, y, width, "XYZ: " + c.player.getBlockX() + " " + c.player.getBlockY() + " "
                + c.player.getBlockZ(), FontStyle.INFO);
        if (on(cfg, 5) && combo > 1) line(ctx, y, width, "Combo: " + combo, FontStyle.COMBO);
        if (on(cfg, 6)) line(ctx, y, width, c.player.isSprinting() ? "Sprint: sim" : "Sprint: não", FontStyle.INFO);
        long age = System.currentTimeMillis() - damageAt;
        if (on(cfg, 8) && age < 900) {
            CustomText.centered(ctx, String.format("-%.1f", damage), width / 2f + 24,
                    ctx.getScaledWindowHeight() / 2f - 10 - age / 60f, FontStyle.DAMAGE);
        }
        int keysY = (int) y[0] + 2;
        if (on(cfg, 4)) {
            key(ctx, c, "W", 23, keysY, 19, c.options.forwardKey.isPressed());
            key(ctx, c, "A", 3, keysY + 20, 19, c.options.leftKey.isPressed());
            key(ctx, c, "S", 23, keysY + 20, 19, c.options.backKey.isPressed());
            key(ctx, c, "D", 43, keysY + 20, 19, c.options.rightKey.isPressed());
            key(ctx, c, "Shift", 3, keysY + 40, 29, c.options.sneakKey.isPressed());
            key(ctx, c, "Espaço", 33, keysY + 40, 39, c.options.jumpKey.isPressed());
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

    private static void line(DrawContext ctx, float[] y, int screen, String text, int element) {
        FontStyle style = FontStyle.of(element);
        float x = style.align == 0 ? 5 : style.align == 1 ? screen / 2f : screen - 5;
        CustomText.draw(ctx, text, x, y[style.align], style);
        y[style.align] += CustomText.height(style) + 2;
    }

    private static boolean on(EmoteConfig cfg, int i) {
        return (cfg.hud & 1 << i) != 0;
    }

    private static void key(DrawContext ctx, MinecraftClient c, String text, int x, int y, int w, boolean down) {
        ctx.fill(x, y, x + w, y + 19, down ? 0xD09D4DFF : 0x90140A22);
        CustomText.centered(ctx, text, x + w / 2f, y + 5, FontStyle.KEYS);
    }
}
