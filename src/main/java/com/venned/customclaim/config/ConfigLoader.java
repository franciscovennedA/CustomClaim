package com.venned.customclaim.config;


import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

public class ConfigLoader {

    private final Path configDir;
    private final Path configPath;


    public ConfigLoader() {
        this.configDir = FabricLoader.getInstance()
                .getConfigDir()
                .resolve("CustomClaim");


        this.configPath = configDir.resolve("config.yml");


    }

    public void createConfigIfNotExists() {
        try {
            // root
            Files.createDirectories(configDir);


            copyResourceIfNotExists(
                    "CustomClaim/config.yml",
                    configPath
            );



        } catch (IOException e) {
            throw new RuntimeException("Failed to create config", e);
        }
    }

    private void copyResourceIfNotExists(String resourcePath, Path targetPath) throws IOException {
        if (Files.exists(targetPath)) return;
        try (InputStream in = openModResource(resourcePath)) {
            Files.copy(in, targetPath);
            System.out.println("[CustomHuntsFabric] Copied " + targetPath);
        }
    }

    private InputStream openModResource(String path) {
        return FabricLoader.getInstance()
                .getModContainer("customclaim")
                .orElseThrow(() -> new RuntimeException("Mod not found"))
                .findPath(path)
                .map(p -> {
                    try {
                        return Files.newInputStream(p);
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                })
                .orElseThrow(() -> new RuntimeException("Resource not found: " + path));
    }

    public Path getConfigPath() {
        return configPath;
    }

    public Path getConfigDir() {
        return configDir;
    }
}