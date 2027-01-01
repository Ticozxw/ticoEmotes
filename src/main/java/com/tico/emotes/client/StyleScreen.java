package com.tico.emotes.client;

import com.google.gson.Gson;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.function.Consumer;

/** Editor individual de um cosmético: preview à esquerda, controles à direita. */
public class StyleScreen extends Screen {
    private static final String[] TABS = {"Cores", "Forma", "Presets"};
    private final int category, item;
    private final String name;
    private int tab, colorSlot;
    private String message = "";

    public StyleScreen(int category, int item, String name) {
        super(Text.literal("Personalizar"));
        this.category = category;
        this.item = item;
        this.name = name;
    }

    private ItemStyle style() {
        return ItemStyle.of(category, item);
    }

    private void button(String text, int x, int y, int w, Runnable action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(text), b -> action.run()).dimensions(x, y, w, 18).build());
    }

    private void slider(int row, String label, float value, float min, float max, Consumer<Float> set) {
        addDrawableChild(new SliderWidget(width / 2 - 30, 44 + row * 19, 184, 18, Text.empty(), (value - min) / (max - min)) {
            {
                updateMessage();
            }

            @Override
            protected void updateMessage() {
                float shown = (float) (min + this.value * (max - min));
                setMessage(Text.literal(label + ": " + String.format("%.2f", shown)));
            }

            @Override
            protected void applyValue() {
                set.accept((float) (min + this.value * (max - min)));
            }
        });
    }

    private int color() {
        ItemStyle s = style();
        return colorSlot == 0 ? s.color1 : colorSlot == 1 ? s.color2 : s.color3;
    }

    private void color(int rgb) {
        ItemStyle s = style();
        s.custom = true;
        if (colorSlot == 0) s.color1 = rgb;
        else if (colorSlot == 1) s.color2 = rgb;
        else s.color3 = rgb;
    }

    private void channel(int row, String label, int shift) {
        slider(row, label, color() >> shift & 255, 0, 255,
                v -> color(color() & ~(255 << shift) | Math.round(v) << shift));
    }

    @Override
    protected void init() {
        ItemStyle s = style();
        for (int i = 0; i < TABS.length; i++) {
            int index = i;
            button((tab == i ? "§d" : "") + TABS[i], width / 2 - 30 + i * 62, 22, 60, () -> {
                tab = index;
                clearAndInit();
            });
        }
        if (tab == 0) {
            for (int i = 0; i < 3; i++) {
                int index = i;
                button((colorSlot == i ? "§d" : "") + "Cor " + (i + 1), width / 2 - 30 + i * 62, 44, 60, () -> {
                    colorSlot = index;
                    clearAndInit();
                });
            }
            channel(1, "Vermelho", 16);
            channel(2, "Verde", 8);
            channel(3, "Azul", 0);
            TextFieldWidget hex = new TextFieldWidget(textRenderer, width / 2 - 29, 44 + 4 * 19, 90, 16, Text.literal("Hex"));
            hex.setMaxLength(7);
            hex.setText(String.format("#%06X", color()));
            hex.setChangedListener(text -> {
                if (text.matches("#?[0-9a-fA-F]{6}")) color(Integer.parseInt(text.replace("#", ""), 16));
            });
            addDrawableChild(hex);
            button("Aplicar hex", width / 2 + 64, 44 + 4 * 19, 90, this::clearAndInit);
            button(s.custom ? "Cores: minhas" : "Cores: originais", width / 2 - 30, 44 + 5 * 19, 184, () -> {
                s.custom = !s.custom;
                clearAndInit();
            });
            slider(6, "Opacidade", s.alpha, .1f, 1, v -> s.alpha = v);
            button(s.glow ? "Brilho: ligado" : "Brilho: desligado", width / 2 - 30, 44 + 7 * 19, 184, () -> {
                s.glow = !s.glow;
                clearAndInit();
            });
        } else if (tab == 1) {
            slider(0, "Escala", s.scale, .3f, 2.5f, v -> s.scale = v);
            slider(1, "Largura", s.width, .3f, 2.5f, v -> s.width = v);
            slider(2, "Altura", s.height, .3f, 2.5f, v -> s.height = v);
            slider(3, "Posição X", s.x, -16, 16, v -> s.x = v);
            slider(4, "Posição Y (cima)", s.y, -16, 16, v -> s.y = v);
            slider(5, "Posição Z (atrás)", s.z, -16, 16, v -> s.z = v);
            slider(6, "Rotação", s.rotation, -180, 180, v -> s.rotation = v);
            slider(7, "Velocidade", s.speed, 0, 4, v -> s.speed = v);
            if (category == 0) slider(8, "Abertura", s.opening, -40, 60, v -> s.opening = v);
            if (category == 7) slider(8, "Quantidade", s.amount, .3f, 2.5f, v -> s.amount = v);
            button(s.animate ? "Animação: ligada" : "Animação: parada", width / 2 - 30, 44 + 9 * 19, 184, () -> {
                s.animate = !s.animate;
                clearAndInit();
            });
        } else {
            for (int i = 0; i < ItemStyle.PRESET_NAMES.length; i++) {
                int index = i;
                button(ItemStyle.PRESET_NAMES[i], width / 2 - 30 + (i % 2) * 93, 44 + (i / 2) * 19, 91, () -> {
                    s.preset(index);
                    message = "Preset aplicado";
                });
            }
            for (int i = 0; i < 3; i++) {
                String key = "Meu " + (i + 1);
                button("Salvar " + (i + 1), width / 2 - 30 + i * 62, 124, 60, () -> {
                    EmoteConfig.get().presets.put(key, new Gson().toJson(style()));
                    EmoteConfig.get().save();
                    message = key + " salvo";
                });
                button("Usar " + (i + 1), width / 2 - 30 + i * 62, 143, 60, () -> load(EmoteConfig.get().presets.get(key)));
            }
            button("Exportar", width / 2 - 30, 166, 91, () -> {
                client.keyboard.setClipboard(new Gson().toJson(style()));
                message = "Copiado (Ctrl+C feito)";
            });
            button("Importar", width / 2 + 63, 166, 91, () -> load(client.keyboard.getClipboard()));
        }
        button("Restaurar padrão", width / 2 - 152, height - 22, 104, () -> {
            EmoteConfig.get().styles.remove(category + ":" + item);
            clearAndInit();
        });
        button("Salvar e voltar", width / 2 + 50, height - 22, 104, this::close);
    }

    private void load(String json) {
        try {
            ItemStyle loaded = new Gson().fromJson(json, ItemStyle.class);
            if (loaded == null) {
                message = "Nada salvo aqui";
                return;
            }
            EmoteConfig.get().styles.put(category + ":" + item, loaded);
            message = "Carregado";
        } catch (RuntimeException e) {
            message = "Texto inválido";
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(width / 2 - 158, 2, width / 2 + 158, height - 2, 0xC0140A22);
        ctx.drawBorder(width / 2 - 158, 2, 316, height - 4, 0xFF9D4DFF);
        ctx.drawCenteredTextWithShadow(textRenderer, name, width / 2, 8, 0xFFD9B8FF);
        if (client.player != null) {
            int x = width / 2 - 94, y = height / 2 + 55;
            InventoryScreen.drawEntity(ctx, x, y, 50, x - mouseX, y - 80 - mouseY, client.player);
        }
        if (tab == 0) ctx.fill(width / 2 - 150, height - 40, width / 2 - 40, height - 28, 0xFF000000 | color());
        ctx.drawCenteredTextWithShadow(textRenderer, message, width / 2, height - 17, 0xFFFFFFFF);
        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        EmoteConfig.get().save();
        client.setScreen(category >= 8 ? new PvpScreen() : new CosmeticsScreen());
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
