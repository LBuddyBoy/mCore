package dev.minechase.core.bukkit.command.context;

import co.aikar.commands.BukkitCommandCompletionContext;
import co.aikar.commands.BukkitCommandExecutionContext;
import co.aikar.commands.InvalidCommandArgument;
import dev.lbuddyboy.commons.api.util.TimeDuration;
import dev.lbuddyboy.commons.util.CC;
import dev.lbuddyboy.commons.util.command.CommonCommandContext;
import dev.minechase.core.api.util.CoreDuration;

import java.util.Arrays;
import java.util.Collection;

public class TimeDurationContext extends CommonCommandContext<TimeDuration> {

    public TimeDurationContext() {
        super("durations", TimeDuration.class);
    }

    @Override
    public TimeDuration getContext(BukkitCommandExecutionContext arg) throws InvalidCommandArgument {
        String source = arg.popFirstArg();

        if (source == null) return new TimeDuration("perm");

        try {
            return new CoreDuration(source);
        } catch (IllegalArgumentException exception) {
            throw new InvalidCommandArgument(CC.translate("&c" + exception.getMessage()));
        }
    }

    @Override
    public Collection<String> getCompletions(BukkitCommandCompletionContext context) throws InvalidCommandArgument {
        return Arrays.asList("7d", "14d", "30d", "perm");
    }
}