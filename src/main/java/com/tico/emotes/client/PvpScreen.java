package com.tico.emotes.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class PvpScreen extends Screen {
    private static final String[] PAGES = {"Trails", "Auras", "Hit", "Kill", "HUD"};
    private static final String[] QUALITY = {"Baixo", "Médio", "Alto"};
    private static int page;

    public PvpScreen() {
        super(Text.literal("PvP"));
    }

    private void button(String text, int x, int y, int w, Runnable action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(text), b -> action.run()).dimensions(x, y, w, 18).build());
    }

    @Override
    protected void init() {
        EmoteConfig cfg = EmoteConfig.get();
        button("Emotes", width / 2 - 122, 6, 80, () -> client.setScreen(new EmoteScreen()));
        button("Sky", width / 2 - 40, 6, 80, () -> client.setScreen(new SkyScreen()));
        button("§d§lPvP", width / 2 + 42, 6, 80, () -> { });
        for (int i = 0; i < PAGES.length; i++) {
            int index = i;
            button((page == i ? "§d" : "") + PAGES[i], width / 2 - 152 + i * 51, 28, 50, () -> {
                if (index == 1) {
                    CosmeticsScreen.openPage(7);
                    client.setScreen(new CosmeticsScreen());
                    return;
                }
                page = index;
                clearAndInit();
            });
        }
        button("§bCosmetics", width / 2 + 92, height - 24, 60, () -> client.setScreen(new CosmeticsScreen()));
        if (page == 0 && cfg.trail > 0) {
            button("§dPersonalizar", width / 2 - 152, height - 24, 76, () -> client.setScreen(new TrailScreen()));
        }
        int effect = page == 3 ? cfg.kill : page == 2 ? cfg.hit : 0;
        if (effect > 0) {
            int category = page == 3 ? 8 : 9;
            String label = (page == 3 ? Pvp.KILLS : Pvp.HITS)[effect];
            button("§dEditar", width / 2 - 152, height - 24, 36,
                    () -> client.setScreen(new StyleScreen(category, effect, label)));
            button("Testar", width / 2 - 114, height - 24, 40, () -> {
                if (client.player == null) return;
                net.minecraft.util.math.Vec3d look = client.player.getRotationVector();
                Effects.spawn(category == 8, effect, client.player.getPos().add(look.x * 4, 0, look.z * 4));
                client.setScreen(null);
            });
        }
        button("§dFontes", width / 2 + 104, 28, 50, () -> client.setScreen(new FontScreen()));
        String[] items = switch (page) {
            case 0 -> Pvp.TRAILS;
            case 1 -> Pvp.AURAS;
            case 2 -> Pvp.HITS;
            case 3 -> Pvp.KILLS;
            default -> Pvp.HUD;
        };
        for (int i = 0; i < items.length; i++) {
            int index = i;
            boolean selected = switch (page) {
                case 0 -> cfg.trail == i;
                case 1 -> cfg.aura == i;
                case 2 -> cfg.hit == i;
                case 3 -> cfg.kill == i;
                default -> (cfg.hud & 1 << i) != 0;
            };
            button((selected ? "§a✔ " : "") + items[i], width / 2 - 152 + (i % 3) * 102, 52 + (i / 3) * 21, 100, () -> {
                switch (page) {
                    case 0 -> cfg.trail = index;
                    case 1 -> cfg.aura = index;
                    case 2 -> cfg.hit = index;
                    case 3 -> cfg.kill = index;
                    default -> cfg.hud ^= 1 << index;
                }
                cfg.save();
                clearAndInit();
            });
        }
        button("Partículas: " + QUALITY[cfg.quality - 1], width / 2 - 70, height - 24, 140, () -> {
            cfg.quality = cfg.quality % 3 + 1;
            cfg.save();
            clearAndInit();
        });
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(width / 2 - 158, 2, width / 2 + 158, height - 2, 0xB0140A22);
        ctx.drawBorder(width / 2 - 158, 2, 316, height - 4, 0xFF9D4DFF);
        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
