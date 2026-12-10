package dev.minechase.core.rest.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.file.Files;

@Component
public class ConfigGenerator implements ApplicationRunner {

    @Override
    public void run(ApplicationArguments args) throws Exception {
        File configFile = new File("application.yml");

        if (!configFile.exists()) {
            System.out.println("[ConfigGenerator] application.yml not found, creating default one...");
            try (InputStream in = new ClassPathResource("application.yml").getInputStream()) {
                Files.copy(in, configFile.toPath());
            }
        } else {
            System.out.println("[ConfigGenerator] application.yml found, using existing config.");
        }
    }

}
