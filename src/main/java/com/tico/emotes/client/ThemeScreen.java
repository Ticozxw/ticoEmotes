package com.tico.emotes.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.function.Consumer;

/** Editor de aparência do menu, com resultado na hora. */
public class ThemeScreen extends Screen {
    private static final String[] NAMES = {"Roxo", "Azul", "Vermelho", "Verde", "Rosa", "Dourado", "Ciano", "Branco"};
    private static final int[][] COLORS = {{0x7C3AED, 0x100B1E}, {0x2F6BFF, 0x0A1020}, {0xE0243A, 0x1A090C},
            {0x18A866, 0x08150F}, {0xE0459A, 0x180A14}, {0xC8901A, 0x16110A}, {0x0FA8C0, 0x08141A}, {0x8A8A9A, 0x0C0C10}};

    public ThemeScreen() {
        super(Text.literal("Aparência"));
    }

    private void button(String text, int x, int y, int w, Runnable action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(text), b -> action.run()).dimensions(x, y, w, 18).build());
    }

    private void hex(int x, int y, int value, Consumer<Integer> set) {
        TextFieldWidget field = new TextFieldWidget(textRenderer, x, y, 70, 16, Text.literal("Hex"));
        field.setMaxLength(7);
        field.setText(String.format("#%06X", value));
        field.setChangedListener(t -> {
            if (t.matches("#?[0-9a-fA-F]{6}")) set.accept(Integer.parseInt(t.replace("#", ""), 16));
        });
        addDrawableChild(field);
    }

    @Override
    protected void init() {
        EmoteConfig cfg = EmoteConfig.get();
        for (int i = 0; i < NAMES.length; i++) {
            int n = i;
            button(NAMES[i], width / 2 - 130 + (i % 4) * 66, 44 + (i / 4) * 20, 62, () -> {
                cfg.accent = COLORS[n][0];
                cfg.background = COLORS[n][1];
                clearAndInit();
            });
        }
        hex(width / 2 - 45, 91, cfg.accent, v -> cfg.accent = v);
        hex(width / 2 - 45, 111, cfg.background, v -> cfg.background = v);
        button("Paleta", width / 2 - 130 + 210, 90, 50, () -> client.setScreen(new ColorPickerScreen(this, cfg.accent, v -> cfg.accent = v, null, null)));
        button("Paleta", width / 2 - 130 + 210, 110, 50, () -> client.setScreen(new ColorPickerScreen(this, cfg.background, v -> cfg.background = v, null, null)));
        addDrawableChild(new SliderWidget(width / 2 - 130, 134, 260, 18, Text.empty(), (cfg.menuAlpha - .4f) / .6f) {
            {
                updateMessage();
            }

            @Override
            protected void updateMessage() {
                setMessage(Text.literal("Opacidade do menu: " + Math.round((.4 + this.value * .6) * 100) + "%"));
            }

            @Override
            protected void applyValue() {
                cfg.menuAlpha = (float) (.4 + this.value * .6);
            }
        });
        button(cfg.compact ? "Cartões: compactos" : "Cartões: grandes", width / 2 - 130, 156, 128, () -> {
            cfg.compact = !cfg.compact;
            clearAndInit();
        });
        button(cfg.animations ? "Animações: ligadas" : "Animações: desligadas", width / 2 + 2, 156, 128, () -> {
            cfg.animations = !cfg.animations;
            clearAndInit();
        });
        button("Fontes do menu", width / 2 - 130, 178, 128, () -> client.setScreen(new FontScreen(FontStyle.MENU)));
        button("Pronto", width / 2 + 2, 178, 128, this::close);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(width / 2 - 140, 16, width / 2 + 140, 206, Theme.panel());
        ctx.drawBorder(width / 2 - 140, 16, 280, 190, Theme.accent());
        ctx.fillGradient(width / 2 - 139, 17, width / 2 + 139, 38, Theme.tint(.6f), Theme.tint(.15f));
        CustomText.centered(ctx, "Aparência do menu", width / 2f, 23, FontStyle.MENU);
        ctx.drawTextWithShadow(textRenderer, "Destaque", width / 2 - 130, 95, 0xFFFFFFFF);
        ctx.drawTextWithShadow(textRenderer, "Fundo", width / 2 - 130, 115, 0xFFFFFFFF);
        ctx.fill(width / 2 + 35, 91, width / 2 + 75, 107, Theme.accent());
        ctx.fill(width / 2 + 35, 111, width / 2 + 75, 127, Theme.surface(0));
        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        EmoteConfig.get().save();
        client.setScreen(new MenuScreen());
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
