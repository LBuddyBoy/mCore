package dev.minechase.core.bukkit.util;

import dev.lbuddyboy.commons.util.CC;
import dev.minechase.core.bukkit.CorePlugin;
import dev.minechase.core.bukkit.packet.StaffMessagePacket;
import dev.minechase.core.client.BackendErrors;
import org.bukkit.command.CommandSender;

import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

/**
 * Shared handling for commands that save through a handler's pushUpdate/pushDelete.
 */
public final class BackendCommandUtil {

    private BackendCommandUtil() {
    }

    /**
     * Once the save finishes, announces it to staff and runs {@code afterSave}; if it failed, tells only the sender.
     *
     * @param action    what was being done, e.g. "save" or "delete"
     * @param what      what it was done to, e.g. "the 'owner' rank"
     * @param errorTag  the prefix for the error line, e.g. "Rank Error"
     */
    public static void announceWhenSaved(CommandSender sender, CompletableFuture<Void> save, String action, String what,
                                         String errorTag, String staffMessage, Runnable afterSave) {
        save.whenComplete((ignored, throwable) -> {
            if (throwable != null) {
                reportFailure(sender, action, what, errorTag, throwable);
                return;
            }

            if (staffMessage != null) new StaffMessagePacket(staffMessage).send();
            if (afterSave != null) afterSave.run();
        });
    }

    /**
     * Tells the sender why the change didn't go through, in plain words, and logs the real error to the console.
     */
    public static void reportFailure(CommandSender sender, String action, String what, String errorTag, Throwable throwable) {
        Throwable cause = BackendErrors.unwrap(throwable);
        String logMessage = "Couldn't " + action + " " + what + " through the backend API";

        if (BackendErrors.isExpected(cause)) {
            // Backend down or refused the change: one line is enough, no stack trace.
            CorePlugin.getInstance().getLogger().warning(logMessage + ": " + cause);
        } else {
            CorePlugin.getInstance().getLogger().log(Level.WARNING, logMessage, cause);
        }

        sender.sendMessage(CC.translate("<blend:&4;&c>[" + errorTag + "] Couldn't " + action + " " + what + ".</>"));
        sender.sendMessage(CC.translate("&7" + BackendErrors.describe(cause)));
    }

}
