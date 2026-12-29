package com.charlie.ai.llm;


import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class Models {

    private static String baseUrl;
    private static String apiKey;
    private static String modelName;

    static {
        load();
    }

    private static void load() {
        Properties properties = new Properties();
        Path conf = Path.of("config.properties");
        try (InputStream in = Files.newInputStream(conf)) {
            properties.load(in);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        baseUrl = properties.getProperty("base-url");
        apiKey = properties.getProperty("api-key");
        modelName = properties.getProperty("model");
    }

    public static OpenAiChatModel openAiOrNull() {
        if (apiKey == null || apiKey.isBlank()) return null;
        return new OpenAiChatModel(baseUrl, apiKey, modelName);
    }
}