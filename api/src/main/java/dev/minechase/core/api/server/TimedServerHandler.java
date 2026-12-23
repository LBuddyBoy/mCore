package dev.minechase.core.api.server;

import dev.minechase.core.api.CoreAPI;

import java.util.Timer;
import java.util.TimerTask;

/**
 * For programs without a tick of their own, such as the website and the Discord bot: updates the local server on a
 * timer, so the others see that it is running.
 */
public class TimedServerHandler extends ServerHandler {

    private static final long UPDATE_DELAY = 500L;
    private static final long UPDATE_EVERY = 5_000L;

    private Timer timer;

    @Override
    public void load() {
        super.load();

        this.timer = new Timer("mCore - Server Update", true);
        this.timer.schedule(new TimerTask() {
            @Override
            public void run() {
                try {
                    CoreAPI.getInstance().updateLocalServer();
                } catch (Exception e) {
                    // An exception would stop the timer for good.
                    e.printStackTrace();
                }
            }
        }, UPDATE_DELAY, UPDATE_EVERY);
    }

    @Override
    public void unload() {
        if (this.timer != null) this.timer.cancel();

        super.unload();
    }

}
