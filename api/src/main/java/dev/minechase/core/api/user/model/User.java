package dev.minechase.core.api.user.model;

import com.google.gson.reflect.TypeToken;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.api.ScopedPermission;
import dev.minechase.core.api.grant.model.Grant;
import dev.minechase.core.api.log.model.impl.disguise.DisguiseAddLog;
import dev.minechase.core.api.log.model.impl.disguise.DisguiseRemoveLog;
import dev.minechase.core.api.prefix.model.Prefix;
import dev.minechase.core.api.rank.model.Rank;
import dev.minechase.core.api.tag.model.KillTag;
import dev.minechase.core.api.tag.model.Tag;
import dev.minechase.core.api.user.SaveQueue;
import lombok.AccessLevel;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.bson.Document;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

@Data
public class User {

    private final UUID uniqueId;
    private String name, currentIpAddress, currentServer;
    private long firstJoinAt = Long.MAX_VALUE;
    /**
     * The grant whose rank is shown on this server.
     */
    private volatile Grant activeGrant;
    /**
     * Every grant that counts on this server, lowest weight first. Never saved.
     */
    private transient volatile List<Grant> activeGrants = List.of();
    private UserMetadata persistentMetadata = new UserMetadata();
    private List<String> pendingMessages = new CopyOnWriteArrayList<>();
    private UUID disguiseRank;
    private String disguiseName, disguiseSkinTextures, disguiseSkinSignature;
    private List<UUID> blockedPlayers = new CopyOnWriteArrayList<>();

    private transient boolean changedIps;
    private transient UserMetadata localMetadata = new UserMetadata();

    @ToString.Exclude
    private final transient SaveQueue saveQueue = new SaveQueue();
    /**
     * The user as last saved by any server, to find out what changed here since. Empty if they were never saved.
     */
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    @ToString.Exclude
    private transient Document savedState = new Document();
    @Getter(AccessLevel.NONE)
    @ToString.Exclude
    private final transient Object saveLock = new Object();

    public User(Document document) {
        this.uniqueId = UUID.fromString(document.getString("uniqueId"));
        this.name = document.getString("name");

        load(document);
    }

    public User(UUID uniqueId, String name) {
        this.uniqueId = uniqueId;
        this.name = name;
        this.activeGrant = Grant.DEFAULT_GRANT(this.uniqueId);
    }

    public boolean hasPlayedBefore() {
        return this.firstJoinAt != Long.MAX_VALUE;
    }

    public Tag getActiveTag() {
        UUID activeTag = this.persistentMetadata.getUUID(ACTIVE_TAG_KEY);

        return CoreAPI.getInstance().getTagHandler().getLocalTags().get(activeTag);
    }

    public KillTag getActiveKillTag() {
        UUID activeTag = this.persistentMetadata.getUUID(ACTIVE_KILL_TAG_KEY);

        return CoreAPI.getInstance().getKillTagHandler().getLocalTags().get(activeTag);
    }

    public Prefix getActivePrefix() {
        UUID activePrefix = this.persistentMetadata.getUUID(ACTIVE_PREFIX_KEY);

        return CoreAPI.getInstance().getPrefixHandler().getLocalPrefixes().get(activePrefix);
    }

    public Rank getRank() {
        if (this.activeGrant == null) return CoreAPI.getInstance().getRankHandler().getDefaultRank();

        return this.activeGrant.getRank();
    }

    public String getColoredName() {
        Rank rank = this.getRank();

        if (CoreAPI.getInstance().isHytale()) {
            return rank == null ? ("<white>" + this.name + "</white>") : ("<gradient:" + rank.getPrimaryColor() + ":" + rank.getSecondaryColor() + ">" + this.getEditedName() + "</gradient>");
        }

        return rank == null ? "&f" + this.name : "<blend:" + rank.getPrimaryColor() + ";" + rank.getSecondaryColor() + ">" + this.getEditedName() + "</>";
    }

    public String getEditedName() {
        return isDisguised() ? this.disguiseName : this.name;
    }

    public boolean isDisguised() {
        return this.disguiseName != null && this.disguiseRank != null && this.disguiseSkinTextures != null && this.disguiseSkinSignature != null;
    }

    public String getDisplayName() {
        Rank rank = this.getRank();

        return rank == null ? "&f" + this.name : rank.getPrefix() + this.name + rank.getSuffix();
    }

    public String getChatDisplay() {
        Rank rank = this.getRank();

        if (isDisguised() && CoreAPI.getInstance().getRankHandler().getRankById(this.disguiseRank) != null) {
            rank = CoreAPI.getInstance().getRankHandler().getRankById(this.disguiseRank);
        }

        String displayName = rank.getPrefix() + this.getEditedName() + rank.getSuffix();
        String tag = this.getActiveTag() == null || this.isHiddenByDisguise(DISGUISE_TAG_KEY) ? "" : this.getActiveTag().getSuffix();
        String prefix = this.getActivePrefix() == null || this.isHiddenByDisguise(DISGUISE_PREFIX_KEY) ? "" : this.getActivePrefix().getPrefix();

        return prefix + displayName + tag;
    }

    /**
     * @param settingKey the setting that shows it while disguised, off unless they turned it on
     */
    private boolean isHiddenByDisguise(String settingKey) {
        return this.isDisguised() && !this.persistentMetadata.getBooleanOrDefault(settingKey, false);
    }

    public void undisguise() {
        Rank rank = CoreAPI.getInstance().getRankHandler().getRankById(this.disguiseRank);

        if (rank != null) {
            new DisguiseRemoveLog(this.uniqueId, this.disguiseName, rank).createLog();
        }

        this.disguiseName = null;
        this.disguiseRank = null;
        this.disguiseSkinSignature = null;
        this.disguiseSkinTextures = null;
    }

    public void disguise(String name, String disguiseSkinTextures, String disguiseSkinSignature, Rank rank) {
        this.disguiseName = name;
        this.disguiseRank = rank.getId();
        this.disguiseSkinTextures = disguiseSkinTextures;
        this.disguiseSkinSignature = disguiseSkinSignature;

        new DisguiseAddLog(this.uniqueId, name, rank).createLog();
    }

    /**
     * Works out which of the player's grants count on this server and picks the one to show.
     * <p>
     * Every server does this for itself from the player's grants, so a rank granted for one server never follows the
     * player to another. Nothing is saved, because the result is only right for this server.
     */
    public CompletableFuture<Grant> updateActiveGrant() {
        return CoreAPI.getInstance().getGrantHandler().getValidGrants(this.uniqueId).thenApplyAsync(grants -> {
            Grant previous;
            boolean ranksChanged;

            synchronized (this) {
                Set<UUID> previousRanks = this.getActiveRankIds();
                Grant selected = grants.isEmpty() ? Grant.DEFAULT_GRANT(this.uniqueId) : grants.getFirst();

                previous = this.activeGrant;

                // Keep the default grant already in use rather than making a new one every time.
                if (!grants.isEmpty() || previous == null || !previous.getRankId().equals(selected.getRankId())) {
                    this.activeGrant = selected;
                }

                this.activeGrants = grants;
                ranksChanged = !previousRanks.equals(this.getActiveRankIds());
            }

            if (previous == null || !previous.getRankId().equals(this.activeGrant.getRankId())) {
                CoreAPI.getInstance().debug("[User] " + this.name + "'s rank on this server is now " + this.activeGrant.getInitialRankName() + ".");
                CoreAPI.getInstance().getGrantHandler().onRankChange(this, previous, this.activeGrant);
            }

            // Only for the online player, not for copies loaded to look something up.
            if (ranksChanged && CoreAPI.getInstance().getUserHandler().getUser(this.uniqueId) == this) {
                CoreAPI.getInstance().getPermissionHandler().updatePermissions(this.uniqueId);
            }

            return this.activeGrant;
        });
    }

    /**
     * @return every rank the player has on this server, the one to show first
     */
    public List<Rank> getActiveRanks() {
        Map<UUID, Rank> ranks = new LinkedHashMap<>();

        for (Grant grant : this.activeGrants) {
            Rank rank = grant.getRank();

            if (rank != null) ranks.put(rank.getId(), rank);
        }

        if (ranks.isEmpty()) {
            Rank rank = this.getRank();

            if (rank != null) ranks.put(rank.getId(), rank);
        }

        return new ArrayList<>(ranks.values());
    }

    /**
     * @return the permissions of every rank the player has on this server, including inherited ones
     */
    public List<ScopedPermission> getActiveRankPermissions() {
        return this.getActiveRanks().stream().flatMap(rank -> rank.getCombinedLocalPermissions().stream()).toList();
    }

    private Set<UUID> getActiveRankIds() {
        return this.getActiveRanks().stream().map(Rank::getId).collect(Collectors.toSet());
    }

    /**
     * The saved grant was picked by whichever server saved last, so it may not count here.
     */
    private Grant getSavedGrantIfValid(String json) {
        Grant grant = new Grant(Document.parse(json));

        return grant.isValidLocal() && grant.isActive() && grant.getRank() != null ? grant : Grant.DEFAULT_GRANT(this.uniqueId);
    }

    /**
     * Saves what changed, in the background. If the store can't be reached, it tries again for a few minutes.
     */
    public void save() {
        CoreAPI.getInstance().getUserHandler().saveInBackground(this);
    }

    /**
     * Same as {@link #save()}, which never blocks either way.
     */
    public void save(boolean async) {
        this.save();
    }

    /**
     * Saves what changed, for commands that tell the sender whether it worked.
     */
    public CompletableFuture<Void> saveNow() {
        return CoreAPI.getInstance().getUserHandler().save(this);
    }

    /**
     * Fills in the saved profile. Ranks aren't worked out yet: call {@link #updateActiveGrant()} if they matter.
     */
    public void load(Document document) {
        this.firstJoinAt = document.getLong("firstJoinedAt");
        this.activeGrant = this.getSavedGrantIfValid(document.getString("activeGrant"));
        this.currentIpAddress = document.getString("currentIpAddress");
        this.persistentMetadata = new UserMetadata(UserChanges.readMetadata(document));
        this.pendingMessages = new CopyOnWriteArrayList<>(UserChanges.readList(document, "pendingMessages"));
        this.blockedPlayers = new CopyOnWriteArrayList<>(UserChanges.readList(document, "blockedPlayers").stream().map(UUID::fromString).toList());
        this.disguiseRank = (document.getString("disguiseRank") == null ? null : UUID.fromString(document.getString("disguiseRank")));
        this.disguiseSkinTextures = document.getString("disguiseSkinTextures");
        this.disguiseSkinSignature = document.getString("disguiseSkinSignature");
        this.disguiseName = document.getString("disguiseName");
        this.currentServer = document.getString("currentServer");
        this.savedState = document;
    }

    public UserChanges getUnsavedChanges() {
        synchronized (this.saveLock) {
            return UserChanges.between(this.savedState, this.toDocument());
        }
    }

    /**
     * Takes over what was saved, by this server or another one, and keeps what changed here and isn't saved yet.
     *
     * @return what is different for this server now
     */
    public UserChanges applySaved(Document saved) {
        synchronized (this.saveLock) {
            // Packets can arrive late.
            if (getRevision(saved) <= getRevision(this.savedState)) return UserChanges.between(saved, saved);

            // Nobody can change the metadata in between.
            synchronized (this.persistentMetadata) {
                Document current = this.toDocument();
                Document merged = UserChanges.between(this.savedState, current).applyTo(saved);

                // Every server works this out for itself.
                merged.put("activeGrant", current.get("activeGrant"));

                UserChanges changes = UserChanges.between(current, merged);

                this.apply(changes);
                this.savedState = saved;
                return changes;
            }
        }
    }

    private void apply(UserChanges changes) {
        changes.fields().forEach((field, value) -> {
            switch (field) {
                case "name" -> this.name = (String) value;
                case "currentServer" -> this.currentServer = (String) value;
                case "currentIpAddress" -> this.currentIpAddress = (String) value;
                case "firstJoinedAt" -> this.firstJoinAt = (Long) value;
                case "disguiseRank" -> this.disguiseRank = value == null ? null : UUID.fromString((String) value);
                case "disguiseSkinTextures" -> this.disguiseSkinTextures = (String) value;
                case "disguiseSkinSignature" -> this.disguiseSkinSignature = (String) value;
                case "disguiseName" -> this.disguiseName = (String) value;
                default -> throw new IllegalStateException("Can't change " + field);
            }
        });

        changes.metadata().forEach(this.persistentMetadata::set);

        changes.lists().forEach((list, change) -> {
            if (list.equals("pendingMessages")) {
                this.pendingMessages.removeAll(change.removed());
                this.pendingMessages.addAll(change.added());
            } else {
                this.blockedPlayers.removeAll(change.removed().stream().map(UUID::fromString).toList());
                this.blockedPlayers.addAll(change.added().stream().map(UUID::fromString).toList());
            }
        });
    }

    /**
     * @return goes up with every save
     */
    public static long getRevision(Document document) {
        Long revision = document.getLong(UserChanges.REVISION_FIELD);

        return revision == null ? 0 : revision;
    }

    public Document toDocument() {
        Document document = new Document();

        document.put("uniqueId", this.uniqueId.toString());
        document.put("name", this.name);
        document.put("currentServer", this.currentServer);
        document.put("currentIpAddress", this.currentIpAddress);
        document.put("firstJoinedAt", this.firstJoinAt);
        document.put("pendingMessages", new ArrayList<>(this.pendingMessages));
        document.put("blockedPlayers", this.blockedPlayers.stream().map(UUID::toString).toList());
        document.put("activeGrant", this.activeGrant.toDocument().toJson());
        document.put("persistentMetadata", this.persistentMetadata.toJson());
        document.put("disguiseRank", (this.disguiseRank == null ? null : this.disguiseRank.toString()));
        document.put("disguiseSkinTextures", this.disguiseSkinTextures);
        document.put("disguiseSkinSignature", this.disguiseSkinSignature);
        document.put("disguiseName", this.disguiseName);

        return document;
    }

    public String getHeadTexture() {
        return this.persistentMetadata.getOrDefault(
                HEAD_TEXTURE_KEY,
                "eyJ0aW1lc3RhbXAiOjE1ODc4MjU0NzgwNDcsInByb2ZpbGVJZCI6ImUzYjQ0NWM4NDdmNTQ4ZmI4YzhmYTNmMWY3ZWZiYThlIiwicHJvZmlsZU5hbWUiOiJNaW5pRGlnZ2VyVGVzdCIsInNpZ25hdHVyZVJlcXVpcmVkIjp0cnVlLCJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvY2E1ODg4YWEyZDdlMTk5MTczYmEzN2NhNzVjNjhkZTdkN2Y4NjJiMzRhMTNiZTMyNDViZTQ0N2UyZjIyYjI3ZSJ9fX0="
        );
    }

    public String getHeadSignature() {
        return this.persistentMetadata.getOrDefault(
                HEAD_SIGNATURE_KEY,
                "Yt6VmTAUTbpfGQoFneECtoYcbu7jcARAwZu2LYWv3Yf1MJGXv6Bi3i7Pl9P8y1ShB7V1Q2HyA1bce502x1naOKJPzzMJ0jKZfEAKXnzaFop9t9hXzgOq7PaIAM6fsapymYhkkulRIxnJdMrMb2PLRYfo9qiBJG+IEbdj8MTSvWJO10xm7GtpSMmA2Xd0vg5205hsj0OxSdgxf1uuWPyRaXpPZYDUU05/faRixDKti86hlkBs/v0rttU65r1UghkftfjK0sJoPpk9hABvkw4OjXVFb63wcb27KPhIiSHZzTooSxjGNDniauCsF8Je+fhhMebpXeba1R2lZPLhkHwazNgZmTCKbV1M/a8BDHN24HH9okJpQOR9SPCPOJrNbK+LTPsrR06agj+H/yvYq0ZMJTF6IE6C3KJqntPJF1NQvJM0/YegPPtzpbT/7O1cd4JBCVmguhadOFYvrxqCKHcmaYdkyMJtnGub/5sCjJAG7fZadACftwLnmdBZoQRcNKQMubpdUjuzF8g6C03MiZkeNBUgqkfVjXi7DqpmB0ZvTttp34vy7EIBCo3Hfj15779nGs8SoTw9V2zZc+LgiVPjWF6tffjWkgzLq8K2Cndu6RDlWGJWmrztN/X9lIiLdn8GEfSSGY983n0C91x8mkpOKSfAWPnSZd7NuHU5GaoMvyE="
        );
    }

    public int getUnits() {
        return this.persistentMetadata.getInteger(UNITS_KEY);
    }

    public static final String UNITS_KEY = "units";
    public static final String TOTAL_VOTES_KEY = "total_votes";
    public static final String SYNCED_KEY = "discord_synced";
    public static final String ACTIVE_TAG_KEY = "active_tag";
    public static final String ACTIVE_KILL_TAG_KEY = "active_kill_tag";
    public static final String ACTIVE_PREFIX_KEY = "active_prefix";
    /**
     * Saved by the settings menu, so these have to be "settings_" and the id of the setting.
     */
    public static final String DISGUISE_TAG_KEY = "settings_disguise_tag";
    public static final String DISGUISE_PREFIX_KEY = "settings_disguise_prefix";
    public static final String HEAD_TEXTURE_KEY = "head_texture";
    public static final String HEAD_SIGNATURE_KEY = "head_signature";
    public static final TypeToken<UserMetadata> METADATA = new TypeToken<>() {
    };

}
