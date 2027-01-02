package com.tico.emotes.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/** Desenha texto com fontes TTF/OTF do usuário (via Java) ou com a fonte do Minecraft. */
public final class CustomText {
    public static final Path FOLDER = FabricLoader.getInstance().getConfigDir().resolve("ticoemotes").resolve("fonts");
    private static final int RES = 36; // pixels da imagem para 9 pixels de interface
    private static final int PAD = 5;

    public record Image(Identifier fill, Identifier outline, int width, int height) {}

    private static final Map<String, Font> FONTS = new HashMap<>();
    private static int counter;
    private static final Map<String, Image> CACHE = new LinkedHashMap<>(64, .75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Image> eldest) {
            if (size() <= 160) return false;
            var textures = MinecraftClient.getInstance().getTextureManager();
            textures.destroyTexture(eldest.getValue().fill());
            textures.destroyTexture(eldest.getValue().outline());
            return true;
        }
    };

    private static final String[] BUNDLED = {"Anton.ttf", "Archivo-Black.ttf", "Anonymous-Pro.ttf", "Cardo.ttf", "Comic-Relief.ttf", "Montserrat.ttf", "Inter.otf"};

    /** Copia as fontes que vêm no mod, uma vez só (se você apagar, não voltam). */
    private static void installBundled() throws IOException {
        Path marker = FOLDER.resolve(".instaladas");
        if (Files.exists(marker)) return;
        for (String name : BUNDLED) {
            try (var in = CustomText.class.getResourceAsStream("/assets/ticoemotes/fontes/" + name)) {
                if (in != null && !Files.exists(FOLDER.resolve(name))) Files.copy(in, FOLDER.resolve(name));
            }
        }
        Files.writeString(marker, "ok");
    }

    public static List<String> library() {
        try {
            Files.createDirectories(FOLDER);
            installBundled();
            try (Stream<Path> files = Files.list(FOLDER)) {
                return files.map(p -> p.getFileName().toString())
                        .filter(n -> n.toLowerCase().endsWith(".ttf") || n.toLowerCase().endsWith(".otf"))
                        .sorted().toList();
            }
        } catch (IOException e) {
            return new ArrayList<>();
        }
    }

    /** @return mensagem para mostrar na tela. */
    public static String importFile(Path source) {
        String name = source.getFileName().toString();
        String lower = name.toLowerCase();
        if (!lower.endsWith(".ttf") && !lower.endsWith(".otf")) return "Use um arquivo .ttf ou .otf";
        try {
            Font.createFont(Font.TRUETYPE_FONT, source.toFile()); // valida antes de copiar
            Files.createDirectories(FOLDER);
            Files.copy(source, FOLDER.resolve(name), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            FONTS.remove(name);
            return "Importada: " + name;
        } catch (Exception e) {
            return "Não consegui abrir essa fonte";
        }
    }

    public static void delete(String name) {
        try {
            Files.deleteIfExists(FOLDER.resolve(name));
        } catch (IOException ignored) {
            // Se o arquivo estiver em uso, ele continua na lista.
        }
        FONTS.remove(name);
        EmoteConfig.get().fonts.values().forEach(s -> {
            if (s.font.equals(name)) s.font = "";
        });
    }

    private static Font font(String name) {
        if (name.isEmpty()) return null;
        if (!FONTS.containsKey(name)) {
            Font loaded = null;
            try {
                loaded = Font.createFont(Font.TRUETYPE_FONT, FOLDER.resolve(name).toFile());
            } catch (Exception ignored) {
                // Arquivo removido ou inválido: usa a fonte do Minecraft.
            }
            FONTS.put(name, loaded);
        }
        return FONTS.get(name);
    }

    private static Image image(Font base, String text, FontStyle s) {
        String key = s.font + "|" + s.bold + s.italic + "|" + s.spacing + "|" + text;
        Image cached = CACHE.get(key);
        if (cached != null) return cached;

        Font font = base.deriveFont((s.bold ? Font.BOLD : Font.PLAIN) | (s.italic ? Font.ITALIC : Font.PLAIN), RES * .8f);
        FontRenderContext frc = new FontRenderContext(null, true, true);
        List<Shape> shapes = new ArrayList<>();
        float x = PAD;
        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            GlyphVector glyph = font.createGlyphVector(frc, new String(Character.toChars(cp)));
            shapes.add(glyph.getOutline(x, PAD + RES * .75f));
            x += glyph.getGlyphMetrics(0).getAdvanceX() + s.spacing * 4;
            i += Character.charCount(cp);
        }
        int width = Math.max(1, Math.min(2048, (int) Math.ceil(x) + PAD + 4)), height = RES + PAD * 2;
        String id = "font/" + counter++;
        Image image = new Image(upload(id + "f", shapes, width, height, false),
                upload(id + "o", shapes, width, height, true), width, height);
        CACHE.put(key, image);
        return image;
    }

    private static Identifier upload(String path, List<Shape> shapes, int width, int height, boolean outline) {
        BufferedImage canvas = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = canvas.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(7, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (Shape shape : shapes) {
            if (outline) g.draw(shape);
            g.fill(shape);
        }
        g.dispose();
        NativeImage nativeImage = new NativeImage(width, height, false);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                nativeImage.setColor(x, y, canvas.getRGB(x, y) & 0xFF000000 | 0xFFFFFF);
            }
        }
        Identifier id = new Identifier("ticoemotes", path);
        NativeImageBackedTexture texture = new NativeImageBackedTexture(nativeImage);
        MinecraftClient.getInstance().getTextureManager().registerTexture(id, texture);
        texture.setFilter(true, false);
        return id;
    }

    /** Imagem pronta para o nickname; null quando o elemento usa a fonte do Minecraft. */
    public static Image worldImage(String text, FontStyle s) {
        Font font = font(s.font);
        return font == null || text.isEmpty() ? null : image(font, text, s);
    }

    /** Cor no ponto f (0 a 1) do texto. */
    public static int color(FontStyle s, float f) {
        float t = (System.currentTimeMillis() % 3000) / 3000f;
        if (s.animate && !s.gradient) return Color.HSBtoRGB(t + f * .4f, .75f, 1f) & 0xFFFFFF;
        if (!s.gradient) return s.color1;
        float m = s.animate ? Math.abs(((f + t * 2) % 2) - 1) : f;
        int r = (int) ((s.color1 >> 16 & 255) * (1 - m) + (s.color2 >> 16 & 255) * m);
        int g = (int) ((s.color1 >> 8 & 255) * (1 - m) + (s.color2 >> 8 & 255) * m);
        int b = (int) ((s.color1 & 255) * (1 - m) + (s.color2 & 255) * m);
        return r << 16 | g << 8 | b;
    }

    public static float height(FontStyle s) {
        return 10 * s.size;
    }

    public static float width(String text, FontStyle s) {
        Font font = font(s.font);
        if (font != null) {
            Image img = image(font, text, s);
            return (img.width() - PAD * 2) / 4f * s.size;
        }
        float w = 0;
        for (int i = 0; i < text.length(); i++) {
            w += MinecraftClient.getInstance().textRenderer.getWidth(vanilla(text.charAt(i), s)) + s.spacing;
        }
        return w * s.size;
    }

    /** x é a borda esquerda, o centro ou a borda direita, conforme o alinhamento. */
    public static void draw(DrawContext ctx, String text, float x, float y, FontStyle s) {
        if (text.isEmpty()) return;
        float width = width(text, s);
        if (s.align == 1) x -= width / 2;
        if (s.align == 2) x -= width;
        int alpha = Math.max(8, (int) (s.alpha * 255));
        if (s.glow) {
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4;
                layer(ctx, text, x + (float) Math.cos(a) * 1.6f * s.size, y + (float) Math.sin(a) * 1.6f * s.size,
                        s, -1, alpha / 7, false);
            }
        }
        if (s.shadow) layer(ctx, text, x + s.size, y + s.size, s, 0x000000, alpha / 2, false);
        if (s.outline) layer(ctx, text, x, y, s, s.outlineColor, alpha, true);
        layer(ctx, text, x, y, s, -1, alpha, false);
    }

    public static void left(DrawContext ctx, String text, float x, float y, int element) {
        FontStyle s = FontStyle.of(element);
        float shift = s.align == 0 ? 0 : s.align == 1 ? width(text, s) / 2 : width(text, s);
        draw(ctx, text, x + shift, y, s);
    }

    public static void centered(DrawContext ctx, String text, float x, float y, int element) {
        FontStyle s = FontStyle.of(element);
        float w = width(text, s);
        float left = s.align == 1 ? x : s.align == 2 ? x + w / 2 : x - w / 2;
        draw(ctx, text, left, y, s);
    }

    private static Text vanilla(char c, FontStyle s) {
        var text = Text.literal(String.valueOf(c));
        if (s.bold) text.formatted(Formatting.BOLD);
        if (s.italic) text.formatted(Formatting.ITALIC);
        return text;
    }

    /** solid = -1 usa as cores do estilo. */
    private static void layer(DrawContext ctx, String text, float x, float y, FontStyle s, int solid, int alpha,
                              boolean outline) {
        if (alpha < 5) return;
        Font font = font(s.font);
        if (font == null) {
            var renderer = MinecraftClient.getInstance().textRenderer;
            ctx.getMatrices().push();
            ctx.getMatrices().translate(x, y, 0);
            ctx.getMatrices().scale(s.size, s.size, 1);
            float cursor = 0;
            for (int i = 0; i < text.length(); i++) {
                Text letter = vanilla(text.charAt(i), s);
                int rgb = solid >= 0 ? solid : color(s, (float) i / Math.max(1, text.length() - 1));
                if (outline) {
                    for (int o = 0; o < 4; o++) {
                        ctx.getMatrices().push();
                        ctx.getMatrices().translate(o == 0 ? 1 : o == 1 ? -1 : 0, o == 2 ? 1 : o == 3 ? -1 : 0, 0);
                        ctx.drawText(renderer, letter, (int) cursor, 0, alpha << 24 | rgb, false);
                        ctx.getMatrices().pop();
                    }
                } else {
                    ctx.drawText(renderer, letter, (int) cursor, 0, alpha << 24 | rgb, false);
                }
                cursor += renderer.getWidth(letter) + s.spacing;
            }
            ctx.getMatrices().pop();
            return;
        }
        Image img = image(font, text, s);
        ctx.draw(); // desenha o que estava pendente antes
        float k = s.size / 4f;
        float left = x - PAD * k, top = y - PAD * k, w = img.width() * k, h = img.height() * k;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShader(GameRenderer::getPositionColorTexProgram);
        RenderSystem.setShaderTexture(0, outline ? img.outline() : img.fill());
        Matrix4f m = ctx.getMatrices().peek().getPositionMatrix();
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR_TEXTURE);
        int strips = 12;
        for (int i = 0; i < strips; i++) {
            float u0 = (float) i / strips, u1 = (float) (i + 1) / strips;
            int c0 = solid >= 0 ? solid : color(s, u0), c1 = solid >= 0 ? solid : color(s, u1);
            vertex(buffer, m, left + w * u0, top, c0, alpha, u0, 0);
            vertex(buffer, m, left + w * u0, top + h, c0, alpha, u0, 1);
            vertex(buffer, m, left + w * u1, top + h, c1, alpha, u1, 1);
            vertex(buffer, m, left + w * u1, top, c1, alpha, u1, 0);
        }
        BufferRenderer.drawWithGlobalProgram(buffer.end());
    }

    private static void vertex(BufferBuilder b, Matrix4f m, float x, float y, int c, int a, float u, float v) {
        b.vertex(m, x, y, 0).color(c >> 16 & 255, c >> 8 & 255, c & 255, a).texture(u, v).next();
    }
}
