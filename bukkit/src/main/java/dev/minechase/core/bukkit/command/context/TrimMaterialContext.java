package dev.minechase.core.bukkit.command.context;

import co.aikar.commands.BukkitCommandCompletionContext;
import co.aikar.commands.BukkitCommandExecutionContext;
import co.aikar.commands.InvalidCommandArgument;
import dev.lbuddyboy.commons.util.CC;
import dev.lbuddyboy.commons.util.command.CommonCommandContext;
import org.bukkit.Keyed;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.inventory.meta.trim.TrimMaterial;

import java.util.Collection;

public class TrimMaterialContext extends CommonCommandContext<TrimMaterial> {

    public TrimMaterialContext() {
        super("trimMaterials", TrimMaterial.class);
    }

    @Override
    public TrimMaterial getContext(BukkitCommandExecutionContext arg) throws InvalidCommandArgument {
        String source = arg.popFirstArg();

        for (TrimMaterial material : Registry.TRIM_MATERIAL) {
            if (material.getKey().getKey().equalsIgnoreCase(source)) {
                return material;
            }
        }

        throw new InvalidCommandArgument(CC.translate("&cThat trim material does not exist."));
    }

    @Override
    public Collection<String> getCompletions(BukkitCommandCompletionContext context) throws InvalidCommandArgument {
        return Registry.TRIM_MATERIAL.stream().map(Keyed::getKey).map(NamespacedKey::getKey).toList();
    }
}