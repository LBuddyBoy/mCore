package dev.minechase.core.rest.api;

import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.server.ServerHandler;

import java.util.Timer;
import java.util.TimerTask;

public class SpringServerHandler extends ServerHandler {

    private static final long UPDATE_DELAY = 500L;
    private static final long UPDATE_EVERY = 10_000L;

    private Timer timer;

    @Override
    public void load() {
        super.load();

        if (getLocalServer() == null) return;

        long startedAt = System.currentTimeMillis();

        // Game servers update themselves every second. The website used to do it once at startup, so a server that
        // missed that update, or had an outdated copy, kept showing the wrong uptime.
        this.timer = new Timer("mCore - Website Server Update", true);
        this.timer.schedule(new TimerTask() {

            @Override
            public void run() {
                synchronized (SpringServerHandler.this) {
                    if (timer == null) return;

                    try {
                        getLocalServer().setStartedAt(startedAt);
                        CoreAPI.getInstance().updateLocalServer();
                    } catch (Exception e) {
                        // An exception would stop the timer for good.
                        e.printStackTrace();
                    }
                }
            }
        }, UPDATE_DELAY, UPDATE_EVERY);
    }

    @Override
    public synchronized void unload() {
        if (this.timer != null) {
            this.timer.cancel();
            this.timer = null;
        }

        super.unload();
    }
}
