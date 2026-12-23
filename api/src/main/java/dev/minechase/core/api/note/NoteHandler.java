package dev.minechase.core.api.note;

import dev.minechase.core.api.backend.player.MongoPlayerDocumentStore;
import dev.minechase.core.api.backend.player.PlayerDocumentHandler;
import dev.minechase.core.api.backend.player.PlayerDocumentStore;
import dev.minechase.core.api.note.comparator.NoteComparator;
import dev.minechase.core.api.note.model.Note;
import dev.minechase.core.api.note.packet.NoteUpdatePacket;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class NoteHandler extends PlayerDocumentHandler<Note, PlayerDocumentStore<Note>> {

    public NoteHandler() {
        this(new MongoPlayerDocumentStore<>("Notes", Note::new, note -> List.of(new NoteUpdatePacket(note))));
    }

    public NoteHandler(PlayerDocumentStore<Note> store) {
        super("notes", store, Note::new);
    }

    public CompletableFuture<List<Note>> getNotes(UUID targetUUID) {
        return this.find(targetUUID);
    }

    public CompletableFuture<List<Note>> getSortedNotes(UUID targetUUID) {
        return this.getNotes(targetUUID).thenApply(notes -> notes.stream().sorted(new NoteComparator()).toList());
    }

    public CompletableFuture<List<Note>> getValidNotes(UUID targetUUID) {
        return this.getNotes(targetUUID).thenApply(notes -> notes.stream().filter(note -> note.isValidLocal() && note.isActive()).toList());
    }

    @Override
    protected void onUpdated(UUID playerUUID) {
        // Notes are only read when staff look them up.
    }

}
