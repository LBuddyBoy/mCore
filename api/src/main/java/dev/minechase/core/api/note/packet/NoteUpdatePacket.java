package dev.minechase.core.api.note.packet;

import dev.lbuddyboy.commons.api.redis.packet.Packet;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.note.model.Note;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Tells every server that a note was saved. Sent after Mongo has the change; it only updates caches.
 */
@AllArgsConstructor
@Getter
public class NoteUpdatePacket implements Packet {

    private final Note note;

    @Override
    public void receive() {
        CoreAPI.getInstance().getNoteHandler().receiveUpdate(this.note);
    }

}
