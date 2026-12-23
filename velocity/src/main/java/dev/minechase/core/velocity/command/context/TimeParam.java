package dev.minechase.core.velocity.command.context;

import co.aikar.commands.InvalidCommandArgument;
import co.aikar.commands.VelocityCommandExecutionContext;
import co.aikar.commands.contexts.ContextResolver;
import dev.lbuddyboy.commons.api.util.TimeDuration;
import dev.minechase.core.api.util.CoreDuration;
import net.md_5.bungee.api.ChatColor;

public class TimeParam implements ContextResolver<TimeDuration, VelocityCommandExecutionContext> {

    @Override
    public TimeDuration getContext(VelocityCommandExecutionContext arg) throws InvalidCommandArgument {
        String source = arg.popFirstArg();

        if (source == null) return new TimeDuration("perm");

        try {
            return new CoreDuration(source);
        } catch (IllegalArgumentException exception) {
            throw new InvalidCommandArgument(ChatColor.translateAlternateColorCodes('&', "&c" + exception.getMessage()));
        }
    }
}