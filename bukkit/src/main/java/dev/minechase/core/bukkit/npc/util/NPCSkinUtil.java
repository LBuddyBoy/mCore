package dev.minechase.core.bukkit.npc.util;

import com.destroystokyo.paper.profile.ProfileProperty;
import dev.lbuddyboy.commons.util.CC;
import dev.lbuddyboy.commons.util.Tasks;
import dev.minechase.core.bukkit.npc.model.impl.CustomNPC;
import org.bukkit.entity.Player;
import org.mineskin.JsoupRequestHandler;
import org.mineskin.MineSkinClient;
import org.mineskin.data.Skin;

/**
 * Shared skin logic for the /npc command and the NPC editor menus.
 */
public final class NPCSkinUtil {

    private static final String MINESKIN_API_KEY = "94791932570333c4675c3ffcff865de72cb41830b3090d15f96c608da8ce70ae";

    private static MineSkinClient client;

    private NPCSkinUtil() {
    }

    private static MineSkinClient getClient() {
        if (client == null) {
            client = MineSkinClient.builder()
                    .requestHandler(JsoupRequestHandler::new)
                    .userAgent("mCore/v1.0")
                    .apiKey(MINESKIN_API_KEY)
                    .build();
        }

        return client;
    }

    /**
     * Accepts a mineskin.org/skins/<id> url, a minesk.in/<id> url or a raw mineskin id.
     */
    public static String parseMineSkinId(String input) {
        String id = input.trim();

        id = id.replaceFirst("^https?://", "");
        id = id.replaceFirst("^(www\\.)?mineskin\\.org/skins/", "");
        id = id.replaceFirst("^minesk\\.in/", "");

        int query = id.indexOf('?');
        if (query != -1) id = id.substring(0, query);
        if (id.endsWith("/")) id = id.substring(0, id.length() - 1);

        return id;
    }

    public static void applyMineSkin(Player sender, CustomNPC npc, String url) {
        String id = parseMineSkinId(url);

        sender.sendMessage(CC.translate("<blend:&6;&e>Updating '" + npc.getName() + "' skin, this may take a few seconds...</>"));

        getClient().skins().get(id).whenCompleteAsync((response, throwable) -> {
            if (throwable != null) {
                throwable.printStackTrace();
                sender.sendMessage(CC.translate("<blend:&4;&c>Error processing '" + url + "' mine skin url.</>"));
                sender.sendMessage(CC.translate("<blend:&4;&c>Valid Example #1: 'https://minesk.in/d66f1a35bc4b423eb9b4381f99dfad44'</>"));
                sender.sendMessage(CC.translate("<blend:&4;&c>Valid Example #2: 'https://mineskin.org/skins/d66f1a35bc4b423eb9b4381f99dfad44'</>"));
                return;
            }

            Skin skin = response.getSkin();

            Tasks.run(() -> {
                npc.setSkin(skin.texture().data().value(), skin.texture().data().signature());
                sender.sendMessage(CC.translate("<blend:&2;&a>Successfully updated '" + npc.getName() + "' skin.</>"));
            });
        });
    }

    /**
     * Copies the skin the player is currently wearing onto the NPC.
     *
     * @return false if the player has no signed textures (e.g. offline-mode servers)
     */
    public static boolean applyPlayerSkin(Player player, CustomNPC npc) {
        for (ProfileProperty property : player.getPlayerProfile().getProperties()) {
            if (!property.getName().equals("textures")) continue;
            if (property.getSignature() == null || property.getSignature().isEmpty()) return false;

            npc.setSkin(property.getValue(), property.getSignature());
            return true;
        }

        return false;
    }

}
