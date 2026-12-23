package dev.minechase.core.api.chat;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import dev.lbuddyboy.commons.api.util.IModule;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.chat.model.ChatSettings;
import dev.minechase.core.api.user.model.User;
import dev.minechase.core.api.backend.BackedCache;
import dev.minechase.core.api.backend.ChatBackend;
import dev.minechase.core.api.chat.packet.FilterUpdatePacket;
import lombok.AccessLevel;
import lombok.Getter;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;

@Getter
public class ChatHandler implements IModule {

    private MongoCollection<Document> filterCollection, chatCollection;
    private List<String> filterList = new ArrayList<>();
    private ChatSettings localSettings;
    /**
     * Null when this server reads and writes chat data in Mongo itself.
     */
    private final ChatBackend backend;
    /**
     * Completes (never exceptionally) when this server's newest filter edit is done.
     */
    @Getter(AccessLevel.NONE)
    private CompletableFuture<Void> lastFilterEdit = CompletableFuture.completedFuture(null);

    public ChatHandler() {
        this(null);
    }

    public ChatHandler(ChatBackend backend) {
        this.backend = backend;
    }

    /**
     * @return true if the chat filter and chat settings go through the backend API instead of Mongo
     */
    public boolean isRemote() {
        return this.backend != null;
    }

    @Override
    public void load() {
        if (this.isRemote()) {
            try {
                this.filterList = new ArrayList<>(this.backend.fetchFilter().get(BackedCache.LOAD_TIMEOUT_SECONDS, TimeUnit.SECONDS));
                this.localSettings = this.backend.fetchSettings(CoreAPI.getInstance().getServerName()).get(BackedCache.LOAD_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            } catch (Exception e) {
                throw new IllegalStateException("Couldn't load the chat filter and settings from the backend API", e);
            }
            return;
        }

        this.filterCollection = CoreAPI.getInstance().getMongoHandler().getDatabase().getCollection("Filter");
        this.chatCollection = CoreAPI.getInstance().getMongoHandler().getDatabase().getCollection("Chat");

        this.filterList = this.readFilter();
        this.loadSettings();
    }

    @Override
    public void unload() {

    }

    private void loadSettings() {
        this.localSettings = this.getSettings(CoreAPI.getInstance().getServerName());
    }

    public void saveSettings(ChatSettings settings) {
        if (this.isRemote()) {
            // Slow chat and chat mute already apply locally; saving only keeps them across restarts.
            this.backend.saveSettings(settings).exceptionally(throwable -> {
                CoreAPI.getInstance().warning("Couldn't save chat settings for " + settings.getServerName() + " through the backend API: " + throwable.getMessage());
                return null;
            });
            return;
        }

        Bson filter = Filters.eq("serverName", settings.getServerName());

        this.chatCollection.replaceOne(filter, settings.toDocument(), new ReplaceOptions().upsert(true));
    }

    public ChatSettings getSettings(String serverName) {
        if (this.isRemote()) {
            try {
                return this.backend.fetchSettings(serverName).get(BackedCache.LOAD_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            } catch (Exception e) {
                throw new IllegalStateException("Couldn't load chat settings for " + serverName + " from the backend API", e);
            }
        }

        ChatSettings settings = null;
        Document document = this.chatCollection.find(Filters.eq("serverName", serverName)).first();

        if (document == null) {
            settings = new ChatSettings(serverName);
            this.saveSettings(settings);
        } else {
            settings = new ChatSettings(document);
        }

        return settings;
    }

    protected void slowChat(int secondsDelay, long duration) {
        this.localSettings.setSlowDelay(secondsDelay);
        this.localSettings.setSlowDuration(duration);
        this.localSettings.setSlowedAt(System.currentTimeMillis());
        this.saveSettings(this.localSettings);
    }

    protected void unslowChat() {
        this.localSettings.setSlowDelay(0L);
        this.localSettings.setSlowDuration(0L);
        this.localSettings.setSlowedAt(0L);
        this.saveSettings(this.localSettings);
    }

    protected void mute(long duration) {
        this.localSettings.setMuteDuration(duration);
        this.localSettings.setMutedAt(System.currentTimeMillis());
        this.saveSettings(this.localSettings);
    }

    protected void unmute() {
        this.localSettings.setMuteDuration(0L);
        this.localSettings.setMutedAt(0L);
        this.saveSettings(this.localSettings);
    }

    /**
     * Reads the filter from Mongo, saving the default words first if there is none yet.
     * Only for servers that own Mongo (the backend, or a server not using the backend).
     */
    public List<String> readFilter() {
        Document document = this.filterCollection.find(Filters.eq("settings", true)).first();

        if (document == null) {
            List<String> defaults = new ArrayList<>(Arrays.asList(
                    "nigger",
                    "nigga",
                    "faggot",
                    "bean",
                    "beaner",
                    "gook",
                    "chink"
            ));

            this.saveFilter(defaults);
            return defaults;
        }

        return new ArrayList<>(document.getList("filter", String.class, new ArrayList<>()));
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
                .thenComposeAsync(ignored -> this.isRemote()
                        ? this.backend.fetchFilter()
                        : CompletableFuture.completedFuture(this.readFilter()), CoreAPI.POOL)
                .thenCompose(filter -> {
                    if (edit.test(filter)) return this.pushFilter(filter).thenApply(ignored -> true);

                    this.updateFilter(filter);
                    return CompletableFuture.completedFuture(false);
                });

        this.lastFilterEdit = result.handle((ignored, throwable) -> null);
        return result;
    }

    /**
     * Saves the filter and tells every server. Without a backend this blocks on Mongo, so don't call it on the main thread.
     */
    public CompletableFuture<Void> pushFilter(List<String> newFilter) {
        if (!this.isRemote()) {
            this.saveFilter(newFilter);
            this.updateFilter(newFilter);
            // Already saved, so no server needs to execute it.
            new FilterUpdatePacket(newFilter, null).send();
            return CompletableFuture.completedFuture(null);
        }

        return this.backend.saveFilter(newFilter).thenRun(() -> this.updateFilter(newFilter));
    }

    public void saveFilter(List<String> newFilter) {
        if (this.isRemote()) {
            throw new IllegalStateException("This server uses the backend API for chat; use pushFilter instead.");
        }

        Document document = new Document();

        document.put("settings", true);
        document.put("filter", newFilter);

        this.filterCollection.replaceOne(Filters.eq("settings", true), document, new ReplaceOptions().upsert(true));
    }


}
