package com.tico.emotes.client;

import com.google.gson.Gson;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;

/** Biblioteca de fontes e editor de cada elemento. */
public class FontScreen extends Screen {
    private static final String[] TABS = {"Fontes", "Estilo", "Cores", "Presets"};
    private static final String SAMPLE = "TicoClient 123";
    private static int element, tab, fontPage;
    private String message = "Arraste um .ttf ou .otf para a janela";

    public FontScreen(int start) {
        super(Text.literal("Fontes"));
        element = start;
    }

    private void button(String text, int x, int y, int w, Runnable action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(text), b -> action.run()).dimensions(x, y, w, 18).build());
    }

    private void slider(int row, String label, float value, float min, float max, Consumer<Float> set) {
        addDrawableChild(new SliderWidget(width / 2 - 60, 44 + row * 19, 214, 18, Text.empty(), (value - min) / (max - min)) {
            {
                updateMessage();
            }

            @Override
            protected void updateMessage() {
                setMessage(Text.literal(label + ": " + String.format("%.2f", min + this.value * (max - min))));
            }

            @Override
            protected void applyValue() {
                set.accept((float) (min + this.value * (max - min)));
            }
        });
    }

    private void toggle(int i, String label, boolean on, Runnable flip) {
        button((on ? "§a✔ " : "") + label, width / 2 - 60 + (i % 2) * 108, 101 + (i / 2) * 19, 106, () -> {
            flip.run();
            clearAndInit();
        });
    }

    private void hex(int row, String label, int value, Consumer<Integer> set) {
        TextFieldWidget field = new TextFieldWidget(textRenderer, width / 2 + 40, 45 + row * 22, 80, 16, Text.literal(label));
        field.setMaxLength(7);
        field.setText(String.format("#%06X", value));
        field.setChangedListener(t -> {
            if (t.matches("#?[0-9a-fA-F]{6}")) set.accept(Integer.parseInt(t.replace("#", ""), 16));
        });
        addDrawableChild(field);
    }

    @Override
    protected void init() {
        FontStyle s = FontStyle.of(element);
        for (int i = 0; i < FontStyle.ELEMENTS.length; i++) {
            int index = i;
            button((element == i ? "§d" : "") + FontStyle.ELEMENTS[i], width / 2 - 154, 22 + i * 19, 88, () -> {
                element = index;
                clearAndInit();
            });
        }
        for (int i = 0; i < TABS.length; i++) {
            int index = i;
            button((tab == i ? "§d" : "") + TABS[i], width / 2 - 60 + i * 54, 22, 52, () -> {
                tab = index;
                clearAndInit();
            });
        }
        if (tab == 0) {
            List<String> fonts = CustomText.library();
            int pages = Math.max(1, (fonts.size() + 4) / 5);
            fontPage = Math.min(fontPage, pages - 1);
            button((s.font.isEmpty() ? "§a✔ " : "") + "Minecraft (padrão)", width / 2 - 60, 44, 214, () -> {
                s.font = "";
                clearAndInit();
            });
            for (int i = fontPage * 5; i < Math.min(fonts.size(), fontPage * 5 + 5); i++) {
                String name = fonts.get(i);
                int y = 63 + (i % 5) * 19;
                String label = name.length() > 24 ? name.substring(0, 22) + "..." : name;
                button((s.font.equals(name) ? "§a✔ " : "") + label, width / 2 - 60, y, 194, () -> {
                    s.font = name;
                    clearAndInit();
                });
                button("§cX", width / 2 + 136, y, 18, () -> {
                    CustomText.delete(name);
                    clearAndInit();
                });
            }
            button("Importar", width / 2 - 60, 159, 70, () -> {
                String path = TinyFileDialogs.tinyfd_openFileDialog("Importar fonte", "", null, null, false);
                if (path != null) message = CustomText.importFile(Path.of(path));
                clearAndInit();
            });
            button("Abrir pasta", width / 2 + 12, 159, 70, () -> {
                CustomText.library();
                Util.getOperatingSystem().open(CustomText.FOLDER.toFile());
            });
            button("Página " + (fontPage + 1) + "/" + pages, width / 2 + 84, 159, 70, () -> {
                fontPage = (fontPage + 1) % pages;
                clearAndInit();
            });
        } else if (tab == 1) {
            slider(0, "Tamanho", s.size, .5f, 3, v -> s.size = v);
            slider(1, "Espaçamento", s.spacing, -1, 5, v -> s.spacing = v);
            slider(2, "Opacidade", s.alpha, .1f, 1, v -> s.alpha = v);
            toggle(0, "Negrito", s.bold, () -> s.bold = !s.bold);
            toggle(1, "Itálico", s.italic, () -> s.italic = !s.italic);
            toggle(2, "Sombra", s.shadow, () -> s.shadow = !s.shadow);
            toggle(3, "Contorno", s.outline, () -> s.outline = !s.outline);
            toggle(4, "Brilho", s.glow, () -> s.glow = !s.glow);
            toggle(5, "Gradiente", s.gradient, () -> s.gradient = !s.gradient);
            toggle(6, "Animar cores", s.animate, () -> s.animate = !s.animate);
        } else if (tab == 2) {
            hex(0, "Cor 1", s.color1, v -> s.color1 = v);
            hex(1, "Cor 2", s.color2, v -> s.color2 = v);
            hex(2, "Contorno", s.outlineColor, v -> s.outlineColor = v);
            button("Paleta", width / 2 + 124, 44, 30, () -> client.setScreen(new ColorPickerScreen(this, s.color1, v -> s.color1 = v, s.alpha, v -> s.alpha = v)));
            button("Paleta", width / 2 + 124, 66, 30, () -> client.setScreen(new ColorPickerScreen(this, s.color2, v -> s.color2 = v, null, null)));
            button("Paleta", width / 2 + 124, 88, 30, () -> client.setScreen(new ColorPickerScreen(this, s.outlineColor, v -> s.outlineColor = v, null, null)));
        } else {
            String[] names = {"Neon Roxo", "Fogo", "Gelo", "Ouro", "Arco-íris"};
            int[][] colors = {{0xD9A0FF, 0x7020FF}, {0xFFE040, 0xFF2010}, {0xFFFFFF, 0x40B0FF}, {0xFFF6B0, 0xD89000},
                    {0xFF4040, 0x4040FF}};
            for (int i = 0; i < names.length; i++) {
                int index = i;
                button(names[i], width / 2 - 60 + (i % 2) * 108, 44 + (i / 2) * 19, 106, () -> {
                    s.color1 = colors[index][0];
                    s.color2 = colors[index][1];
                    s.gradient = index != 4;
                    s.animate = index == 4;
                    s.glow = index == 0;
                    s.outline = index == 3;
                    message = "Preset aplicado";
                });
            }
            button("Salvar meu preset", width / 2 - 60, 105, 106, () -> {
                EmoteConfig.get().presets.put("fonte", new Gson().toJson(s));
                message = "Salvo";
            });
            button("Usar meu preset", width / 2 + 48, 105, 106, () -> {
                String json = EmoteConfig.get().presets.get("fonte");
                if (json != null) {
                    EmoteConfig.get().fonts.put(FontStyle.ELEMENTS[element], new Gson().fromJson(json, FontStyle.class));
                    clearAndInit();
                }
            });
            button("Aplicar este estilo em todos", width / 2 - 60, 124, 214, () -> {
                Gson gson = new Gson();
                for (String name : FontStyle.ELEMENTS) {
                    EmoteConfig.get().fonts.put(name, gson.fromJson(gson.toJson(s), FontStyle.class));
                }
                message = "Aplicado em todos";
            });
        }
        button("Restaurar", width / 2 - 154, height - 20, 88, () -> {
            EmoteConfig.get().fonts.remove(FontStyle.ELEMENTS[element]);
            clearAndInit();
        });
        button("Salvar e voltar", width / 2 + 64, height - 20, 90, this::close);
    }

    @Override
    public void filesDragged(List<Path> paths) {
        for (Path path : paths) message = CustomText.importFile(path);
        clearAndInit();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(width / 2 - 158, 2, width / 2 + 158, height - 2, Theme.panel());
        ctx.drawBorder(width / 2 - 158, 2, 316, height - 4, Theme.accent());
        super.render(ctx, mouseX, mouseY, delta);
        CustomText.centered(ctx, "Fontes", width / 2f, 7, FontStyle.MENU);
        if (tab == 2) {
            ctx.drawTextWithShadow(textRenderer, "Cor principal", width / 2 - 60, 49, 0xFFFFFFFF);
            ctx.drawTextWithShadow(textRenderer, "Cor do gradiente", width / 2 - 60, 71, 0xFFFFFFFF);
            ctx.drawTextWithShadow(textRenderer, "Cor do contorno", width / 2 - 60, 93, 0xFFFFFFFF);
        }
        FontStyle s = FontStyle.of(element);
        CustomText.centered(ctx, SAMPLE, width / 2f + 47, Math.max(182, height - 52), element);
        ctx.drawCenteredTextWithShadow(textRenderer, message, width / 2, height - 15, 0xFFAAAAAA);
        if (s.font.isEmpty() && tab == 0) message = message.isEmpty() ? "Fonte do Minecraft" : message;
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
