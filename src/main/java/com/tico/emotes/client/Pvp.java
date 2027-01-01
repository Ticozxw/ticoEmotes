package com.tico.emotes.client;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.ActionResult;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Trails, auras, efeitos de hit/kill, combo e HUD. Tudo local: só aparece para você. */
public final class Pvp {
    public static final String[] TRAILS = {"Desligado", "Chama", "Arco-íris", "Raio", "Coração", "Ender", "Alma",
            "Magia", "Estrelas", "Neve", "Fumaça", "Portal", "Cerejeira", "Vagalume", "Água", "Nuvem", "Música"};
    public static final String[] AURAS = {"Desligado", "Roxa", "Vermelha", "Azul", "Dourada", "Sombria",
            "Elétrica", "Fogo", "Mágica"};
    public static final String[] HITS = {"Desligado", "Sangue", "Elétrico", "Estrelas", "Corações", "Roxo",
            "Magia", "Fogo", "Crítico"};
    public static final String[] KILLS = {"Desligado", "Raio", "Explosão", "Buraco Negro", "Meteoro", "Dragão",
            "Corações", "Almas", "Fogos", "Tornado", "Confete", "Ender", "Totem", "Sangue", "Arco-íris"};
    public static final String[] HUD = {"FPS", "CPS", "Ping", "Coordenadas", "Teclas", "Combo", "Sprint", "Armadura"};

    private static final Random RANDOM = new Random();
    private static final List<Long> LEFT = new ArrayList<>();
    private static final List<Long> RIGHT = new ArrayList<>();
    private static long ticks, attackTick = -100, hitTick = -100, lastParticle;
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
                hitEffect(client, cfg.hit, target);
            } else if (ticks - attackTick > 12) {
                pending = false;
            }
        }
        if (ticks - hitTick > 60 || client.player.hurtTime == 9) combo = 0;
        // Eliminação: quem você acertou há pouco morreu diante de você.
        if (target != null && ticks - hitTick < 60 && (target.isDead() || target.getHealth() <= 0)) {
            killEffect(client, cfg.kill, target.getX(), target.getY(), target.getZ());
            target = null;
        }

        PlayerEntity me = client.player;
        if (me.isInvisible() || me.isSpectator()) return;
        if (cfg.trail > 0) trail(client, me, cfg);
        if (cfg.aura > 0 && !client.options.getPerspective().isFirstPerson() && ticks % (4 - cfg.quality) == 0) {
            aura(client, me, cfg.aura);
        }
    }

    private static void add(MinecraftClient c, ParticleEffect p, double x, double y, double z,
                            double vx, double vy, double vz) {
        c.particleManager.addParticle(p, x, y, z, vx, vy, vz);
    }

    private static ParticleEffect dust(int rgb, float size) {
        return new DustParticleEffect(new Vector3f((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f,
                (rgb & 255) / 255f), size);
    }

    private static int rainbow() {
        return java.awt.Color.HSBtoRGB((ticks % 40) / 40f, 0.9f, 1f) & 0xFFFFFF;
    }

    private static double spread(double r) {
        return (RANDOM.nextDouble() * 2 - 1) * r;
    }

    private static void trail(MinecraftClient c, PlayerEntity me, EmoteConfig cfg) {
        double speed = Math.abs(me.getX() - me.prevX) + Math.abs(me.getZ() - me.prevZ);
        boolean air = !me.isOnGround();
        if (speed < 0.01 && !air) return;
        int interval = me.isSprinting() || air ? 4 - cfg.quality : 6 - cfg.quality;
        if (ticks - lastParticle < interval) return;
        lastParticle = ticks;
        ParticleEffect p = switch (cfg.trail) {
            case 1 -> ParticleTypes.FLAME;
            case 2 -> dust(rainbow(), 1.4f);
            case 3 -> ParticleTypes.ELECTRIC_SPARK;
            case 4 -> ParticleTypes.HEART;
            case 5 -> ParticleTypes.REVERSE_PORTAL;
            case 6 -> ParticleTypes.SOUL;
            case 7 -> ParticleTypes.WITCH;
            case 8 -> ParticleTypes.END_ROD;
            case 9 -> ParticleTypes.SNOWFLAKE;
            case 10 -> ParticleTypes.SMOKE;
            case 11 -> ParticleTypes.PORTAL;
            case 12 -> ParticleTypes.CHERRY_LEAVES;
            case 13 -> ParticleTypes.GLOW;
            case 14 -> ParticleTypes.SPLASH;
            case 15 -> ParticleTypes.CLOUD;
            default -> ParticleTypes.NOTE;
        };
        add(c, p, me.getX() + spread(.25), me.getY() + .15 + (air ? 0 : RANDOM.nextDouble() * .3),
                me.getZ() + spread(.25), 0, .01, 0);
    }

    private static void aura(MinecraftClient c, PlayerEntity me, int type) {
        double a = ticks * .35;
        for (int i = 0; i < 2; i++) {
            double angle = a + i * Math.PI;
            double y = me.getY() + ((ticks + i * 20) % 40) / 20.0;
            ParticleEffect p = switch (type) {
                case 1 -> dust(0xA030FF, 1f);
                case 2 -> dust(0xFF2020, 1f);
                case 3 -> dust(0x2070FF, 1f);
                case 4 -> dust(0xFFC820, 1f);
                case 5 -> ParticleTypes.SMOKE;
                case 6 -> ParticleTypes.ELECTRIC_SPARK;
                case 7 -> ParticleTypes.FLAME;
                default -> ParticleTypes.WITCH;
            };
            add(c, p, me.getX() + Math.cos(angle) * .65, y, me.getZ() + Math.sin(angle) * .65, 0, 0, 0);
        }
    }

    private static void hitEffect(MinecraftClient c, int type, PlayerEntity t) {
        if (type <= 0) return;
        ParticleEffect p = switch (type) {
            case 1 -> dust(0xC00000, 1.3f);
            case 2 -> ParticleTypes.ELECTRIC_SPARK;
            case 3 -> ParticleTypes.END_ROD;
            case 4 -> ParticleTypes.HEART;
            case 5 -> dust(0x9020FF, 1.3f);
            case 6 -> ParticleTypes.WITCH;
            case 7 -> ParticleTypes.FLAME;
            default -> ParticleTypes.ENCHANTED_HIT;
        };
        int amount = type == 4 ? 3 : 5 * EmoteConfig.get().quality;
        for (int i = 0; i < amount; i++) {
            add(c, p, t.getX() + spread(.35), t.getY() + 1.1 + spread(.35), t.getZ() + spread(.35),
                    spread(.12), spread(.12), spread(.12));
        }
    }

    private static void killEffect(MinecraftClient c, int type, double x, double y, double z) {
        if (type <= 0) return;
        int n = 30 * EmoteConfig.get().quality;
        for (int i = 0; i < n; i++) {
            double f = (double) i / n, a = f * Math.PI * 12;
            double dx = spread(1), dy = spread(1), dz = spread(1);
            switch (type) {
                case 1 -> add(c, ParticleTypes.ELECTRIC_SPARK, x + dx * .2, y + f * 7, z + dz * .2, dx * .1, 0, dz * .1);
                case 2 -> add(c, i % 10 == 0 ? ParticleTypes.EXPLOSION : ParticleTypes.FLAME, x + dx * .3, y + 1,
                        z + dz * .3, dx * .3, dy * .3, dz * .3);
                case 3 -> add(c, ParticleTypes.PORTAL, x, y + 1, z, dx * 2, dy * 2, dz * 2);
                case 4 -> add(c, i % 2 == 0 ? ParticleTypes.FLAME : ParticleTypes.LARGE_SMOKE,
                        x + 3 * (1 - f) + dx * .15, y + 7 * (1 - f), z + dz * .15, 0, 0, 0);
                case 5 -> add(c, ParticleTypes.DRAGON_BREATH, x, y + 1, z, dx * .15, dy * .15, dz * .15);
                case 6 -> add(c, ParticleTypes.HEART, x + dx * 1.5, y + 2 + dy, z + dz * 1.5, 0, -.05, 0);
                case 7 -> add(c, ParticleTypes.SOUL_FIRE_FLAME, x + dx * .6, y + f, z + dz * .6, 0, .12, 0);
                case 8 -> add(c, ParticleTypes.FIREWORK, x, y + 2.5, z, dx * .25, dy * .25, dz * .25);
                case 9 -> add(c, ParticleTypes.CLOUD, x + Math.cos(a) * (.2 + f * 1.3), y + f * 3.5,
                        z + Math.sin(a) * (.2 + f * 1.3), 0, .02, 0);
                case 10, 14 -> add(c, dust(java.awt.Color.HSBtoRGB((float) (type == 10 ? RANDOM.nextDouble() : f),
                        .9f, 1f) & 0xFFFFFF, 1.5f), x + dx * 1.5, y + 1.5 + dy, z + dz * 1.5, 0, 0, 0);
                case 11 -> add(c, ParticleTypes.REVERSE_PORTAL, x, y + 1, z, dx * .3, dy * .3, dz * .3);
                case 12 -> add(c, ParticleTypes.TOTEM_OF_UNDYING, x, y + 1, z, dx * .5, dy * .5, dz * .5);
                default -> add(c, dust(0xB00000, 1.8f), x + dx * .8, y + 1 + dy * .8, z + dz * .8, 0, 0, 0);
            }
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
