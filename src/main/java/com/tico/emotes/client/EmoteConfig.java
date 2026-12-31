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

    private static EmoteConfig instance;

    public static EmoteConfig get() {
        if (instance == null) load();
        return instance;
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
        } catch (IOException | RuntimeException e) {
            instance = new EmoteConfig();
        }
    }
}
