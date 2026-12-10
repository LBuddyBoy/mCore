package dev.minechase.core.rest.model.dto;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import dev.lbuddyboy.commons.api.APIConstants;
import dev.lbuddyboy.commons.api.util.TimeUtils;
import dev.minechase.core.api.CoreAPI;
import dev.lbuddyboy.commons.api.util.Documented;
import dev.minechase.core.api.user.model.User;
import dev.minechase.core.api.util.UUIDUtils;
import dev.minechase.core.rest.model.Account;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import org.bson.Document;
import org.bson.UuidRepresentation;
import org.bson.types.Binary;

import java.text.DecimalFormat;
import java.util.Collection;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * @author Ethan Toups (https://www.ethantoups.dev/)
 * @version 1.0
 * @since 8/18/2025
 */

@Getter
@EqualsAndHashCode
public class AccountDTO {

    private final String id;

    private final String username;
    private final String email;
    private final UUID minecraftUUID;
    private final String minecraftUsername;
    private final long createdAt;
    private UserDTO user;
    private String avatarUrl;
    private PracticeStats practiceStats = null;
    private HCFStats hcfStats = null, kitmapStats = null;

    public AccountDTO(Document document, boolean includeStats) {
        this.id = document.getObjectId("_id").toHexString();
        this.username = document.getString("username");
        this.email = document.getString("email");
        this.avatarUrl = document.getString("avatarUrl");
        this.minecraftUUID = this.deserializeUUID(document.getString("minecraftUUID"));
        this.minecraftUsername = UUIDUtils.getName(this.minecraftUUID);
        this.createdAt = document.getLong("createdAt");

        if (this.minecraftUUID != null) {
            this.avatarUrl = "https://mc-heads.net/avatar/" + this.minecraftUUID + "/64";
        }

        if (this.minecraftUUID != null) {
            try {
                User user = CoreAPI.getInstance().getUserHandler().getOrCreateAsync(this.minecraftUUID).get(3, TimeUnit.SECONDS);

                this.user = new UserDTO(user);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        if (includeStats) this.loadStats();
    }

    public AccountDTO(Account account, boolean includeStats) {
        this.id = account.getId().toHexString();
        this.username = account.getUsername();
        this.email = account.getEmail();
        this.avatarUrl = account.getAvatarUrl();
        this.minecraftUUID = this.deserializeUUID(account.getMinecraftUUID());
        this.minecraftUsername = UUIDUtils.getName(this.minecraftUUID);
        this.createdAt = account.getCreatedAt();

        if (this.minecraftUUID != null) {
            this.avatarUrl = "https://mc-heads.net/avatar/" + this.minecraftUUID + "/64";
        }

        if (this.minecraftUUID != null) {
            try {
                User user = CoreAPI.getInstance().getUserHandler().getOrCreateAsync(this.minecraftUUID).get(3, TimeUnit.SECONDS);

                this.user = new UserDTO(user);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        if (includeStats) this.loadStats();

    }

    public UUID deserializeUUID(String uuidString) {
        return uuidString == null ? null : UUID.fromString(uuidString);
    }

    public void loadStats() {
        if (this.minecraftUUID == null) return;

        this.loadLegend("HCF");
        this.loadLegend("Kitmap");
        this.loadPractice();
    }

    public void loadPractice() {
        MongoCollection<Document> collection = CoreAPI.getInstance().getMongoHandler().getDatabase("Practice").getCollection("PracticeUsers");
        Document document = collection.find(Filters.eq("uuid", this.minecraftUUID.toString())).first();

        if (document != null) {
            int unrankedWins = document.getInteger("unrankedWins", 0),
                    unrankedLosses = document.getInteger("unrankedLosses", 0),
                    rankedWins = document.getInteger("rankedWins", 0),
                    rankedLosses = document.getInteger("rankedLosses", 0),
                    duelWins = document.getInteger("duelWins", 0),
                    duelLosses = document.getInteger("duelLosses", 0),
                    eloScore = document.getInteger("eloScore", 1000);

            this.practiceStats = new PracticeStats(
                    unrankedWins,
                    unrankedLosses,
                    rankedWins,
                    rankedLosses,
                    duelWins,
                    duelLosses,
                    eloScore
            );
        }
    }

    public void loadLegend(String dbName) {
        MongoCollection<Document> collection = CoreAPI.getInstance().getMongoHandler().getDatabase(dbName).getCollection("Users");
        Document document = collection.find(Filters.eq("uuid", this.minecraftUUID.toString())).first();

        if (document != null) {
            int kills = document.getInteger("kills", 0);
            int deaths = document.getInteger("deaths", 0);

            HCFStats stats = new HCFStats(
                    kills,
                    deaths,
                    new DecimalFormat("#").format(
                            deaths == 0 ? kills : (double) kills / (double) deaths
                    ),
                    APIConstants.formatNumber(document.getDouble("balance")),
                    APIConstants.formatNumber(document.getDouble("crystals")),
                    TimeUtils.formatLongIntoDetailedStringShort(document.getLong("playTime") / 1000),
                    document.getInteger("currentKillStreak", 0),
                    document.getInteger("highestKillStreak", 0),
                    document.get("claimedDailyAt", 0L) + (60_000L * 60 * 24) < System.currentTimeMillis()
            );

            if (dbName.equalsIgnoreCase("HCF")) {
                this.hcfStats = stats;
            } else if (dbName.equalsIgnoreCase("Kitmap")) {
                this.kitmapStats = stats;
            }
        }
    }

    public record HCFStats(int kills, int deaths, String kdr, String balance, String crystals, String playTime,
                           int currentKillStreak, int highestKillStreak, boolean dailyAvailable) {
    }

    public record PracticeStats(int unrankedWins, int unrankedLosses, int rankedWins, int rankedLosses, int duelWins,
                                int duelLosses, int eloScore) {
    }

}
