package dev.minechase.core.rest.controller.internal;

import dev.minechase.core.api.vote.store.MongoVoteStore;
import dev.minechase.core.api.vote.store.VoteStore;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Votes per IP address.
 */
@RestController
@RequestMapping("/api/internal/votes")
public class InternalVoteController {

    private final VoteStore store = new MongoVoteStore();

    @PostMapping
    public ResponseEntity<Void> addVote(@RequestParam String address) {
        if (address.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The address is empty.");
        if (InternalApi.core().getMongoHandler().getDatabase() == null) throw InternalApi.starting();

        this.store.addVote(address).join();
        return ResponseEntity.noContent().build();
    }

}
