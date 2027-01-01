package com.tico.emotes.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

import java.util.function.Consumer;

/** Painel de personalização do trail equipado. */
public class TrailScreen extends Screen {
    private final int type = EmoteConfig.get().trail;

    public TrailScreen() {
        super(Text.literal("Personalizar trail"));
    }

    private void slider(int row, String label, float value, float min, float max, Consumer<Float> set) {
        addDrawableChild(new SliderWidget(width / 2 - 100, 60 + row * 22, 200, 20, Text.empty(), (value - min) / (max - min)) {
            {
                updateMessage();
            }

            @Override
            protected void updateMessage() {
                setMessage(Text.literal(label + ": " + Math.round(this.value * 100) + "%"));
            }

            @Override
            protected void applyValue() {
                set.accept((float) (min + this.value * (max - min)));
            }
        });
    }

    @Override
    protected void init() {
        TrailStyle s = TrailStyle.of(type);
        slider(0, "Cor principal", s.hue1, 0, 1, v -> s.hue1 = v);
        slider(1, "Cor secundária", s.hue2, 0, 1, v -> s.hue2 = v);
        slider(2, "Comprimento", s.length, .2f, 3f, v -> s.length = v);
        slider(3, "Largura", s.width, .1f, 1.5f, v -> s.width = v);
        slider(4, "Opacidade", s.alpha, .1f, 1f, v -> s.alpha = v);
        slider(5, "Velocidade", s.speed, .1f, 3f, v -> s.speed = v);
        addDrawableChild(ButtonWidget.builder(Text.literal("Restaurar"), b -> {
            EmoteConfig.get().trails.remove(Pvp.TRAILS[type]);
            clearAndInit();
        }).dimensions(width / 2 - 100, 196, 98, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Voltar"), b -> close())
                .dimensions(width / 2 + 2, 196, 98, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(width / 2 - 110, 20, width / 2 + 110, 222, 0xD0140A22);
        ctx.drawBorder(width / 2 - 110, 20, 220, 202, 0xFF9D4DFF);
        ctx.drawCenteredTextWithShadow(textRenderer, Pvp.TRAILS[type], width / 2, 28, 0xFFD9B8FF);
        TrailStyle s = TrailStyle.of(type);
        for (int x = 0; x < 200; x += 4) { // amostra das cores
            float hue = s.hue1 + (s.hue2 - s.hue1) * x / 200f;
            ctx.fill(width / 2 - 100 + x, 42, width / 2 - 96 + x, 52,
                    0xFF000000 | java.awt.Color.HSBtoRGB(hue, .85f, 1f));
        }
        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        EmoteConfig.get().save();
        client.setScreen(new PvpScreen());
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
