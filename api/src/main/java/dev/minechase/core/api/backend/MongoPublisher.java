package dev.minechase.core.api.backend;

import dev.lbuddyboy.commons.api.redis.packet.Packet;
import dev.minechase.core.api.CoreAPI;

/**
 * Sends the packets that follow a Mongo save.
 */
final class MongoPublisher {

    private MongoPublisher() {
    }

    /**
     * Doesn't throw if Redis is down: the data is already saved, so the save must not be reported as failed.
     */
    static void send(Packet packet) {
        try {
            packet.send();
        } catch (Exception e) {
            CoreAPI.getInstance().warning("Saved to Mongo, but couldn't send " + packet.getClass().getSimpleName() + " to the other servers: " + e);
        }
    }

}
