package com.tico.emotes.client;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/** Troca a fonte do jogo inteiro criando um pacote de recursos "TicoFonte". */
public final class UniversalFont {
    private static final String ID = "file/TicoFonte";

    /** name = "" volta para a fonte do Minecraft. */
    public static void apply(String name) {
        MinecraftClient client = MinecraftClient.getInstance();
        Path pack = FabricLoader.getInstance().getGameDir().resolve("resourcepacks").resolve("TicoFonte");
        try {
            if (!name.isEmpty()) {
                Path fonts = pack.resolve("assets/ticoemotes/font");
                Path providers = pack.resolve("assets/minecraft/font");
                Files.createDirectories(fonts);
                Files.createDirectories(providers);
                Files.copy(CustomText.FOLDER.resolve(name), fonts.resolve("universal.ttf"), StandardCopyOption.REPLACE_EXISTING);
                Files.writeString(pack.resolve("pack.mcmeta"),
                        "{\"pack\":{\"pack_format\":15,\"description\":\"Fonte do TicoClient\"}}");
                Files.writeString(providers.resolve("default.json"),
                        "{\"providers\":[{\"type\":\"ttf\",\"file\":\"ticoemotes:universal.ttf\",\"size\":10.5,\"oversample\":4,\"shift\":[0,0]}]}");
            }
        } catch (IOException e) {
            return;
        }
        var manager = client.getResourcePackManager();
        manager.scanPacks();
        List<String> enabled = new ArrayList<>(manager.getEnabledNames());
        enabled.remove(ID);
        client.options.resourcePacks.remove(ID);
        if (!name.isEmpty()) {
            enabled.add(ID); // por último = prioridade mais alta
            client.options.resourcePacks.add(ID);
        }
        manager.setEnabledProfiles(enabled);
        client.options.write();

        EmoteConfig cfg = EmoteConfig.get();
        cfg.universalFont = name;
        cfg.fonts.values().forEach(s -> s.font = ""); // os textos do mod seguem a fonte do jogo
        cfg.save();
        client.reloadResources();
    }
}
