package com.tico.emotes.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class CosmeticsScreen extends Screen {
    private static final String[] PAGES = {"Asas", "Chapéus", "Capas", "Pets", "Mãos", "Espada", "Cópias", "Aura 3D", "Andar"};
    private static int page;

    public static void openPage(int p) {
        page = p;
    }

    public CosmeticsScreen() {
        super(Text.literal("Cosmetics"));
    }

    private void button(String text, int x, int y, int w, Runnable action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(text), b -> action.run()).dimensions(x, y, w, 18).build());
    }

    @Override
    protected void init() {
        EmoteConfig cfg = EmoteConfig.get();
        button("Voltar", width / 2 - 152, 6, 60, () -> client.setScreen(new PvpScreen()));
        for (int i = 0; i < PAGES.length; i++) {
            int index = i;
            button((page == i ? "§d" : "") + PAGES[i], width / 2 - 88 + (i % 5) * 48, 6 + (i / 5) * 20, 47, () -> {
                page = index;
                clearAndInit();
            });
        }
        String[] items = switch (page) {
            case 0 -> CosmeticFeature.WINGS;
            case 1 -> CosmeticFeature.HATS;
            case 2 -> CosmeticFeature.CAPES;
            case 3 -> CosmeticFeature.PETS;
            case 4 -> CosmeticFeature.HANDS;
            case 5 -> CosmeticFeature.SWINGS;
            case 6 -> CosmeticFeature.GHOSTS;
            case 7 -> CosmeticFeature.AURAS;
            default -> CosmeticFeature.WALKS;
        };
        int selected = switch (page) {
            case 0 -> cfg.wings;
            case 1 -> cfg.hat;
            case 2 -> cfg.cape;
            case 3 -> cfg.pet;
            case 4 -> cfg.hand;
            case 5 -> cfg.swing;
            case 6 -> cfg.ghost;
            case 7 -> cfg.aura3d;
            default -> cfg.walk;
        };
        for (int i = 0; i < items.length; i++) {
            int index = i;
            button((selected == i ? "§a✔ " : "") + items[i], width / 2 - 30 + (i % 2) * 94, 50 + (i / 2) * 20, 90, () -> {
                switch (page) {
                    case 0 -> cfg.wings = index;
                    case 1 -> cfg.hat = index;
                    case 2 -> cfg.cape = index;
                    case 3 -> cfg.pet = index;
                    case 4 -> cfg.hand = index;
                    case 5 -> cfg.swing = index;
                    case 6 -> cfg.ghost = index;
                    case 7 -> cfg.aura3d = index;
                    default -> cfg.walk = index;
                }
                cfg.save();
                clearAndInit();
            });
        }
        if (page < 8 && selected > 0) {
            String label = items[selected];
            button("§dPersonalizar", width / 2 - 142, height - 24, 96,
                    () -> client.setScreen(new StyleScreen(page, selected, label)));
        }
        button(cfg.showCosmetics ? "Cosméticos: ligados" : "Cosméticos: ocultos", width / 2 - 30, height - 24, 92, () -> {
            cfg.showCosmetics = !cfg.showCosmetics;
            cfg.save();
            clearAndInit();
        });
        button(cfg.showOthers ? "Outros: ver" : "Outros: ocultos", width / 2 + 64, height - 24, 90, () -> {
            cfg.showOthers = !cfg.showOthers;
            cfg.save();
            clearAndInit();
        });
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(width / 2 - 158, 2, width / 2 + 158, height - 2, 0xC0140A22);
        ctx.drawBorder(width / 2 - 158, 2, 316, height - 4, 0xFF9D4DFF);
        // Pré-visualização 3D do próprio personagem; mova o mouse para olhar em volta.
        if (client.player != null) {
            int x = width / 2 - 94, y = height / 2 + 60;
            InventoryScreen.drawEntity(ctx, x, y, 55, x - mouseX, y - 90 - mouseY, client.player);
        }
        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
