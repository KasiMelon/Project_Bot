package org.example.model.env;

import io.github.cdimascio.dotenv.Dotenv;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Paths;

public class EnvConfig {
    private static EnvConfig instance;

    private final String ApiWeather;
    private final String ApiTelegram;

    private EnvConfig() {
        String envDir = "./";

        try {
            String jarDir = new File(EnvConfig.class.getProtectionDomain()
                    .getCodeSource()
                    .getLocation()
                    .toURI())
                    .getParent();

            if (jarDir != null && Files.exists(Paths.get(jarDir, ".env"))) {
                envDir = jarDir;
            }
        } catch (Exception e) {
            System.err.println("Не удалось определить папку запуска JAR: " + e.getMessage());
        }

        Dotenv dotenv = Dotenv.configure()
                .directory(envDir)
                .ignoreIfMissing()
                .load();

        this.ApiWeather = dotenv.get("ApiWeather");
        this.ApiTelegram = dotenv.get("TELEGRAM_BOT_TOKEN");
    }


    public static synchronized EnvConfig getInstance() {
        if (instance == null) {
            instance = new EnvConfig();
        }
        return instance;
    }

    public String getApiWeather() {
        return ApiWeather;
    }

    public String getApiTelegram() {
        return ApiTelegram;
    }
}

