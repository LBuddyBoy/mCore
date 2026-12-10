package dev.minechase.core.bukkit.command.impl;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.Default;
import dev.lbuddyboy.commons.util.CC;
import org.bukkit.entity.Player;

@CommandAlias("vote|votes|voting")
public class VoteCommand extends BaseCommand {

    @Default
    public void def(Player sender) {
        sender.sendMessage(CC.translate(" "));
        sender.sendMessage(CC.translate("<blend:&2;&a>SERVER VOTING</>"));
        sender.sendMessage(CC.translate("&7&oVoting is greatly appreciate and rewarded"));
        sender.sendMessage(CC.translate(" "));
        sender.sendMessage(CC.translate("&a#1) &fhttps://minecraft-server-list.com/server/515313/vote/"));
        sender.sendMessage(CC.translate("&a#2) &fhttps://minecraftservers.org/vote/679557"));
        sender.sendMessage(CC.translate("&a#3) &fhttps://topminecraftservers.org/vote/41870"));
        sender.sendMessage(CC.translate("&a#4) &fhttps://minecraft-mp.com/server/349629/vote/"));
        sender.sendMessage(CC.translate(" "));
    }

}
