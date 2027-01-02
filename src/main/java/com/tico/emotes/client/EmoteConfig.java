package com.tico.emotes.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** config/ticoemotes.json */
public class EmoteConfig {
    public float volume = 1.0f;
    public boolean thirdPerson = true;
    public String sky = "NORMAL";
    public String universalFont = "";
    public java.util.Map<String, float[]> hudPos = new java.util.HashMap<>();
    public int accent = 0x7C3AED, background = 0x100B1E;
    public float menuAlpha = 0.95f;
    public boolean compact = false, animations = true;
    public boolean optBackground, optWeather;
    public int optMobs, optItems, optDecor, optBlocks, optParticles;
    public java.util.Map<String, FontStyle> fonts = new java.util.HashMap<>();
    public java.util.Map<String, ItemStyle> styles = new java.util.HashMap<>();
    public java.util.Map<String, String> presets = new java.util.HashMap<>();
    public java.util.Map<String, TrailStyle> trails = new java.util.HashMap<>();
    public int trail = 0, aura = 0, hit = 0, kill = 0;
    public int hud = 0;
    public int quality = 2;
    public int wings = 0, hat = 0, cape = 0, pet = 0;
    public boolean showCosmetics = true, showOthers = true;
    public int hand = 0, swing = 0, ghost = 0, aura3d = 0, walk = 0;

    private static EmoteConfig instance;

    public static EmoteConfig get() {
        if (instance == null) load();
        return instance;
    }

    public void save() {
        try {
            Files.writeString(FabricLoader.getInstance().getConfigDir().resolve("ticoemotes.json"),
                    new GsonBuilder().setPrettyPrinting().create().toJson(this));
        } catch (IOException ignored) {
            // A escolha continua valendo até fechar o jogo.
        }
    }

    private static void load() {
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        Path file = FabricLoader.getInstance().getConfigDir().resolve("ticoemotes.json");
        try {
            if (Files.exists(file)) {
                instance = gson.fromJson(Files.readString(file), EmoteConfig.class);
            }
            if (instance == null) {
                instance = new EmoteConfig();
                Files.writeString(file, gson.toJson(instance));
            }
            if (instance.trails == null) instance.trails = new java.util.HashMap<>();
            if (instance.trail >= Pvp.TRAILS.length) instance.trail = 0;
            if (instance.styles == null) instance.styles = new java.util.HashMap<>();
            if (instance.presets == null) instance.presets = new java.util.HashMap<>();
            if (instance.fonts == null) instance.fonts = new java.util.HashMap<>();
            if (instance.hudPos == null) instance.hudPos = new java.util.HashMap<>();
            if (instance.universalFont == null) instance.universalFont = "";
            instance.quality = Math.max(1, Math.min(3, instance.quality));
        } catch (IOException | RuntimeException e) {
            instance = new EmoteConfig();
        }
    }
}
