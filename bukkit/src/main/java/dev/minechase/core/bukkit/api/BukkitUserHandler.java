package dev.minechase.core.bukkit.api;

import dev.iiahmed.disguise.Disguise;
import dev.iiahmed.disguise.DisguiseManager;
import dev.iiahmed.disguise.DisguiseProvider;
import dev.iiahmed.disguise.SkinAPI;
import dev.lbuddyboy.commons.util.Tasks;
import dev.minechase.core.api.rank.model.Rank;
import dev.minechase.core.api.user.UserHandler;
import dev.minechase.core.api.user.model.User;
import dev.minechase.core.api.user.model.UserChanges;
import dev.minechase.core.api.user.store.UserStore;
import dev.minechase.core.bukkit.CorePlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class BukkitUserHandler extends UserHandler {

    private final DisguiseProvider provider = DisguiseManager.getProvider();

    public BukkitUserHandler() {
        super();
    }

    public BukkitUserHandler(UserStore store) {
        super(store);
    }

    /**
     * Shows or takes off a disguise that was changed on another server, e.g. with /disguise admin undisguise.
     */
    @Override
    protected void onChangedElsewhere(User user, UserChanges changes) {
        if (changes.fields().keySet().stream().noneMatch(field -> field.startsWith("disguise"))) return;

        Player player = Bukkit.getPlayer(user.getUniqueId());

        if (player == null) return;

        if (user.isDisguised()) this.updateDisguise(player);
        else this.hideDisguise(player);
    }

    public void disguise(Player player, Disguise.Builder builder, Rank rank) {
        Tasks.runAsync(() -> {
            User user = this.getUser(player.getUniqueId());
            Disguise disguise = builder.build();

            user.disguise(disguise.getName(), disguise.getTextures(), disguise.getSignature(), rank);
            Tasks.run(() -> provider.disguise(player, disguise));
            user.save();
        });
    }

    public void updateDisguise(Player player) {
        User user = this.getUser(player.getUniqueId());
        if (!user.isDisguised()) return;

        Tasks.runAsync(() -> {
            Disguise.Builder builder = Disguise.builder()
                    .setName(user.getDisguiseName())
                    .setSkin(user.getDisguiseSkinTextures(), user.getDisguiseSkinSignature());

            Tasks.run(() -> provider.disguise(player, builder.build()));
        });
    }

    public void undisguise(Player player) {
        User user = this.getUser(player.getUniqueId());

        user.undisguise();
        user.save();

        this.hideDisguise(player);
    }

    /**
     * Only takes off what other players see; {@link #undisguise(Player)} also saves it.
     */
    public void hideDisguise(Player player) {
        Tasks.run(() -> provider.undisguise(player));
    }

}
