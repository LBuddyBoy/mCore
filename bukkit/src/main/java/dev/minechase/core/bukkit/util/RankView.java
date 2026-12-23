package dev.minechase.core.bukkit.util;

import dev.lbuddyboy.commons.api.util.StringUtils;
import dev.lbuddyboy.commons.component.FancyBuilder;
import dev.lbuddyboy.commons.util.CC;
import dev.minechase.core.api.api.ScopedPermission;
import dev.minechase.core.api.rank.model.Rank;
import dev.minechase.core.bukkit.CorePlugin;
import net.md_5.bungee.api.chat.ClickEvent;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Builds the output of /rank list, /rank info and /rank permissions.
 * <p>
 * A rank's scopes only sort it into tabs here. They don't limit where the rank works; the scopes on grants and
 * permissions do that.
 */
public final class RankView {

    public static final String GLOBAL_SCOPE = "GLOBAL";

    private RankView() {
    }

    /**
     * A permission a rank gives, and the rank it comes from.
     */
    public record RankPermission(Rank source, ScopedPermission permission) {
    }

    /**
     * @return every scope used by a rank, GLOBAL first and the rest in alphabetical order
     */
    public static List<String> getTabs() {
        Set<String> scopes = new TreeSet<>();

        for (Rank rank : CorePlugin.getInstance().getRankHandler().getSortedRanks()) {
            scopes.addAll(getScopes(rank));
        }

        scopes.remove(GLOBAL_SCOPE);

        List<String> tabs = new ArrayList<>(List.of(GLOBAL_SCOPE));
        tabs.addAll(scopes);
        return tabs;
    }

    /**
     * @return the rank's scopes in uppercase, or GLOBAL if it has none
     */
    public static List<String> getScopes(Rank rank) {
        List<String> scopes = rank.getScopes().stream().map(scope -> scope.trim().toUpperCase()).filter(scope -> !scope.isEmpty()).distinct().toList();

        return scopes.isEmpty() ? List.of(GLOBAL_SCOPE) : scopes;
    }

    /**
     * @return the rank's own permissions, then those of the ranks it inherits. Includes expired ones.
     */
    public static List<RankPermission> getPermissions(Rank rank) {
        List<RankPermission> permissions = new ArrayList<>();

        rank.getPermissions().forEach(permission -> permissions.add(new RankPermission(rank, permission)));

        // Only one level deep, the same as Rank#getCombinedLocalPermissions.
        for (Rank inherited : rank.getMappedValidInheritedRanks()) {
            inherited.getPermissions().forEach(permission -> permissions.add(new RankPermission(inherited, permission)));
        }

        return permissions;
    }

    public static String getAddedBy(ScopedPermission permission) {
        return permission.getSenderUUID() == null ? "Console" : permission.getSenderName();
    }

    public static void sendList(CommandSender sender, String selectedScope) {
        String selected = selectedScope.toUpperCase();
        List<String> tabs = getTabs();

        if (!tabs.contains(selected)) {
            sender.sendMessage(CC.translate("<blend:&4;&c>[Rank Error] No ranks are in the '" + selected + "' scope.</>"));
            return;
        }

        List<Rank> ranks = CorePlugin.getInstance().getRankHandler().getSortedRanks().stream().filter(rank -> getScopes(rank).contains(selected)).toList();

        sender.sendMessage(" ");
        sender.sendMessage(CC.translate("<blend:&6;&e>&lServer Ranks</> &7(" + ranks.size() + ")"));

        FancyBuilder tabLine = new FancyBuilder("");
        for (String tab : tabs) {
            if (tab.equals(selected)) {
                tabLine.append("&a&l[" + tab + "]").hover("&aYou are viewing this tab.");
            } else {
                tabLine.append("&7[" + tab + "]")
                        .hover("&eClick to view the " + tab + " ranks.")
                        .click(ClickEvent.Action.RUN_COMMAND, "/rank list " + tab);
            }

            tabLine.append(" ");
        }
        tabLine.send(sender);
        sender.sendMessage(" ");

        if (ranks.isEmpty()) {
            sender.sendMessage(CC.translate("&7There are no ranks here."));
        }

        for (Rank rank : ranks) {
            new FancyBuilder("&7- " + rank.getDisplayName() + " &7(" + rank.getName() + ") &fWeight: &e" + rank.getWeight()
                    + (rank.isDefaultRank() ? " &a[Default]" : "")
                    + (rank.isStaffRank() ? " &b[Staff]" : ""))
                    .hover(
                            "&fExample: " + getExample(rank, sender),
                            "&fPermissions: &e" + getPermissionCount(rank),
                            " ",
                            "&eClick to view all of this rank's info."
                    )
                    .click(ClickEvent.Action.RUN_COMMAND, "/rank info " + rank.getName())
                    .send(sender);
        }

        sender.sendMessage(" ");
    }

    public static void sendInfo(CommandSender sender, Rank rank) {
        List<String> inherited = rank.getMappedValidInheritedRanks().stream().map(Rank::getName).toList();

        sender.sendMessage(" ");
        sender.sendMessage(CC.translate("<blend:&6;&e>&lRank Info</> &7- " + rank.getDisplayName() + " &7(" + rank.getName() + ")"));
        sender.sendMessage(" ");

        sender.sendMessage(CC.translate("&6&lLooks"));
        sendLine(sender, "Example", getExample(rank, sender));
        sendLine(sender, "Display Name", rank.getDisplayName());
        sendLine(sender, "Prefix", orNone(rank.getPrefix()));
        sendLine(sender, "Suffix", orNone(rank.getSuffix()));
        sendColor(sender, "Primary Color", rank.getPrimaryColor());
        sendColor(sender, "Secondary Color", rank.getSecondaryColor());
        sendLine(sender, "Display Material", orNone(rank.getMaterialString()));

        sender.sendMessage(CC.translate("&6&lSettings"));
        sendLine(sender, "Weight", String.valueOf(rank.getWeight()));
        sendLine(sender, "Default Rank", yesOrNo(rank.isDefaultRank()));
        sendLine(sender, "Staff Rank", yesOrNo(rank.isStaffRank()));
        sendLine(sender, "Disguise Rank", yesOrNo(rank.isDisguiseRank()));
        sendLine(sender, "Scopes", StringUtils.join(getScopes(rank), ", "));
        sendLine(sender, "Discord Role ID", orNone(rank.getDiscordRoleId()));
        sendLine(sender, "Website Badge", orNone(rank.getWebsiteBadge()));

        if (sender instanceof Player) {
            new FancyBuilder("  &fID: &e" + rank.getId())
                    .hover("&eClick to copy.")
                    .click(ClickEvent.Action.COPY_TO_CLIPBOARD, rank.getId().toString())
                    .send(sender);
        } else {
            sendLine(sender, "ID", rank.getId().toString());
        }

        sender.sendMessage(CC.translate("&6&lPermissions"));
        sendLine(sender, "Inherits", inherited.isEmpty() ? "&7None" : StringUtils.join(inherited, ", "));
        sendLine(sender, "Total", getPermissionCount(rank));

        String permissionsCommand = "/rank permissions " + rank.getName();

        if (sender instanceof Player) {
            new FancyBuilder("  &a[View Permissions]")
                    .hover("&eClick to view every permission this rank gives.")
                    .click(ClickEvent.Action.RUN_COMMAND, permissionsCommand)
                    .send(sender);
        } else {
            sender.sendMessage(CC.translate("  &7Use '" + permissionsCommand + "' to list them."));
        }

        sender.sendMessage(" ");
    }

    /**
     * The text version of the permissions menu, for console.
     */
    public static void sendPermissions(CommandSender sender, Rank rank) {
        List<RankPermission> permissions = getPermissions(rank);

        sender.sendMessage(CC.translate("<blend:&6;&e>&lRank Permissions</> &7- " + rank.getDisplayName() + " &7(" + getPermissionCount(rank) + "&7)"));

        if (permissions.isEmpty()) {
            sender.sendMessage(CC.translate("&7This rank gives no permissions."));
        }

        for (RankPermission rankPermission : permissions) {
            ScopedPermission permission = rankPermission.permission();

            sender.sendMessage(CC.translate("&7- " + (permission.isExpired() ? "&c" : "&e") + permission.getPermissionNode()
                    + " &7| &f" + permission.getDurationString()
                    + " &7| &f" + StringUtils.join(permission.getScopes(), ", ")
                    + (rankPermission.source() == rank ? "" : " &7| from &f" + rankPermission.source().getName())));
        }
    }

    private static String getPermissionCount(Rank rank) {
        List<RankPermission> permissions = getPermissions(rank);
        List<RankPermission> active = permissions.stream().filter(permission -> !permission.permission().isExpired()).toList();
        long own = active.stream().filter(permission -> permission.source() == rank).count();
        int expired = permissions.size() - active.size();

        return own + " own, " + (active.size() - own) + " inherited" + (expired == 0 ? "" : " &c(" + expired + " expired)");
    }

    private static String getExample(Rank rank, CommandSender sender) {
        return rank.getPrefix() + sender.getName() + rank.getSuffix();
    }

    private static void sendLine(CommandSender sender, String label, String value) {
        sender.sendMessage(CC.translate("  &f" + label + ": &e" + value));
    }

    /**
     * Shows a sample of the color, then its code as it was typed.
     */
    private static void sendColor(CommandSender sender, String label, String color) {
        sender.sendMessage(CC.translate("  &f" + label + ": " + color + "Example &7(") + color + ")");
    }

    private static String orNone(String value) {
        return value == null || value.isEmpty() ? "&7None" : value;
    }

    private static String yesOrNo(boolean value) {
        return value ? "&aYes" : "&cNo";
    }

}
