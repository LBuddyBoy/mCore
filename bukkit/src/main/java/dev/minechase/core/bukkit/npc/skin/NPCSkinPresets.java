package dev.minechase.core.bukkit.npc.skin;

import dev.lbuddyboy.commons.util.Config;
import dev.minechase.core.bukkit.CorePlugin;
import dev.minechase.core.bukkit.npc.util.NPCSkinUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.bukkit.configuration.ConfigurationSection;

import java.util.*;
import java.util.concurrent.CompletableFuture;

/**
 * Skin presets for the NPC editor, stored in plugins/mCore/npc-skins.yml.
 */
public class NPCSkinPresets {

    private final Config config;
    private final Map<String, Preset> presets = new LinkedHashMap<>();

    public NPCSkinPresets() {
        this.config = new Config(CorePlugin.getInstance(), "npc-skins");
        this.reload();
    }

    public void reload() {
        this.presets.clear();

        ConfigurationSection section = this.config.getConfigurationSection("presets");
        if (section == null) return;

        for (String id : section.getKeys(false)) {
            ConfigurationSection preset = section.getConfigurationSection(id);
            if (preset == null) continue;

            this.presets.put(id, new Preset(
                    id,
                    preset.getString("displayName", id),
                    preset.getString("mineskin", ""),
                    preset.getString("texture", ""),
                    preset.getString("signature", "")
            ));
        }
    }

    public Collection<Preset> getPresets() {
        return Collections.unmodifiableCollection(this.presets.values());
    }

    public boolean exists(String id) {
        return this.presets.containsKey(id.toLowerCase());
    }

    public void add(String displayName, String texture, String signature) {
        String id = toId(displayName);

        this.presets.put(id, new Preset(id, displayName, "", texture, signature));
        this.save(this.presets.get(id));
    }

    public void remove(Preset preset) {
        this.presets.remove(preset.getId());
        this.config.set("presets." + preset.getId(), null);
        this.config.save();
    }

    public static String toId(String displayName) {
        return displayName.toLowerCase().replaceAll("[^a-z0-9_-]", "_");
    }

    /**
     * Resolves the preset's texture + signature, fetching it from mineskin (and caching it) if needed.
     */
    public CompletableFuture<Preset> resolve(Preset preset) {
        if (preset.isResolved() || preset.getMineskin().isEmpty()) return CompletableFuture.completedFuture(preset);

        return NPCSkinUtil.fetchMineSkin(preset.getMineskin()).thenApply(skin -> {
            preset.texture = skin[0];
            preset.signature = skin[1];
            this.save(preset);
            return preset;
        });
    }

    private void save(Preset preset) {
        String path = "presets." + preset.getId();

        this.config.set(path + ".displayName", preset.getDisplayName());
        this.config.set(path + ".mineskin", preset.getMineskin().isEmpty() ? null : preset.getMineskin());
        this.config.set(path + ".texture", preset.getTexture().isEmpty() ? null : preset.getTexture());
        this.config.set(path + ".signature", preset.getSignature().isEmpty() ? null : preset.getSignature());
        this.config.save();
    }

    @Getter
    @AllArgsConstructor
    public static class Preset {
        private final String id;
        private final String displayName;
        private final String mineskin;
        private String texture;
        private String signature;

        public boolean isResolved() {
            return !this.texture.isEmpty() && !this.signature.isEmpty();
        }
    }

}
