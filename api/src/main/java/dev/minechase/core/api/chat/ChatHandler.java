package dev.minechase.core.api.chat;

import dev.lbuddyboy.commons.api.util.IModule;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.backend.BackendStartup;
import dev.minechase.core.api.backend.ChatStore;
import dev.minechase.core.api.backend.MongoChatStore;
import dev.minechase.core.api.chat.model.ChatSettings;
import lombok.AccessLevel;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;

@Getter
public class ChatHandler implements IModule {

    private static final long SETTINGS_TIMEOUT_SECONDS = 15;

    private final ChatStore store;
    private List<String> filterList = new ArrayList<>();
    private ChatSettings localSettings;
    /**
     * True once the filter and settings have been loaded.
     */
    private volatile boolean loaded;
    /**
     * Complete (never exceptionally) when this server's newest filter edit or settings save is done.
     */
    @Getter(AccessLevel.NONE)
    private CompletableFuture<Void> lastFilterEdit = CompletableFuture.completedFuture(null),
            lastSettingsSave = CompletableFuture.completedFuture(null);

    public ChatHandler() {
        this(new MongoChatStore());
    }

    public ChatHandler(ChatStore store) {
        this.store = store;
    }

    @Override
    public void load() {
        this.filterList = new ArrayList<>(BackendStartup.load("the chat filter", this.store.getSource(), this.store::fetchFilter));
        this.localSettings = BackendStartup.load("chat settings", this.store.getSource(), () -> this.store.fetchSettings(CoreAPI.getInstance().getServerName()));
        this.loaded = true;
    }

    @Override
    public void unload() {

    }

    /**
     * Slow chat and chat mute already apply locally; saving only keeps them across restarts.
     */
    private synchronized void saveSettings() {
        ChatSettings snapshot = new ChatSettings(this.localSettings.toDocument());

        this.lastSettingsSave = this.lastSettingsSave.thenCompose(ignored -> this.store.saveSettings(snapshot)).exceptionally(throwable -> {
            CoreAPI.getInstance().warning("Couldn't save chat settings for " + snapshot.getServerName() + " to " + this.store.getSource() + ": " + throwable.getMessage());
            return null;
        });
    }

    protected void slowChat(int secondsDelay, long duration) {
        this.localSettings.setSlowDelay(secondsDelay);
        this.localSettings.setSlowDuration(duration);
        this.localSettings.setSlowedAt(System.currentTimeMillis());
        this.saveSettings();
    }

    protected void unslowChat() {
        this.localSettings.setSlowDelay(0L);
        this.localSettings.setSlowDuration(0L);
        this.localSettings.setSlowedAt(0L);
        this.saveSettings();
    }

    protected void mute(long duration) {
        this.localSettings.setMuteDuration(duration);
        this.localSettings.setMutedAt(System.currentTimeMillis());
        this.saveSettings();
    }

    protected void unmute() {
        this.localSettings.setMuteDuration(0L);
        this.localSettings.setMutedAt(0L);
        this.saveSettings();
    }

    public void updateFilter(List<String> newFilter) {
        this.filterList = newFilter;
    }

    /**
     * Adds a word to the filter shared by every server.
     *
     * @return false if the word was already filtered
     */
    public CompletableFuture<Boolean> addFilterWord(String word) {
        return this.editFilter(filter -> filter.stream().noneMatch(word::equalsIgnoreCase) && filter.add(word));
    }

    /**
     * Removes a word from the filter shared by every server.
     *
     * @return false if the word wasn't filtered
     */
    public CompletableFuture<Boolean> removeFilterWord(String word) {
        return this.editFilter(filter -> filter.removeIf(word::equalsIgnoreCase));
    }

    /**
     * Edits the saved filter rather than this server's copy, so an outdated copy can't undo another server's change.
     * Edits made on this server run one at a time, in order.
     *
     * @param edit changes the list it is given and returns whether anything changed
     */
    private synchronized CompletableFuture<Boolean> editFilter(Predicate<List<String>> edit) {
        CompletableFuture<Boolean> result = this.lastFilterEdit
                .thenCompose(ignored -> this.store.fetchFilter())
                .thenCompose(filter -> {
                    if (edit.test(filter)) return this.pushFilter(filter).thenApply(ignored -> true);

                    this.updateFilter(filter);
                    return CompletableFuture.completedFuture(false);
                });

        this.lastFilterEdit = result.handle((ignored, throwable) -> null);
        return result;
    }

    /**
     * Saves the filter and tells every server.
     */
    public CompletableFuture<Void> pushFilter(List<String> newFilter) {
        return this.store.saveFilter(newFilter).thenRun(() -> this.updateFilter(newFilter));
    }

}
