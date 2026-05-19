package com.example.freddownloader;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public record AppConfig(String apiKey) {
    public static AppConfig load(Path path) throws IOException {
        if (!Files.isRegularFile(path)) {
            throw new IOException("Missing config file: " + path + ". Create it from config/fred.properties.example.");
        }

        Properties properties = new Properties();
        try (InputStream inputStream = Files.newInputStream(path)) {
            properties.load(inputStream);
        }

        String apiKey = properties.getProperty("fred.api.key", "").trim();
        if (!apiKey.matches("[A-Za-z0-9]{32}")) {
            throw new IOException("config/fred.properties must contain fred.api.key with a 32-character FRED API key.");
        }
        return new AppConfig(apiKey);
    }
}
