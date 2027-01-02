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
        if (c.player == null || c.options.hudHidden || c.options.debugEnabled
                || c.currentScreen instanceof HudEditorScreen) return;
        EmoteConfig cfg = EmoteConfig.get();
        for (int i = 0; i < HUD.length; i++) {
            if (!on(cfg, i)) continue;
            int[] pos = position(i, ctx.getScaledWindowWidth(), ctx.getScaledWindowHeight());
            element(ctx, i, pos[0], pos[1], false);
        }
    }

    /** Posição escolhida pelo usuário, ou a padrão. */
    public static int[] position(int i, int width, int height) {
        float[] saved = EmoteConfig.get().hudPos.get(HUD[i]);
        if (saved != null) return new int[]{Math.round(saved[0] * width), Math.round(saved[1] * height)};
        return switch (i) {
            case 4 -> new int[]{3, 80};
            case 7 -> new int[]{width - 20, height / 2 - 36};
            case 8 -> new int[]{width / 2 + 14, height / 2 - 12};
            default -> new int[]{5, 4 + new int[]{0, 1, 2, 3, 0, 4, 5}[i] * 12};
        };
    }

    /** Desenha um elemento e devolve {largura, altura}. Em sample usa valores de exemplo. */
    public static int[] element(DrawContext ctx, int i, int x, int y, boolean sample) {
        MinecraftClient c = MinecraftClient.getInstance();
        if (i == 4) {
            key(ctx, c, "W", x + 20, y, 19, c.options.forwardKey.isPressed());
            key(ctx, c, "A", x, y + 20, 19, c.options.leftKey.isPressed());
            key(ctx, c, "S", x + 20, y + 20, 19, c.options.backKey.isPressed());
            key(ctx, c, "D", x + 40, y + 20, 19, c.options.rightKey.isPressed());
            key(ctx, c, "Shift", x, y + 40, 29, c.options.sneakKey.isPressed());
            key(ctx, c, "Espaço", x + 30, y + 40, 39, c.options.jumpKey.isPressed());
            return new int[]{69, 59};
        }
        if (i == 7) {
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            net.minecraft.item.Item[] example = {net.minecraft.item.Items.DIAMOND_HELMET, net.minecraft.item.Items.DIAMOND_CHESTPLATE,
                    net.minecraft.item.Items.DIAMOND_LEGGINGS, net.minecraft.item.Items.DIAMOND_BOOTS};
            for (int k = 0; k < 4; k++) {
                ItemStack stack = c.player.getEquippedStack(slots[k]);
                if (stack.isEmpty() && sample) stack = new ItemStack(example[k]);
                if (!stack.isEmpty()) {
                    ctx.drawItem(stack, x, y + k * 18);
                    ctx.drawItemInSlot(c.textRenderer, stack, x, y + k * 18);
                }
            }
            return new int[]{16, 70};
        }
        String text = null;
        int element = FontStyle.INFO;
        if (i == 0) {
            text = "FPS: " + c.getCurrentFps();
            element = FontStyle.FPS;
        } else if (i == 1) {
            text = "CPS: " + LEFT.size() + " | " + RIGHT.size();
            element = FontStyle.CPS;
        } else if (i == 2) {
            PlayerListEntry entry = c.getNetworkHandler() == null ? null
                    : c.getNetworkHandler().getPlayerListEntry(c.player.getUuid());
            if (entry != null || sample) text = "Ping: " + (entry == null ? 0 : entry.getLatency()) + " ms";
            element = FontStyle.PING;
        } else if (i == 3) {
            text = "XYZ: " + c.player.getBlockX() + " " + c.player.getBlockY() + " " + c.player.getBlockZ();
        } else if (i == 5) {
            if (combo > 1 || sample) text = "Combo: " + (sample ? 7 : combo);
            element = FontStyle.COMBO;
        } else if (i == 6) {
            text = c.player.isSprinting() ? "Sprint: sim" : "Sprint: não";
        } else if (i == 8) {
            long age = System.currentTimeMillis() - damageAt;
            if (age < 900 || sample) text = sample ? "-3.5" : String.format("-%.1f", damage);
            element = FontStyle.DAMAGE;
        }
        FontStyle style = FontStyle.of(element);
        if (text == null) return new int[]{0, 0};
        CustomText.left(ctx, text, x, y, element);
        return new int[]{(int) Math.ceil(CustomText.width(text, style)), (int) Math.ceil(CustomText.height(style))};
    }

    private static boolean on(EmoteConfig cfg, int i) {
        return (cfg.hud & 1 << i) != 0;
    }

    private static void key(DrawContext ctx, MinecraftClient c, String text, int x, int y, int w, boolean down) {
        ctx.fill(x, y, x + w, y + 19, down ? 0xD09D4DFF : 0x90140A22);
        CustomText.centered(ctx, text, x + w / 2f, y + 5, FontStyle.KEYS);
    }
}
