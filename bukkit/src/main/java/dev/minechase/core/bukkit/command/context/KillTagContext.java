package dev.minechase.core.bukkit.command.context;

import co.aikar.commands.BukkitCommandCompletionContext;
import co.aikar.commands.BukkitCommandExecutionContext;
import co.aikar.commands.InvalidCommandArgument;
import dev.lbuddyboy.commons.util.CC;
import dev.lbuddyboy.commons.util.command.CommonCommandContext;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.tag.model.KillTag;
import dev.minechase.core.api.tag.model.Tag;

import java.util.Collection;

public class KillTagContext extends CommonCommandContext<KillTag> {

    public KillTagContext() {
        super("killTags", KillTag.class);
    }

    @Override
    public KillTag getContext(BukkitCommandExecutionContext context) throws InvalidCommandArgument {
        String source = context.popFirstArg();
        KillTag tag = CoreAPI.getInstance().getKillTagHandler().getTag(source);

        if (tag != null) return tag;

        throw new InvalidCommandArgument(CC.translate("<blend:&4;&c>No kill tag with the name '" + source + "' exists.</>"));
    }

    @Override
    public Collection<String> getCompletions(BukkitCommandCompletionContext context) throws InvalidCommandArgument {
        return CoreAPI.getInstance().getKillTagHandler().getLocalTags().values().stream().map(KillTag::getName).toList();
    }

}
