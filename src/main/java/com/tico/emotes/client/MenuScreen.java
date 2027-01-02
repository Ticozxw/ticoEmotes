package com.tico.emotes.client;

import com.tico.emotes.Emote;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/** Menu único, no estilo de cliente: barra lateral, filtros, busca e cartões. */
public class MenuScreen extends Screen {
    private interface Preview {
        void draw(DrawContext ctx, int x, int y, int w, int h);
    }

    private record Card(String title, Item icon, boolean active, Runnable click, Runnable gear, Preview preview) {
        Card(String title, Item icon, boolean active, Runnable click, Runnable gear) {
            this(title, icon, active, click, gear, null);
        }
    }

    private static final String[] SECTIONS = {"Módulos", "Cosméticos", "Emotes", "Céu", "Fontes", "Otimização", "Ajustes", "Editar HUD"};
    private static final Item[] SECTION_ICONS = {Items.COMPARATOR, Items.LEATHER_CHESTPLATE, Items.JUKEBOX,
            Items.ENDER_EYE, Items.WRITABLE_BOOK, Items.SUGAR, Items.REDSTONE, Items.ITEM_FRAME};
    private static final String[][] FILTERS = {
            {"HUD", "Trails", "Hit", "Kill"},
            {"Asas", "Chapéus", "Capas", "Pets", "Mãos", "Espada", "Cópias", "Auras", "Andar"},
            {}, {}, {}, {}, {}, {}};
    private static final Item[] HUD_ICONS = {Items.CLOCK, Items.STONE_BUTTON, Items.REPEATER, Items.COMPASS,
            Items.OAK_BUTTON, Items.BLAZE_ROD, Items.FEATHER, Items.IRON_CHESTPLATE, Items.REDSTONE};
    private static final Item[] COSMETIC_ICONS = {Items.ELYTRA, Items.GOLDEN_HELMET, Items.RED_BANNER, Items.BONE,
            Items.BLAZE_POWDER, Items.DIAMOND_SWORD, Items.ARMOR_STAND, Items.NETHER_STAR, Items.LEATHER_BOOTS};

    private static int section, filter, scroll;
    private TextFieldWidget search;
    private int px, py, pw, ph;
    private final long openedAt = net.minecraft.util.Util.getMeasuringTimeMs();
    private final java.util.Map<String, Float> glow = new java.util.HashMap<>();

    public MenuScreen() {
        super(Text.literal("TicoClient"));
    }

    @Override
    protected void init() {
        CustomText.library(); // garante as fontes que vêm no mod
        pw = Math.min(600, width - 8);
        ph = Math.min(290, height - 8);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        search = new TextFieldWidget(textRenderer, px + pw - 118, py + 10, 108, 16, Text.literal("Buscar"));
        search.setChangedListener(t -> scroll = 0);
        addDrawableChild(search);
    }

    private List<Card> cards() {
        EmoteConfig cfg = EmoteConfig.get();
        List<Card> list = new ArrayList<>();
        if (section == 0 && filter == 0) {
            for (int i = 0; i < Pvp.HUD.length; i++) {
                int n = i, element = new int[]{0, 1, 2, 4, 5, 3, 4, -1, 6}[i];
                list.add(new Card(Pvp.HUD[i], HUD_ICONS[i], (cfg.hud & 1 << i) != 0, () -> cfg.hud ^= 1 << n,
                        element < 0 ? null : () -> client.setScreen(new FontScreen(element))));
            }
        } else if (section == 0) {
            String[] names = filter == 1 ? Pvp.TRAILS : filter == 2 ? Pvp.HITS : Pvp.KILLS;
            Item icon = filter == 1 ? Items.FIREWORK_ROCKET : filter == 2 ? Items.IRON_SWORD : Items.SKELETON_SKULL;
            int selected = filter == 1 ? cfg.trail : filter == 2 ? cfg.hit : cfg.kill;
            for (int i = 0; i < names.length; i++) {
                int n = i;
                Runnable click = () -> {
                    if (filter == 1) cfg.trail = n;
                    else if (filter == 2) cfg.hit = n;
                    else cfg.kill = n;
                };
                Runnable gear = i == 0 ? null : () -> {
                    click.run();
                    if (filter == 1) client.setScreen(new TrailScreen());
                    else client.setScreen(new StyleScreen(filter == 3 ? 8 : 9, n, names[n]));
                };
                int kind = filter;
                list.add(new Card(names[i], icon, selected == i, click, gear, (ctx, x, y, w, h) -> {
                    if (kind == 1) TrailRenderer.preview(ctx, n, x + w / 2, y + h / 2, w);
                    else Effects.preview(ctx, kind == 3, n, x + w / 2, y + h / 2, w);
                }));
            }
        } else if (section == 1) {
            String[][] all = {CosmeticFeature.WINGS, CosmeticFeature.HATS, CosmeticFeature.CAPES, CosmeticFeature.PETS,
                    CosmeticFeature.HANDS, CosmeticFeature.SWINGS, CosmeticFeature.GHOSTS, CosmeticFeature.AURAS,
                    CosmeticFeature.WALKS};
            int[] selected = {cfg.wings, cfg.hat, cfg.cape, cfg.pet, cfg.hand, cfg.swing, cfg.ghost, cfg.aura3d, cfg.walk};
            for (int i = 0; i < all[filter].length; i++) {
                int n = i;
                String name = all[filter][i];
                Runnable click = () -> equip(cfg, filter, n);
                Runnable gear = i == 0 || filter == 8 ? null : () -> {
                    click.run();
                    client.setScreen(new StyleScreen(filter, n, name));
                };
                int slot = filter;
                list.add(new Card(name, COSMETIC_ICONS[filter], selected[filter] == i, click, gear, (ctx, x, y, w, h) -> {
                    // Mostra o personagem com o item, sem precisar equipar.
                    if (client.player == null) return;
                    int[] now = {cfg.wings, cfg.hat, cfg.cape, cfg.pet, cfg.hand, cfg.swing, cfg.ghost, cfg.aura3d, cfg.walk};
                    boolean shown = cfg.showCosmetics;
                    equip(cfg, slot, n);
                    cfg.showCosmetics = true;
                    float turn = (float) Math.sin(System.currentTimeMillis() / 900.0) * 60;
                    InventoryScreen.drawEntity(ctx, x + w / 2, y + h - 14, Math.min(48, h / 3), turn, -20, client.player);
                    equip(cfg, slot, now[slot]);
                    cfg.showCosmetics = shown;
                }));
            }
        } else if (section == 2) {
            Item[] icons = {Items.GOLD_INGOT, Items.PINK_DYE, Items.ORANGE_BANNER};
            for (Emote e : Emote.values()) {
                list.add(new Card(e.title, icons[e.ordinal() % icons.length], false, () -> {
                    ClientEmotes.request(e.ordinal());
                    close();
                }, null, (ctx, x, y, w, h) -> figure(ctx, Pose.of(e, (System.currentTimeMillis() % 1_000_000) / 50f),
                        x + w / 2, y + h / 2, 0xFF000000 | e.color)));
            }
            list.add(new Card("Parar emote", Items.BARRIER, false, () -> {
                ClientEmotes.request(-1);
                close();
            }, null));
        } else if (section == 3) {
            for (Sky sky : Sky.values()) {
                list.add(new Card(sky.title, Items.ENDER_EYE, Sky.current() == sky, () -> cfg.sky = sky.name(), null,
                        (ctx, x, y, w, h) -> {
                            ctx.fillGradient(x + 8, y + 10, x + w - 8, y + h / 2, 0xFF000000 | sky.top, 0xFF000000 | sky.horizon);
                            ctx.fillGradient(x + 8, y + h / 2, x + w - 8, y + h - 20, 0xFF000000 | sky.horizon, 0xFF000000 | sky.bottom);
                        }));
            }
        } else if (section == 5) {
            list.add(new Card("FPS minimizado", Items.CLOCK, cfg.optBackground,
                    () -> cfg.optBackground = !cfg.optBackground, null));
            list.add(new Card("Sem chuva", Items.WATER_BUCKET, cfg.optWeather,
                    () -> cfg.optWeather = !cfg.optWeather, null));
            String[] particles = {"normais", "metade", "nenhuma"};
            list.add(new Card("Partículas: " + particles[cfg.optParticles % 3], Items.BLAZE_POWDER, cfg.optParticles > 0,
                    () -> cfg.optParticles = (cfg.optParticles + 1) % 3, null));
            list.add(new Card("Mobs " + distance(cfg.optMobs), Items.ZOMBIE_HEAD, cfg.optMobs > 0,
                    () -> cfg.optMobs = next(cfg.optMobs), null));
            list.add(new Card("Itens " + distance(cfg.optItems), Items.APPLE, cfg.optItems > 0,
                    () -> cfg.optItems = next(cfg.optItems), null));
            list.add(new Card("Enfeites " + distance(cfg.optDecor), Items.ITEM_FRAME, cfg.optDecor > 0,
                    () -> cfg.optDecor = next(cfg.optDecor), null));
            list.add(new Card("Baús " + distance(cfg.optBlocks), Items.CHEST, cfg.optBlocks > 0,
                    () -> cfg.optBlocks = next(cfg.optBlocks), null));
        } else if (section == 4) {
            list.add(new Card("Minecraft", Items.GRASS_BLOCK, cfg.universalFont.isEmpty(), () -> UniversalFont.apply(""), null));
            for (String font : CustomText.library()) {
                String title = font.substring(0, font.lastIndexOf('.'));
                list.add(new Card(title, Items.WRITABLE_BOOK, cfg.universalFont.equals(font),
                        () -> UniversalFont.apply(font), null));
            }
            list.add(new Card("Importar fonte", Items.HOPPER, false, () -> client.setScreen(new FontScreen(FontStyle.MENU)), null));
            list.add(new Card("Por elemento", Items.NAME_TAG, false, () -> client.setScreen(new FontScreen(FontStyle.FPS)), null));
        } else {
            list.add(new Card("Aparência", Items.PAINTING, false, () -> client.setScreen(new ThemeScreen()), null));
            list.add(new Card("Meus cosméticos", Items.LEATHER_HELMET, cfg.showCosmetics,
                    () -> cfg.showCosmetics = !cfg.showCosmetics, null));
            list.add(new Card("Ver dos outros", Items.PLAYER_HEAD, cfg.showOthers,
                    () -> cfg.showOthers = !cfg.showOthers, null));
            list.add(new Card("3ª pessoa no emote", Items.SPYGLASS, cfg.thirdPerson,
                    () -> cfg.thirdPerson = !cfg.thirdPerson, null));
        }
        String query = search.getText().toLowerCase();
        list.removeIf(c -> !c.title().toLowerCase().contains(query));
        return list;
    }

    private static int next(int value) {
        return value == 0 ? 64 : value == 64 ? 32 : value == 32 ? 16 : 0;
    }

    private static String distance(int value) {
        return value == 0 ? "livre" : value + " m";
    }

    private static void equip(EmoteConfig cfg, int slot, int n) {
        switch (slot) {
            case 0 -> cfg.wings = n;
            case 1 -> cfg.hat = n;
            case 2 -> cfg.cape = n;
            case 3 -> cfg.pet = n;
            case 4 -> cfg.hand = n;
            case 5 -> cfg.swing = n;
            case 6 -> cfg.ghost = n;
            case 7 -> cfg.aura3d = n;
            default -> cfg.walk = n;
        }
    }

    /** Boneco de palito que executa o emote. */
    private static void figure(DrawContext ctx, Pose p, int cx, int cy, int color) {
        int x = cx + Math.round(p.x * 30), y = cy - Math.round(p.y * 40);
        int neck = y - 22, hip = y + 8;
        ctx.fill(x - 7, neck - 16, x + 7, neck - 2, color);
        stroke(ctx, x, neck, x, hip, color);
        limb(ctx, x - 3, neck + 3, p.raRoll, p.raPitch, -1, color);
        limb(ctx, x + 3, neck + 3, p.laRoll, p.laPitch, 1, color);
        limb(ctx, x - 3, hip, p.rlRoll, p.rlPitch, -1, color);
        limb(ctx, x + 3, hip, p.llRoll, p.llPitch, 1, color);
    }

    private static void limb(DrawContext ctx, int x, int y, float roll, float pitch, int side, int color) {
        double ex = -Math.sin(roll) * 25 + side * Math.abs(Math.sin(pitch)) * 6;
        double ey = Math.cos(roll) * Math.cos(pitch) * 25;
        stroke(ctx, x, y, x + (int) Math.round(ex), y + (int) Math.round(ey), color);
    }

    private static void stroke(DrawContext ctx, int x0, int y0, int x1, int y1, int color) {
        int steps = Math.max(1, Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)));
        for (int i = 0; i <= steps; i++) {
            int x = x0 + (x1 - x0) * i / steps, y = y0 + (y1 - y0) * i / steps;
            ctx.fill(x - 1, y - 1, x + 2, y + 2, color);
        }
    }

    private static void round(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x + 4, y, x + w - 4, y + 1, color);
        ctx.fill(x + 2, y + 1, x + w - 2, y + 2, color);
        ctx.fill(x + 1, y + 2, x + w - 1, y + 4, color);
        ctx.fill(x, y + 4, x + w, y + h - 4, color);
        ctx.fill(x + 1, y + h - 4, x + w - 1, y + h - 2, color);
        ctx.fill(x + 2, y + h - 2, x + w - 2, y + h - 1, color);
        ctx.fill(x + 4, y + h - 1, x + w - 4, y + h, color);
    }

    private static boolean over(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void label(DrawContext ctx, String text, int x, int y) {
        CustomText.left(ctx, text, x, y, FontStyle.MENU);
    }

    private static int cardW() {
        return EmoteConfig.get().compact ? 106 : 116;
    }

    private static int cardH() {
        return EmoteConfig.get().compact ? 34 : 44;
    }

    private int previewWidth() {
        return pw >= 470 && (section <= 3) ? 132 : 0;
    }

    private int columns() {
        return Math.max(1, (pw - 104 - previewWidth()) / (cardW() + 4));
    }

    /** Posição de cada filtro; quebra de linha quando não cabe. */
    private List<int[]> chips() {
        List<int[]> out = new ArrayList<>();
        int x = px + 100, y = py + 34;
        for (String name : FILTERS[section]) {
            int w = textRenderer.getWidth(name) + 14;
            if (x + w > px + pw - 8 - previewWidth()) {
                x = px + 100;
                y += 17;
            }
            out.add(new int[]{x, y, w});
            x += w + 3;
        }
        return out;
    }

    private int gridTop() {
        List<int[]> chips = chips();
        return chips.isEmpty() ? py + 36 : chips.get(chips.size() - 1)[1] + 22;
    }

    private int visibleRows() {
        return Math.max(1, (py + ph - 6 - gridTop()) / (cardH() + 4));
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        EmoteConfig cfg = EmoteConfig.get();
        float open = cfg.animations ? Math.min(1f, (net.minecraft.util.Util.getMeasuringTimeMs() - openedAt) / 220f) : 1f;
        float rise = (1 - open) * (1 - open) * 18;
        ctx.fillGradient(0, 0, width, height, (int) (0x70 * open) << 24, (int) (0xB0 * open) << 24 | cfg.accent & 0x3F3F3F);
        ctx.getMatrices().push();
        ctx.getMatrices().translate(0, rise, 0);
        round(ctx, px - 1, py - 1, pw + 2, ph + 2, 0x90000000 | cfg.accent);
        round(ctx, px, py, pw, ph, Theme.panel());
        round(ctx, px + 4, py + 4, 88, ph - 8, Theme.surface(.035f));
        ctx.fillGradient(px + 96, py + 4, px + pw - 4, py + 30, Theme.tint(.35f), Theme.tint(.06f));
        label(ctx, "TICOCLIENT", px + 14, py + 12);
        ctx.fill(px + 14, py + 24, px + 80, py + 25, Theme.accent());

        for (int i = 0; i < SECTIONS.length; i++) {
            int y = py + 30 + i * 21;
            boolean hover = over(mouseX, mouseY, px + 8, y, 80, 19);
            if (section == i || hover) round(ctx, px + 8, y, 80, 19, section == i ? Theme.tint(.55f) : Theme.surface(.09f));
            if (section == i) ctx.fill(px + 8, y + 4, px + 10, y + 16, Theme.accent());
            ctx.drawItem(new ItemStack(SECTION_ICONS[i]), px + 11, y + 2);
            label(ctx, SECTIONS[i], px + 31, y + 6);
        }
        label(ctx, SECTIONS[section], px + 100, py + 14);
        List<int[]> chips = chips();
        for (int i = 0; i < chips.size(); i++) {
            int[] c = chips.get(i);
            round(ctx, c[0], c[1], c[2], 15, filter == i ? Theme.accent() : Theme.surface(.07f));
            ctx.drawText(textRenderer, FILTERS[section][i], c[0] + 7, c[1] + 4, 0xFFFFFFFF, false);
        }

        List<Card> cards = cards();
        int cols = columns(), top = gridTop();
        scroll = Math.max(0, Math.min(scroll, (cards.size() + cols - 1) / cols - visibleRows()));
        int cw = cardW() - 4, ch = cardH();
        for (int i = scroll * cols; i < Math.min(cards.size(), (scroll + visibleRows()) * cols); i++) {
            Card card = cards.get(i);
            int x = px + 100 + (i % cols) * cardW(), y = top + (i / cols - scroll) * (ch + 4);
            boolean hover = over(mouseX, mouseY, x, y, cw, ch);
            // O destaque do cartão acende e apaga suavemente.
            float target = hover ? 1f : 0f;
            float g = glow.getOrDefault(card.title(), 0f);
            g = cfg.animations ? g + (target - g) * Math.min(1f, delta * .45f) : target;
            glow.put(card.title(), g);
            if (card.active() || g > .05f) {
                int alpha = card.active() ? 255 : (int) (g * 190);
                round(ctx, x - 1, y - 1, cw + 2, ch + 2, alpha << 24 | cfg.accent);
            }
            round(ctx, x, y, cw, ch, card.active() ? Theme.tint(.42f + g * .12f) : Theme.surface(.055f + g * .06f));
            int iconY = y + (ch - 24) / 2;
            round(ctx, x + 4, iconY, 24, 24, card.active() ? Theme.tint(.7f) : 0x50000000);
            ctx.drawItem(new ItemStack(card.icon()), x + 8, iconY + 4);
            ctx.enableScissor(x + 31, y, x + cw - 2, (int) (y + ch + rise));
            label(ctx, card.title(), x + 33, y + (cfg.compact ? 7 : 9));
            ctx.disableScissor();
            if (!cfg.compact) {
                ctx.drawText(textRenderer, card.active() ? "§aativo" : "§8inativo", x + 33, y + 28, 0xFFFFFFFF, false);
            }
            if (card.gear() != null) {
                int gx = x + cw - 18, gy = y + ch - 16;
                round(ctx, gx, gy, 15, 14, over(mouseX, mouseY, gx, gy, 15, 14) ? Theme.accent() : 0x70000000);
                ctx.drawText(textRenderer, "⚙", gx + 4, gy + 3, 0xFFFFFFFF, false);
            }
        }
        ctx.getMatrices().pop();
        int side = previewWidth();
        if (side > 0) {
            int x = px + pw - side - 4, y = py + 34, h = ph - 40;
            round(ctx, x, y, side, h, Theme.surface(.03f));
            Card shown = null;
            for (int i = scroll * cols; i < Math.min(cards.size(), (scroll + visibleRows()) * cols); i++) {
                Card card = cards.get(i);
                int cardX = px + 100 + (i % cols) * cardW(), cardY = top + (i / cols - scroll) * (ch + 4);
                if (card.preview() != null && over(mouseX, mouseY, cardX, cardY, cw, ch)) shown = card;
            }
            if (shown == null) shown = cards.stream().filter(c -> c.active() && c.preview() != null).findFirst().orElse(null);
            if (shown != null) {
                shown.preview().draw(ctx, x, y, side, h);
                ctx.drawCenteredTextWithShadow(textRenderer, shown.title(), x + side / 2, y + h - 11, 0xFFFFFFFF);
            } else {
                ctx.drawCenteredTextWithShadow(textRenderer, "Passe o mouse", x + side / 2, y + h / 2, 0xFF8A82A0);
            }
        }
        if (search.getText().isEmpty() && !search.isFocused()) {
            ctx.drawText(textRenderer, "Buscar...", px + pw - 113, py + 14, 0xFF77708A, false);
        }
        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return super.mouseClicked(mx, my, button);
        for (int i = 0; i < SECTIONS.length; i++) {
            if (over(mx, my, px + 8, py + 30 + i * 21, 80, 19)) {
                if (i == 7) {
                    client.setScreen(new HudEditorScreen());
                    return true;
                }
                section = i;
                filter = 0;
                scroll = 0;
                return true;
            }
        }
        List<int[]> chips = chips();
        for (int i = 0; i < chips.size(); i++) {
            if (over(mx, my, chips.get(i)[0], chips.get(i)[1], chips.get(i)[2], 15)) {
                filter = i;
                scroll = 0;
                return true;
            }
        }
        List<Card> cards = cards();
        int cols = columns(), top = gridTop();
        for (int i = scroll * cols; i < Math.min(cards.size(), (scroll + visibleRows()) * cols); i++) {
            int x = px + 100 + (i % cols) * cardW(), y = top + (i / cols - scroll) * (cardH() + 4);
            int cw = cardW() - 4, ch = cardH();
            if (!over(mx, my, x, y, cw, ch)) continue;
            Card card = cards.get(i);
            if (card.gear() != null && over(mx, my, x + cw - 18, y + ch - 16, 15, 14)) card.gear().run();
            else card.click().run();
            EmoteConfig.get().save();
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        scroll = Math.max(0, scroll - (int) Math.signum(amount));
        return true;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
