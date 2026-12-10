package dev.minechase.core.bukkit.command.impl.admin;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.*;
import dev.lbuddyboy.commons.util.CC;
import dev.lbuddyboy.commons.util.LocationUtils;
import dev.minechase.core.bukkit.CorePlugin;
import dev.minechase.core.bukkit.npc.model.impl.CustomNPC;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.mineskin.JsoupRequestHandler;
import org.mineskin.MineSkinClient;
import org.mineskin.data.Skin;

@CommandAlias("npc")
@CommandPermission("commons.command.npc")
public class NPCCommand extends BaseCommand {

    @Subcommand("create")
    @CommandCompletion("<name>")
    public void create(Player sender, @Name("name") @Single String name) {
        name = name.toLowerCase();

        if (CorePlugin.getInstance().getNpcHandler().getNpcs().containsKey(name)) {
            sender.sendMessage(CC.translate("&cThere's already a npc under the name '" + name + "'"));
            return;
        }

        new CustomNPC(name, sender.getLocation());
        sender.sendMessage(CC.translate("<blend:&2;&a>Created a new npc with the name '" + name + "'</>"));
    }

    @Subcommand("info")
    @CommandCompletion("@npcs")
    public void info(Player sender, @Name("npc") CustomNPC npc) {
        sender.sendMessage(" ");
        sender.sendMessage(CC.translate("<blend:&6;&e>&l" + npc.getName() + " NPC Info</>"));
        sender.sendMessage(CC.translate("&eLocation: &f" + LocationUtils.toString(npc.getSpawnLocation())));
        sender.sendMessage(CC.translate("&eWorld: &f" + npc.getWorld()));
        sender.sendMessage(CC.translate("&eHologram:"));
        for (int i = 0; i < npc.getHologramLines().size(); i++) {
            sender.sendMessage(CC.translate("&e" + i + ") &f") + npc.getHologramLines().get(i));
        }
        sender.sendMessage(" ");
    }

    @Subcommand("delete")
    @CommandCompletion("@npcs")
    public void delete(Player sender, @Name("npc") CustomNPC npc) {
        npc.delete();
        sender.sendMessage(CC.translate("<blend:&4;&c>Deleted the '" + npc.getName() + "' npc.</>"));
    }

    @Subcommand("skin url")
    @CommandCompletion("@npcs <mineskin.org url>")
    public void skin(Player sender, @Name("name") CustomNPC npc, @Name("url") String url) {
        String uuid = url.replaceAll("https://mineskin.org/skins/", "");

        if (uuid.startsWith("https://")) uuid = url.replaceAll("https://minesk.in/", "");

        sender.sendMessage(CC.translate("<blend:&6;&e>Updating '" + npc.getName() + "' skin, this may take a few seconds...</>"));

        MineSkinClient client = MineSkinClient.builder()
                .requestHandler(JsoupRequestHandler::new)
                .userAgent("mCore/v1.0")
                .apiKey("94791932570333c4675c3ffcff865de72cb41830b3090d15f96c608da8ce70ae")
                .build();

        client.skins().get(uuid).whenCompleteAsync((response, throwable) -> {
            if (throwable != null) {
                throwable.printStackTrace();
                sender.sendMessage(CC.translate("<blend:&4;&c>Error processing '" + url + "' mine skin url.</>"));
                sender.sendMessage(CC.translate("<blend:&4;&c>Valid Example #1: 'https://minesk.in/d66f1a35bc4b423eb9b4381f99dfad44'</>"));
                sender.sendMessage(CC.translate("<blend:&4;&c>Valid Example #2: 'https://mineskin.org/skins/d66f1a35bc4b423eb9b4381f99dfad44'</>"));
                return;
            }
            Skin skin = response.getSkin();

            npc.setSkin(skin.texture().data().value(), skin.texture().data().signature());
            sender.sendMessage(CC.translate("<blend:&2;&a>Successfully updated '" + npc.getName() + "' skin.</>"));
        });

    }

    @Subcommand("skin set")
    @CommandCompletion("@npcs <mineskin.org url>")
    public void skinValue(Player sender, @Name("name") CustomNPC npc, @Name("value") String value, @Name("signature") String signature) {
        sender.sendMessage(CC.translate("<blend:&6;&e>Updating '" + npc.getName() + "' skin, this may take a few seconds...</>"));

        npc.setSkin(value, signature);
        sender.sendMessage(CC.translate("<blend:&2;&a>Successfully updated '" + npc.getName() + "' skin.</>"));
    }

    @Subcommand("tp|teleport")
    @CommandCompletion("@npcs")
    public void teleport(Player sender, @Name("name") CustomNPC npc) {
        sender.teleport(npc.getSpawnLocation());
    }

    @Subcommand("movehere|tphere")
    @CommandCompletion("@npcs")
    public void movehere(Player sender, @Name("name") CustomNPC npc) {
        npc.teleport(sender.getLocation());
        sender.sendMessage(CC.translate("<blend:&5;&d>Moved the '" + npc.getName() + "' npc to your location.</>"));
    }

    @Subcommand("center")
    @CommandCompletion("@npcs")
    public void center(Player sender, @Name("name") CustomNPC npc) {
        Location location = npc.getSpawnLocation().clone();

        location.setX(location.getBlockX() + 0.5D);
        location.setZ(location.getBlockZ() + 0.5D);

        npc.teleport(location);
        sender.sendMessage(CC.translate("<blend:&2;&a>Centered the '" + npc.getName() + "' npc to the center of the block.</>"));
    }

    @Subcommand("command")
    @CommandCompletion("@npcs <command>")
    public void command(Player sender, @Name("name") CustomNPC npc, @Name("command") String command) {
        npc.setRightClickCommand(command.equalsIgnoreCase("none") ? "" : command);
        sender.sendMessage(CC.translate("<blend:&2;&a>Updated the '" + npc.getName() + "' npc right click command.</>"));
    }

    @Subcommand("line add")
    @CommandCompletion("@npcs <text>")
    public void lineAdd(Player sender, @Name("name") CustomNPC npc, @Name("text") String text) {
        npc.getHologram().addLine(text);
        sender.sendMessage(CC.translate("<blend:&2;&a>Added a new line to the '" + npc.getName() + "' npc hologram.</>"));
    }

    @Subcommand("line remove")
    @CommandCompletion("@npcs @npcLines")
    public void lineRemove(Player sender, @Name("name") CustomNPC npc, @Name("index") int index) {
        boolean withinBounds = npc.getHologram().removeLine(index);

        if (!withinBounds) {
            sender.sendMessage(CC.translate("<blend:&4;&c>The '" + npc.getName() + "' npc hologram doesn't have that line..</>"));
            return;
        }

        sender.sendMessage(CC.translate("<blend:&4;&c>Removed line #" + index + " for the '" + npc.getName() + "' npc hologram.</>"));
    }

    @Subcommand("line set")
    @CommandCompletion("@npcs @npcLines <text>")
    public void lineSet(Player sender, @Name("name") CustomNPC npc, @Name("index") int index, @Name("text") String text) {
        boolean withinBounds = npc.getHologram().setLine(index, text);

        if (!withinBounds) {
            sender.sendMessage(CC.translate("<blend:&4;&c>The '" + npc.getName() + "' npc hologram doesn't have that line..</>"));
            return;
        }

        sender.sendMessage(CC.translate("<blend:&6;&e>Updated line #" + index + " for the '" + npc.getName() + "' npc hologram.</>"));
    }

    @Subcommand("helmet")
    @CommandCompletion("@npcs")
    public void helmet(Player sender, @Name("name") CustomNPC npc) {
        npc.updateArmor(0, sender.getInventory().getItemInMainHand().clone());
        sender.sendMessage(CC.translate("<blend:&6;&e>Updated the '" + npc.getName() + "' npc helmet.</>"));
    }

    @Subcommand("chestplate")
    @CommandCompletion("@npcs")
    public void chestplate(Player sender, @Name("name") CustomNPC npc) {
        npc.updateArmor(1, sender.getInventory().getItemInMainHand().clone());
        sender.sendMessage(CC.translate("<blend:&6;&e>Updated the '" + npc.getName() + "' npc chestplate.</>"));
    }

    @Subcommand("leggings")
    @CommandCompletion("@npcs")
    public void leggings(Player sender, @Name("name") CustomNPC npc) {
        npc.updateArmor(2, sender.getInventory().getItemInMainHand().clone());
        sender.sendMessage(CC.translate("<blend:&6;&e>Updated the '" + npc.getName() + "' npc leggings.</>"));
    }

    @Subcommand("boots")
    @CommandCompletion("@npcs")
    public void boots(Player sender, @Name("name") CustomNPC npc) {
        npc.updateArmor(3, sender.getInventory().getItemInMainHand().clone());
        sender.sendMessage(CC.translate("<blend:&6;&e>Updated the '" + npc.getName() + "' npc boots.</>"));
    }

    @Subcommand("mainhand")
    @CommandCompletion("@npcs")
    public void mainhand(Player sender, @Name("name") CustomNPC npc) {
        npc.updateHeldItem(0, sender.getInventory().getItemInMainHand().clone());
        sender.sendMessage(CC.translate("<blend:&6;&e>Updated the '" + npc.getName() + "' npc mainhand item.</>"));
    }

    @Subcommand("offhand")
    @CommandCompletion("@npcs")
    public void offhand(Player sender, @Name("name") CustomNPC npc) {
        npc.updateHeldItem(1, sender.getInventory().getItemInMainHand().clone());
        sender.sendMessage(CC.translate("<blend:&6;&e>Updated the '" + npc.getName() + "' npc offhand item.</>"));
    }


    @Subcommand("equipall")
    @CommandCompletion("@npcs")
    public void equipall(Player sender, @Name("name") CustomNPC npc) {
        npc.getEquipment()[0] = sender.getInventory().getHelmet().clone();
        npc.getEquipment()[1] = sender.getInventory().getChestplate().clone();
        npc.getEquipment()[2] = sender.getInventory().getLeggings().clone();
        npc.getEquipment()[3] = sender.getInventory().getBoots().clone();
        npc.getHeldItems()[0] = sender.getInventory().getItemInMainHand().clone();
        npc.getHeldItems()[1] = sender.getInventory().getItemInOffHand().clone();
        npc.updateNPC();
        npc.save();

        sender.sendMessage(CC.translate("<blend:&6;&e>Updated the '" + npc.getName() + "' npc equipment.</>"));
    }


}