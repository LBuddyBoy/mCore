package dev.minechase.core.bukkit.util;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URL;
import java.net.URLConnection;
import java.util.UUID;

/**
 * @author LBuddyBoy (dev.lbuddyboy)
 * @project LBuddyBoy Development
 * @file dev.lbuddyboy.arrow.util
 * @since 4/15/2024
 */
public class NameMCUtil {

    public static boolean hasLiked(UUID playerUUID) {
        boolean voted = false;

        try {
            URL url = new URL("https://api.namemc.com/server/steelpvp.com/likes?profile=" + playerUUID.toString());
            URLConnection urlConnection = url.openConnection();
            InputStream inputStream = urlConnection.getInputStream();
            BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(inputStream));
            String line = null;
            while ((line = bufferedReader.readLine()) != null) {
                voted = Boolean.parseBoolean(line);
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }

        return voted;
    }

}
