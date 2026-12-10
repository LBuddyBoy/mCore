package dev.minechase.core.api.util;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Updates;
import dev.lbuddyboy.commons.api.util.Documented;
import org.bson.Document;

/**
 * Lets exactly one server handle an expiry. Every server that reads an expired grant, punishment,
 * note or permission marks it removed in its own cache, but only the server whose conditional
 * Mongo update wins persists it and sends the update packet.
 */
public final class ExpiryClaim {

    private ExpiryClaim() {
    }

    /**
     * Writes the value's removal fields only if the stored document is not removed yet.
     *
     * @return true if this server made the change, so it should send the update packet
     */
    public static boolean claim(MongoCollection<Document> collection, Documented value) {
        Document document = value.toDocument();

        return collection.updateOne(
                Filters.and(
                        Filters.eq("id", document.get("id")),
                        Filters.eq("removedAt", Long.MAX_VALUE)
                ),
                Updates.combine(
                        Updates.set("removedBy", document.get("removedBy")),
                        Updates.set("removedOn", document.get("removedOn")),
                        Updates.set("removedReason", document.get("removedReason")),
                        Updates.set("removedAt", document.get("removedAt"))
                )
        ).getModifiedCount() > 0;
    }

}
