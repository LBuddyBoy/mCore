package dev.minechase.core.bukkit.listener;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import com.vexsoftware.votifier.model.Vote;
import com.vexsoftware.votifier.model.VotifierEvent;
import dev.lbuddyboy.commons.util.CC;
import dev.lbuddyboy.commons.util.ItemUtils;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.user.model.User;
import dev.minechase.core.bukkit.CorePlugin;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.concurrent.CompletableFuture;

public class VoteListener implements Listener {

    @EventHandler
    public void onVote(VotifierEvent event) {
        Vote vote = event.getVote();
        String address = vote.getAddress();
        String username = vote.getUsername();
        Player player = Bukkit.getPlayer(username);

        if (player == null) return;

        Bukkit.broadcastMessage(CC.translate("<blend:&2;&a>&lVOTING</>&7 » &f" + username + " &avoted for the server &7(/vote)"));
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "crate give Vote " + username + " 1");

        User user = CorePlugin.getInstance().getUserHandler().getUser(player.getUniqueId());

        if (user != null) {
            int votes = user.getPersistentMetadata().getInteger(User.TOTAL_VOTES_KEY);

            user.getPersistentMetadata().setInteger(User.TOTAL_VOTES_KEY, votes + 1);
            user.save(true);
        }

        CompletableFuture.runAsync(() -> {
            MongoCollection<Document> collection = CorePlugin.getInstance().getMongoHandler().getDatabase().getCollection("VoteStats");
            Bson bson = Filters.eq("address", address);
            Document document = collection.find(bson).first();

            if (document == null) {
                document = new Document();
                document.put("address", address);
                document.put("votes", 1);
            } else {
                int previous = document.getInteger("votes");

                document.put("votes", (previous + 1));
            }

            collection.replaceOne(bson, document, new ReplaceOptions().upsert(true));
        }, CoreAPI.POOL);
    }

}
