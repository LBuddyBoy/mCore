package dev.minechase.core.bukkit.npc.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.Pose;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;

/**
 * Visual settings of an NPC (pose, glow, scale, skin layers, hologram height).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class NPCLooks {

    public static final double MIN_SCALE = 0.1D, MAX_SCALE = 5.0D;

    private NPCPose pose = NPCPose.STANDING;
    private boolean glowing = false;
    private GlowColor glowColor = GlowColor.WHITE;
    private double scale = 1.0D;
    private boolean skinLayers = true;
    private double hologramHeight = 0.0D;

    public NPCLooks copy() {
        return new NPCLooks(this.pose, this.glowing, this.glowColor, this.scale, this.skinLayers, this.hologramHeight);
    }

    public void setScale(double scale) {
        this.scale = Math.max(MIN_SCALE, Math.min(MAX_SCALE, Math.round(scale * 100.0D) / 100.0D));
    }

    public void setHologramHeight(double hologramHeight) {
        this.hologramHeight = Math.round(hologramHeight * 100.0D) / 100.0D;
    }

    public void save(ConfigurationSection section) {
        section.set("pose", this.pose.name());
        section.set("glowing", this.glowing);
        section.set("glowColor", this.glowColor.name());
        section.set("scale", this.scale);
        section.set("skinLayers", this.skinLayers);
        section.set("hologramHeight", this.hologramHeight);
    }

    public static NPCLooks load(ConfigurationSection section) {
        NPCLooks looks = new NPCLooks();

        if (section == null) return looks;

        looks.pose = parse(NPCPose.class, section.getString("pose"), NPCPose.STANDING);
        looks.glowing = section.getBoolean("glowing", false);
        looks.glowColor = parse(GlowColor.class, section.getString("glowColor"), GlowColor.WHITE);
        looks.setScale(section.getDouble("scale", 1.0D));
        looks.skinLayers = section.getBoolean("skinLayers", true);
        looks.hologramHeight = section.getDouble("hologramHeight", 0.0D);

        return looks;
    }

    private static <T extends Enum<T>> T parse(Class<T> type, String name, T fallback) {
        if (name == null) return fallback;

        try {
            return Enum.valueOf(type, name);
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }

    @Getter
    @AllArgsConstructor
    public enum NPCPose {
        STANDING("Standing", Pose.STANDING),
        CROUCHING("Crouching", Pose.CROUCHING),
        SWIMMING("Swimming", Pose.SWIMMING),
        SLEEPING("Sleeping", Pose.SLEEPING);

        private final String displayName;
        private final Pose pose;

        public NPCPose next() {
            return values()[(this.ordinal() + 1) % values().length];
        }
    }

    @Getter
    @AllArgsConstructor
    public enum GlowColor {
        WHITE("&f", ChatFormatting.WHITE, Material.WHITE_WOOL),
        GRAY("&7", ChatFormatting.GRAY, Material.LIGHT_GRAY_WOOL),
        DARK_GRAY("&8", ChatFormatting.DARK_GRAY, Material.GRAY_WOOL),
        BLACK("&0", ChatFormatting.BLACK, Material.BLACK_WOOL),
        RED("&c", ChatFormatting.RED, Material.RED_WOOL),
        DARK_RED("&4", ChatFormatting.DARK_RED, Material.RED_TERRACOTTA),
        GOLD("&6", ChatFormatting.GOLD, Material.ORANGE_WOOL),
        YELLOW("&e", ChatFormatting.YELLOW, Material.YELLOW_WOOL),
        GREEN("&a", ChatFormatting.GREEN, Material.LIME_WOOL),
        DARK_GREEN("&2", ChatFormatting.DARK_GREEN, Material.GREEN_WOOL),
        AQUA("&b", ChatFormatting.AQUA, Material.LIGHT_BLUE_WOOL),
        DARK_AQUA("&3", ChatFormatting.DARK_AQUA, Material.CYAN_WOOL),
        BLUE("&9", ChatFormatting.BLUE, Material.BLUE_WOOL),
        DARK_BLUE("&1", ChatFormatting.DARK_BLUE, Material.BLUE_TERRACOTTA),
        LIGHT_PURPLE("&d", ChatFormatting.LIGHT_PURPLE, Material.MAGENTA_WOOL),
        DARK_PURPLE("&5", ChatFormatting.DARK_PURPLE, Material.PURPLE_WOOL);

        private final String colorCode;
        private final ChatFormatting formatting;
        private final Material icon;

        public String getDisplayName() {
            String[] words = this.name().toLowerCase().split("_");
            StringBuilder builder = new StringBuilder();

            for (String word : words) {
                if (!builder.isEmpty()) builder.append(' ');
                builder.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
            }

            return builder.toString();
        }

        public GlowColor next() {
            return values()[(this.ordinal() + 1) % values().length];
        }
    }

}
