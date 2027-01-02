package com.tico.emotes.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.awt.Color;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/** Paleta com roda de cores, RGB, HSV, hex, opacidade e amostras. */
public class ColorPickerScreen extends Screen {
    private static final Identifier WHEEL = new Identifier("ticoemotes", "roda_de_cores");
    private static final String[] NAMES = {"R", "G", "B", "H", "S", "V", "A"};
    private static final int WHEEL_SIZE = 110;
    private static boolean wheelReady;

    private final Screen parent;
    private final IntConsumer setColor;
    private final Float startAlpha;
    private final Consumer<Float> setAlpha;
    private final float[] hsv = new float[3];
    private int rgb;
    private float alpha;
    private int dragging = -1; // 0..6 = barra, 7 = roda
    private TextFieldWidget hex;
    private boolean updating;

    public ColorPickerScreen(Screen parent, int color, IntConsumer setColor, Float alpha, Consumer<Float> setAlpha) {
        super(Text.literal("Cores"));
        this.parent = parent;
        this.setColor = setColor;
        this.startAlpha = alpha;
        this.setAlpha = setAlpha;
        this.alpha = alpha == null ? 1 : alpha;
        this.rgb = color & 0xFFFFFF;
        Color.RGBtoHSB(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, hsv);
    }

    private int left() {
        return width / 2 - 160;
    }

    private int top() {
        return height / 2 - 112;
    }

    @Override
    protected void init() {
        if (!wheelReady) {
            NativeImage image = new NativeImage(128, 128, false);
            for (int y = 0; y < 128; y++) {
                for (int x = 0; x < 128; x++) {
                    double dx = x - 63.5, dy = y - 63.5, d = Math.sqrt(dx * dx + dy * dy) / 63.5;
                    int c = Color.HSBtoRGB((float) (Math.atan2(dy, dx) / (Math.PI * 2)), (float) Math.min(1, d), 1);
                    int abgr = (d <= 1 ? 0xFF000000 : 0) | (c & 255) << 16 | (c & 0xFF00) | (c >> 16 & 255);
                    image.setColor(x, y, abgr);
                }
            }
            MinecraftClient.getInstance().getTextureManager().registerTexture(WHEEL, new NativeImageBackedTexture(image));
            wheelReady = true;
        }
        hex = new TextFieldWidget(textRenderer, left() + 180, top() + 134, 70, 16, Text.literal("Hex"));
        hex.setMaxLength(7);
        hex.setText(String.format("#%06X", rgb));
        hex.setChangedListener(t -> {
            if (!updating && t.matches("#?[0-9a-fA-F]{6}")) {
                rgb = Integer.parseInt(t.replace("#", ""), 16);
                Color.RGBtoHSB(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, hsv);
                setColor.accept(rgb);
            }
        });
        addDrawableChild(hex);
        addDrawableChild(ButtonWidget.builder(Text.literal("Pronto"), b -> close())
                .dimensions(left() + 256, top() + 133, 54, 18).build());
    }

    private float value(int bar) {
        return switch (bar) {
            case 0 -> (rgb >> 16 & 255) / 255f;
            case 1 -> (rgb >> 8 & 255) / 255f;
            case 2 -> (rgb & 255) / 255f;
            case 6 -> alpha;
            default -> hsv[bar - 3];
        };
    }

    /** Cor que a barra teria se estivesse na posição v. */
    private int preview(int bar, float v) {
        int c = Math.round(v * 255);
        return switch (bar) {
            case 0 -> rgb & 0x00FFFF | c << 16;
            case 1 -> rgb & 0xFF00FF | c << 8;
            case 2 -> rgb & 0xFFFF00 | c;
            case 3 -> Color.HSBtoRGB(v, 1, 1) & 0xFFFFFF;
            case 4 -> Color.HSBtoRGB(hsv[0], v, hsv[2]) & 0xFFFFFF;
            case 5 -> Color.HSBtoRGB(hsv[0], hsv[1], v) & 0xFFFFFF;
            default -> rgb;
        };
    }

    private void update() {
        updating = true;
        hex.setText(String.format("#%06X", rgb));
        updating = false;
        setColor.accept(rgb);
    }

    private static int swatch(int column, int row) {
        if (column == 0) {
            int g = row * 255 / 4;
            return g << 16 | g << 8 | g;
        }
        float[][] shades = {{.35f, 1}, {1, 1}, {1, .75f}, {1, .5f}, {1, .28f}};
        return Color.HSBtoRGB((column - 1) / 19f, shades[row][0], shades[row][1]) & 0xFFFFFF;
    }

    private void drag(double mx, double my) {
        if (dragging == 7) {
            double dx = mx - (left() + 10 + WHEEL_SIZE / 2.0), dy = my - (top() + 24 + WHEEL_SIZE / 2.0);
            hsv[0] = (float) ((Math.atan2(dy, dx) / (Math.PI * 2) + 1) % 1);
            hsv[1] = (float) Math.min(1, Math.sqrt(dx * dx + dy * dy) / (WHEEL_SIZE / 2.0));
            if (hsv[2] < .05f) hsv[2] = 1;
            rgb = Color.HSBtoRGB(hsv[0], hsv[1], hsv[2]) & 0xFFFFFF;
            update();
            return;
        }
        float v = (float) Math.max(0, Math.min(1, (mx - (left() + 150)) / 128.0));
        if (dragging == 6) {
            alpha = Math.max(.1f, v);
            if (setAlpha != null) setAlpha.accept(alpha);
        } else if (dragging < 3) {
            rgb = preview(dragging, v);
            Color.RGBtoHSB(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, hsv);
            update();
        } else {
            hsv[dragging - 3] = v;
            rgb = Color.HSBtoRGB(hsv[0], hsv[1], hsv[2]) & 0xFFFFFF;
            update();
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int x = left(), y = top();
        double dx = mx - (x + 10 + WHEEL_SIZE / 2.0), dy = my - (y + 24 + WHEEL_SIZE / 2.0);
        if (dx * dx + dy * dy <= WHEEL_SIZE * WHEEL_SIZE / 4.0) {
            dragging = 7;
            drag(mx, my);
            return true;
        }
        for (int i = 0; i < (startAlpha == null ? 6 : 7); i++) {
            if (mx >= x + 148 && mx <= x + 280 && my >= y + 22 + i * 15 && my < y + 35 + i * 15) {
                dragging = i;
                drag(mx, my);
                return true;
            }
        }
        int column = (int) Math.floor((mx - (x + 10)) / 15), row = (int) Math.floor((my - (y + 158)) / 11);
        if (column >= 0 && column < 20 && row >= 0 && row < 5) {
            rgb = swatch(column, row);
            Color.RGBtoHSB(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, hsv);
            update();
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging >= 0) {
            drag(mx, my);
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = -1;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        int x = left(), y = top();
        ctx.fill(x, y, x + 320, y + 224, Theme.panel());
        ctx.drawBorder(x, y, 320, 224, Theme.accent());
        ctx.drawTextWithShadow(textRenderer, "Cores", x + 10, y + 8, 0xFFFFFFFF);

        RenderSystem.enableBlend();
        ctx.setShaderColor(hsv[2], hsv[2], hsv[2], 1);
        ctx.drawTexture(WHEEL, x + 10, y + 24, WHEEL_SIZE, WHEEL_SIZE, 0, 0, 128, 128, 128, 128);
        ctx.setShaderColor(1, 1, 1, 1);
        double angle = hsv[0] * Math.PI * 2, radius = hsv[1] * WHEEL_SIZE / 2.0;
        int cx = x + 10 + WHEEL_SIZE / 2 + (int) (Math.cos(angle) * radius);
        int cy = y + 24 + WHEEL_SIZE / 2 + (int) (Math.sin(angle) * radius);
        ctx.drawBorder(cx - 3, cy - 3, 7, 7, 0xFF000000);
        ctx.drawBorder(cx - 2, cy - 2, 5, 5, 0xFFFFFFFF);

        for (int i = 0; i < (startAlpha == null ? 6 : 7); i++) {
            int by = y + 24 + i * 15;
            ctx.drawTextWithShadow(textRenderer, NAMES[i], x + 138, by + 1, 0xFFFFFFFF);
            for (int s = 0; s < 64; s++) {
                float v = s / 63f;
                int color = i == 6 ? (int) (v * 255) << 24 | rgb : 0xFF000000 | preview(i, v);
                ctx.fill(x + 150 + s * 2, by, x + 152 + s * 2, by + 10, color);
            }
            int knob = x + 150 + (int) (value(i) * 127);
            ctx.fill(knob - 1, by - 2, knob + 2, by + 12, 0xFFFFFFFF);
            String number = i < 3 || i == 6 ? String.valueOf(Math.round(value(i) * 255))
                    : String.valueOf(Math.round(value(i) * (i == 3 ? 360 : 100)));
            ctx.drawTextWithShadow(textRenderer, number, x + 284, by + 1, 0xFFCFC8E0);
        }
        ctx.drawTextWithShadow(textRenderer, "Hex", x + 150, y + 138, 0xFFFFFFFF);
        ctx.fill(x + 10, y + 140, x + 120, y + 154, 0xFF000000 | rgb);
        for (int column = 0; column < 20; column++) {
            for (int row = 0; row < 5; row++) {
                ctx.fill(x + 10 + column * 15, y + 158 + row * 11, x + 24 + column * 15, y + 168 + row * 11,
                        0xFF000000 | swatch(column, row));
            }
        }
        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        EmoteConfig.get().save();
        client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
