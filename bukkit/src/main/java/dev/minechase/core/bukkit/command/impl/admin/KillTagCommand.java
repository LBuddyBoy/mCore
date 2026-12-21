package dev.minechase.core.bukkit.command.impl.admin;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.*;
import dev.lbuddyboy.commons.api.util.StringUtils;
import dev.lbuddyboy.commons.util.CC;
import dev.minechase.core.api.api.MultiScope;
import dev.minechase.core.api.tag.model.KillTag;
import dev.minechase.core.api.tag.model.Tag;
import dev.minechase.core.api.tag.packet.TagDeletePacket;
import dev.minechase.core.api.tag.packet.TagUpdatePacket;
import dev.minechase.core.bukkit.CorePlugin;
import dev.minechase.core.bukkit.menu.ViewKillTagsMenu;
import dev.minechase.core.bukkit.menu.ViewTagsMenu;
import dev.minechase.core.bukkit.util.BackendCommandUtil;
import dev.minechase.core.bukkit.util.CommandUtil;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

@CommandAlias("killtags|killtag")
public class KillTagCommand extends BaseCommand {

    @Default
    public void def(Player sender) {
        new ViewKillTagsMenu().openMenu(sender);
    }

    @Subcommand("create")
    @CommandPermission("core.command.tag")
    @CommandCompletion("<name>")
    public void create(CommandSender sender, @Name("name") String name) {
        if (CorePlugin.getInstance().getKillTagHandler().getLocalTag(name) != null) {
            sender.sendMessage(CC.translate("<blend:&4;&c>A tag with the name '" + name + "' already exists.</>"));
            return;
        }

        String senderName = CommandUtil.getSenderName(sender);
        KillTag tag = new KillTag(name);

        BackendCommandUtil.announceWhenSaved(sender, CorePlugin.getInstance().getKillTagHandler().pushUpdate(tag), "save", "the '" + tag.getName() + "' kill tag", "KillTag Error",
                CC.translate(
                        "<blend:&3;&b>[KillTag Handler]</>&a " + senderName + " created the '" + tag.getName() + "' tag!"
                ), null);
    }

    @Subcommand("delete")
    @CommandPermission("core.command.tag")
    @CommandCompletion("@tags")
    public void delete(CommandSender sender, @Name("tag") KillTag tag) {
        String senderName = CommandUtil.getSenderName(sender);

        BackendCommandUtil.announceWhenSaved(sender, CorePlugin.getInstance().getKillTagHandler().pushDelete(tag), "delete", "the '" + tag.getName() + "' kill tag", "KillTag Error",
                CC.translate(
                        "<blend:&3;&b>[KillTag Handler]</>&a " + senderName + " deleted the '" + tag.getName() + "' tag!"
                ), null);
    }

    @Subcommand("name")
    @CommandPermission("core.command.tag")
    @CommandCompletion("@tags <name>")
    public void name(CommandSender sender, @Name("tag") KillTag tag, @Name("name") String name) {
        String senderName = CommandUtil.getSenderName(sender);

        tag.setName(name);

        BackendCommandUtil.announceWhenSaved(sender, CorePlugin.getInstance().getKillTagHandler().pushUpdate(tag), "save", "the '" + tag.getName() + "' kill tag", "KillTag Error",
                CC.translate(
                        "<blend:&3;&b>[KillTag Handler]</>&a " + senderName + " updated the '" + tag.getName() + "' tag name! &7(&b" + name + "&7)"
                ), null);
    }

    @Subcommand("displayname")
    @CommandPermission("core.command.tag")
    @CommandCompletion("@tags <display>")
    public void display(CommandSender sender, @Name("tag") KillTag tag, @Name("displayName") String displayName) {
        String senderName = CommandUtil.getSenderName(sender);

        tag.setDisplayName(displayName);

        BackendCommandUtil.announceWhenSaved(sender, CorePlugin.getInstance().getKillTagHandler().pushUpdate(tag), "save", "the '" + tag.getName() + "' kill tag", "KillTag Error",
                CC.translate(
                        "<blend:&3;&b>[KillTag Handler]</>&a " + senderName + " updated the '" + tag.getName() + "' tag display! &7(" + displayName + "&7)"
                ), null);
    }

    @Subcommand("text")
    @CommandPermission("core.command.tag")
    @CommandCompletion("@tags <display>")
    public void text(CommandSender sender, @Name("tag") KillTag tag, @Name("suffix") String suffix) {
        String senderName = CommandUtil.getSenderName(sender);

        tag.setSuffix(suffix);

        BackendCommandUtil.announceWhenSaved(sender, CorePlugin.getInstance().getKillTagHandler().pushUpdate(tag), "save", "the '" + tag.getName() + "' kill tag", "KillTag Error",
                CC.translate(
                        "<blend:&3;&b>[KillTag Handler]</>&a " + senderName + " updated the '" + tag.getName() + "' tag suffix! &7(" + suffix + "&7)"
                ), null);
    }

    @Subcommand("weight")
    @CommandPermission("core.command.tag")
    @CommandCompletion("@tags <weight>")
    public void weight(CommandSender sender, @Name("tag") KillTag tag, @Name("weight") int weight) {
        String senderName = CommandUtil.getSenderName(sender);

        tag.setWeight(weight);

        BackendCommandUtil.announceWhenSaved(sender, CorePlugin.getInstance().getKillTagHandler().pushUpdate(tag), "save", "the '" + tag.getName() + "' kill tag", "KillTag Error",
                CC.translate(
                        "<blend:&3;&b>[KillTag Handler]</>&a " + senderName + " updated the '" + tag.getName() + "' tag weight! &7(&b" + weight + "&7)"
                ), null);
    }

    @Subcommand("scope set")
    @CommandCompletion("@tags @scopes")
    @CommandPermission("core.command.tag")
    public void scopeSet(CommandSender sender, @Name("tag") KillTag tag, @Name("scope") MultiScope scope) {
        String senderName = CommandUtil.getSenderName(sender);

        tag.getScopes().clear();
        tag.getScopes().addAll(scope.getScopes());

        BackendCommandUtil.announceWhenSaved(sender, CorePlugin.getInstance().getKillTagHandler().pushUpdate(tag), "save", "the '" + tag.getName() + "' kill tag", "KillTag Error",
                CC.translate(
                        "<blend:&3;&b>[KillTag Handler]</>&a " + senderName + " updated the '" + tag.getName() + "' tag scopes! &7(&d" + StringUtils.join(scope.getScopes(), ", ") + "&7)"
                ), null);
    }

}
