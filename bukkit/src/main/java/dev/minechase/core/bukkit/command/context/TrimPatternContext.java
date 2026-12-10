package dev.minechase.core.bukkit.command.context;

import co.aikar.commands.BukkitCommandCompletionContext;
import co.aikar.commands.BukkitCommandExecutionContext;
import co.aikar.commands.InvalidCommandArgument;
import dev.lbuddyboy.commons.util.CC;
import dev.lbuddyboy.commons.util.command.CommonCommandContext;
import org.bukkit.Keyed;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.inventory.meta.trim.TrimPattern;

import java.util.Collection;

public class TrimPatternContext extends CommonCommandContext<TrimPattern> {

    public TrimPatternContext() {
        super("trimPatterns", TrimPattern.class);
    }

    @Override
    public TrimPattern getContext(BukkitCommandExecutionContext arg) throws InvalidCommandArgument {
        String source = arg.popFirstArg();

        for (TrimPattern pattern : Registry.TRIM_PATTERN) {
            if (pattern.getKey().getKey().equalsIgnoreCase(source)) {
                return pattern;
            }
        }

        throw new InvalidCommandArgument(CC.translate("&cThat trim pattern does not exist."));
    }

    @Override
    public Collection<String> getCompletions(BukkitCommandCompletionContext context) throws InvalidCommandArgument {
        return Registry.TRIM_PATTERN.stream().map(Keyed::getKey).map(NamespacedKey::getKey).toList();
    }
}