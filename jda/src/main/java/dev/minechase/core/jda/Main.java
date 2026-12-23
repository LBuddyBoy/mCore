package dev.minechase.core.jda;

import java.io.IOException;
import java.nio.file.Path;

public class Main {

    public static void main(String[] args) throws IOException {
        BotConfig config = new BotConfig(Path.of(System.getProperty("user.dir")));

        if (config.getString("discord.token").isBlank()) {
            System.out.println("The bot needs a token. Fill in \"discord.token\" in " + config.getFile() + " and start it again.");
            return;
        }

        new CoreBot(config);
    }

}
