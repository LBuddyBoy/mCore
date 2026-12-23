package dev.minechase.core.api.user.model;

import dev.lbuddyboy.commons.api.APIConstants;
import org.bson.Document;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * What changed about a user since they were last saved.
 * <p>
 * Servers save this instead of the whole user. A player can be in memory on several servers at once, for example while
 * they switch, and saving everything would undo what another server just changed. Applying the same changes twice gives
 * the same result.
 *
 * @param fields   new values, null to clear a field
 * @param metadata new values of persistent metadata, null to remove a key
 * @param lists    what was added to and removed from each list
 */
public record UserChanges(Document fields, Map<String, String> metadata, Map<String, ListChange> lists) {

    public static final String METADATA_FIELD = "persistentMetadata";
    public static final String REVISION_FIELD = "revision";

    private static final Set<String> FIELDS = Set.of("name", "currentServer", "currentIpAddress", "firstJoinedAt", "activeGrant",
            "disguiseRank", "disguiseSkinTextures", "disguiseSkinSignature", "disguiseName");
    private static final Set<String> LISTS = Set.of("pendingMessages", "blockedPlayers");

    public record ListChange(List<String> added, List<String> removed) {

        private List<String> applyTo(List<String> values) {
            Set<String> result = new LinkedHashSet<>(values);

            this.removed.forEach(result::remove);
            result.addAll(this.added);
            return new ArrayList<>(result);
        }

    }

    /**
     * @param from a user's document, or an empty one for a user that was never saved
     */
    public static UserChanges between(Document from, Document to) {
        Document fields = new Document();
        Map<String, String> metadata = new HashMap<>();
        Map<String, ListChange> lists = new HashMap<>();

        for (String field : FIELDS) {
            if (!Objects.equals(from.get(field), to.get(field))) fields.put(field, to.get(field));
        }

        Map<String, String> oldMetadata = readMetadata(from), newMetadata = readMetadata(to);

        newMetadata.forEach((key, value) -> {
            if (!value.equals(oldMetadata.get(key))) metadata.put(key, value);
        });
        oldMetadata.keySet().stream().filter(key -> !newMetadata.containsKey(key)).forEach(key -> metadata.put(key, null));

        for (String list : LISTS) {
            List<String> oldValues = readList(from, list), newValues = readList(to, list);
            List<String> added = newValues.stream().filter(value -> !oldValues.contains(value)).toList();
            List<String> removed = oldValues.stream().filter(value -> !newValues.contains(value)).toList();

            if (!added.isEmpty() || !removed.isEmpty()) lists.put(list, new ListChange(added, removed));
        }

        return new UserChanges(fields, metadata, lists);
    }

    public boolean isEmpty() {
        return this.fields.isEmpty() && this.metadata.isEmpty() && this.lists.isEmpty();
    }

    /**
     * @return a copy of the user's document with the changes made
     */
    public Document applyTo(Document user) {
        Document result = new Document(user);

        result.putAll(this.changedFields(user));
        return result;
    }

    /**
     * @return only the top-level fields of the user's document that change, with their new values
     */
    public Document changedFields(Document user) {
        Document changed = new Document(this.fields);

        if (!this.metadata.isEmpty()) {
            Map<String, String> values = readMetadata(user);

            this.metadata.forEach((key, value) -> {
                if (value == null) values.remove(key);
                else values.put(key, value);
            });
            changed.put(METADATA_FIELD, new UserMetadata(values).toJson());
        }

        this.lists.forEach((list, change) -> changed.put(list, change.applyTo(readList(user, list))));
        return changed;
    }

    public Document toDocument() {
        Document lists = new Document();

        this.lists.forEach((list, change) -> lists.put(list, new Document("added", change.added()).append("removed", change.removed())));

        return new Document("fields", this.fields).append("metadata", new Document(new HashMap<>(this.metadata))).append("lists", lists);
    }

    /**
     * @throws IllegalArgumentException if it changes something a user doesn't have
     */
    public static UserChanges fromDocument(Document document) {
        Document fields = document.get("fields", new Document());
        Map<String, String> metadata = new HashMap<>();
        Map<String, ListChange> lists = new HashMap<>();

        for (Map.Entry<String, Object> field : fields.entrySet()) {
            boolean number = field.getKey().equals("firstJoinedAt");

            if (!FIELDS.contains(field.getKey())) throw new IllegalArgumentException("unknown field " + field.getKey());
            if (number ? !(field.getValue() instanceof Long) : !(field.getValue() == null || field.getValue() instanceof String)) {
                throw new IllegalArgumentException("wrong type for " + field.getKey());
            }
        }

        document.get("metadata", new Document()).forEach((key, value) -> metadata.put(key, (String) value));
        document.get("lists", new Document()).forEach((list, value) -> {
            if (!LISTS.contains(list)) throw new IllegalArgumentException("unknown list " + list);

            lists.put(list, new ListChange(readList((Document) value, "added"), readList((Document) value, "removed")));
        });

        return new UserChanges(fields, metadata, lists);
    }

    static Map<String, String> readMetadata(Document user) {
        String json = user.getString(METADATA_FIELD);
        UserMetadata metadata = json == null ? null : APIConstants.GSON.fromJson(json, User.METADATA.getType());

        return metadata == null ? new HashMap<>() : metadata.copyValues();
    }

    static List<String> readList(Document user, String list) {
        return user.getList(list, String.class, List.of());
    }

}
