package com.tico.emotes.client;

import com.tico.emotes.Emote;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

public class EmoteScreen extends Screen {
    private static final int W = 130, H = 90, GAP = 8;
    private final long openedAt = Util.getMeasuringTimeMs();
    private long closedAt = -1;

    public EmoteScreen() {
        super(Text.literal("TicoEmotes"));
    }

    private int cardX(int i) { return width / 2 - W - GAP / 2 + (i % 2) * (W + GAP); }
    private int cardY(int i) { return height / 2 - H - GAP / 2 + (i / 2) * (H + GAP); }
    private boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
    private int stopY() { return height / 2 + H + GAP + 4; }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        long now = Util.getMeasuringTimeMs();
        float open = Math.min(1f, (now - openedAt) / 180f);
        if (closedAt >= 0) {
            open = 1f - (now - closedAt) / 120f;
            if (open <= 0) {
                super.close();
                return;
            }
        }
        float scale = 0.8f + 0.2f * (1 - (1 - open) * (1 - open));
        renderBackground(ctx);
        ctx.getMatrices().push();
        ctx.getMatrices().translate(width / 2f, height / 2f, 0);
        ctx.getMatrices().scale(scale, scale, 1);
        ctx.getMatrices().translate(-width / 2f, -height / 2f, 0);

        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, cardY(0) - 16, 0xFFFFFFFF);
        for (Emote e : Emote.values()) {
            int i = e.ordinal(), x = cardX(i), y = cardY(i);
            boolean hover = inside(mouseX, mouseY, x, y, W, H);
            ctx.fill(x, y, x + W, y + H, hover ? 0xEE34344A : 0xCC1C1C28);
            ctx.drawBorder(x, y, W, H, hover ? e.color : 0xFF45455A);
            // Prévia: boneco parado; dança quando o mouse passa por cima.
            float t = hover ? (now - openedAt) / 50f : 5f;
            drawFigure(ctx, Pose.of(e, t), x + W / 2, y + 40, e.color);
            ctx.drawCenteredTextWithShadow(textRenderer, e.title, x + W / 2, y + H - 13, 0xFFFFFFFF);
        }
        int bx = width / 2 - 40;
        boolean hoverStop = inside(mouseX, mouseY, bx, stopY(), 80, 18);
        ctx.fill(bx, stopY(), bx + 80, stopY() + 18, hoverStop ? 0xEE8A2F3A : 0xCC4A1F28);
        ctx.drawCenteredTextWithShadow(textRenderer, "Parar", width / 2, stopY() + 5, 0xFFFFFFFF);
        ctx.getMatrices().pop();

        // Abas no topo.
        ctx.fill(width / 2 - 82, 6, width / 2 - 2, 24, 0xEE34344A);
        ctx.fill(width / 2 + 2, 6, width / 2 + 82, 24, inside(mouseX, mouseY, width / 2 + 2, 6, 80, 18) ? 0xEE34344A : 0xCC1C1C28);
        ctx.drawCenteredTextWithShadow(textRenderer, "Emotes", width / 2 - 42, 11, 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, "Sky", width / 2 + 42, 11, 0xFFFFFFFF);
        ctx.fill(width / 2 + 86, 6, width / 2 + 136, 24, 0xEE3A1A5C);
        ctx.drawCenteredTextWithShadow(textRenderer, "PvP", width / 2 + 111, 11, 0xFFFFFFFF);
    }

    private void drawFigure(DrawContext ctx, Pose p, int cx, int cy, int color) {
        int x = cx + Math.round(p.x * 20);
        int y = cy - Math.round(p.y * 30);
        int neck = y - 14, hip = y + 6;
        if (p.flag) {
            line(ctx, x + 16, neck - 16, x + 16, cy + 22, 0xFF7A5230);
            ctx.fill(x + 8, neck - 16, x + 24, neck + 2, 0xFF3A2A22);
        }
        ctx.fill(x - 5, neck - 11, x + 5, neck - 1, color);
        line(ctx, x, neck, x, hip, color);
        limb(ctx, x - 2, neck + 2, p.raRoll, p.raPitch, -1, color);
        limb(ctx, x + 2, neck + 2, p.laRoll, p.laPitch, 1, color);
        limb(ctx, x - 2, hip, p.rlRoll, p.rlPitch, -1, color);
        limb(ctx, x + 2, hip, p.llRoll, p.llPitch, 1, color);
    }

    private void limb(DrawContext ctx, int x, int y, float roll, float pitch, int side, int color) {
        // Vista de frente: o roll abre para o lado, o pitch levanta/encurta o membro.
        double ex = -Math.sin(roll) * 16 + side * Math.abs(Math.sin(pitch)) * 4;
        double ey = Math.cos(roll) * Math.cos(pitch) * 16;
        line(ctx, x, y, x + (int) Math.round(ex), y + (int) Math.round(ey), color);
    }

    private void line(DrawContext ctx, int x0, int y0, int x1, int y1, int color) {
        int steps = Math.max(1, Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)));
        for (int i = 0; i <= steps; i++) {
            int x = x0 + (x1 - x0) * i / steps, y = y0 + (y1 - y0) * i / steps;
            ctx.fill(x - 1, y - 1, x + 1, y + 1, color);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0 || closedAt >= 0) return false;
        if (inside(mx, my, width / 2 + 86, 6, 50, 18)) {
            client.setScreen(new PvpScreen());
            return true;
        }
        if (inside(mx, my, width / 2 + 2, 6, 80, 18)) {
            client.setScreen(new SkyScreen());
            return true;
        }
        for (Emote e : Emote.values()) {
            if (inside(mx, my, cardX(e.ordinal()), cardY(e.ordinal()), W, H)) {
                ClientEmotes.request(e.ordinal());
                close();
                return true;
            }
        }
        if (inside(mx, my, width / 2 - 40, stopY(), 80, 18)) {
            ClientEmotes.request(-1);
            close();
            return true;
        }
        return false;
    }

    @Override
    public void close() {
        if (closedAt < 0) closedAt = Util.getMeasuringTimeMs();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
