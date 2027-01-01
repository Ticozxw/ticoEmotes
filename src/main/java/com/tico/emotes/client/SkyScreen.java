package com.tico.emotes.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Aba Sky: um botão por céu. */
public class SkyScreen extends Screen {
    private static final int W = 112, H = 18, GAP = 3, COLS = 3;

    public SkyScreen() {
        super(Text.literal("Sky"));
    }

    @Override
    protected void init() {
        addDrawableChild(ButtonWidget.builder(Text.literal("Emotes"), b -> client.setScreen(new EmoteScreen()))
                .dimensions(width / 2 - 82, 6, 80, 18).build());
        ButtonWidget skyTab = ButtonWidget.builder(Text.literal("Sky"), b -> { })
                .dimensions(width / 2 + 2, 6, 80, 18).build();
        skyTab.active = false;
        addDrawableChild(skyTab);

        int left = width / 2 - (COLS * W + (COLS - 1) * GAP) / 2;
        for (Sky sky : Sky.values()) {
            int i = sky.ordinal();
            addDrawableChild(ButtonWidget.builder(Text.literal(sky.title), b -> {
                EmoteConfig.get().sky = sky.name();
                EmoteConfig.get().save();
            }).dimensions(left + (i % COLS) * (W + GAP), 32 + (i / COLS) * (H + GAP), W, H).build());
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        // Sem fundo escuro, para ver o céu enquanto escolhe.
        ctx.drawCenteredTextWithShadow(textRenderer, "Selecionado: " + Sky.current().title,
                width / 2, height - 14, 0xFFFFFFFF);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
