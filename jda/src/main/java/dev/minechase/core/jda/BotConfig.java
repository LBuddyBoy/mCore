package dev.minechase.core.jda;

import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * The bot's config.yml, in the folder it is started from. Made with default values the first time.
 */
public class BotConfig {

    private static final String FILE_NAME = "config.yml";

    private final Path file;
    private final Map<String, Object> values;

    public BotConfig(Path folder) throws IOException {
        this.file = folder.resolve(FILE_NAME);

        if (Files.notExists(this.file)) {
            try (InputStream defaults = BotConfig.class.getClassLoader().getResourceAsStream(FILE_NAME)) {
                Files.copy(defaults, this.file);
            }
        }

        this.values = new Yaml().load(Files.readString(this.file));
    }

    /**
     * @return the full path of the file, to show to whoever has to edit it
     */
    public Path getFile() {
        return this.file.toAbsolutePath();
    }

    public String getString(String path) {
        return String.valueOf(this.get(path));
    }

    public int getInt(String path) {
        try {
            return Integer.parseInt(this.getString(path));
        } catch (NumberFormatException e) {
            throw new IllegalStateException("\"" + path + "\" in " + this.getFile() + " has to be a number.");
        }
    }

    public boolean getBoolean(String path) {
        return Boolean.parseBoolean(this.getString(path));
    }

    private Object get(String path) {
        Object value = this.values;

        for (String key : path.split("\\.")) {
            value = value instanceof Map<?, ?> section ? section.get(key) : null;
        }

        if (value == null) throw new IllegalStateException("\"" + path + "\" is missing in " + this.getFile() + ".");

        return value;
    }

}
