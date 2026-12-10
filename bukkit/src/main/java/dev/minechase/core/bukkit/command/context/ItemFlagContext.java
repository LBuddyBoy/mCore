package dev.minechase.core.bukkit.command.context;

import co.aikar.commands.BukkitCommandCompletionContext;
import co.aikar.commands.BukkitCommandExecutionContext;
import co.aikar.commands.InvalidCommandArgument;
import dev.lbuddyboy.commons.util.CC;
import dev.lbuddyboy.commons.util.command.CommonCommandContext;
import org.bukkit.inventory.ItemFlag;

import java.util.Arrays;
import java.util.Collection;

public class ItemFlagContext extends CommonCommandContext<ItemFlag> {

    public ItemFlagContext() {
        super("itemFlags", ItemFlag.class
        );
    }

    @Override
    public ItemFlag getContext(BukkitCommandExecutionContext arg) throws InvalidCommandArgument {
        String source = arg.popFirstArg();

        for (ItemFlag flag : ItemFlag.values()) {
            if (flag.name().equalsIgnoreCase(source)) {
                return flag;
            }
        }

        throw new InvalidCommandArgument(CC.translate("&cThat item flag does not exist."));
    }

    @Override
    public Collection<String> getCompletions(BukkitCommandCompletionContext context) throws InvalidCommandArgument {
        return Arrays.stream(ItemFlag.values()).map(Enum::name).toList();
    }
}