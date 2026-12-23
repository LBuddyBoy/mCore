package dev.minechase.core.rest.controller.internal;

import dev.minechase.core.api.note.NoteHandler;
import dev.minechase.core.api.note.model.Note;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Notes staff leave on a player.
 */
@RestController
@RequestMapping("/api/internal/notes")
public class InternalNoteController extends InternalPlayerDocumentController<Note> {

    public InternalNoteController() {
        super("note");
    }

    @Override
    protected NoteHandler handler() {
        return InternalApi.core().getNoteHandler();
    }

}
