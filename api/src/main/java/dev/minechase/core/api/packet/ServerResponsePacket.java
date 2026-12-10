package dev.minechase.core.api.packet;

import dev.lbuddyboy.commons.api.redis.packet.Packet;
import dev.minechase.core.api.CoreAPI;

/**
 * A packet that one server (the execute server) applies and saves, and every other server applies to its cache.
 * <p>
 * The execute server runs {@link #onReceiveExecuteServer()} itself when it sends the packet, on {@link CoreAPI#POOL},
 * so saving no longer depends on Redis delivering the packet back to the server that sent it.
 * If the execute server is a different server, it still runs it when the packet arrives.
 */
public abstract class ServerResponsePacket implements Packet {

    public abstract String getExecuteServer();
    public abstract void onReceiveExecuteServer();
    public abstract void onReceiveOtherServer();

    @Override
    public void send() {
        this.applyIfExecuteServer();
        Packet.super.send();
    }

    @Override
    public void sendDelayed() {
        this.applyIfExecuteServer();
        Packet.super.sendDelayed();
    }

    @Override
    public void receive() {
        if (this.isExecuteServer()) {
            // Already applied and saved in send().
            return;
        }

        this.onReceiveOtherServer();
    }

    private boolean isExecuteServer() {
        return CoreAPI.getInstance().getServerName().equalsIgnoreCase(this.getExecuteServer());
    }

    private void applyIfExecuteServer() {
        if (!this.isExecuteServer()) return;

        CoreAPI.POOL.execute(() -> {
            try {
                this.onReceiveExecuteServer();
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

}
