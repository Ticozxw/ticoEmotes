package com.tico.emotes.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Arraste cada elemento do HUD; a roda do mouse muda o tamanho. */
public class HudEditorScreen extends Screen {
    private static final int[] STYLE = {0, 1, 2, 4, 5, 3, 4, -1, 6};
    private final int[][] boxes = new int[Pvp.HUD.length][4];
    private int dragging = -1;
    private double grabX, grabY;

    public HudEditorScreen() {
        super(Text.literal("Editar HUD"));
    }

    @Override
    protected void init() {
        addDrawableChild(ButtonWidget.builder(Text.literal("Pronto"), b -> close())
                .dimensions(width / 2 - 102, height / 2 + 20, 100, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Posições padrão"), b -> EmoteConfig.get().hudPos.clear())
                .dimensions(width / 2 + 2, height / 2 + 20, 100, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x60000000);
        ctx.drawCenteredTextWithShadow(textRenderer, "Arraste para mover  •  roda do mouse muda o tamanho",
                width / 2, height / 2, 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, "Os apagados estão desligados em Módulos > HUD",
                width / 2, height / 2 + 10, 0xFFAAAAAA);
        for (int i = 0; i < Pvp.HUD.length; i++) {
            int[] pos = Pvp.position(i, width, height);
            int[] size = Pvp.element(ctx, i, pos[0], pos[1], true);
            boxes[i] = new int[]{pos[0] - 2, pos[1] - 2, size[0] + 4, size[1] + 4};
            boolean on = (EmoteConfig.get().hud & 1 << i) != 0;
            if (!on) ctx.fill(boxes[i][0], boxes[i][1], boxes[i][0] + boxes[i][2], boxes[i][1] + boxes[i][3], 0xA0000000);
            ctx.drawBorder(boxes[i][0], boxes[i][1], boxes[i][2], boxes[i][3], dragging == i ? 0xFFFFFFFF : Theme.accent());
        }
        super.render(ctx, mouseX, mouseY, delta);
    }

    private int at(double mx, double my) {
        for (int i = boxes.length - 1; i >= 0; i--) {
            int[] b = boxes[i];
            if (mx >= b[0] && mx < b[0] + b[2] && my >= b[1] && my < b[1] + b[3]) return i;
        }
        return -1;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        dragging = at(mx, my);
        if (dragging < 0) return false;
        grabX = mx - boxes[dragging][0] - 2;
        grabY = my - boxes[dragging][1] - 2;
        return true;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging < 0) return false;
        int[] box = boxes[dragging];
        double x = Math.max(0, Math.min(width - box[2] + 4, mx - grabX));
        double y = Math.max(0, Math.min(height - box[3] + 4, my - grabY));
        EmoteConfig.get().hudPos.put(Pvp.HUD[dragging], new float[]{(float) (x / width), (float) (y / height)});
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = -1;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        int i = at(mx, my);
        if (i < 0 || STYLE[i] < 0) return false;
        FontStyle style = FontStyle.of(STYLE[i]);
        style.size = (float) Math.max(.5, Math.min(3, style.size + Math.signum(amount) * .1));
        return true;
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
